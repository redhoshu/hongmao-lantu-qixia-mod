package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.client.rig.*;
import com.guoman.dimension.volumes.qixia.npc.*;
import com.guoman.dimension.volumes.qixia.maid.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.util.*;

final class PropBoard {
    private final Wardrobe w;
    PropBoard(Wardrobe w){
        this.w=w;
        var mc=Minecraft.getInstance();
        int mate=0;
        for(var form:QixiaMaidModels.values()){
            String key="mate"+(mate++);
            var m=(QixiaMaidEntity)net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(
                ResourceLocation.fromNamespaceAndPath("guoman","qixia_maid")).create(mc.level);
            m.setModel(form);
            w.models.put(key,m);
            w.names.put(key,new RoleBoard.Role("qixia_maid",form.rig(),new String[]{"紫兔侍女","魔教小兵","大奔干娘","马三娘"}[mate-1],"",key));
        }
        var base=mc.getItemRenderer().getModel(new ItemStack(QixiaItems.METEOR.get()),mc.level,null,0);
        if(!(base instanceof MeteorModel meteor))throw new AssertionError("meteor binding");
        Set<Integer> sums=new HashSet<>();
        for(int j=0;j<48;j++){
            int hash=0;
            var quads=meteor.frame(j/48f).getQuads(null,null,net.minecraft.util.RandomSource.create(2));
            if(quads.size()!=888)throw new AssertionError("prop geometry "+quads.size());
            for(var q:quads)hash=31*hash+Arrays.hashCode(q.getVertices());
            sums.add(hash);
        }
        if(sums.size()!=48)throw new AssertionError("animated quads "+sums.size());
        System.out.println("QA09-PASS 48/48-unique-prop-frames");
    }
    void actor(GuiGraphics g,String key,float x,float y,float height,float angle,String action,float t){
        var m=w.models.get(key);
        var r=w.names.get(key);
        m.tickCount=38;m.setYRot(angle);m.yBodyRotO=m.yBodyRot=m.yHeadRotO=m.yHeadRot=m.yRotO=angle;
        var model=RigModel.get(ResourceLocation.fromNamespaceAndPath("guoman","rig/"+r.rig()+".json"));
        var id=action==null?RigProfiles.of(r.rig()).idle():RoleMotion.clip(r.rig(),m,action);
        CastPreview.show(m,id,model.clip(id).length*t);
        // At large zoom some geometry otherwise falls behind the background at GUI z=0.
        g.pose().pushPose();g.pose().translate(0,0,208);
        InventoryScreen.renderEntityInInventory(g,x,y,height/m.getBbHeight(),new Vector3f(),new Quaternionf().rotateZ((float)Math.PI),new Quaternionf(),m);
        g.pose().popPose();
    }
    Mob reset(String key,byte mode){
        var m=w.models.get(key);
        for(var slot:EquipmentSlot.values())if(slot!=EquipmentSlot.BODY)m.setItemSlot(slot,ItemStack.EMPTY);
        m.setLeftHanded(false);((NpcStance)m).carryMode(mode);
        return m;
    }
    void draw(GuiGraphics g,int width,int height,int page){
        var font=Minecraft.getInstance().font;
        g.fill(0,0,width,height,0xff102926);
        String title=switch(page){
            case 0->"达达    /    盾牌与胸甲";
            case 1->"行囊    /    四件随身物";
            case 32->"结伴    /    四种形态与换装";
            case 2->"行走江湖    /    背负与手持";
            default->page>=8?"猪无戒    /    回身探月":"背负    /    第 "+(page-2)+" 组";
        };
        g.drawString(font,title,13,9,0xffefcd91,false);
        g.drawString(font,"七 侠   ·   09",width-85,9,0xff92d9bd,false);
        if(page==1){
            int j=0;
            for(var it:List.of(QixiaItems.FAN.get(),QixiaItems.ANTIDOTE.get(),QixiaItems.BAMBOO.get(),QixiaItems.METEOR.get())){
                int cw=(width-16)/2,ch=(height-29)/2,x=8+j%2*cw,y=24+j/2*ch;
                j++;
                float z=(ch-26f)/16;
                g.fill(x+2,y+2,x+cw-2,y+ch-2,0xff244646);
                g.pose().pushPose();g.pose().translate(x+cw*.5-8*z,y+3,0);g.pose().scale(z,z,1);
                g.renderItem(new ItemStack(it),0,0);g.pose().popPose();
                var name=new ItemStack(it).getHoverName();
                g.drawString(font,name,x+cw/2-font.width(name)/2,y+ch-16,0xffffe1a8,false);
            }
        }else if(page>=8&&page<32){
            var m=reset("zhu_wujie",NpcStance.READY);QixiaNpcLoadout.initial(m);
            if(!m.getMainHandItem().is(QixiaItems.METEOR.get()))throw new AssertionError("missing meteor");
            g.fill(9,23,width-9,height-10,0xffbbd0c1);
            for(int i=0;i<2;i++){
                float x=(i==0?.235f:.683f)*width;
                g.fill((int)x-36,height-55,(int)x+36,height-51,0x26435755);
                actor(g,"zhu_wujie",x,height-54,(height-69)*.70f,i==0?212:146,i==0?"lead":"turn",(page-8)/24f);
                String label=i==0?"起手":"回身";
                g.drawString(font,label,(int)x-font.width(label)/2,height-25,0xff2f4847,false);
            }
        }else{
            int cw=(width-16)/3,ch=(height-29)/2;
            for(int j=0;j<6;j++){
                int x=8+j%3*cw,y=24+j/3*ch,cx=x+cw/2,base=y+ch-23;
                g.fill(x+2,y+1,x+cw-2,base,0xffb6cebf);
                g.fill(x+2,base,x+cw-2,y+ch-3,0xffdfd5b8);
                g.fill(cx-16,base-6,cx+16,base-4,0x28435350);
                String key=page==32?(j<4?"mate"+j:j==4?"daben":"dada"):page==0?"dada":page==2?new String[]{"hongmao","hongmao","hongmao","daben","zhu_wujie","ma_sanniang"}[j]:w.armed[(page-3)*6+j];
                var m=reset(key,NpcStance.REST);
                float angle=0;String label=w.names.get(key).cn();String action=null;
                if(page==32){
                    if(j==4){
                        m.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(QixiaFoeGear.BENLEI_STAFF.get()));
                        label+=" · 奔雷棍";
                    }else if(j==5){
                        m.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.DIAMOND_SWORD));
                        m.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(QixiaItems.BAMBOO.get()));
                        label+=" · 双持";
                    }else{
                        m.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(QixiaItems.BAMBOO.get()));
                        label+=" · 结伴";
                    }
                }else if(page==0){
                    m.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.DIAMOND_SWORD));
                    m.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(Items.SHIELD));
                    m.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Items.IRON_HELMET));
                    m.setItemSlot(EquipmentSlot.FEET,new ItemStack(Items.DIAMOND_BOOTS));
                    m.setItemSlot(EquipmentSlot.CHEST,new ItemStack(Items.DIAMOND_CHESTPLATE));
                    m.setItemSlot(EquipmentSlot.LEGS,new ItemStack(Items.IRON_LEGGINGS));
                    if(j==4)m.setLeftHanded(true);
                    if(j<5)((NpcStance)m).carryMode(NpcStance.READY);
                    angle=new float[]{180,146,90,212,213,10}[j];
                    label=new String[]{"正面","原图角度","侧面","出招","换手","背剑"}[j];
                    if(j==3)action="lead";
                }else{
                    QixiaNpcLoadout.initial(m);
                    if(page==2){
                    if(j==3)m.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(QixiaItems.FAN.get()));
                        angle=new float[]{0,0,214,146,0,8}[j];
                        if(j==1||j==2)m.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(QixiaItems.BAMBOO.get()));
                        if(j==2)((NpcStance)m).carryMode(NpcStance.READY);
                        if(j==5){
                            m.setItemSlot(EquipmentSlot.OFFHAND,m.getMainHandItem());
                            m.setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);((NpcStance)m).carryMode(NpcStance.CLAW);
                        }
                        label=new String[]{"虹猫 · 长虹剑","虹猫 · 竹剑","竹剑出手","大奔 · 芭蕉扇","猪无戒 · 流星锤","马三娘 · 收剑"}[j];
                    }else if(!NpcStance.wearable(m.getMainHandItem())){
                        m.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(QixiaItems.BAMBOO.get()));label+=" · 试背";
                    }
                }
                g.enableScissor(x+2,y+1,x+cw-2,base);
                actor(g,key,cx,base-5,ch-39,angle,action,action==null?.08f:.47f);
                g.disableScissor();
                g.drawString(font,label,cx-font.width(label)/2,base+6,0xff293f3d,false);
            }
        }
        g.flush();
    }
}
