package com.guoman.dimension.client.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import java.util.ArrayDeque;
import java.util.WeakHashMap;

/** Sample actual transformed mesh endpoints. Retain at most 3.1 ticks per hand.
 * Actor-relative coordinates stabilize the ribbon when the spectator camera moves. */
final class BladeSweep {
    private record Edge(float time,float phase,int hue,Vector3f heel,Vector3f tip){}
    private static final WeakHashMap<LivingEntity,BladeSweep[]> HISTORY=new WeakHashMap<>();
    private final ArrayDeque<Edge> edges=new ArrayDeque<>();
    static void clear(){HISTORY.clear();}
    static void paint(LivingEntity owner,int hand,float phase,Matrix4f m,float length,int hue,float power){
        var hands=HISTORY.computeIfAbsent(owner,k->new BladeSweep[3]);
        if(hands[hand]==null)hands[hand]=new BladeSweep();
        var history=hands[hand].edges;
        var mc=Minecraft.getInstance();
        var offset=hand==2?net.minecraft.world.phys.Vec3.ZERO:mc.gameRenderer.getMainCamera().getPosition();
        float tick=owner.tickCount+mc.getTimer().getGameTimeDeltaPartialTick(false);
        var heel=m.transformPosition(0,.14f*length,0,new Vector3f());
        var tip=m.transformPosition(0,length,0,new Vector3f());
        // Store only offsets from the actor to avoid distant-world precision loss.
        var rel=new Vector3f((float)(offset.x-owner.getX()),(float)(offset.y-owner.getY()),(float)(offset.z-owner.getZ()));
        if(hand==2)rel.zero();
        heel.add(rel);tip.add(rel);
        var prev=history.peekLast();
        if(prev!=null&&(prev.time>tick||tick-prev.time>1.85f||prev.phase>phase+.025f||prev.hue!=hue
                ||prev.heel.distanceSquared(heel)>4))history.clear();
        while(!history.isEmpty()&&(history.getFirst().time<tick-3.1f||history.size()>=32))history.removeFirst();
        if(!history.isEmpty()&&tick-history.getLast().time<.08f)history.removeLast();
        history.addLast(new Edge(tick,phase,hue,heel,tip));
        if(history.size()<2)return;
        var fx=QixiaSwordBurstFx.FX;
        fx.setView(new Matrix4f().translation(-rel.x,-rel.y,-rel.z));
        float age=0;
        Edge last=null;
        for(var edge:history){
            float u=1-(tick-edge.time)/3.1f;
            if(last!=null&&last.tip.distanceSquared(edge.tip)>.00002f)
                fx.silk(last.heel,last.tip,edge.heel,edge.tip,age,u,hue,power*age*age,power*u*u);
            last=edge;age=u;
        }
    }
}
