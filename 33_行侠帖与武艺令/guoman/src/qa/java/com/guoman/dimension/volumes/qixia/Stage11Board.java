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

final class Stage11Board {
    static final int STEPS=16;
    private final Wardrobe actors;
    private static final String[] IDs={"hongmao","lantu","shali","daben","doudou","tiaotiao","dada","hei_xiaohu","hongmao"};
    static final String[] ARTS={"huowu.shisan","bingpo.baifenghuichao","ziyun.ziqidonglai","benlei.leitingwanjun",
        "yuhua.dayufenfei","qingguang.dianshanleiming","xuanfeng.tianqinshengong","mojiao.boss.3.1.lane","combo.qijianhebi"};
    private static final String[] LABEL={"火舞旋风","百凤回巢","紫气东来","九天雷动","大雨纷飞","雷电交加","天琴神功","魔教 · 截锋","七剑合璧"};
    Stage11Board(Wardrobe w){actors=w;}
    static String[] pages(String[] old){
        int n=Boolean.getBoolean("guoman.qaLarge")?9:9*STEPS;
        String[] out=java.util.Arrays.copyOf(old,old.length+n);
        for(int i=0;i<n;i++)out[old.length+i]="form11-"+(i%9)+"-"+(i/9);
        return out;
    }
    void draw(GuiGraphics g,int width,int height,int page){
        int ix=page%9, frame=page/9;
        float t=Boolean.getBoolean("guoman.qaLarge")?.56f:.015f+.975f*frame/(STEPS-1);
        var form=InkPath.of(ARTS[ix]);
        Mob m=actors.models.get(IDs[ix]);var who=actors.names.get(IDs[ix]);
        for(var slot:EquipmentSlot.values())if(slot!=EquipmentSlot.BODY)m.setItemSlot(slot,ItemStack.EMPTY);
        m.setLeftHanded(false);
        QixiaNpcLoadout.initial(m);
        ((NpcStance)m).carryMode(NpcStance.READY);
        m.tickCount=60;
        float yaw=128;
        m.setYRot(yaw);m.yBodyRotO=m.yBodyRot=m.yHeadRotO=m.yHeadRot=m.yRotO=yaw;
        var rig=RigModel.get(ResourceLocation.fromNamespaceAndPath("guoman","rig/"+who.rig()+".json"));
        CastPreview.show(m,RigProfiles.of(who.rig()).idle(),0);
        CastPreview.form(m,form,t);
        int horizon=(int)(height*.764);
        float sc=Math.min(height*.217f,width*.121f);
        float x=width*.302f;
        g.fillGradient(0,0,width,height,0xff0b1629,0xff20494a);
        g.fillGradient(0,horizon,width,height,0xff173638,0xff0a2027);
        for(int i=0;i<21;i++){
            int y=horizon-9-(int)(14*Math.sin(i*.7));
            g.fill(i*width/21,y,(i+1)*width/21,horizon,0x1610212a);
        }
        g.fill(0,horizon,width,horizon+1,0x38477978);
        g.fill((int)(x-sc*.43f),horizon-2,(int)(x+sc*.43f),horizon+2,0x66312a26);
        var font=Minecraft.getInstance().font;
        g.drawString(font,String.format(java.util.Locale.ROOT,"%02d",ix+1)+"    /    "+who.cn()+"    "+LABEL[ix],14,12,0xfffae4b6,false);
        String label=t<.36?"蓄势":t<.7?"出招":"回势";
        g.drawString(font,label,width-36,12,0xffbbeadc,false);
        g.fill(14,height-15,width-14,height-14,0x4036bbbe);
        g.fill(14,height-15,14+(int)((width-28)*t),height-14,0xff000000|form.light);
        g.pose().pushPose();g.pose().translate(0,0,240);
        InventoryScreen.renderEntityInInventory(g,x,horizon,sc,new Vector3f(),new Quaternionf().rotateZ((float)Math.PI),new Quaternionf(),m);
        g.pose().popPose();CastPreview.show(m,null,0);
        g.flush();
        var mat=new Matrix4f(g.pose().last().pose()).translate(x,horizon-1.04f*sc,536f).scale(sc,-sc,sc).translate(0,0,7f);
        var buf=Minecraft.getInstance().renderBuffers().bufferSource();
        var brush=new Brush(buf.getBuffer(RenderType.debugQuads()),mat,new Vec3(0,0,7),2);
        Vec3 to=new Vec3(3.69,.03,.58);
        boolean wind=t<.36;
        double phase=wind?t/.36:(t-.36)/.64;
        brush.paint(new BladeSignal(wind?FOCUS:CAST,51,-1,form.tint,form.light,Vec3.ZERO,to,1.03f,18,ARTS[ix].hashCode()),phase);
        if(t>.21&&t<.74&&brush.vertices()<16)throw new AssertionError("empty sword form "+ARTS[ix]);
        buf.endBatch(RenderType.debugQuads());
        g.flush();
    }
}
