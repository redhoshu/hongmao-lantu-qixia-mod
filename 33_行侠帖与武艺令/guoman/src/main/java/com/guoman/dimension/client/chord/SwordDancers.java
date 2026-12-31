package com.guoman.dimension.client.chord;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.client.fx.BladeLight;
import com.guoman.dimension.client.fx.ChordLight;
import com.guoman.dimension.client.rig.SevenBlade;
import com.guoman.dimension.volumes.qixia.chord.SwordPackets.*;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.*;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.util.*;
import static java.lang.Math.*;
import static com.guoman.dimension.client.chord.GatherView.*;
import static com.guoman.dimension.volumes.qixia.chord.Chord.*;

/** Draw the actual participants, including left-handers, slim skins and equipped armour.
 * The hand and edge are sampled from the same pose that draws the blade. */
@EventBusSubscriber(modid=GuomanMod.MOD_ID,value=Dist.CLIENT)
public final class SwordDancers implements RenderLayerParent<AbstractClientPlayer,PlayerModel<AbstractClientPlayer>> {
    private static SwordDancers wide,thin;
    private final PlayerModel<AbstractClientPlayer> model;
    private final HumanoidArmorLayer<AbstractClientPlayer,PlayerModel<AbstractClientPlayer>,HumanoidModel<AbstractClientPlayer>> armour;
    private SwordDancers(boolean slim){
        var mc=Minecraft.getInstance();var set=mc.getEntityModels();
        model=new PlayerModel<>(set.bakeLayer(slim?ModelLayers.PLAYER_SLIM:ModelLayers.PLAYER),slim);
        model.young=false;
        armour=new HumanoidArmorLayer<>(this,
                new HumanoidModel<>(set.bakeLayer(slim?ModelLayers.PLAYER_SLIM_INNER_ARMOR:ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidModel<>(set.bakeLayer(slim?ModelLayers.PLAYER_SLIM_OUTER_ARMOR:ModelLayers.PLAYER_OUTER_ARMOR)),
                mc.getModelManager());
    }
    public PlayerModel<AbstractClientPlayer> getModel(){return model;}
    public ResourceLocation getTextureLocation(AbstractClientPlayer p){return p.getSkin().texture();}
    @SubscribeEvent public static void unload(ClientPlayerNetworkEvent.LoggingOut e){wide=thin=null;}

    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void replace(RenderPlayerEvent.Pre e){
        if(rings.isEmpty() || e.getEntity().level()!=level || Minecraft.getInstance().screen!=null
                && com.mojang.blaze3d.systems.RenderSystem.getVertexSorting()==com.mojang.blaze3d.vertex.VertexSorting.ORTHOGRAPHIC_Z)return;
        for(var r:rings.values())if((r.f.kind()==FLIGHT || r.f.kind()==HIT && r.f.age()<TOUCH) && r.f.index(e.getEntity().getId())!=-1){e.setCanceled(true);return;}
    }
    @SubscribeEvent(priority=EventPriority.HIGH)
    public static void group(RenderLevelStageEvent e){
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_ENTITIES || rings.isEmpty())return;
        var mc=Minecraft.getInstance();
        if(mc.level==null || mc.level!=level)return;
        var buffer=mc.renderBuffers().bufferSource();
        var eye=e.getCamera().getPosition();var stack=e.getPoseStack();
        float part=e.getPartialTick().getGameTimeDeltaPartialTick(false);
        var sheets=new ArrayList<ChordLight.Sheet>();
        for(var r:rings.values()){
            var f=r.f;
            int n=f.seats().size();
            Vec3 aim=r.point(part);
            if(n==0 || (f.kind()==INVITE && r.local()<0)
                    || r.local()<0 && aim.distanceToSqr(eye)>144*144 && f.sky().distanceToSqr(eye)>144*144)continue;
            float t=r.time(part);
            Vec3 sky=f.sky(),hub=focus(sky,aim,t,f.heading());
            var marks=new ArrayList<ChordLight.Blade>();
            var delta=aim.subtract(eye);
            stack.pushPose();stack.translate(delta.x,delta.y,delta.z);
            try{
                if(f.kind()==FLIGHT || f.kind()==HIT && f.age()<TOUCH)for(int i=0;i<n;i++){
                    Seat s=f.seats().get(i);
                    double a=angle(t,n,i,f.heading());
                    Route travel=route(s.from(),sky,aim,t,n,i,f.heading());
                    Vec3 feet=travel.feet();
                    if(t>=STRIKE)feet=landing(feet,aim.add(radial(angle(STRIKE,n,i,f.heading()))
                            .scale(1.65+.08*n)).add(0,-1.,0),t);
                    if(level.getEntity(s.actor()) instanceof AbstractClientPlayer p && !p.isInvisibleTo(mc.player)){
                        if(wide==null){wide=new SwordDancers(false);thin=new SwordDancers(true);}
                        var rig=p.getSkin().model()==PlayerSkin.Model.SLIM?thin:wide;
                        marks.add(rig.actor(p,stack,buffer,t,part,i,n,s,a,travel,feet.subtract(aim),hub.subtract(aim)));
                    }else{
                        // A distant player can be outside the vanilla entity tracking radius.
                        Vec3 v=feet.add(0,1.25,0);
                        marks.add(new ChordLight.Blade(v.subtract(aim).toVector3f(),v.lerp(hub,.38).subtract(aim).toVector3f(),
                                TONES[s.sword()]));
                    }
                }
            }finally{stack.popPose();}
            var enemy=level.getEntity(f.target());
            float size=enemy==null?1f:Math.clamp(enemy.getBbHeight()*.53f,.58f,2.5f);
            sheets.add(new ChordLight.Sheet(f,t,aim,hub,marks,size,r.local()>=0));
        }
        if(sheets.isEmpty())return;
        buffer.endBatch();
        ChordLight.draw(sheets,eye,new Matrix4f(e.getModelViewMatrix()),BladeLight.quality(),part);
    }

    private ChordLight.Blade actor(AbstractClientPlayer p,PoseStack stack,MultiBufferSource out,float t,float part,
                   int i,int count,Seat s,double a,Route travel,Vec3 pos,Vec3 hub){
        var m=model;
        boolean right=p.getMainArm()==HumanoidArm.RIGHT;
        float sign=right?1:-1;
        float leap=(float)sin(PI*unit((t-2)/28)), seal=(float)ease((t-24)/31),
                curl=(float)ease((t-55)/19),recover=(float)ease((t-STRIKE)/(TOUCH-STRIKE));
        float wind=(float)sin(t*.21+i*2.2),ready=(float)ease(t/6),rush=(float)folded(t)*(1-recover);
        var main=right?m.rightArm:m.leftArm;var off=right?m.leftArm:m.rightArm;
        float lean=(leap*.28f+seal*.13f+curl*.18f)*(1-rush);
        float tilt=(leap*(i%2==0?1:-1)*.48f+seal*.09f*wind)*(1-rush);
        if(count==4 && i%2==1)tilt+=(float)(PI*2*ease((t-7)/22));
        if(count==6 && i%3==0)lean+=(float)(PI*2*ease((t-9)/22));
        m.body.setRotation(0,0,0);
        m.head.setRotation(-.12f-.21f*leap-.25f*seal-.7f*rush,.07f*wind,tilt*-.3f);
        main.setRotation(-.72f-ready*.86f-leap*.93f-.61f*seal-.92f*rush+.55f*recover,
                -.14f*sign,.19f*sign*(1-2*seal)+sign*.35f*leap);
        off.setRotation(-1.1f+.83f*leap-.78f*seal+2.19f*rush,.25f*sign,-sign*(.35f+.79f*leap-.42f*seal+.41f*rush));
        m.leftLeg.setRotation((-.32f-1.f*leap-.44f*seal)*(1-rush),-.13f,.17f+.19f*leap);
        m.rightLeg.setRotation((.18f+.52f*leap+.27f*seal)*(1-rush),.19f,-.16f-.07f*wind);
        m.hat.copyFrom(m.head);m.jacket.copyFrom(m.body);m.leftSleeve.copyFrom(m.leftArm);m.rightSleeve.copyFrom(m.rightArm);
        m.leftPants.copyFrom(m.leftLeg);m.rightPants.copyFrom(m.rightLeg);
        m.hat.visible=p.isModelPartShown(PlayerModelPart.HAT);m.jacket.visible=p.isModelPartShown(PlayerModelPart.JACKET);
        m.leftSleeve.visible=p.isModelPartShown(PlayerModelPart.LEFT_SLEEVE);
        m.rightSleeve.visible=p.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE);
        m.leftPants.visible=p.isModelPartShown(PlayerModelPart.LEFT_PANTS_LEG);
        m.rightPants.visible=p.isModelPartShown(PlayerModelPart.RIGHT_PANTS_LEG);
        var inverse=new Matrix4f(stack.last().pose()).invert();
        stack.pushPose();
        stack.translate(pos.x,pos.y+.9,pos.z);
        // The common axis moves the entire skeleton, including hips, armour and sword arm.
        var outwards=travel.out();
        var up=travel.axis();
        var transported=new Quaternionf().setFromNormalized(new org.joml.Matrix3f(
                up.cross(outwards).toVector3f(),up.toVector3f(),outwards.toVector3f()));
        if(t>STRIKE)transported.slerp(new Quaternionf().rotationY((float)(PI/2-a)),recover);
        stack.mulPose(transported.rotateX(-lean).rotateZ(tilt));
        stack.scale(.9375f,-.9375f,.9375f);stack.translate(0,-.54,0);
        m.renderToBuffer(stack,out.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(p))),LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY);
        armour.render(stack,out,LightTexture.FULL_BRIGHT,p,0,0,part,p.tickCount+part,0,0);
        main.translateAndRotate(stack);
        Vector3f palm=inverse.mul(stack.last().pose()).transformPosition(right?-.065f:.065f,.512f,0,new Vector3f());
        stack.popPose();
        int slot=SevenBlade.slot(p.getMainHandItem());
        if(slot<0)slot=switch(s.sword()){case 3->4;case 4->5;case 5->3;default->s.sword();};
        var direct=hub.toVector3f().sub(palm);
        if(direct.lengthSquared()<.001f)direct.set(0,-1,0);
        direct.normalize();
        Vec3 raise=radial(a+PI+sign*leap*1.08).scale(.7-.55*leap).add(0,.6+.94*leap,0);
        direct=raise.normalize().toVector3f().lerp(direct,(float)ease((t-20)/28)).normalize();
        if(rush>0){
            var lane=travel.sword().toVector3f();
            if(count>2 && i==0)lane.set(direct);
            direct.lerp(lane,rush).normalize();
        }
        if(recover>0)direct.lerp(raise.normalize().toVector3f(),recover).normalize();
        float length=1.36f+.34f*seal;
        if(count>2 && i==0)length+=(hub.toVector3f().distance(palm)-length)*rush;
        float scale=length/Math.max(.01f,SevenBlade.tip(slot));
        var blade=new Matrix4f(stack.last().pose()).translate(palm)
                .rotate(new Quaternionf().rotationTo(new Vector3f(0,1,0),direct)).rotateY((float)a).scale(scale);
        SevenBlade.sword(out,blade,slot,LightTexture.FULL_BRIGHT,p.getMainHandItem());
        return new ChordLight.Blade(palm,new Vector3f(direct).mul(length).add(palm),SevenBlade.ink(slot));
    }
}
