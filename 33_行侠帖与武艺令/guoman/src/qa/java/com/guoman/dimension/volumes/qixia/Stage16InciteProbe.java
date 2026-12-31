package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.npc.*;
import com.guoman.dimension.volumes.qixia.incite.*;
import com.guoman.dimension.volumes.qixia.faction.QixiaFactionRules;
import com.mojang.authlib.GameProfile;
import java.util.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.common.util.FakePlayer;
import static com.guoman.dimension.volumes.qixia.Stage03ServerProbe.verify;

final class Stage16InciteProbe {
    static void run(ServerLevel level){
        var p=new FakePlayer(level,new GameProfile(UUID.randomUUID(),"Flint"));
        p.moveTo(6.5,265,8.5,0,0);
        var a=(QixiaHeroEntity)Stage08Probe.mob(level,"hero_hongmao");
        var b=(QixiaHeroEntity)Stage08Probe.mob(level,"hero_daben");
        a.moveTo(6.5,265,10.5,0,0);b.moveTo(8.5,265,10.5,0,0);
        level.addFreshEntity(a);level.addFreshEntity(b);
        try{
            var s=new ItemStack(QixiaItems.INCITE_TOKEN.get());
            p.setItemInHand(InteractionHand.MAIN_HAND,s);
            QixiaInciteStaffItem.choose(p,s,a);
            verify(!s.hasFoil(),"incite-creative-only");
            p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            QixiaInciteStaffItem.choose(p,s,a);
            verify(s.hasFoil() && a.getTarget()==null,"incite-first-no-damage");
            verify(com.guoman.dimension.volumes.qixia.bestiary.FieldIndex.byItem(s.getItem())==null,"debug-not-collectible");
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            s.getItem().inventoryTick(s,level,p,0,true);
            verify(!s.hasFoil(),"debug-loses-mark-in-survival");
            p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            QixiaInciteStaffItem.choose(p,s,a);
            QixiaInciteStaffItem.choose(p,s,a);
            verify(!s.hasFoil(),"incite-same-cancels");
            QixiaInciteStaffItem.choose(p,s,a);
            QixiaInciteStaffItem.choose(p,s,b);
            verify(QixiaFactionRules.hostile(a,b)&&a.getTarget()==b&&b.getTarget()==a&&!s.hasFoil(),"incite-no-corners-both-targets");
            var hp=b.getHealth();
            verify(b.hurt(level.damageSources().mobAttack(a),4)&&b.getHealth()<hp,"incite-same-camp-actual-hit");
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            QixiaInciteRuntime.tick(level);
            verify(!QixiaInciteRuntime.isIncited(a)&&!QixiaInciteRuntime.isIncited(b),"debug-cleared-on-mode-change");
            verify(QixiaFactionRules.friendly(a,b)&&a.getTarget()==null&&b.getTarget()==null&&!QixiaInciteRuntime.isIncited(b),"incite-clear-both");
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.IRON_SWORD));
            float before=a.getHealth();
            p.attack(a);
            verify(a.getHealth()<before && a.rival(p) && a.getTarget()==p && !a.isDueling(),"hero-open-direct-attack-retaliation");
            verify(!QixiaFactionRules.hostile(b,p),"hero-feud-not-whole-faction");
        }finally{
            QixiaInciteRuntime.releaseAll(level);a.discard();b.discard();
        }
    }
}
