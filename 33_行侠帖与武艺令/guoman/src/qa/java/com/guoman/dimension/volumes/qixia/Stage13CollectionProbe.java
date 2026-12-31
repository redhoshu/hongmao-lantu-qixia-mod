package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.bestiary.*;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import static com.guoman.dimension.volumes.qixia.Stage03ServerProbe.verify;

public final class Stage13CollectionProbe {
    private static FakePlayer player(ServerLevel level){
        return new FakePlayer(level,new GameProfile(UUID.randomUUID(),"Collector"));
    }
    public static void run(ServerLevel level){
        var first=player(level);
        var second=player(level);
        var blank=new QixiaBestiaryMenu(1,first.getInventory(),first);
        verify(blank.unlockedCount()==0 && blank.rows().stream().allMatch(r->r.health()<0 && r.armor()<0 && r.damage()<0),"collection-empty-private");
        int items=0,actors=0;
        for(var key:BuiltInRegistries.ITEM.keySet()){
            if(!key.getNamespace().equals("guoman"))continue;
            var entry=FieldIndex.byItem(BuiltInRegistries.ITEM.get(key));
            if(!key.getPath().startsWith("qixia_"))continue;
            if(key.getPath().equals("qixia_incite_token") || key.getPath().equals("qixia_still_kit")
                    || key.getPath().equals("qixia_training_dummy") || key.getPath().equals("qixia_bestiary")
                    || key.getPath().equals("qixia_mirror")){
                verify(entry==null&&blank.row("item/"+key.getPath())==null,"tool-not-required-"+key.getPath());
                continue;
            }
            if(entry==null || !entry.item() || !entry.key().equals(key) || blank.row(entry.id())==null)throw new AssertionError("missing item "+key);
            items++;
        }
        for(var key:BuiltInRegistries.ENTITY_TYPE.keySet()){
            var type=BuiltInRegistries.ENTITY_TYPE.get(key);
            if(!key.getNamespace().equals("guoman") || !DefaultAttributes.hasSupplier(type))continue;
            var entry=FieldIndex.byType(type);
            if(entry==null)continue; // internal carriers/projectiles are deliberately not pages
            if(entry.item() || blank.row(entry.id())==null)throw new AssertionError("missing actor "+key);
            actors++;
        }
        verify(items>0 && actors>=33 && FieldIndex.byItem(Items.STICK)==null,"collection-coverage-"+items+"-items-"+actors+"-actors");
        var qin=FieldIndex.get("item/qixia_dada_qin");
        verify(qin!=null && qin.item(),"collection-dynamic-qin");
        first.containerMenu=blank;
        int i=blank.rows().indexOf(blank.row(qin.id()));
        verify(!blank.clickMenuButton(first,i*2+1) && !blank.clickMenuButton(first,i*2) && blank.pins.isEmpty(),"collection-block-hidden-buttons");
        first.containerMenu=first.inventoryMenu;
        first.getInventory().setItem(2,new ItemStack(BuiltInRegistries.ITEM.get(qin.key())));
        QixiaBestiaryEvents.scan(first);
        int xp=first.totalExperience;
        QixiaBestiaryEvents.scan(first);
        first.getInventory().setItem(2,ItemStack.EMPTY);
        // Item discovery is a collection action only.  The new reward rule
        // grants experience for direct boss defeats and successful challenges,
        // so scanning a collected item must not award XP.
        verify(xp==0 && first.totalExperience==xp && QixiaBestiaryCatalog.unlocked(first,qin)
                && !QixiaBestiaryCatalog.unlocked(second,qin),"collection-retained-first-only");
        var target=Stage08Probe.mob(level,"hero_dada");
        var actor=FieldIndex.byType(target.getType());
        first.setPos(target.position().add(8,0,0));
        QixiaBestiaryEvents.onObserve(new PlayerInteractEvent.EntityInteract(first,InteractionHand.MAIN_HAND,target));
        verify(!QixiaBestiaryCatalog.unlocked(first,actor),"collection-no-distant-discovery");
        first.setPos(target.position().add(1,0,0));
        var meet=new PlayerInteractEvent.EntityInteract(first,InteractionHand.MAIN_HAND,target);
        QixiaBestiaryEvents.onObserve(meet);
        verify(!meet.isCanceled() && QixiaBestiaryCatalog.unlocked(first,actor),"collection-ordinary-interaction");
        var foe=Stage08Probe.mob(level,"zhu_wujie");
        QixiaBestiaryEvents.onKill(new LivingDeathEvent(foe,first.damageSources().playerAttack(first)));
        verify(QixiaBestiaryCatalog.unlocked(first,FieldIndex.byType(foe.getType()))
                && FieldIndex.count(first)==3 && FieldIndex.count(second)==0,"collection-defeat-separate-players");
        var clone=player(level);
        QixiaVolume.onClone(new PlayerEvent.Clone(clone,first,true));
        var restored=new QixiaBestiaryMenu(2,clone.getInventory(),clone);
        verify(restored.unlockedCount()==3 && restored.row(qin.id()).unlocked()
                && restored.row(actor.id()).health()>0,"collection-respawn-restore");
        target.discard();foe.discard();
    }
}
