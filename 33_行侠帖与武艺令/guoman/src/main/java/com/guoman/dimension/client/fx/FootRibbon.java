package com.guoman.dimension.client.fx;

import com.guoman.dimension.client.ClientRise;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import java.util.*;

/** A swept edge in world coordinates follows the actual elbow and blade through a flip. */
final class FootRibbon extends ArtGeometry {
    private record Sample(double when,Vec3 grip,Vec3 blade,Vec3 ankle){}
    private static final Map<Player,ArrayDeque<Sample>> traces=new WeakHashMap<>();
    static void clear(){traces.clear();}
    private FootRibbon(Matrix4f m,int detail){super(m,detail);}
    static void track(Player who,PlayerSockets rig,Vec3 base,int tint,Matrix4f local,int quality,float part){
        var step=ClientRise.active(who);
        if(step==null||rig.first()){traces.remove(who);return;}
        var history=traces.computeIfAbsent(who,k->new ArrayDeque<>());
        double now=who.level().getGameTime()+part;
        Vec3 h=base.add(new Vec3(rig.main())),tip=base.add(new Vec3(rig.tip()));
        var ankle=base.add(new Vec3(step.form().side()>0?rig.footL():rig.footR()));
        if(!history.isEmpty()&&(history.getLast().when>now||now-history.getLast().when>1.8||
                history.getLast().grip.distanceToSqr(h)>8))history.clear();
        while(!history.isEmpty()&&(history.size()>=15||history.getFirst().when<now-4))history.removeFirst();
        if(!history.isEmpty()&&now-history.getLast().when<.23)history.removeLast();
        history.addLast(new Sample(now,h,tip,ankle));
        if(history.size()<2)return;
        boolean sword=!who.getMainHandItem().isEmpty();
        var pen=new FootRibbon(local,quality);
        Sample prev=null;
        for(var point:history){
            if(prev!=null){
                float a=sat(1-(now-prev.when)/4),b=sat(1-(now-point.when)/4);
                var x=prev.blade.subtract(base).toVector3f();var y=point.blade.subtract(base).toVector3f();
                float speed=sat(x.distance(y)*2.35);
                if(sword&&speed>.03f){
                    var u=mix(x,prev.grip.subtract(base).toVector3f(),.59f*a+.06f);
                    var v=mix(y,point.grip.subtract(base).toVector3f(),.59f*b+.06f);
                    fx.setView(local);
                    fx.silk(u,x,v,y,a,b,tint,.42f*a*a*speed,.42f*b*b*speed);
                    pen.line(x,y,.044f*b,0xfff8df,.8f*b*speed);
                }else if(!sword){
                    pen.line(prev.grip.subtract(base).toVector3f(),point.grip.subtract(base).toVector3f(),.116f*b,tint,.67f*b*speed);
                }
                if(quality>0&&!who.onGround())
                    pen.line(prev.ankle.subtract(base).toVector3f(),point.ankle.subtract(base).toVector3f(),.048f*b,tint,.57f*a*speed);
            }
            prev=point;
        }
    }
}
