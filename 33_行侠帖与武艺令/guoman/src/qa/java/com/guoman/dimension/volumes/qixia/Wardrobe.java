package com.guoman.dimension.volumes.qixia;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import com.guoman.dimension.client.rig.*;
import com.guoman.dimension.volumes.qixia.npc.QixiaNpcLoadout;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.util.*;

final class Wardrobe {
    static final String[] NEW={"dada","bai_mao","zhu_wujie","mo_jiao_jin","mo_jiao_nv","gong_shou"};
    final Map<String,Mob> models=new LinkedHashMap<>();
    final Map<String,RoleBoard.Role> names=new HashMap<>();
    final String[] armed;
    Wardrobe(RoleBoard b){
        for(var r:RoleBoard.ROLES) add(r);
        add(new RoleBoard.Role("qixia_mo_jiao_nv","mo_jiao_nv","魔教女小兵","紫烟错步","mo_jiao_nv"));
        armed=models.keySet().stream().filter(k->!Set.of("ju_mang","qi_lin","qi_cai_zhu").contains(k)).toArray(String[]::new);
        if(armed.length!=30)throw new AssertionError("wardrobe count "+armed.length);
        System.out.println("QA08-PASS 30-humanoids");
        var renderer=Minecraft.getInstance().getItemRenderer();
        for(var item:List.of(QixiaItems.FAN.get(),QixiaItems.BAMBOO.get(),QixiaItems.ANTIDOTE.get(),QixiaItems.JADE.get(),QixiaItems.METEOR.get(),QixiaFoeGear.MO_DAO.get(),QixiaFoeGear.FEI_DAO.get(),QixiaFoeGear.FOE_BOW.get(),QixiaFoeGear.THUNDER_BOMB.get(),QixiaFoeGear.MEDIC_POUCH.get())){
            var baked=renderer.getModel(new ItemStack(item),Minecraft.getInstance().level,null,0);
            int faces=baked.getQuads(null,null,net.minecraft.util.RandomSource.create(1)).size();
            if(faces<12||baked==Minecraft.getInstance().getModelManager().getMissingModel())throw new AssertionError("empty baked model "+item);
            System.out.println("QA08-PASS item-mesh "+item+" faces="+faces);
        }
    }
    void add(RoleBoard.Role r){
        var m=(Mob)BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.fromNamespaceAndPath("guoman",r.id())).create(Minecraft.getInstance().level);
        models.put(r.key(),m);names.put(r.key(),r);
        var model=RigModel.get(ResourceLocation.fromNamespaceAndPath("guoman","rig/"+r.rig()+".json"));
        for(var mode:List.of("lead","turn","wind","break"))
            if(!model.has(RoleMotion.clip(r.rig(),m,mode)))throw new AssertionError(r.key());
        if(!Set.of("ju_mang","qi_lin","qi_cai_zhu").contains(r.key())){
            if(Math.abs(RigProfiles.of(r.rig()).targetHeight()-m.getBbHeight())>.002f&&!r.rig().equals("mo_jiao_bing")&&!r.rig().equals("fan_pai_base"))
                throw new AssertionError("rig scale "+r.key()+" "+m.getBbHeight());
        }
    }
    void draw(GuiGraphics g,int width,int height,int page){
        var mc=Minecraft.getInstance();var font=mc.font;
        g.fill(0,0,width,height,0xff102727);
        if(page==12||page==18){
            boolean close=page==18;
            String[] cast=close?new String[]{"hongmao","lantu","dada","bai_mao"}:new String[]{"hei_xinhu","lantu","hei_xiaohu","daben","tiaotiao","hongmao","ma_sanniang","shali","dada","zhu_wujie","doudou"};
            g.drawString(font,close?"同门   /   起式":"身高对照   /   同一比例 · 格",10,9,0xffffddb3,false);
            int cw=(width-18)/(close?4:6);
            int rowH=close?(height-30):(height-30)/2;
            float sc=Math.min((rowH-38)/2.5f,cw*.652f);
            for(int row=0;row<(close?1:2);row++){
                int y0=25+row*rowH,base=y0+rowH-32;
                g.fill(8,y0,width-8,base+1,0xffb6cebf);g.fill(8,base+1,width-8,base+27,0xffd9d3b8);
                if(!close)for(int i=1;i<=5;i++){
                    int y=base-Math.round(i*.5f*sc);
                    g.fill(8,y,width-8,y+1,0x38536a66);
                }
            }
            for(int j=0;j<cast.length;j++){
                int floor=25+rowH*(j/6+1)-32;
                String name=cast[j];var r=names.get(name);var m=models.get(name);
                for(var slot:EquipmentSlot.values())if(slot!=EquipmentSlot.BODY)m.setItemSlot(slot,ItemStack.EMPTY);
                int x=8+cw*(j%6)+(j>=6?cw/2:0),cx=x+cw/2;
                if(close&&j==3)cx-=cw/14;
                float angle=close?153:180;
                var profile=RigProfiles.of(r.rig());
                var model=RigModel.get(ResourceLocation.fromNamespaceAndPath("guoman","rig/"+r.rig()+".json"));
                var key=close?RoleMotion.clip(r.rig(),m,"lead"):profile.idle();
                m.tickCount=38;m.setYRot(angle);m.yBodyRotO=m.yBodyRot=m.yHeadRotO=m.yHeadRot=m.yRotO=angle;
                CastPreview.show(m,key,model.clip(key).length*(close?.52f:0f));
                float scale=close?Math.min((height-72)/profile.targetHeight(),cw*1.28f/profile.targetHeight()):sc;
                if(close)g.fill(x,26,x+3,height-8,0xff102727);
                g.drawCenteredString(font,r.cn(),cx,floor+4,0xfffff1d4);
                var desc=close?r.form():String.format(Locale.ROOT,"%.2f",m.getBbHeight());
                g.drawString(font,desc,cx-font.width(desc)/2,floor+16,0xff354f4d,false);
                InventoryScreen.renderEntityInInventory(g,(float)cx,(float)floor,scale,new Vector3f(),new Quaternionf().rotateZ((float)Math.PI),new Quaternionf(),m);
            }
            g.flush();return;
        }
        boolean strike=page>=13;
        if(strike)page-=8;
        String[] keys=page==0?new String[]{"hongmao","lantu","shali","daben","dada","bai_mao"}:page>=5&&page<=9?Arrays.copyOfRange(armed,(page-5)*6,(page-4)*6):NEW;
        String title=switch(page){case 0->"七侠同门   /   起式";case 1->"六相   /   正面";case 2->"六相   /   背面";case 3->"行装   /   双手与护甲";case 4->"六相   /   半侧";case 10->"信物   /   灵溪玉璧";case 11->"六相   /   起式";default->"装备   /   主手 · "+(page-4);};
        if(strike)title="随动   /   持物起式 · "+(page-4);
        g.drawString(font,title,12,10,0xffefcf93,false);g.drawString(font,"七 侠   ·   08",width-86,10,0xff92d9bd,false);
        if(page==10){
            int ix=0;
            for(var item:List.of(QixiaItems.JADE.get(),QixiaItems.METEOR.get())){
                int x=width/4*(1+2*ix++);float zoom=Math.min(width*.022f,height*.037f);
                g.fill(x-width/5,32,x+width/5,height-74,0xff264649);
                g.pose().pushPose();g.pose().translate(x-zoom*8,height*.445f-zoom*8,0);g.pose().scale(zoom,zoom,1);
                g.renderItem(new ItemStack(item),0,0);g.pose().popPose();
                g.drawCenteredString(font,new ItemStack(item).getHoverName(),x,height-68,0xfffde8b1);
            }
            for(int j=0;j<6;j++){
                var id=names.get(NEW[j]).id().replace("qixia_","qixia_egg_");
                var item=BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("guoman",id));
                g.pose().pushPose();g.pose().translate((j+.5f)*width/6-20,height-49,0);g.pose().scale(2.5f,2.5f,1);g.renderItem(new ItemStack(item),0,0);g.pose().popPose();
            }
            g.flush();return;
        }
        int cw=(width-16)/3,ch=(height-32)/2;
        for(int i=0;i<6;i++){
            String k=keys[i];var m=models.get(k);var r=names.get(k);
            int x=8+i%3*cw,y=25+i/3*ch,cx=x+cw/2;
            g.fill(x+2,y+1,x+cw-2,y+ch-3,0xffddd5b9);g.fill(x+2,y+1,x+cw-2,y+ch-26,0xffb6cebf);
            g.fill(cx-20,y+ch-32,cx+20,y+ch-29,0x35305450);
            g.drawCenteredString(font,r.cn().replace("魔教·金旗兵","魔教金甲兵"),cx,y+ch-24,0xffffefcb);
            for(var slot:EquipmentSlot.values())if(slot!=EquipmentSlot.BODY)m.setItemSlot(slot,ItemStack.EMPTY);
            m.setLeftHanded(false);
            if(page==3){
                m.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Items.IRON_HELMET));
                m.setItemSlot(EquipmentSlot.CHEST,new ItemStack(i%2==0?Items.DIAMOND_CHESTPLATE:Items.GOLDEN_CHESTPLATE));
                m.setItemSlot(EquipmentSlot.LEGS,new ItemStack(Items.IRON_LEGGINGS));m.setItemSlot(EquipmentSlot.FEET,new ItemStack(Items.DIAMOND_BOOTS));
                m.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(i%2==0?Items.DIAMOND_SWORD:Items.IRON_AXE));
                m.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(i==0?Items.SHIELD:i%2==0?Items.TORCH:QixiaItems.JADE.get()));
                if(i==1)m.setLeftHanded(true);
            }else if(page>=5&&page<=9){
                QixiaNpcLoadout.initial(m);
                if(m.getMainHandItem().isEmpty())m.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(QixiaItems.JADE.get()));
            }
            if(m instanceof com.guoman.dimension.volumes.qixia.npc.NpcStance s)
                s.carryMode((byte)(page>=3&&page<=9?1:0));
            String info=m.getMainHandItem().isEmpty()?r.form():m.getMainHandItem().getHoverName().getString();
            g.drawString(font,info,cx-font.width(info)/2,y+ch-14,0xff374a4d,false);
            float angle=switch(page){case 1->180;case 2->0;case 4->125;case 0,11->153;case 3->146;default->Set.of("lantu","dada","bai_mao","doudou","ma_sanniang","zhu_wujie","mo_jiao_jin","gong_shou","mo_jiao_nv","mo_jiao_xiaobing","zi_tu_shi_nv").contains(k)?221:139;};
            m.tickCount=38;m.setYRot(angle);m.yBodyRotO=m.yBodyRot=m.yHeadRotO=m.yHeadRot=m.yRotO=angle;
            var profile=RigProfiles.of(r.rig());var model=RigModel.get(ResourceLocation.fromNamespaceAndPath("guoman","rig/"+r.rig()+".json"));
            String key=(strike||page==0||page==11)?RoleMotion.clip(r.rig(),m,"lead"):profile.idle();
            CastPreview.show(m,key,model.clip(key).length*(strike?.44f:page==0||page==11?.52f:.05f));
            float scale=(ch-42)/m.getBbHeight()*(strike?.83f:1);
            g.enableScissor(x+2,y+1,x+cw-2,y+ch-27);
            InventoryScreen.renderEntityInInventory(g,(float)cx,y+ch-31.0f,scale,new Vector3f(),new Quaternionf().rotateZ((float)Math.PI),new Quaternionf(),m);
            g.disableScissor();
        }
        g.flush();
    }
}
