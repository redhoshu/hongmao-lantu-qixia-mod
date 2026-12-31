package com.guoman.dimension.client.anim;

import static com.guoman.dimension.client.anim.UltimateKata.smooth;

import com.guoman.dimension.client.fx.BladeLight;
import com.guoman.dimension.client.fx.Brush;
import com.guoman.dimension.client.rig.MeteorModel;
import com.guoman.dimension.volumes.qixia.QixiaItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import static java.lang.Math.*;


/** Two weighted ends. World units are measured from the grip, not the item texture. */
public final class ChainCast {
    private ChainCast(){}
    public static boolean third(Player p,ItemStack s,HumanoidArm arm,ArmedModel body,
                                PoseStack pose,MultiBufferSource buf,int light){
        if(arm!=p.getMainArm()||!s.is(QixiaItems.METEOR.get()))return false;
        float phase=p.getAttackAnim(Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false));
        int side=arm==HumanoidArm.LEFT?-1:1;
        Matrix4f local=new Matrix4f(pose.last().pose()).invert();
        pose.pushPose();
        body.translateToHand(arm,pose);
        pose.translate(-side*.061,.59,-.085);
        var palm=local.mul(pose.last().pose()).getTranslation(new Vector3f());
        pose.popPose();
        pose.pushPose();
        pose.translate(palm.x,palm.y,palm.z);
        pose.scale(-1,-1,1);
        pose.mulPose(Axis.YP.rotationDegrees(p.yBodyRot-p.getYRot()));
        pose.mulPose(Axis.XP.rotationDegrees(-p.getXRot()));
        boolean ok=draw(p,s,pose,buf,light,side,phase,phase>0,false);
        pose.popPose();
        return ok;
    }

    private static Vec3 end(int side,boolean lead,float t,double length,boolean first,boolean cast){
        double whip=smooth(t,.25f,.49f)*(1-smooth(t,.505f,.845f));
        double turn=(smooth(t,0,.355f)*.72+smooth(t,.355f,.57f)*.48+smooth(t,.57f,1)*.8)*PI*2;
        double e=sin(t*PI), r=(first?.245:.39)+(cast?.31:.53)*e;
        if(!lead){
            double theta=turn*.5-.54-.46*e;
            return new Vec3(side*((first?.10:.20)+cos(theta)*r*.72),(first?-.028:-.19)+sin(theta)*r*.72,-(first?.24:.17)-.14*e);
        }
        double theta=turn+PI*.9;
        var orbit=new Vec3(side*r*cos(theta),.07+r*sin(theta)*.83,-.12-e*.32-.16*e*cos(2*theta));
        double follow=(smooth(t,.32f,.65f)-.54)*(cast?1.05:1.7);
        return orbit.lerp(new Vec3(side*(-.19-follow),.14+.11*e-.49*follow,-length),whip);
    }
    // 正面第三人称相机在身前约四格，恰好位于重锤甩出的路径内。
    // 过近的绳段逐段减细并淡出；锤头脱离近裁剪面后恢复正常尺寸，不改变服务端射程。
    private static float clarity(Vec3 camera,Vec3 a,Vec3 b){
        if(camera==null)return 1;
        Vec3 direction=b.subtract(a);
        double u=Math.clamp(camera.subtract(a).dot(direction)/max(1.0e-8,direction.lengthSqr()),0,1);
        return smooth((float)camera.distanceTo(a.lerp(b,u)),.38f,.93f);
    }
    public static boolean draw(LivingEntity actor,ItemStack s,PoseStack ps,MultiBufferSource buf,int light,int side,
                                float t,boolean cast,boolean first){
        var r=Minecraft.getInstance().getItemRenderer();
        if(!(r.getModel(s,actor.level(),null,0) instanceof MeteorModel m))return false;
        double distance=cast?5.6:actor instanceof Player?2.95:2.65;
        if(t>.22f&&t<.86f){
            Vec3 a=actor.position().add(0,actor.getBbHeight()*.68,0);
            var hit=actor.level().clip(new ClipContext(a,a.add(actor.getLookAngle().scale(distance)),
                    ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,actor));
            distance=hit.getLocation().distanceTo(a);
        }
        double length=max(.38,distance-(first?1.02:.75));
        float weight=first?.68f:1.08f;
        Vec3 camera=null;
        if(!first){
            var at=new Matrix4f(ps.last().pose()).invert().getTranslation(new Vector3f());
            camera=new Vec3(at.x,at.y,at.z);
        }
        for(int i=0;i<2;i++){
            Vec3 a=end(side,i==0,t,length,first,cast);
            float visible=weight*clarity(camera,a,a);
            if(visible<=.02f)continue;
            ps.pushPose();
            ps.translate(a.x,a.y,a.z);
            ps.mulPose(Axis.ZP.rotationDegrees(t*(i==0?1080:-720)*side));
            ps.mulPose(Axis.YP.rotationDegrees(side*(21+t*360)));
            ps.scale(visible,visible,visible);
            // The original two centres are (2.56,10.96,8) and (13.44,5.04,8).
            ps.translate(i==0?.34:-.34,i==0?-.185:.185,0);
            r.render(s,ItemDisplayContext.NONE,false,ps,buf,light,OverlayTexture.NO_OVERLAY,m.weight(i));
            ps.popPose();
        }
        var pen=new Brush(buf.getBuffer(BladeLight.SILK),ps.last().pose(),Vec3.ZERO,BladeLight.quality());
        for(int i=0;i<2;i++){
            Vec3 a=end(side,i==0,t,length,first,cast),last=Vec3.ZERO;
            int links=(int)min(44,9+a.length()*6);
            double sag=(first?.063:.115)/max(1,a.length());
            for(int k=1;k<=links;k++){
                double u=k/(double)links, bow=sin(PI*u);
                var b=a.scale(u).add(sag*side*bow*sin(t*11-u*3)*1.5,-sag*bow,.29*sag*bow*cos(9*t));
                Vec3 tangent=b.subtract(last).normalize();
                Vec3 width=tangent.cross(new Vec3(0,1,0));
                if(width.lengthSqr()<.01)width=new Vec3(1,0,0);
                else width=width.normalize();
                Vec3 up=width.cross(tangent).normalize();
                double fade=clarity(camera,last,b);
                if(fade<.05){last=b;continue;}
                double w=(first?.010:.016)*fade;
                for(int j=0;j<2;j++){
                    Vec3 n=j==0?width:up;
                    pen.strip(last,b,n,n,w*1.32,w*1.32,0x361d17,252*fade);
                    pen.strip(last,b,n,n,w*.78,w*.78,k%4==1?0xffdb62:0xd48032,246*fade);
                    pen.strip(last,b,n,n,w*.26,w*.26,0xffe2a3,222*fade);
                }
                last=b;
            }
            if(t<.04f||t>.94f)continue;
            var previous=end(side,i==0,max(0,t-.063f),length,first,cast);
            float power=(float)sin(t*PI)*clarity(camera,previous,a)*(i==0?1f:.68f);
            BladeLight.trail(new Matrix4f(ps.last().pose()),previous,a,i==0?0xff7b26:0xffc945,power);
        }
        return true;
    }
}
