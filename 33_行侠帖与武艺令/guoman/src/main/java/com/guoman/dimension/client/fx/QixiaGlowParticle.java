package com.guoman.dimension.client.fx;

import com.guoman.dimension.volumes.qixia.fx.QixiaParticles.GlowOption;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.client.renderer.LightTexture;

public final class QixiaGlowParticle extends TextureSheetParticle {
    private final float size,spin;

    private QixiaGlowParticle(ClientLevel level,double x,double y,double z,double vx,double vy,double vz,
                 GlowOption option,SpriteSet sprites){
        super(level,x,y,z);
        pickSprite(sprites);
        hasPhysics=false;
        xd=vx;zd=vz;
        roll=oRoll=random.nextFloat()*6.283185f;
        int rgb=option.color();
        rCol=.11f+.89f*((rgb>>16)&255)/255f;
        gCol=.11f+.89f*((rgb>>8)&255)/255f;
        bCol=.11f+.89f*(rgb&255)/255f;
        lifetime=Math.clamp(option.life(),4,42);
        size=Math.clamp(option.scale(),.045f,.55f);
        spin=(random.nextFloat()-.5f)*.104f;
        gravity=lifetime>=18?-.012f:0f;
        friction=.91f;
        yd=vy;
        alpha=opacity();
        quadSize=.70f*size;
    }
    private float opacity(){
        return lifetime>=28?.37f:.88f-size*.55f;
    }

    @Override public void tick(){
        super.tick();
        float t=Math.min(1f,age/(float)lifetime);
        oRoll=roll;
        roll+=spin*(1-.68f*t);
        float ease=1-t;
        quadSize=size*(.71f+.49f*(float)Math.sin(Math.PI*t))*(1-.25f*t);
        alpha=opacity()*ease*(1+t*.7f);
    }
    @Override public ParticleRenderType getRenderType(){
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
    @Override protected int getLightColor(float partial){
        return LightTexture.FULL_BRIGHT;
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<GlowOption> {
        @Override public Particle createParticle(GlowOption option,ClientLevel level,double x,double y,double z,
                                                double vx,double vy,double vz){
            if(!Float.isFinite(option.scale())||!QixiaParticleClient.accept(level,x,y,z))return null;
            return new QixiaGlowParticle(level,x,y,z,vx,vy,vz,option,sprites);
        }
    }
}
