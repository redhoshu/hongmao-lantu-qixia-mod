package com.guoman.dimension.volumes.qixia;
import com.guoman.dimension.volumes.qixia.boss.*;
import com.guoman.dimension.volumes.qixia.npc.*;
import com.guoman.dimension.volumes.qixia.maid.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import static com.guoman.dimension.volumes.qixia.Stage03ServerProbe.verify;

final class Stage08Probe {
    static Mob mob(ServerLevel l,String id){
        var e=(Mob)BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.fromNamespaceAndPath("guoman","qixia_"+id)).create(l);
        e.moveTo(8.5,l.getMaxBuildHeight()-18,8.5,0,0);e.setNoGravity(true);return e;
    }
    static ItemEntity drop(Mob m,Item i){
        var d=new ItemEntity(m.level(),m.getX(),m.getY()+.1,m.getZ(),new ItemStack(i));
        d.setNoPickUpDelay();if(!m.level().addFreshEntity(d)||((ServerLevel)m.level()).getEntity(d.getUUID())!=d)throw new AssertionError("qa drop not loaded "+i);return d;
    }
    static void run(ServerLevel l){
        String[] names={"heart_tiger","hero_daben","hero_tiaotiao","hei_xiaohu","hero_hongmao","cast_ma_sanniang","hero_lantu","hero_shali","hero_dada","zhu_wujie","hero_doudou"};
        float[] heights={2.5f,1.9f,1.85f,2.0f,1.75f,1.7f,2.0f,1.65f,1.65f,1.6f,1.6f};
        for(int i=0;i<names.length;i++){
            var e=mob(l,names[i]);
            verify(Math.abs(e.getBbHeight()-heights[i])<.003f&&e.getEyeHeight()<heights[i],"height-"+names[i]);
        }
        var red=mob(l,"hero_hongmao");
        var bear=mob(l,"hero_daben");
        QixiaNpcLoadout.ensure(red);QixiaNpcLoadout.ensure(bear);
        verify(red.getOffhandItem().isEmpty()&&bear.getOffhandItem().isEmpty(),"no-default-fan");
        bear.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(QixiaItems.FAN.get()));
        QixiaNpcLoadout.ensure(bear);
        verify(bear.getOffhandItem().is(QixiaItems.FAN.get()),"props-actual-slots");
        bear.setItemSlot(EquipmentSlot.OFFHAND,ItemStack.EMPTY);QixiaNpcLoadout.ensure(bear);
        verify(bear.getOffhandItem().isEmpty(),"props-unequip");
        var cane=new ItemStack(QixiaItems.BAMBOO.get());red.setItemSlot(EquipmentSlot.MAINHAND,cane);
        verify(cane.is(net.minecraft.tags.ItemTags.SWORDS)&&cane.isDamageableItem()&&!QixiaWeaponGrades.isGradedSword(cane),"bamboo-independent-wood");
        var stance=(NpcStance)red;
        NpcStance.update(red);
        verify(stance.carryMode()==NpcStance.REST&&NpcStance.wearable(cane),"back-rest");
        red.setTarget(bear);NpcStance.update(red);
        verify(stance.carryMode()==NpcStance.READY&&red.getMainHandItem()==cane,"back-draw");
        red.setTarget(null);NpcStance.update(red);
        verify(stance.carryMode()==NpcStance.READY,"back-recovery");
        red.getPersistentData().putLong("guoman:ready_until",l.getGameTime());NpcStance.update(red);
        verify(stance.carryMode()==NpcStance.REST&&red.getMainHandItem()==cane,"back-restore");
        verify(!NpcStance.wearable(new ItemStack(Items.SHIELD))&&!NpcStance.wearable(new ItemStack(QixiaItems.ANTIDOTE.get())),"back-exclusions");
        var maid=(QixiaMaidEntity)mob(l,"maid");
        for(var form:QixiaMaidModels.values()){
            maid.setModel(form);
            var sword=new ItemStack(QixiaItems.BAMBOO.get());maid.setItemSlot(EquipmentSlot.MAINHAND,sword);
            maid.setTarget(null);maid.getPersistentData().remove("guoman:ready_until");NpcStance.update(maid);
            boolean stored=maid.carryMode()==NpcStance.REST;
            maid.setTarget(bear);NpcStance.update(maid);
            verify(stored&&maid.carryMode()==NpcStance.READY&&maid.getMainHandItem()==sword,"back-companion-"+form.name());
        }
        maid.setModel(QixiaMaidModels.MA_SANNIANG);
        verify(Math.abs(maid.getBbHeight()-1.7F)<.002f,"height-recruited");
        var h=mob(l,"hero_dada");
        l.getChunkAt(h.blockPosition());verify(l.addFreshEntity(h)&&l.getEntity(h.getUUID())==h,"wear-entities-loaded");QixiaNpcLoadout.ensure(h);
        verify(!h.getMainHandItem().isEmpty()&&h.canPickUpLoot(),"wear-armed");
        verify(h.getOffhandItem().is(QixiaItems.QIN.get()),"wear-starting-qin");
        h.setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);
        h.setItemSlot(EquipmentSlot.OFFHAND,ItemStack.EMPTY);
        QixiaNpcLoadout.ensure(h);
        verify(h.getMainHandItem().isEmpty() && h.getOffhandItem().isEmpty(),"wear-manual-empty");
        var cap=drop(h,Items.IRON_HELMET);cap.setPickUpDelay(20);h.aiStep();
        verify(!cap.isRemoved()&&h.getItemBySlot(EquipmentSlot.HEAD).isEmpty(),"wear-pickup-delay");
        cap.setNoPickUpDelay();cap.setTarget(java.util.UUID.randomUUID());h.aiStep();
        verify(!cap.isRemoved(),"wear-owner-only");
        cap.setTarget(null);
        var sword=drop(h,Items.IRON_SWORD);var shield=drop(h,Items.SHIELD);
        var c=drop(h,Items.DIAMOND_CHESTPLATE);var p=drop(h,Items.IRON_LEGGINGS);var b=drop(h,Items.IRON_BOOTS);
        System.out.println("QA08 INPUT "+h.position()+" "+cap.position()+" "+h.level().getEntitiesOfClass(ItemEntity.class,h.getBoundingBox().inflate(1)).size()+" wants="+h.wantsToPickUp(cap.getItem())+" permit="+EquipmentRules.permitted(h,cap)+" grief="+net.neoforged.neoforge.event.EventHooks.canEntityGrief(l,h)+" alive="+h.isAlive());
        h.aiStep();
        System.out.println("QA08 SLOTS "+h.position()+" "+h.getArmorSlots()+" "+h.getHandSlots());
        verify(h.getItemBySlot(EquipmentSlot.HEAD).is(Items.IRON_HELMET)&&cap.isRemoved()&&c.isRemoved()&&p.isRemoved()&&b.isRemoved(),"wear-four-slots");
        verify(h.getMainHandItem().is(Items.IRON_SWORD)&&sword.isRemoved()&&h.getOffhandItem().is(Items.SHIELD)&&shield.isRemoved(),"wear-dual");
        var worse=drop(h,Items.LEATHER_HELMET);var book=drop(h,Items.BOOK);h.aiStep();
        verify(!worse.isRemoved()&&!book.isRemoved(),"wear-ignore-downgrade");
        QixiaNpcLoadout.ensure(h);
        var data=new CompoundTag();h.saveWithoutId(data);var h2=mob(l,"hero_dada");h2.load(data);QixiaNpcLoadout.ensure(h2);
        verify(h2.getMainHandItem().is(Items.IRON_SWORD)&&h2.getOffhandItem().is(Items.SHIELD)&&h2.getItemBySlot(EquipmentSlot.CHEST).is(Items.DIAMOND_CHESTPLATE),"wear-save");
        worse.discard();book.discard();h.discard();
        for(String id:new String[]{"mo_jiao_jin","mo_jiao_nv","gong_shou","elder","zhu_wujie"}){
            var e=mob(l,id);QixiaNpcLoadout.ensure(e);
            verify(!e.getMainHandItem().isEmpty(),"wear-"+id);
        }
        verify(!EquipmentRules.human(mob(l,"ju_mang"))&&!EquipmentRules.human(mob(l,"qi_cai_zhu")),"wear-beasts");
    }
}
