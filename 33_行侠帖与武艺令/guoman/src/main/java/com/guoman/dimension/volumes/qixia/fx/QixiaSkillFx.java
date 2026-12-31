package com.guoman.dimension.volumes.qixia.fx;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import static com.guoman.dimension.volumes.qixia.fx.BladeSignal.*;

/** Old command IDs are aliases for procedural strokes. No scheduled delayed hits. */
public final class QixiaSkillFx {
    public static final int SEGMENT_TICKS=12;
    private QixiaSkillFx(){}
    public static void play(ServerLevel level,Vec3 pos,String skill,QixiaSkillParticles.Segment phase,float scale,int life,float spin){
        int kind=switch(phase){case CHARGE->FOCUS;case HIT->HIT;case DISSIPATE->FADE;};
        shape(level,kind,pos,pos,QixiaArtFx.palette(skill).tint,scale,life,skill.hashCode());
    }
    public static void cast(ServerLevel level,ServerPlayer caster,String skill,float scale){
        castAt(level,caster.getEyePosition(),caster.getLookAngle(),skill,scale);
    }
    public static void castAt(ServerLevel level,Vec3 eye,Vec3 look,String skill,float scale){
        Vec3 origin=eye.add(0,-.32,0);
        shape(level,CAST,origin,origin.add(look.normalize().scale(3.17)),QixiaArtFx.palette(skill).tint,scale,16,skill.hashCode());
    }
    public static void hit(ServerLevel level,Vec3 pos,String skill,float scale){
        play(level,pos,skill,QixiaSkillParticles.Segment.HIT,scale,10,0);
    }
}
