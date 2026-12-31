package com.guoman.dimension.client.qixia.still;
import com.guoman.dimension.volumes.qixia.QixiaMirrorItem;
import com.guoman.dimension.volumes.qixia.QixiaDimension;

import com.guoman.dimension.volumes.qixia.QixiaProjection;
import com.guoman.dimension.volumes.qixia.QixiaProjection.*;
import com.guoman.dimension.volumes.qixia.QixiaStillBlock;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import org.lwjgl.glfw.GLFW;

/** One local, pinned plan. Update the sampled world on ticks, not once per rendered frame. */
@EventBusSubscriber(modid="guoman",value=Dist.CLIENT)
public final class QixiaStillHologram {
    public static final KeyMapping CLOSE=new KeyMapping("key.guoman.projection_close",
            InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_H,"key.categories.guoman");
    public static final KeyMapping LAYER=new KeyMapping("key.guoman.projection_layer",
            InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_G,"key.categories.guoman");
    static final int ALL=-2;
    private static ClientLevel world;
    private static Report survey;
    private static int layer=ALL;
    private QixiaStillHologram(){}

    @SubscribeEvent public static void keys(RegisterKeyMappingsEvent e){
        e.register(CLOSE);
        e.register(LAYER);
    }

    @SubscribeEvent public static void tooltip(ItemTooltipEvent e){
        if(!QixiaProjection.supported(e.getItemStack()))return;
        boolean mirror=e.getItemStack().getItem() instanceof QixiaMirrorItem;
        if(mirror && e.getEntity()!=null && e.getEntity().level().dimension().equals(QixiaDimension.DIMENSION))return;
        e.getToolTip().add(Component.literal(mirror ? "潜行右键预览 · 随脚步转向" : "潜行右键预览 · 再选落点可换向")
                .withStyle(ChatFormatting.AQUA));
        e.getToolTip().add(Component.literal(CLOSE.getTranslatedKeyMessage().getString()+" 查验实物 / 收起   "
                +LAYER.getTranslatedKeyMessage().getString()+" 逐层查看").withStyle(ChatFormatting.GRAY));
    }

    public static void show(BlockPos spout,Direction facing){
        preview(QixiaProjection.plan(Kind.STILL,spout,facing));
    }
    public static void preview(Plan plan){
        var level=Minecraft.getInstance().level;
        if(plan==null || level==null){close();return;}
        world=level;
        layer=ALL;
        survey=QixiaProjection.inspect(level,plan);
    }
    public static void close(){
        survey=null;
        world=null;
        layer=ALL;
    }
    public static boolean active(){return survey!=null && world==Minecraft.getInstance().level;}
    public static BlockPos spout(){return active()?survey.plan().origin():null;}
    public static Direction facing(){return active()?survey.plan().facing():Direction.NORTH;}
    public static float alpha(){return active()?1:0;}
    public static int layer(){return layer;}
    public static Report report(){return active()?survey:null;}
    static boolean visible(Cell cell){return layer==ALL || cell.pos().getY()-survey.plan().origin().getY()==layer;}

    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event){close();}
    @SubscribeEvent public static void tick(ClientTickEvent.Post e){
        var mc=Minecraft.getInstance();
        var player=mc.player;
        if(world!=mc.level || player==null || !player.isAlive())close();
        while(CLOSE.consumeClick()){
            if(mc.screen!=null || mc.level==null || player==null)continue;
            if(active())close();
            else if(mc.hitResult instanceof BlockHitResult hit && hit.getType()==HitResult.Type.BLOCK)
                preview(QixiaProjection.existing(mc.level,hit.getBlockPos()));
        }
        while(LAYER.consumeClick()){
            if(mc.screen!=null || !active())continue;
            Plan plan=survey.plan();
            layer=layer==ALL ? plan.firstLayer() : layer>=plan.lastLayer() ? ALL : layer+1;
        }
        if(!active() || player==null)return;
        Plan plan=survey.plan();
        if(plan.kind()==Kind.RIFT){
            // Unlike a pinned workshop the mirror always opens two blocks ahead of the player.
            if(!(player.getMainHandItem().getItem() instanceof QixiaMirrorItem)
                    && !(player.getOffhandItem().getItem() instanceof QixiaMirrorItem)){close();return;}
            var next=QixiaProjection.rift(player);
            if(next==null){close();return;}
            plan=next;
        } else if(player.distanceToSqr(plan.origin().getCenter())>64*64){
            close();
            return;
        }
        if(plan.kind()==Kind.KIT && world.getBlockState(plan.origin()).is(QixiaStillBlock.STILL.get()))
            plan=QixiaProjection.plan(Kind.STILL,plan.origin(),plan.facing());
        if(layer!=ALL && layer<plan.firstLayer())layer=ALL;
        if(plan!=survey.plan() || player.tickCount%3==0)survey=QixiaProjection.inspect(world,plan);
    }
}
