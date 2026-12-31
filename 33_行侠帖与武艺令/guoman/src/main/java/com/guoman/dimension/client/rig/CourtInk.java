package com.guoman.dimension.client.rig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import org.joml.Matrix4f;
import com.guoman.dimension.client.fx.*;
import com.guoman.dimension.volumes.qixia.fx.BladeSignal;
import com.guoman.dimension.volumes.qixia.PaperParasol;
import static com.guoman.dimension.volumes.qixia.fx.BladeSignal.*;
import static com.guoman.dimension.client.rig.CourtScore.*;
import static java.lang.Math.*;

final class CourtInk {
    record Beat(int tick,int kind,float x,float y,int color){}
    static final int GOLD=0xffb638,RED=0xff5532,ICE=0x4aeaff,VIOLET=0x9957ff,PINK=0xff4899;
    static final Beat[] BEATS={
        new Beat(18,0,6,0,VIOLET),new Beat(25,0,-6,0,GOLD),new Beat(39,4,3,0,ICE),new Beat(43,4,-3,0,ICE),
        new Beat(60,0,-3,0,RED),new Beat(78,1,0,1.65f,GOLD),new Beat(88,0,.6f,1,VIOLET),
        new Beat(93,1,0,1.38f,VIOLET),new Beat(99,1,0,1,GOLD),new Beat(105,1,0,1,VIOLET),
        new Beat(112,3,0,1,RED),new Beat(129,4,-3,0,GOLD),new Beat(135,4,3,0,VIOLET),
        new Beat(149,2,-3,.9f,RED),new Beat(166,0,3,0,VIOLET),new Beat(184,3,0,2.28f,GOLD),
        new Beat(200,4,3,0,ICE),new Beat(205,4,-3,0,ICE),new Beat(216,0,-3,.24f,VIOLET),
        new Beat(229,1,0,1.33f,VIOLET),new Beat(234,0,-.4f,1,VIOLET),new Beat(240,1,0,1,GOLD),
        new Beat(247,3,0,1.1f,VIOLET),new Beat(263,4,3,0,ICE),
        new Beat(291,0,0,.2f,VIOLET),new Beat(317,3,3,.22f,VIOLET),new Beat(333,4,6,0,ICE),
        new Beat(346,0,6,.3f,RED),new Beat(365,2,3,1,PINK),new Beat(391,4,-3,0,ICE),
        new Beat(405,0,3,.72f,PINK),new Beat(425,1,0,1.34f,PINK),new Beat(432,1,0,1,VIOLET),
        new Beat(443,3,0,1,PINK),new Beat(463,4,3,0,ICE),new Beat(475,2,-3,1,VIOLET),
        new Beat(505,0,-3,1,VIOLET),new Beat(510,3,-2,1.1f,VIOLET),new Beat(536,3,3,1.1f,GOLD),
        new Beat(553,2,4,1,ICE),new Beat(580,4,3,0,ICE),new Beat(587,3,-3,1,VIOLET),
        new Beat(605,1,2.1f,1,ICE),new Beat(621,3,2,1,ICE),new Beat(632,0,3,0,ICE),
        new Beat(665,2,8,1,ICE),new Beat(701,4,0,0,VIOLET)
    };
    private static double unit(double u){return max(0,min(1,u));}
    private static Vec3 pick(Vec3 pos,Vec3 fallback){return pos==null?fallback:pos;}
    private static Vec3 prop(float t,Vec3[] hand){
        Vec3 grip=pick(hand[0],ORIGIN.add(2.7,1,0));
        if(t<365){
            double u=unit((t-318)/47);
            return ORIGIN.add(3,-1.25,2).lerp(grip,u).add(0,3.85*4*u*(1-u),0);
        }
        if(t<443)return grip;
        if(t<464){
            double u=(t-443)/21;
            return grip.lerp(pick(hand[1],ORIGIN.add(-3,1,0)),u).add(0,1.86*4*u*(1-u),0);
        }
        if(t<510)return pick(hand[1],ORIGIN.add(-3,1,0));
        if(t<536)return ORIGIN.add(-2.48+5.43*(t-510)/26,1.10,.08);
        double u=(t-536)/49;
        return ORIGIN.add(3-9*u,1.1+4*u*(1-u)*3.73-2.4*u,-4*u);
    }
    private static void parasol(float t,Vec3 eye,Vec3[] hand,MultiBufferSource.BufferSource buf){
        Vec3 p=prop(t,hand).subtract(eye);
        var ps=new PoseStack();
        ps.translate(p.x,p.y,p.z);
        float angle=t<365?(365-t)*10+22:t<405?22+68*(t-365)/40:
            t<443?90:t<464?90+180*(t-443)/21:t<536?270:270+(t-536)*12;
        ps.mulPose(Axis.ZP.rotationDegrees(angle));
        ps.mulPose(Axis.YP.rotationDegrees(t*(t>=510?29:8)));
        var blocks=Minecraft.getInstance().getBlockRenderer();
        ps.pushPose();
        ps.scale(.046f,1.24f,.046f);ps.translate(-.5,-.22,-.5);
        blocks.renderSingleBlock(Blocks.STRIPPED_BAMBOO_BLOCK.defaultBlockState(),ps,buf,0xf000f0,OverlayTexture.NO_OVERLAY);
        ps.popPose();
        float folded=(float)unit((t-385)/25);
        float radius=.53f-.40f*folded;
        ps.translate(0,.51f-folded*.26f,0);ps.scale(radius,.56f+folded*.48f,radius);ps.translate(-.5,0,-.5);
        blocks.renderSingleBlock(PaperParasol.silk(0),ps,buf,0xf000f0,OverlayTexture.NO_OVERLAY);
        buf.endBatch();
    }
    private static void vertex(VertexConsumer v,Vec3 pos,int color,int alpha){
        v.addVertex((float)pos.x,(float)pos.y,(float)pos.z).setColor((color>>16)&255,(color>>8)&255,color&255,alpha);
    }
    private static void stripe(VertexConsumer v,Vec3 a,Vec3 b,double top,double bottom,int color,int alpha){
        vertex(v,a.add(0,-top,0),color,alpha);
        vertex(v,a.add(0,top,0),0xffffed,alpha);
        vertex(v,b.add(0,bottom,0),color,alpha*2/3);
        vertex(v,b.add(0,-bottom,0),color,alpha/3);
    }
    private static void paint(Vec3 eye,int kind,int tint,int second,Vec3 a,Vec3 b,float size,int seed,double progress){
        BladeLight.court(new BladeSignal(kind,-1,-1,tint,second,a,b,size,14,seed),unit(progress),eye);
    }
    // Layered distant sandstone peaks, behind the actual tiles. Depth testing keeps nearby builds visible.
    private static void hills(VertexConsumer b,Vec3 eye,float time){
        var origin=ORIGIN.subtract(eye);
        for(int layer=0;layer<3;layer++){
            int shade=layer==0?0x7797b8:layer==1?0x5a8292:0x366765;
            double z=-32+layer*4;
            for(int i=-55;i<55;i++){
                double x=i*.84,u=x+layer*12.7;
                double ridge=Math.abs(Math.sin(.197*u)+.62*Math.sin(.62*u)+.19*Math.cos(1.26*u));
                double h=Math.round((7.9+6*ridge+1.8*Math.sin(.30*u)-2.15*layer)*2)/2.;
                double drift=.3*Math.sin(.21*x+time*.008);
                var foot=origin.add(x,1,z);
                var tip=origin.add(x,h+drift,z);
                vertex(b,foot,0xcce5de,166);vertex(b,foot.add(.841,0,0),0xcce5de,166);
                vertex(b,tip.add(.841,0,0),shade,151);vertex(b,tip,shade,151);
            }
        }
        for(int j=0;j<14;j++){
            Vec3 p=origin.add(-34+(j*17.33+time*.011)%66,6.6+(j*1.754)%7,-21);
            stripe(b,p,p.add(11,.23,0),.022,.37,0xf4ffff,94);
        }
    }
    static void draw(float t,Vec3 eye,Vec3[] hands,MultiBufferSource.BufferSource buf){
        if(t>=318 && t<585)parasol(t,eye,hands,buf);
        var b=Tesselator.getInstance().begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION_COLOR);
        int quality=BladeLight.quality();
        hills(b,eye,t);
        // Complete the courtyard batch before the sword renderer borrows the tessellator.
        for(int j=0;j<quality*80;j++){
            double x=(j*7.371+t*.025)%20-10,z=(j*17.37)%13-8,y=8-((j*.761+t*.35)%10);
            Vec3 p=ORIGIN.add(x,y,z).subtract(eye);
            vertex(b,p,0xb4e7ff,94);vertex(b,p.add(.012,0,0),0xb4e7ff,93);
            vertex(b,p.add(.036,-.31,0),0xfefeee,24);vertex(b,p.add(.024,-.31,0),0xfdfeef,26);
        }
        var mesh=b.build();if(mesh!=null)BladeLight.SILK.draw(mesh);
        for(Beat k:BEATS){
            double progress=(t-k.tick)/(k.kind==3?15.:k.kind==2?23.:9.);
            if(progress<0||progress>1)continue;
            Vec3 at=ORIGIN.add(k.x,k.y,0);
            int kind=switch(k.kind){case 0->ARC;case 1->BIND;case 2->HALO;case 3->CRUSH;default->SEAL;};
            int sign=k.color==VIOLET?-1:1;
            paint(eye,kind,k.color,0xfff2d0,at.add(-sign*.94,.25,-.16),at,k.kind==3?1.22f:.77f,k.tick,progress);
        }
        for(int i=0;i<3;i++){
            var actor=at(i,t); if(actor==null)continue;
            int color=i==0?GOLD:i==1?VIOLET:ICE;
            var prev=at(i,t-3f-quality);
            if(prev!=null && prev.point().distanceToSqr(actor.point())>.14){
                var shift=eye.subtract(0,.63,0);
                BladeLight.trail(new Matrix4f(),prev.point().subtract(shift),actor.point().subtract(shift),color,.64f);
            }
        }
        if(t>=477&&t<510){
            var p=ORIGIN.add(-3,.97,0);
            paint(eye,RISE,VIOLET,PINK,p,p.add(.4,0,0),1.36f,-1,(t-477)/33.);
        }
        if(t>=510&&t<536){
            var p=prop(t,hands);
            paint(eye,HALO,VIOLET,PINK,p,p.add(.5,0,0),.96f,7,(t-510)/26.);
            BladeLight.trail(new Matrix4f(),p.subtract(eye).add(-min(1.8,(t-510)*.21),0,0),p.subtract(eye),PINK,.85f);
        }
        if(t>=587&&t<606){
            var p=ORIGIN.add(-3,1,0);
            paint(eye,ARC,VIOLET,ICE,p,p.add(5.4*(t-586)/20,0,0),.81f,91,(t-587)/19.);
        }
    }
}
