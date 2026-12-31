package com.guoman.dimension.client.fx;

import com.guoman.dimension.volumes.qixia.epic.ArtScore;
import com.guoman.dimension.volumes.qixia.epic.WhiteScore;
import com.guoman.dimension.client.rig.FirePose;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import java.util.*;

/** Client-only FX library. Submit before AFTER_ENTITIES, then bind optional sockets.
 * No retained timers, world mutations, fake items or extra sources of damage. */
public final class MartialLibrary {
    private MartialLibrary(){}
    private static final Map<LivingEntity,Drawing> pending=new LinkedHashMap<>();
    private static final List<Drawing> extras=new ArrayList<>();
    private static final Map<LivingEntity,Drawing> anchors=new LinkedHashMap<>();
    public static final class Drawing {
        final LivingEntity actor;
        final ArtScore.Sample pose;
        final WhiteScore.Chapter white;
        final float source,lift,opacity;
        final boolean duel;
        String recipe(){return white!=null?white.key():pose.track().key();}
        boolean captured;
        float liveTick=-1;
        String isolate;
        int override=-1;
        final boolean rehearsal;
        final ArtScore.Layer single;
        Vector3f right,left,hilt,tip,bootR,bootL;
        boolean defender;
        private Drawing(LivingEntity a,ArtScore.Sample sample,float opacity,boolean rehearsal,ArtScore.Layer layer){
            this.actor=a;pose=sample;this.opacity=opacity;this.rehearsal=rehearsal;single=layer;
            white=null;source=sample.f();lift=0;duel=false;
        }
        private Drawing(LivingEntity a,WhiteScore.Chapter track,float f,float alpha,boolean rehearsal,boolean duel,
                        float lift,ArtScore.Layer layer){
            actor=a;white=track;source=f;this.lift=lift;this.duel=duel;pose=null;
            this.opacity=alpha;this.rehearsal=rehearsal;single=layer;
        }
    }
    private static int limit(){return switch(BladeLight.quality()){case 0->3;case 1->5;default->9;};}
    private static boolean visible(LivingEntity a,boolean rehearsal){
        var mc=Minecraft.getInstance();
        return a!=null && mc.player!=null && mc.level!=null && a.level()==mc.level && a.isAlive()
            && (rehearsal||mc.level.getEntity(a.getId())==a&&!a.isInvisibleTo(mc.player)&&mc.player.distanceToSqr(a)<48*48);
    }
    public static void submit(Mob actor,ArtScore.Sample s,float tick,float alpha,boolean rehearsal){
        if(!visible(actor,rehearsal))return;
        if(!rehearsal&&tick>=0)SkillScroll.windUp(actor,s.track().title(),s.track().load(),tick);
        if(!(alpha>.0001f)||pending.size()>=limit()&&!pending.containsKey(actor)&&!rehearsal)return;
        var draw=new Drawing(actor,s,Math.min(1,alpha),rehearsal,null);
        draw.liveTick=tick;
        pending.put(actor,draw);
        anchors.put(actor,draw);
    }
    /** Report a live actor before drawing its rig so the wrist and edge can be captured this frame. */
    public static void white(Mob actor,FirePose.Cue cue,boolean focus,String isolate,int tint){
        if(!visible(actor,cue.theatre())|| !Float.isFinite(cue.f()))return;
        if(pending.size()>=limit()&&!pending.containsKey(actor)&&!cue.theatre())return;
        var chapter=WhiteScore.at(cue.f());
        if(!chapter.contains(cue.f()))return;
        var only=chapter.cue(isolate);
        if(isolate!=null&&only==null)return;
        var draw=new Drawing(actor,chapter,cue.f(),focus?1f:.74f,cue.theatre(),!focus,FirePose.lift(cue),only);
        draw.defender=cue.role()==FirePose.TIGER;
        draw.override=tint;
        pending.put(actor,draw);anchors.put(actor,draw);
    }
    // Reserve a small independent allowance for the local player in a crowded duel.
    private static boolean full(LivingEntity a){
        return extras.size()>=limit()*2+(a==Minecraft.getInstance().player?4:0);
    }
    static boolean bind(net.minecraft.world.entity.player.Player a,PlayerSockets s){
        var d=anchors.get(a);
        if(d==null)return false;
        d.hilt=d.right=s.main();d.left=s.other();d.tip=s.tip();
        d.bootL=s.footL();d.bootR=s.footR();
        return true;
    }
    private static boolean borrow(LivingEntity a,WhiteScore.Chapter t,ArtScore.Layer part,float progress,int rgb,float power){
        if(!(progress>=0&&progress<=1)||!(power>0)||!Float.isFinite(power)||
               full(a)||!visible(a,false))return false;
        float f=part==null?t.at(progress):Mth.lerp(progress,part.on(),part.off());
        var draw=new Drawing(a,t,f,Math.min(1,power),false,false,0,part);
        if(rgb>=0)draw.override=rgb&0xffffff;
        extras.add(draw);anchors.putIfAbsent(a,draw);return true;
    }
    /** Replay a recipe on a different caster, advancing a caller-owned normalized clock. */
    public static boolean attach(LivingEntity actor,String recipe,float progress,float strength){
        return attach(actor,recipe,progress,-1,strength);
    }
    static boolean attach(LivingEntity actor,String recipe,float progress,int ink,float strength){
        if(recipe==null)return false;
        var w=WhiteScore.get(recipe);
        if(w!=null)return borrow(actor,w,null,progress,ink,strength);
        var t=ArtScore.get(recipe);
        if(t==null||!visible(actor,false)||!(progress>=0&&progress<=1)||!(strength>0)||!Float.isFinite(strength))return false;
        if(full(actor))return false;
        var draw=new Drawing(actor,t.sample(Mth.lerp(progress,t.first(),t.last())),Math.min(1,strength),false,null);
        if(ink>=0)draw.override=ink&0xffffff;
        extras.add(draw);anchors.putIfAbsent(actor,draw);
        return true;
    }
    /** Reuse one shape, e.g. layer "icefan" from "ice", with an optional alternative RGB. */
    public static boolean layer(LivingEntity actor,String recipe,String shape,float progress,int rgb,float power){
        if(recipe==null||shape==null)return false;
        var w=WhiteScore.get(recipe);
        if(w!=null){
            var part=w.cue(shape);
            return part!=null&&borrow(actor,w,part,progress,rgb,power);
        }
        var t=ArtScore.get(recipe);
        if(t==null||!(progress>=0&&progress<=1)||!(power>0)||!Float.isFinite(power)||!visible(actor,false)||full(actor))return false;
        var l=t.cue(shape);
        if(l==null)return false;
        var part=rgb<0?l:new ArtScore.Layer(l.shape(),l.on(),l.rise(),l.fall(),l.off(),rgb&0xffffff,l.power());
        var k=t.sample(Mth.lerp(progress,l.on(),l.off()));
        var draw=new Drawing(actor,k,Math.min(1,power),false,part);
        extras.add(draw);anchors.putIfAbsent(actor,draw);return true;
    }
    /** Restrict the creative rehearsal only. Never modify unrelated spells in the level. */
    public static void isolate(Mob m,String shape,int hue){
        var d=pending.get(m);
        if(d!=null&&d.rehearsal){d.isolate=shape;d.override=hue;}
    }
    public static void palm(Mob m,boolean main,Vector3f offset){
        var d=anchors.get(m);if(d==null||!offset.isFinite())return;
        if(main)d.right=new Vector3f(offset);else d.left=new Vector3f(offset);
    }
    public static void boot(Mob m,boolean right,Vector3f offset){
        var d=anchors.get(m);if(d==null||!offset.isFinite())return;
        if(right)d.bootR=offset;else d.bootL=offset;
    }
    public static void edge(Mob m,Matrix4f inverseFeet,Matrix4f blade,float upper){
        var d=anchors.get(m);if(d==null)return;
        Matrix4f toWorld=new Matrix4f(inverseFeet).mul(blade);
        Vector3f h=toWorld.transformPosition(0,0,0,new Vector3f());
        Vector3f p=toWorld.transformPosition(0,upper,0,new Vector3f());
        if(h.isFinite()&&p.isFinite()&&h.distanceSquared(p)>.04f){d.hilt=h;d.tip=p;}
    }
    public static boolean queued(Mob m){return anchors.containsKey(m);}
    public record Sockets(int entity,String recipe,float frame,boolean rehearsal,Vec3 mainHand,Vec3 freeHand,Vec3 hilt,Vec3 tip){}
    private static Vec3 copy(Vector3f p){return p==null?null:new Vec3(p.x,p.y,p.z);}
    /** One set of sockets per queued actor, including borrowed layers. Visit at AFTER_ENTITIES HIGH. */
    public static void visit(java.util.function.Consumer<Sockets> visitor){
        for(var c:anchors.values())visitor.accept(new Sockets(c.actor.getId(),c.recipe(),c.source,c.rehearsal,
            copy(c.right),copy(c.left),copy(c.hilt),copy(c.tip)));
    }
    public static void captureFilm(Vec3 eye,Matrix4f camera,float partial){
        var stack=com.mojang.blaze3d.systems.RenderSystem.getModelViewStack();
        stack.pushMatrix().identity();
        com.mojang.blaze3d.systems.RenderSystem.applyModelViewMatrix();
        try{
            QixiaSwordBurstFx.begin(camera,partial,true);
            try{
                for(var d:pending.values())if(d.rehearsal&&!d.captured){
                    draw(d,eye,camera,partial);d.captured=true;
                }
            }finally{QixiaSwordBurstFx.FX.end();}
        }finally{
            stack.popMatrix();
            com.mojang.blaze3d.systems.RenderSystem.applyModelViewMatrix();
        }
    }
    static boolean ready(){return !pending.isEmpty()||!extras.isEmpty();}
    static void clear(){pending.clear();extras.clear();anchors.clear();}
    static void render(Vec3 eye,Matrix4f camera,float partial){
        for(var d:pending.values())if(!d.captured)draw(d,eye,camera,partial);
        for(var d:extras){
            var bound=anchors.get(d.actor);
            if(bound!=null){d.tip=bound.tip;d.hilt=bound.hilt;d.right=bound.right;d.left=bound.left;d.bootR=bound.bootR;d.bootL=bound.bootL;}
            draw(d,eye,camera,partial);
        }
    }
    private static void draw(Drawing d,Vec3 eye,Matrix4f camera,float partial){
        var a=d.actor;
        if(!a.isAlive()||a.level()!=Minecraft.getInstance().level)return;
        var pos=a.getPosition(partial).subtract(eye);
        float yaw=(d.white!=null&&a instanceof Mob m?FirePose.bodyYaw(m,partial):Mth.rotLerp(partial,a.yBodyRotO,a.yBodyRot))*Mth.DEG_TO_RAD;
        var axis=new Matrix4f(camera).translate((float)pos.x,(float)pos.y,(float)pos.z).rotateY(-yaw);
        int quality=BladeLight.quality();
        if(pos.lengthSqr()>24*24)quality=0;
        else if(pos.lengthSqr()>14*14||pending.size()>4)quality=Math.min(quality,1);
        if(d.white!=null)new WhiteCanvas(axis,yaw,quality,d).paint();
        else new ArtCanvas(axis,yaw,quality,d).paint();
    }
}
