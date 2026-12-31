package com.guoman.dimension.client.rig;

import com.guoman.dimension.client.fx.*;
import com.guoman.dimension.volumes.qixia.ReverseSword;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.*;

@EventBusSubscriber(modid="guoman",value=Dist.CLIENT)
public final class ReversePose {
    private static final WeakHashMap<Player,Integer> began=new WeakHashMap<>();
    public static void start(Player p){began.put(p,p.tickCount);}
    private static int age(Player p){return p.tickCount-began.getOrDefault(p,-100);}
    public static boolean active(Player p){
        return age(p)>=0&&age(p)<15&&p.isAlive()&&!p.isUsingItem()&&ReverseSword.equipped(p);
    }
    private static float curve(float a){
        float t=Mth.clamp(a,0,1);
        return t*t*(3-2*t);
    }
    public static void pose(PlayerModel<?> m,Player p,float partial){
        float t=age(p)+partial,u=curve((t-3)/6),w=curve((t+1)/4)*(1-curve((t-10)/5));
        int side=p.getMainArm()==HumanoidArm.RIGHT?1:-1;
        var hand=side==1?m.leftArm:m.rightArm;
        var guard=side==1?m.rightArm:m.leftArm;
        m.body.yRot=w*side*(.54f-1.21f*u);
        m.body.xRot+=w*(.23f-.28f*u);
        hand.xRot=Mth.lerp(w,hand.xRot,-.87f-1.41f*u);
        hand.yRot=w*side*(-.72f+1.55f*u);
        hand.zRot=w*side*(-.31f+.9f*u);
        guard.xRot=Mth.lerp(w,guard.xRot,-1.57f+.99f*u);
        guard.yRot=-w*side*.61f;
        guard.zRot=-w*side*.44f;
        m.leftLeg.xRot+=.37f*w*side;m.rightLeg.xRot-=.34f*w*side;
        m.leftLeg.zRot-=.22f*w;m.rightLeg.zRot+=.22f*w;
    }
    private static float blade(Player p,PoseStack ps,MultiBufferSource buf,int light,float scale){
        int slot=SevenBlade.slot(p.getOffhandItem());
        if(slot>=0){
            float meshScale=.035f*scale;
            SevenBlade.sword(buf,new Matrix4f(ps.last().pose()).scale(meshScale),slot,light,p.getOffhandItem());
            return SevenBlade.tip(slot)*meshScale;
        }
        ps.scale(scale,scale,scale);ps.translate(0,.395,0);
        Minecraft.getInstance().getItemRenderer().renderStatic(p.getOffhandItem(),ItemDisplayContext.NONE,
            light,OverlayTexture.NO_OVERLAY,ps,buf,p.level(),p.getId());
        return .85f*scale;
    }
    public static void third(Player p,HumanoidArm side,PoseStack ps,MultiBufferSource buf,int light){
        if(side==p.getMainArm()||!(p instanceof AbstractClientPlayer client))return;
        if(!(Minecraft.getInstance().getEntityRenderDispatcher().<AbstractClientPlayer>getRenderer(client) instanceof PlayerRenderer r))return;
        ps.pushPose();
        r.getModel().translateToHand(side,ps);
        int sign=side==HumanoidArm.LEFT?1:-1;
        ps.translate(sign*.065,.575,0);
        ps.mulPose(new Quaternionf().rotationX(1.22f).rotateZ(-.25f*sign).rotateY(sign*.68f));
        blade(p,ps,buf,light,1.23f);ps.popPose();
    }
    private record Swing(Vector3f palm,Vector3f edge){
        Vec3 tip(float reach){var b=new Vector3f(edge).mul(reach).add(palm);return new Vec3(b.x,b.y,b.z);}
    }
    private static Swing at(float t,int side){
        float q=curve((t-2)/7),w=curve((t+1)/4)*(1-curve((t-10)/5));
        float arc=Mth.lerp(q,-1.05f,1.89f);
        var palm=new Vector3f(side*(-.38f+w*(.03f+.45f*q)),-.32f+w*(.11f+.22f*q),-.73f-.23f*w);
        var tip=new Vector3f(side*(.35f+w*(Mth.cos(arc)-.35f)),-.65f+w*(Mth.sin(arc)+.65f),-.55f).normalize();
        return new Swing(palm,tip);
    }
    @SubscribeEvent(priority=EventPriority.HIGH)
    public static void draw(RenderHandEvent e){
        var p=Minecraft.getInstance().player;
        if(p==null||!active(p))return;
        e.setCanceled(true);if(e.getHand()!=InteractionHand.OFF_HAND)return;
        float t=age(p)+e.getPartialTick();
        int side=p.getMainArm()==HumanoidArm.RIGHT?1:-1;
        var h=at(t,side);var ps=e.getPoseStack();var buf=e.getMultiBufferSource();
        ps.pushPose();ps.translate(h.palm.x,h.palm.y,h.palm.z);
        ps.mulPose(new Quaternionf().rotationTo(new Vector3f(0,1,0),h.edge).rotateY(.65f*side));
        float reach=blade(p,ps,buf,e.getPackedLight(),.89f);ps.popPose();
        PlayerLongbow.hand(p,e,-side,h.palm,new Vector3f(-side*.57f,-.57f,-.14f),.58f);
        if(t<2||t>12)return;
        BladeLight.trail(new Matrix4f(ps.last().pose()),new Vec3(h.palm.x,h.palm.y,h.palm.z),h.tip(reach),
                0xd570ff,1-curve((t-9)/3));
    }
}
