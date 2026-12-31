package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.client.rig.*;
import com.guoman.dimension.volumes.qixia.npc.NpcStance;
import com.guoman.dimension.volumes.qixia.npc.QixiaNpcLoadout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.util.Arrays;

/** Render the live inventory renderer with detached actors, one page per comparison. */
final class Stage12Board {
    private static final String[] PAGES={"bow12","fan12","mood12-1","mood12-2","mood12-3","fight12-1","fight12-2","fight12-3","fight12-4","mother13","qin13"};
    private static final String[] SHOTS={"搭箭","引弦","满弓","松手","收势"};
    private static final float[] PHASE={.20f,.38f,.65f,.74f,.91f};
    private static final String[] HERO={"hongmao","lantu","daben"};
    private static final String[] FACE={"平静","交谈","微笑","惊讶","警觉","战斗","受伤","防守","虚弱","倒地","运功","眨眼"};
    private final Wardrobe actors;
    private final String[] cast;

    Stage12Board(Wardrobe wardrobe){
        actors=wardrobe;
        cast=actors.models.keySet().toArray(String[]::new);
        if(cast.length!=37 || Mood.values().length!=FACE.length)throw new AssertionError("stage12 roster "+cast.length);
    }
    static String[] pages(String[] previous){
        var result=Arrays.copyOf(previous,previous.length+PAGES.length);
        System.arraycopy(PAGES,0,result,previous.length,PAGES.length);
        return result;
    }
    private void qin(GuiGraphics g,int width,int height){
        var font=Minecraft.getInstance().font;
        g.fill(0,0,width,height,0xff102522);
        g.drawString(font,"达达    /    天琴神功",10,8,0xfff2d590,false);
        g.renderItem(new ItemStack(QixiaItems.QIN.get()),width-27,3);
        String[] labels={"起手","拨弦","按音"};
        var m=actors.models.get("dada");
        for(var slot:EquipmentSlot.values())if(slot!=EquipmentSlot.BODY)m.setItemSlot(slot,ItemStack.EMPTY);
        QixiaNpcLoadout.initial(m);
        if(!m.getOffhandItem().is(QixiaItems.QIN.get()))throw new AssertionError("missing qin");
        if(m instanceof NpcStance stance)stance.carryMode(NpcStance.REST);
        for(int i=0;i<3;i++){
            int cw=(width-12)/3,x=6+i*cw,y=23,v=height-45;
            g.fill(x,y,x+cw-2,y+v+16,0xffe3dbbc);
            g.fillGradient(x,y,x+cw-2,y+v,0xffc7e2d5,0xff91b4ab);
            g.drawString(font,labels[i],x+(cw-font.width(labels[i]))/2,y+v+4,0xff253e36,false);
            float angle=new float[]{145,180,240}[i], tick=new float[]{1,4.15f,20}[i];
            m.setYRot(angle);
            m.yBodyRotO=m.yBodyRot=m.yHeadRotO=m.yHeadRot=m.yRotO=angle;
            m.tickCount=100+(int)tick;
            g.enableScissor(x,y,x+cw-2,y+v);
            try {
                CastPreview.show(m,RigProfiles.of(actors.names.get("dada").rig()).idle(),0);
                QinPerformance.preview(m,tick);
                Mood.override(m,Mood.CAST);
                float size=Math.min(v*.88f,cw*.87f);
                InventoryScreen.renderEntityInInventory(g,x+cw*(i==0?.39f:i==1?.50f:.645f),y+(size+v)*.5f,size/m.getBbHeight(),new Vector3f(),
                    new Quaternionf().rotateZ((float)Math.PI),new Quaternionf(),m);
                g.flush();
            }finally{
                QinPerformance.preview(m,-1);
                Mood.override(m,null);
                CastPreview.show(m,null,0);
                g.disableScissor();
            }
        }
    }
    void draw(GuiGraphics g,int width,int height,int page){
        boolean bow=page==0,fan=page==1,demo=(page>=2&&page<5)||page==9;
        if(page==10){qin(g,width,height); return;}
        int cols=fan?2:demo?6:5,rows=fan?1:2;
        var font=Minecraft.getInstance().font;
        g.fill(0,0,width,height,0xff112624);
        String title=bow?"魔教弓手    /    角弓五势":fan?"大奔    /    随身器物":
                demo?actors.names.get((page==9?"da_ben_ganniang":HERO[page-2])).cn()+"    /    十二神情":"群像    /    战斗神情    "+(page-4)+" / 4";
        g.drawString(font,title,8,6,0xffffdea4,false);
        int cw=(width-10)/cols, ch=(height-22)/rows;
        for(int index=0;index<(page>=5&&page<=8?Math.min(10,cast.length-(page-5)*10):cols*rows);index++){
            int row=index/cols,col=index%cols;
            int x=6+cw*col,y=18+ch*row,w=cw-2,h=ch-2;
            String key=bow?"gong_shou":fan?"daben":demo?(page==9?"da_ben_ganniang":HERO[page-2]):cast[(page-5)*10+index];
            var m=actors.models.get(key);
            var role=actors.names.get(key);
            boolean left=bow&&row==1;
            for(var slot:EquipmentSlot.values())if(slot!=EquipmentSlot.BODY)m.setItemSlot(slot,ItemStack.EMPTY);
            m.setLeftHanded(left);
            m.tickCount=60;
            m.hurtTime=0;
            if(bow||fan)QixiaNpcLoadout.initial(m);
            if(bow&&!m.getMainHandItem().is(QixiaFoeGear.FOE_BOW.get()))throw new AssertionError("missing horn bow");
            if(fan){
                if(!m.getOffhandItem().isEmpty())throw new AssertionError("unexpected default fan");
                if(index==1)m.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(QixiaItems.FAN.get()));
            }
            if(m instanceof NpcStance stance)stance.carryMode(bow||fan?NpcStance.READY:NpcStance.REST);
            float angle=bow?(left?239:121):fan?162:180;
            m.setYRot(angle);
            m.yBodyRotO=m.yBodyRot=m.yHeadRotO=m.yHeadRot=m.yRotO=angle;
            Mood mood=demo?Mood.values()[index]:fan?Mood.IDLE:Mood.FIGHT;
            String label=bow?(left?"左 · ":"右 · ")+SHOTS[col]:fan?(index==0?"初始装备":"副手 · 芭蕉扇"):demo?FACE[index]:key.startsWith("mate")?"随从·"+role.cn():role.cn();
            int view=h-15;
            g.fill(x,y,x+w,y+h,0xffddd5b6);
            g.fillGradient(x,y,x+w,y+view,0xffc0dbd2,0xffa1bdb5);
            g.drawString(font,label,x+(w-font.width(label))/2,y+view+3,0xff233f3f,false);
            g.enableScissor(x,y,x+w,y+view);
            try{
                CastPreview.show(m,RigProfiles.of(role.rig()).idle(),0);
                Mood.override(m,mood);
                if(bow)BowPose.preview(m,PHASE[col]);
                if(Mood.current(m)!=mood)throw new AssertionError("wrong mood "+key+" "+mood);
                float tall=m.getBbHeight();
                float size=bow?Math.min(view*.82f,w*.88f):fan?Math.min(view*.78f,w*.75f):Math.min(view*1.90f,w*1.64f);
                if(key.equals("ju_mang")||key.equals("qi_cai_zhu"))size=Math.min(view*.95f,w*.62f);
                float floor=y+(bow||fan?(view+size)*.5f:size+view*.04f);
                InventoryScreen.renderEntityInInventory(g,x+w*(bow?(left?.635f:.365f):fan?.445f:.5f),floor,size/tall,new Vector3f(),
                        new Quaternionf().rotateZ((float)Math.PI),new Quaternionf(),m);
                g.flush();
            }finally{
                BowPose.preview(m,-1);
                Mood.override(m,null);
                CastPreview.show(m,null,0);
                g.disableScissor();
            }
        }
        g.flush();
    }
}
