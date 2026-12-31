package com.guoman.dimension.client.bestiary;

import com.guoman.dimension.client.rig.*;
import com.guoman.dimension.volumes.qixia.bestiary.*;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.util.*;

/** Inventory geometry supplies the actual cutout. Flush on both sides of the tint so it cannot affect text. */
public final class CollectionArt {
    private final Map<String,Entity> samples=new LinkedHashMap<>();
    public static ItemStack stack(QixiaBestiaryEntry entry){
        return BuiltInRegistries.ITEM.get(entry.key()).getDefaultInstance();
    }
    public static void item(GuiGraphics g,ItemStack stack,float x,float y,float size){
        var p=g.pose();
        p.pushPose();
        p.translate(x,y,0);
        p.scale(size/16,size/16,1);
        g.renderItem(stack,-8,-8);
        p.popPose();
    }
    public void sealed(GuiGraphics g,QixiaBestiaryEntry entry,int x,int y,int w,int h){
        g.fillGradient(x,y,x+w,y+h,0xffdfd5b4,0xffb6b794);
        g.flush();
        float[] tint=RenderSystem.getShaderColor().clone();
        var pose=g.pose().last().pose();
        Vector3f min=pose.transformPosition(new Vector3f(x,y,0));
        Vector3f max=pose.transformPosition(new Vector3f(x+w,y+h,0));
        g.enableScissor(Math.round(min.x),Math.round(min.y),Math.round(max.x),Math.round(max.y));
        RenderSystem.setShaderColor(0,0,0,1);
        try{
            float cx=x+.5f*w;
            if(entry.item()){
                item(g,stack(entry),cx,y+h*.5f,Math.min(w,h)*.81f);
                return;
            }
            var mc=Minecraft.getInstance();
            if(samples.size()>=20&&!samples.containsKey(entry.id()))samples.clear();
            Entity e=samples.computeIfAbsent(entry.id(),id->BuiltInRegistries.ENTITY_TYPE.get(entry.key()).create(mc.level));
            if(e==null)return;
            float yaw=159;
            float scale=Math.min(h*.80f/Math.max(.4f,e.getBbHeight()),w*.68f/Math.max(.45f,e.getBbWidth()));
            if(entry.id().contains("ju_mang") || entry.id().contains("ender_dragon"))scale*=.68f;
            var turn=new Quaternionf().rotateZ((float)Math.PI);
            float foot=y+h*.91f;
            e.setCustomNameVisible(false);
            e.setYRot(yaw);e.yRotO=yaw;e.tickCount=40;
            if(e instanceof LivingEntity living){
                living.yBodyRot=living.yBodyRotO=living.yHeadRot=living.yHeadRotO=yaw;
                InventoryScreen.renderEntityInInventory(g,cx,foot,scale,new Vector3f(),turn,new Quaternionf(),living);
            }else{
                var p=g.pose();p.pushPose();p.translate(cx,foot,45);p.scale(scale,scale,-scale);p.mulPose(turn);
                mc.getEntityRenderDispatcher().render(e,0,0,0,yaw,1,p,g.bufferSource(),15728880);
                p.popPose();
            }
        }finally{
            g.flush();
            RenderSystem.setShaderColor(tint[0],tint[1],tint[2],tint[3]);
            g.disableScissor();
        }
    }
}
