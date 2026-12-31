package com.guoman.dimension.client.fx;

import com.guoman.dimension.volumes.qixia.fx.QixiaParticles.ShardOption;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.client.renderer.LightTexture;

public final class QixiaShardParticle extends TextureSheetParticle {
    private final float size,spin;

    private QixiaShardParticle(ClientLevel level,double x,double y,double z,double vx,double vy,double vz,
                 ShardOption option,SpriteSet sprites){
        super(level,x,y,z);
        pickSprite(sprites);
        hasPhysics=false;
        xd=vx;zd=vz;
        roll=oRoll=random.nextFloat()*6.283185f;
        int rgb=option.color();
        rCol=.11f+.89f*((rgb>>16)&255)/255f;
        gCol=.11f+.89f*((rgb>>8)&255)/255f;
        bCol=.11f+.89f*(rgb&255)/255f;
        this.lifetime=9+random.nextInt(6);
        size=Math.clamp(option.scale(),.045f,.29f);
        spin=(random.nextBoolean()?1:-1)*(.08f+random.nextFloat()*.18f);
        gravity=.27f;
        friction=.90f;
        yd=vy+.018;
        alpha=.94f;
        quadSize=size;
    }

    @Override public void tick(){
        super.tick();
        float t=Math.min(1f,age/(float)lifetime);
        oRoll=roll;
        roll+=spin*(1-.68f*t);
        quadSize=size*(1-.74f*t*t);
        alpha=.94f*Math.min(1f,(1f-t)*2.7f);
    }
    @Override public ParticleRenderType getRenderType(){
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
    @Override protected int getLightColor(float partial){
        return LightTexture.FULL_BRIGHT;
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<ShardOption> {
        @Override public Particle createParticle(ShardOption option,ClientLevel level,double x,double y,double z,
                                                double vx,double vy,double vz){
            if(!Float.isFinite(option.scale())||!QixiaParticleClient.accept(level,x,y,z))return null;
            return new QixiaShardParticle(level,x,y,z,vx,vy,vz,option,sprites);
        }
    }
}
