package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.client.rig.*;
import com.guoman.dimension.client.fx.*;
import com.guoman.dimension.volumes.qixia.npc.*;
import com.guoman.dimension.volumes.qixia.fx.*;
import static com.guoman.dimension.volumes.qixia.fx.BladeSignal.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Matrix4f;
import java.util.List;

final class Stage10Board {
    private final Wardrobe actors;
    Stage10Board(Wardrobe w){
        actors=w;
        if(!DrawHand.accepts(new ItemStack(QixiaItems.BAMBOO.get()))||!DrawHand.accepts(new ItemStack(QixiaItems.FAN.get()))
            ||DrawHand.accepts(new ItemStack(Items.DIAMOND_SWORD))||DrawHand.accepts(new ItemStack(Items.POTION))
            ||DrawHand.accepts(ItemStack.EMPTY))throw new AssertionError("draw scope");
        System.out.println("QA10-PASS draw-scope");
    }
    private void label(GuiGraphics g,String s,int x,int y,int rgb){
        var font=Minecraft.getInstance().font;
        g.drawString(font,s,x-font.width(s)/2,y,rgb,false);
    }
    private Mob pose(GuiGraphics g,String name,Item item,float x,float y,float scale,float yaw,float phase,float reach,boolean turn,boolean left,boolean shield){
        Mob m=actors.models.get(name);var who=actors.names.get(name);
        for(var slot:EquipmentSlot.values())if(slot!=EquipmentSlot.BODY)m.setItemSlot(slot,ItemStack.EMPTY);
        m.setLeftHanded(left);
        QixiaNpcLoadout.initial(m);
        if(item!=null)m.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(item));
        m.setItemSlot(EquipmentSlot.OFFHAND,shield?new ItemStack(Items.SHIELD):ItemStack.EMPTY);
        ((NpcStance)m).carryMode(NpcStance.READY);
        m.tickCount=60;m.setYRot(yaw);m.yBodyRotO=m.yBodyRot=m.yHeadRotO=m.yHeadRot=m.yRotO=yaw;
        var rig=RigModel.get(ResourceLocation.fromNamespaceAndPath("guoman","rig/"+who.rig()+".json"));
        String clip=phase<0?RigProfiles.of(who.rig()).idle():RoleMotion.clip(who.rig(),m,turn?"turn":"lead");
        CastPreview.show(m,clip,rig.clip(clip).length*(phase<0?.09f:phase));
        CastPreview.reach(m,reach);
        g.pose().pushPose();g.pose().translate(0,0,240);
        InventoryScreen.renderEntityInInventory(g,x,y,scale,new Vector3f(),new Quaternionf().rotateZ((float)Math.PI),new Quaternionf(),m);
        g.pose().popPose();CastPreview.show(m,null,0);
        return m;
    }
    void draw(GuiGraphics g,int width,int height,int page){
        boolean reach=page==0||page>=6&&page<22;
        int ivory=0xffffe1a6, pale=0xffacdbcc;
        g.fill(0,0,width,height,0xff0b2027);
        String head=reach?"背负   /   探肩取剑":page==1?"持械   /   手腕与刃向":"交锋   /   "+switch(page){
            case 3->"横盾截锋";case 4->"长棍破阵";case 5->"双锤回旋";default->"长虹与冰魄";};
        g.drawString(Minecraft.getInstance().font,head,13,10,ivory,false);
        g.drawString(Minecraft.getInstance().font,"七 侠   ·   10",width-86,10,pale,false);
        if(page<2){
            String[] roles={"hongmao","lantu","shali","daben","dada","zhu_wujie"};
            Item[] held={null,null,null,QixiaFoeGear.BENLEI_STAFF.get(),QixiaItems.BAMBOO.get(),QixiaItems.METEOR.get()};
            String[] labels={"背负","抬肘","握柄","抽离","翻腕","就位"};
            int cw=(width-14)/3,ch=(height-30)/2;
            for(int j=0;j<6;j++){
                int x=7+(j%3)*cw,y=24+j/3*ch;
                g.fill(x+2,y+2,x+cw-2,y+ch-2,0xff19404a);
                g.fill(x+2,y+ch-26,x+cw-2,y+ch-2,0xff15313b);
                float t=new float[]{0,.23f,.38f,.56f,.8f,1}[j];
                var m=pose(g,reach?"hongmao":roles[j],reach?QixiaItems.BAMBOO.get():held[j],x+cw*.5f,y+ch-30,
                    (ch-42)/(reach?1.98f:2.22f),reach?(j<3?40:j==3?4:129):j==5?209:135,
                    reach?-1:.4f,reach?t:-1,j%2==1,false,false);
                var desc=reach?labels[j]:actors.names.get(roles[j]).cn()+" · "+m.getMainHandItem().getHoverName().getString();
                label(g,desc,x+cw/2,y+ch-18,ivory);
            }
            g.flush();return;
        }
        float floor=height-43;
        g.fillGradient(9,24,width-9,height-10,0xff142e44,0xff316264);
        g.fill(9,(int)floor,width-9,height-10,0xff1b3b40);
        for(int i=0;i<9;i++)g.fill(10+i*width/9,(int)floor,width/9+i*width/9-7,(int)floor+1,0x5568ada4);
        float sc=(height-84)/2.32f;
        if(reach){
            float t=(page-6)/15f;
            pose(g,"hongmao",QixiaItems.BAMBOO.get(),width*.248f,floor,sc,38,-1,t,false,false,false);
            pose(g,"hongmao",QixiaItems.BAMBOO.get(),width*.69f,floor,sc,139,-1,t,false,false,false);
            label(g,"背面",width/4,height-31,ivory);label(g,"正侧面",width*7/10,height-31,ivory);
        }else{
            float t=page>=22?(page-22)/20f:.47f;
            float center=width*.5f;
            sc=Math.min(sc,width/5.22f);
            float d=sc*(page==4?1.23f:1.02f);
            String l=page==4?"daben":page==5?"zhu_wujie":"hongmao",r=page==3?"dada":"lantu";
            var a=pose(g,l,page==4?QixiaFoeGear.BENLEI_STAFF.get():null,center-d,floor,sc,109,t,-1,false,false,false);
            var b=pose(g,r,null,center+d,floor,sc,251,page==3?-1:t,-1,true,false,page==3);
            label(g,actors.names.get(l).cn(),Math.round(center-d),height-31,ivory);
            label(g,actors.names.get(r).cn(),Math.round(center+d),height-31,pale);
            g.flush();
            var mat=new Matrix4f(g.pose().last().pose()).translate(center,floor-1.02f*sc,540f).scale(sc,-sc,sc).translate(0,0,6f);
            var buf=Minecraft.getInstance().renderBuffers().bufferSource();
            var brush=new Brush(buf.getBuffer(RenderType.debugQuads()),mat,new Vec3(0,0,6),2);
            Vec3 at=Vec3.ZERO;
            int ca=color(a.getMainHandItem()),cb=color(b.getMainHandItem());
            if(t<.77){
                brush.paint(new BladeSignal(CUT,1,2,ca,0xffc155,at.add(-1,0,0),at,1,8,typeOf(a.getMainHandItem())),t/.77);
                if(page!=3)brush.paint(new BladeSignal(CUT,2,1,cb,0x96ffff,at.add(1,0,0),at,1,8,typeOf(b.getMainHandItem())),t/.77);
            }
            if(t>.353f)brush.paint(new BladeSignal(page==3?BLOCK:page==4?CRUSH:BIND,1,2,ca,cb,at.add(-1,0,0),at,1,13,94),(t-.353)/.65);
            if(t>.1f&&t<.71f&&brush.vertices()<8)throw new AssertionError("empty brush");
            buf.endBatch(RenderType.debugQuads());
        }
        g.flush();
    }
}
