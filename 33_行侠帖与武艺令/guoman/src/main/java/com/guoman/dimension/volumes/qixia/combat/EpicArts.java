package com.guoman.dimension.volumes.qixia.combat;

import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.combat.QixiaArtBook.ArtDef;
import com.guoman.dimension.volumes.qixia.fx.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import java.util.*;
import com.guoman.dimension.volumes.qixia.epic.PlayerAscents;

import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/** Only schedules story techniques. Epic Fight owns attacks, hit reactions and stamina. */
public final class EpicArts {
    private EpicArts() {}
    private record Cast(Item item,int slot,ResourceKey<Level> world,QixiaIdentity route,
                        long start,QixiaMotion motion,Runnable release) {}
    private static final Map<UUID,Cast> CASTS = new HashMap<>();

    public static int energy(ServerPlayer p, long now) {
        var patch = EpicFightCapabilities.getServerPlayerPatch(p);
        if (p.isCreative()) return 100;
        return patch==null || patch.getMaxStamina()<=0 ? 0 :
                (int)Math.floor(100f*patch.getStamina()/patch.getMaxStamina()+.0001f);
    }
    private static void spend(ServerPlayer p,int percent) {
        var patch=EpicFightCapabilities.getServerPlayerPatch(p);
        if (!p.isCreative() && patch!=null) {
            patch.setStamina(patch.getStamina()-patch.getMaxStamina()*percent*.01f);
            patch.resetActionTick();
        }
    }
    public static boolean staggered(LivingEntity e){
        var patch=EpicFightCapabilities.getEntityPatch(e,LivingEntityPatch.class);
        return patch!=null && patch.getEntityState().hurt();
    }
    public static boolean free(ServerPlayer p) {
        if(com.guoman.dimension.volumes.qixia.chord.Gathering.bound(p))return false;
        var patch=EpicFightCapabilities.getServerPlayerPatch(p);
        return patch!=null && p.isAlive() && !p.isSpectator() && !p.isRemoved()
                && (!QixiaUltimatePerformance.active(p)||QixiaUltimatePerformance.previewing(p))
                && !QixiaArtGates.sealing(p.getUUID()) && !CASTS.containsKey(p.getUUID()) && patch.getEntityState().canUseSkill()
                && !patch.getEntityState().inaction() && !patch.getEntityState().hurt();
    }
    static boolean allowed(ServerPlayer p){
        if(free(p))return true;
        p.displayClientMessage(Component.literal(staggered(p)?"§7硬直中":"§7上一式尚未收势"),true);
        return false;
    }
    static int cost(ServerPlayer p,ArtDef def) {
        return profile(def).cost(def.tier(),0);
    }
    static QixiaMotion profile(ArtDef def) {
        var owner=QixiaIdentity.byName(def.owner());
        int identity=owner==null?-1:owner.ordinal();
        return PlayerAscents.timing(def.id(),major(def) ? QixiaMotion.ultimate(identity) : QixiaMotion.of(identity));
    }
    private static boolean major(ArtDef def) {
        String cat=def.category()==null?"":def.category();
        return def.tier()>=5 || ("_"+cat+"_").contains("_ULT_") || cat.contains("DOMAIN");
    }
    private static boolean ultimateTechnique(String tech) {
        return tech != null && (tech.endsWith("_core") || tech.endsWith("_ult"));
    }
    public static boolean classicReady(ServerPlayer p,float charge){
        if(!Float.isFinite(charge) || !allowed(p))return false;
        if(energy(p,p.level().getGameTime())>=15)return true;
        p.displayClientMessage(Component.literal("§e耐力不足，需 15%"),true);return false;
    }
    public static void classic(ServerPlayer p,QixiaIdentity form,String tech,float charge,Runnable effect) {
        long now=p.level().getGameTime();
        spend(p,15);
        var motion=ultimateTechnique(tech) ? QixiaMotion.ultimate(form.ordinal()) : QixiaMotion.of(form.ordinal());
        motion=PlayerAscents.timing(CombatStroke.id(form,tech),motion);
        double distance=switch(tech){
            case "hongmao_adv" -> 14*(.7+.3*charge);
            case "lantu_adv" -> 15*(.7+.3*charge);
            case "daben_adv" -> 13*(.7+.3*charge);
            case "shali_adv" -> 9+3*charge;
            case "doudou_adv" -> 10+2*charge;
            case "shali_core" -> 7+4*charge;
            case "daben_core" -> 5;
            case "tiaotiao_core" -> 4.5+4.5*charge;
            case "tiaotiao_adv","tiaotiao_ult" -> 8;
            default -> 0;
        };
        CombatStroke.wind(p,CombatStroke.id(form,tech),form.ordinal(),charge,motion.contactTick(),
                CombatStroke.aim(p,distance));
        if (ultimateTechnique(tech)) {
            QixiaUltimateWindup.begin(p, CombatStroke.id(form, tech),
                    TriggeredPerformanceForm.fromIdentity(form.ordinal()).color(), 1.0f,
                    motion.contactTick());
            var technique=QixiaTechnique.Tech.byId(tech);
            String display=technique==null?QixiaArts.of(form).cn():technique.cn();
            Beat.around(Beat.ART, p, null, motion.contactTick(), form.ordinal(),
                    "大招蓄力 · " + display, "前摇中，终击前不结算伤害");
        }
        schedule(p,now,motion,()->CombatStroke.resolve(p,CombatStroke.aim(p,distance),()->{
            effect.run();
            com.guoman.dimension.volumes.qixia.wuyi.Heart.issued(p,tech);
        }));
    }
    static void start(ServerPlayer p,ArtDef def,long now,float charge,float damage,int qi) {
        var owner=QixiaIdentity.byName(def.owner());
        var motion=profile(def);
        spend(p,cost(p,def));
        CombatStroke.wind(p,def.id(),owner==null?7:owner.ordinal(),charge,motion.contactTick(),
                QixiaArtCast.endpoint(p,def,charge));
        if (major(def) || !PlayerAscents.move(def.id()).isEmpty()) {
            QixiaUltimateWindup.begin(p, def.id(), QixiaArtBook.colorOf(def),
                    .92f + .08f * Math.clamp(def.tier(), 1, 8), motion.contactTick());
            Beat.around(Beat.ART, p, null, motion.contactTick(), def.tier(),
                    (major(def)?"大招蓄力 · ":"起势 · ") + def.name(), "前摇中，终击前不结算伤害");
        }

        schedule(p,now,motion,()->CombatStroke.resolve(p,QixiaArtCast.endpoint(p,def,charge),
                ()->QixiaArtCast.resolve(p,def,charge,damage,qi)));
    }

    static void taboo(ServerPlayer p,ArtDef def,long now,float charge,Runnable effect){
        var motion=profile(def);
        spend(p,cost(p,def));
        CombatStroke.wind(p,def.id(),0,charge,motion.contactTick(),CombatStroke.aim(p,QixiaCataclysm.REACH));
        QixiaUltimateWindup.begin(p,def.id(),QixiaArtBook.colorOf(def),1.35f,motion.contactTick());
        Beat.around(Beat.ART,p,null,motion.contactTick(),def.tier(),
                "天地同寿 · 蓄力","换物品中断，出招时扣除当前生命的八成");
        schedule(p,now,motion,()->CombatStroke.resolve(p,CombatStroke.aim(p,QixiaCataclysm.REACH),effect));
    }

    private static void schedule(ServerPlayer p,long now,QixiaMotion motion,Runnable release) {
        CASTS.put(p.getUUID(),new Cast(p.getMainHandItem().getItem(),p.getInventory().selected,
                p.level().dimension(),QixiaPlayerData.identity(p),now,motion,release));
    }
    public static boolean casting(ServerPlayer p){return CASTS.containsKey(p.getUUID());}

    static void tick(ServerPlayer p,long now) {
        var a=CASTS.get(p.getUUID());
        if(a==null)return;
        long age=now-a.start;
        if(age<0 || p.isRemoved() || !p.isAlive() || p.isSpectator() || staggered(p)
                || p.level().dimension()!=a.world || QixiaPlayerData.identity(p)!=a.route
                || p.getInventory().selected!=a.slot || p.getMainHandItem().getItem()!=a.item) {
            cancel(p);
            return;
        }
        Footwork.tick(p,age);
        if(age<a.motion.contactTick()) QixiaUltimateWindup.tick(p);
        else if(a.release!=null) {
            CASTS.put(p.getUUID(),new Cast(a.item,a.slot,a.world,a.route,a.start,a.motion,null));
            QixiaUltimateWindup.release(p);
            a.release.run();
        }
        var step=Footwork.path(p);
        int end=maxRecovery(a.motion,step);
        if(age>=end && CASTS.remove(p.getUUID(),a))Footwork.stop(p);
    }
    private static int maxRecovery(QixiaMotion motion,com.guoman.dimension.volumes.qixia.fx.RiseSignal step){
        if(step==null)return motion.recoveryTick();
        return Math.max(motion.recoveryTick(),step.ticks()+BladePath.of(step.art()).tail()+5);
    }
    static void cancel(ServerPlayer p){
        Footwork.stop(p);ArtSequences.cancel(p);QixiaArts.cancelPulses(p);
        CASTS.remove(p.getUUID());
        QixiaUltimateWindup.cancel(p);
        CombatStroke.cancel(p);
    }
    static void clear(){CASTS.clear();QixiaUltimateWindup.clear();}
}
