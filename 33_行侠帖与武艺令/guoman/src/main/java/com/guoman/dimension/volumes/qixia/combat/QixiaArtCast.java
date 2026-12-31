package com.guoman.dimension.volumes.qixia.combat;

import com.guoman.dimension.volumes.qixia.QixiaUltimatePerformance;
import com.guoman.dimension.volumes.qixia.QixiaUltimate;
import com.guoman.dimension.volumes.qixia.fx.BladeSignal;
import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.QixiaProficiency;
import com.guoman.dimension.volumes.qixia.QixiaQi;
import com.guoman.dimension.volumes.qixia.combat.QixiaArtBook.ArtDef;
import com.guoman.dimension.volumes.qixia.fx.QixiaFx;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import java.util.List;

/**
 * 招式施放总入口（分派层）。
 *
 * <p>91 条招式不可能一式一段代码，所以先按 {@code category} 归到 12 类「形态」，
 * 再用数据里的 {@code qi / cd / dmg / tier} 调参。这样一来：
 * <ul>
 *   <li>加一条新招式 = 往 arts.json 加一行，不用改 Java；</li>
 *   <li>平衡只需要调数字，不会碰到判定与特效代码。</li>
 * </ul>
 *
 * <p>施放流程固定五步，任何一步不过就中止并且<b>不扣真气</b>：
 * 查表 → 门槛（{@link QixiaArtGates}） → 冷却 → 真气 → 结算。
 *
 * <p>手持本门剑器时真气消耗按原值；空手/换武器施放耗真气 ×1.5、伤害 ×0.75，
 * 对应原著「剑在人在，离剑则气散」。
 */
public final class QixiaArtCast {

    /** 十二种形态。按 category 前缀归类，未命中落到 {@link #ARC}。 */
    public enum Mechanic {
        DASH, ARC, BEAM, ZONE, TORNADO, PROJECTILE, MULTI, CLONE, CONTROL, DRAIN, SELF, PASSIVE
    }

    private static final String CD_PREFIX = "qixia:artcd:";

    private QixiaArtCast() {
    }

    public static Mechanic classify(String category) {
        if (category == null) {
            return Mechanic.ARC;
        }
        if (category.startsWith("PASSIVE") || category.equals("SCALING_PASSIVE")) {
            return Mechanic.PASSIVE;
        }
        if(category.equals("PIERCE_INTERNAL")||category.equals("PIERCE_HEAVY"))return Mechanic.BEAM;
        if(category.equals("RANGED_AURA")||category.equals("PROJECTILE_RAIN"))return Mechanic.TORNADO;
        if(category.equals("ELEMENT_CONVERT"))return Mechanic.SELF;
        if (category.startsWith("DASH") || category.equals("MOBILITY")) {
            return Mechanic.DASH;
        }
        if (category.startsWith("DODGE") || category.startsWith("CLONE")) {
            return Mechanic.CLONE;
        }
        if (category.startsWith("AOE_BEAM") || category.startsWith("PIERCE_LINE")) {
            return Mechanic.BEAM;
        }
        if (category.startsWith("BEAM")) {
            return Mechanic.BEAM;
        }
        if (category.startsWith("SPIN") || category.equals("INVULN_SPIN") || category.equals("AOE_TORNADO")
                || category.equals("SPIN_VORTEX")) {
            return Mechanic.TORNADO;
        }
        if (category.startsWith("PROJECTILE") || category.startsWith("RANGED_BARRAGE")
                || category.startsWith("MULTI_PROJECTILE") || category.equals("THROW_WEAPON")
                || category.equals("SUMMON_BOLT") || category.equals("SUMMON_PAIR")
                || category.equals("IMPROV_PROJECTILE")) {
            return Mechanic.PROJECTILE;
        }
        if (category.startsWith("AOE") || category.startsWith("FIELD") || category.startsWith("AURA")) {
            return Mechanic.ZONE;
        }
        if (category.startsWith("COMBO") || category.equals("MULTI_HIT")) {
            return Mechanic.MULTI;
        }
        if (category.equals("PULL") || category.equals("ROOT") || category.startsWith("GRAPPLE")) {
            return Mechanic.CONTROL;
        }
        if (category.equals("DRAIN")) {
            return Mechanic.DRAIN;
        }
        if (category.startsWith("BUFF") || category.startsWith("HEAL") || category.equals("ITEM_BOX")
               ) {
            return Mechanic.SELF;
        }
        // 封印和禁招走独立结算，布阵在落手帧单独处理。
        return Mechanic.ARC;
    }

    /**
     * 施放一条招式。
     *
     * @param charge 蓄力进度 0~1；非蓄力招式忽略
     * @return 是否真的放出去了（false 时已给玩家提示）
     */
    public static boolean cast(ServerPlayer player, String artId, float charge) {
        if(player!=null && com.guoman.dimension.volumes.qixia.chord.Gathering.bound(player))return false;
        ArtDef def = QixiaArtBook.get(artId);
        if (def == null) {
            player.displayClientMessage(Component.literal("§7无此招式：" + artId), false);
            return false;
        }
        if (def.passive()) {
            player.displayClientMessage(Component.literal(
                    "§7「" + def.name() + "」是被动功法，无需施展"), true);
            return false;
        }

        if (!Float.isFinite(charge)) return false;
        // Both the scroll and the command enter the same server-authoritative seven-sword ritual.
        if (QixiaUltimatePerformance.ART.equals(def.id())) return QixiaUltimate.cast(player);
        if (!com.guoman.dimension.volumes.qixia.wuyi.Manual.ready(player,def.id())||!EpicArts.allowed(player))return false;
        // ---- 兵器：剑法认剑、掌法认空手，手里不对就不起手（v16.41）
        QixiaArms.Req arms = def.arms();
        if (!QixiaArms.check(player, arms, def.name())) {
            return false;
        }
        // ---- 栏位：这一档的剑开不开得到这一式（v16.56）
        if (!QixiaArms.checkSlot(player, def.tier(), def.name())) {
            return false;
        }

        ServerLevel level = (ServerLevel) player.level();
        long now = level.getGameTime();

        // ---- 冷却
        String cdKey = CD_PREFIX + def.id();
        long ready = player.getPersistentData().getLong(cdKey);
        if (now < ready) {
            player.displayClientMessage(Component.literal("§7「" + def.name() + "」尚需 "
                    + String.format("%.1f", (ready - now) / 20.0F) + " 秒"), true);
            return false;
        }

        boolean special=QixiaArtGates.ID_SEAL.equals(def.id())
                || QixiaArtGates.ID_TABOO.equals(def.id());
        if (!QixiaArtGates.ID_SEAL.equals(def.id()) && EpicArts.energy(player,now)<EpicArts.cost(player,def)) {
            player.displayClientMessage(Component.literal("§e耐力不足（需 "+EpicArts.cost(player,def)+"%）"),true);
            return false;
        }

        // ---- 真气
        // 兵器已经卡死在这门武功的正路上（剑法必持剑、掌法必空手），所以这里不再有
        // "空手放剑法多耗五成"的分支——那套软惩罚在 v16.41 被硬门禁取代。
        boolean sword = QixiaQi.holdingSword(player);
        int qiCost = Math.max(1, Math.round(def.qi()));
        if(!QixiaQi.has(player,qiCost)){
            player.displayClientMessage(Component.literal("§b真气不足（需 " + qiCost + "）"), true);
            return false;
        }
        QixiaArtGates.Gate gate = QixiaArtGates.check(player, def);
        if (!gate.allow()) {
            if (!gate.reason().isEmpty()) {
                player.displayClientMessage(Component.literal(gate.reason()), false);
            }
            return false;
        }

        if (!QixiaQi.consume(player, qiCost)) {
            player.displayClientMessage(Component.literal("§b真气不足（需 " + qiCost + "）"), true);
            return false;
        }

        float ch = Math.max(0.4F, Math.min(1.0F, charge));
        if (!"charge".equals(def.cast())) {
            ch = 1.0F;
        }
        float dmg = com.guoman.dimension.volumes.qixia.wuyi.Art.base(def)
                * QixiaProficiency.damageFactor(player, def.id()) * ch;
        int color = QixiaArtBook.colorOf(def);

        // 真气与冷却只在接纳时支付一次。换物品取消后不返还，避免重入支付和重放。
        int cd=QixiaProficiency.scaledCooldown(player,def.id(),def.cd());
        player.getPersistentData().putLong(cdKey,now+cd);
        if (!special) {
            EpicArts.start(player,def,now,ch,dmg,qiCost);
            return true;
        }
        // 三个特殊流程继续使用原有的阵法、封印及独立演出。
        // The server sends only the named move. Instant moves have no artificial windup.

        // ---- 三个特例
        if (QixiaArtGates.ID_SEAL.equals(def.id())) {
            QixiaArtGates.beginSeal(player, QixiaArtGates.SEAL_TICKS,()->finish(player,def,qiCost,sword));
            QixiaFx.core(level, player.position().add(0.0, 1.0, 0.0), color, 1.6F);
            return true;
        }
        if (QixiaArtGates.ID_TABOO.equals(def.id())) {
            EpicArts.taboo(player,def,now,ch,()->{
                QixiaArtGates.payTaboo(player);
                QixiaCataclysm.launch(player,dmg);
                finish(player,def,qiCost,sword);
            });
            return true;
        }
        throw new IllegalStateException("Unhandled special art " + def.id());
    }

    static Vec3 endpoint(ServerPlayer player,ArtDef def,float ch){
        int tier=def.tier();
        double distance=switch(classify(def.category())){
            case DASH -> 6+tier*1.4+ch*2;
            case BEAM -> def.category().startsWith("PIERCE_")&&!def.category().equals("PIERCE_LINE")?8:14+tier*3;
            case PROJECTILE -> 18+tier*3;
            case ARC -> 3+tier*.9+ch;
            case MULTI -> 3.2+tier*.5;
            case DRAIN -> 5.5;
            default -> 0;
        };
        return CombatStroke.aim(player,distance);
    }

    static void resolve(ServerPlayer player, ArtDef def, float ch, float dmg, int qiCost) {
        ServerLevel level=player.serverLevel();
        int color=QixiaArtBook.colorOf(def);
        if("FORMATION".equals(def.category())){
            boolean monsters=def.element().contains("魔") || def.owner().contains("魔教");
            QixiaFormations.open(player,6.0,color,monsters,400);
            for(var victim:ArtSequences.near(player,player.position(),6)){
                hurt(player,victim,dmg);ArtSequences.cold(player,victim,55,2);
            }
            finish(player,def,qiCost,QixiaQi.holdingSword(player));
            return;
        }
        Mechanic mechanic = classify(def.category());
        switch (mechanic) {
            case DASH -> dash(player, level, def, color, dmg, ch);
            case ARC -> arc(player, level, def, color, dmg, ch);
            case BEAM -> beam(player, level, def, color, dmg);
            case ZONE -> zone(player, level, def, color, dmg);
            case TORNADO -> ArtSequences.torrent(player,def,dmg,color);
            case PROJECTILE -> projectile(player, level, def, color, dmg);
            case MULTI -> ArtSequences.volleys(player,def,dmg,color);
            case CLONE -> clone(player, level, def, color, dmg);
            case CONTROL -> control(player, level, def, color, dmg);
            case DRAIN -> drain(player, level, def, color, dmg);
            case SELF -> self(player, level, def, color);
            case PASSIVE -> throw new IllegalStateException("passive entered action queue");
            default -> arc(player, level, def, color, dmg, ch);
        }
        finish(player, def, qiCost, QixiaQi.holdingSword(player));
    }

    /** 熟练度只在生效时入账。普通招式已在起手发过动画。 */
    private static void finish(ServerPlayer player, ArtDef def, int qiCost, boolean sword) {
        com.guoman.dimension.volumes.qixia.wuyi.Heart.issued(player,def.id());
        QixiaProficiency.add(player, def.id(), QixiaProficiency.PER_CAST);
        if (def.id().startsWith("huowu.")) {
            // 火舞系同时计入「火舞层数」总熟练度，十层门槛才能真的爬到
            QixiaProficiency.add(player, QixiaArtGates.TECH_HUOWU, QixiaProficiency.PER_CAST);
        }
        ServerLevel level = (ServerLevel) player.level();
        level.playSound(null, player.blockPosition(),
                def.tier() >= 3 ? SoundEvents.PLAYER_ATTACK_CRIT : SoundEvents.PLAYER_ATTACK_SWEEP,
                SoundSource.PLAYERS, 0.8F, sword ? 0.9F : 0.6F);
        GuomanMod.LOGGER.debug("[七侠] 施放 {}（{}）真气 -{}", def.id(), def.name(), qiCost);
    }

    // ------------------------------------------------------------------ 形态实现

    private static void dash(ServerPlayer p, ServerLevel l, ArtDef d, int ink, float power, float charge) {
        Vec3 from=p.position(),look=Footwork.aim(p);
        if(d.category().equals("MOBILITY")){
            var dir=look.multiply(1,0,1).normalize();
            p.setDeltaMovement(dir.scale(.95).add(0,.96,0));
            p.fallDistance=0;p.hurtMarked=true;
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING,52,0,false,false));
            BladeSignal.shape(l,BladeSignal.RISE,from,from.add(dir.scale(3)).add(0,4,0),ink,1.1f,16,2);
            return;
        }
        Vec3 a=p.getEyePosition().add(0,-.48,0), b=a.add(look.scale(2.42));
        for(var e:Footwork.sweep(p,1.12,ink)){
            hurt(p,e,power);
            if(d.id().equals("benlei.wanli")){
                BladeSignal.shape(l,BladeSignal.BIND,a,e.getEyePosition(),ink,1.34f,12,1);
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,35,2),p);
            }
            e.push(look.x*.55,.18,look.z*.55);
            e.hurtMarked=true;
        }
        QixiaArtHit.shock(l,p.position(),1.6+d.tier()*.2,ink);
    }

    private static void arc(ServerPlayer p, ServerLevel l, ArtDef d, int ink, float power, float charge) {
        if(d.id().equals("changhong.jilang")){
            ArtSequences.volleys(p,d,power,ink);
            return;
        }
        boolean wave=d.category().equals("WAVE_PUSH");
        boolean shortHit=d.category().startsWith("MELEE");
        double range=shortHit?3.6:3+d.tier()*.9+charge+(wave?1.8:0),half=d.tier()>=3?70:55;
        QixiaArtHit.arcWave(l,p,range,half,ink);
        for(var e:QixiaArtHit.cone(l,p,range,half)){
            hurt(p,e,power);
            if(d.id().equals("mojiao.shazhang"))ArtSequences.weak(p,e,85);
            boolean lift=d.category().equals("UPPER_STRIKE");
            ArtSequences.push(e,p.position(),wave?1.42:lift?.34:.53,lift?.84:wave?.38:.18);
            if(wave)BladeSignal.shape(l,BladeSignal.HEAVY,p.getEyePosition(),e.getEyePosition(),ink,1.35f,10,0);
        }
    }

    private static void beam(ServerPlayer p, ServerLevel l, ArtDef d, int ink, float power) {
        Vec3 eye=p.getEyePosition(),end=endpoint(p,d,1);
        QixiaArtHit.trail(l,eye,end,ink,.35);
        for(var e:QixiaArtHit.capsule(l,eye,end,.9,p)){
            if(d.category().equals("PIERCE_HEAVY")&&e.isBlocking()){
                var shield=e.getUseItem().getItem();
                e.stopUsingItem();
                if(e instanceof ServerPlayer defender)defender.getCooldowns().addCooldown(shield,35);
            }
            hurt(p,e,power);
        }
        QixiaArtHit.shock(l,end,2.2,ink);
    }

    private static void zone(ServerPlayer p, ServerLevel l, ArtDef d, int ink, float power) {
        String id=d.id(),cat=d.category();
        double radius=4+d.tier()*1.2;
        switch(cat){
            case "AURA_TOGGLE" -> {
                if(id.equals("benlei.benleigungun"))ArtSequences.torrent(p,d,power,ink);
                else{
                    p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST,120,0,false,false));
                    p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE,120,0,false,false));
                    p.clearFire();
                    QixiaFx.core(l,p.getEyePosition(),ink,1.4f);
                }
                return;
            }
            case "AOE_CLOUD","AOE_ZONE" -> {ArtSequences.bed(p,d,power,ink);return;}
            case "AOE_CHAIN" -> {ArtSequences.chain(p,d,power,ink);return;}
            case "FIELD_DARK" -> {QixiaDomains.open(p,radius,ink,160,QixiaDomains.Kind.DARK,false);return;}
            case "AURA_PULSE" -> {
                p.removeEffect(MobEffects.BLINDNESS);p.removeEffect(MobEffects.DARKNESS);
                p.removeEffect(MobEffects.WEAKNESS);
            }
        }
        boolean ground=cat.equals("AOE_GROUND"),ice=cat.contains("FREEZE");
        if(ice&&cat.startsWith("AOE_ULT"))QixiaDomains.open(p,radius,ink,120,QixiaDomains.Kind.FREEZE,true);
        QixiaArtHit.shock(l,p.position(),radius,ink);
        for(var e:ArtSequences.near(p,p.position().add(0,.9,0),radius)){
            if(ground && Math.abs(e.getY()-p.getY())>1.42)continue;
            hurt(p,e,power);
            var mid=e.getBoundingBox().getCenter();
            if(ice)ArtSequences.cold(p,e,cat.startsWith("AOE_ULT")?110:64,4);
            if(cat.equals("AOE_DARK")){
                e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS,55,0),p);
                ArtSequences.weak(p,e,60);
            }
            if(cat.endsWith("LIGHTNING")){
                BladeSignal.shape(l,BladeSignal.BIND,mid.add(0,5,0),mid,ink,1.4f,14,0);
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,32,3),p);
            }
            if(ground||cat.equals("AOE_WAVE")||cat.equals("AOE_PUSH"))
                ArtSequences.push(e,p.position(),ground?.85:1.18,ground?.12:.32);
            if(id.equals("huowu.shisan"))e.igniteForSeconds(3);
        }
    }

    private static void projectile(ServerPlayer p, ServerLevel l, ArtDef d, int ink, float power) {
        boolean pair=d.category().equals("SUMMON_PAIR");
        var seen=new java.util.HashSet<LivingEntity>();
        int shots=pair?2:d.category().equals("RANGED_BARRAGE")?7:d.category().equals("MULTI_PROJECTILE")?5:1;
        Vec3 eye=p.getEyePosition(),look=Footwork.aim(p);
        for(int i=0;i<shots;i++){
            double yaw=Math.toRadians((i-(shots-1)/2.)*(pair?3:9));
            Vec3 dir=look.yRot((float)yaw);
            var far=eye.add(dir.scale(18+d.tier()*3));
            var hit=l.clip(new ClipContext(eye,far,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p));
            Vec3 end=hit.getType()==HitResult.Type.MISS?far:hit.getLocation();
            int tone=pair?(i==0?0xd3b2ff:0x653277):ink;
            QixiaArtHit.trail(l,eye,end,tone,.4);
            if(pair)BladeSignal.shape(l,BladeSignal.FADE,eye.add(dir.cross(new Vec3(0,1,0)).scale(i==0?2:-2)),end,tone,1f,15,i);
            for(var e:QixiaArtHit.capsule(l,eye,end,.85,p)){
                if(!seen.add(e))continue;
                boolean cold=d.id().equals("bingpo.xueshang");
                hurt(p,e,power*(cold&&e.getTicksFrozen()>0?1.25f:1f));
                if(cold)ArtSequences.cold(p,e,45,1);
                if(d.id().equals("changhong.hongxia"))e.igniteForSeconds(2);
                if(d.category().equals("SUMMON_BOLT")){
                    var at=e.getEyePosition();
                    BladeSignal.shape(l,BladeSignal.BIND,at.add(0,4.5,0),at,tone,1.4f,11,1);
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,42,3),p);
                }
                if(d.category().equals("THROW_WEAPON"))ArtSequences.push(e,eye,.89,.22);
            }
            QixiaArtHit.shock(l,end,1.8,tone);
        }
    }

    private static void clone(ServerPlayer p, ServerLevel l, ArtDef d, int ink, float power) {
        Vec3 behind=Footwork.path(p)!=null?Footwork.path(p).feet():p.position().subtract(p.getLookAngle().multiply(1,0,1));
        BladeSignal.shape(l,BladeSignal.FADE,p.getEyePosition(),behind.add(0,1,0),ink,1.1f,12,p.getId());
        if(d.id().equals("ziyun.ziyan")){
            for(var victim:ArtSequences.near(p,behind,4.25)){
                hurt(p,victim,power);
                victim.addEffect(new MobEffectInstance(MobEffects.BLINDNESS,55,0),p);
            }
        }

        p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY,40,0,false,false));
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED,60,1,false,false));
        QixiaArtHit.shock(l,p.position(),2,ink);
    }

    private static void control(ServerPlayer p, ServerLevel l, ArtDef d, int ink, float power) {
        if(d.id().equals("mojiao.zhaohun")){ArtSequences.lure(p,ink,power);return;}
        boolean lock=d.category().startsWith("GRAPPLE");
        double range=lock?3.8:5.+d.tier();
        QixiaArtHit.shock(l,p.position(),range*.6,ink);
        for(var e:ArtSequences.near(p,p.position(),range)){
            if(d.category().equals("PULL"))ArtSequences.push(e,p.position(),-.9,.25);
            else{
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,80,6,false,true),p);
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,80,1,false,true),p);
                if(!lock)e.setTicksFrozen(Math.max(e.getTicksFrozen(),80));
            }
            if(power>.1F)hurt(p,e,power);
        }
    }

    private static void drain(ServerPlayer p, ServerLevel l, ArtDef d, int ink, float power) {
        var eye=p.getEyePosition();var end=CombatStroke.aim(p,5.5);
        QixiaArtHit.trail(l,eye,end,ink,.35);
        float allowance=6;
        for(var e:QixiaArtHit.capsule(l,eye,end,1,p)){
            float before=e.getHealth();
            hurt(p,e,power);
            float drained=Math.max(0,before-e.getHealth());
            if(drained>0){
                float heal=Math.min(drained*.6F,allowance);allowance-=heal;
                if(heal>0)p.heal(heal);
                ArtSequences.drainQi(p,e);
            }
            QixiaFx.impact(l,e.getEyePosition(),ink,.6F);
        }
    }

    private static void self(ServerPlayer p, ServerLevel l, ArtDef d, int ink) {
        switch(d.id()){
            case "bingpo.jijihuozhuan" -> {
                p.setTicksFrozen(0);p.clearFire();
                p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE,180,0));
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST,80,0));
            }
            case "xuanfeng.fengpinglangjing" -> {
                p.removeEffect(MobEffects.WEAKNESS);
                p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,110,0));
                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION,100,0));
            }
            case "yuhua.baibaoxiang" -> {
                for(var e:l.getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(6),
                        m->m==p||!m.isSpectator()&&m.isAlive()&&p.hasLineOfSight(m)&&
                                (m.isAlliedTo(p)||m instanceof net.minecraft.world.entity.TamableAnimal pet&&pet.isOwnedBy(p)
                                ||m instanceof ServerPlayer ally&&!p.canHarmPlayer(ally)))){
                    e.removeEffect(MobEffects.POISON);e.removeEffect(MobEffects.WEAKNESS);e.heal(4);
                    BladeSignal.shape(l,BladeSignal.RISE,e.position(),e.getEyePosition(),ink,.73f,14,0);
                }
            }
            default -> {
                p.heal(p.getMaxHealth()*.20f);
                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION,100,0,false,true));
                p.removeEffect(MobEffects.POISON);p.removeEffect(MobEffects.WITHER);
            }
        }
        QixiaFx.core(l,p.position().add(0,1,0),ink,1.2F);
    }

    static void hurt(ServerPlayer p,LivingEntity e,float power){
        if(power<=.05f||!Float.isFinite(power)||!QixiaArtHit.permitted(p,e))return;
        if(e.getLastHurtByMob()==p)e.invulnerableTime=0;
        e.hurt(p.damageSources().playerAttack(p),power);
    }
}
