package com.guoman.dimension.volumes.qixia.boss;

import com.guoman.dimension.volumes.qixia.fx.BladeSignal;
import com.guoman.dimension.volumes.qixia.QixiaNotice;

import com.guoman.dimension.volumes.qixia.QixiaBlocks;
import com.guoman.dimension.volumes.qixia.JianghuPosts;
import com.guoman.dimension.volumes.qixia.QixiaDimension;
import com.guoman.dimension.volumes.qixia.QixiaIdentity;
import com.guoman.dimension.volumes.qixia.QixiaPlayerData;
import com.guoman.dimension.volumes.qixia.QixiaReputation;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.List;

/**
 * 黑心虎的召唤、招式判定与终局（方案 7.1）。
 *
 * <p>招式是"先预警、后判定"两拍：预警只画粒子与字幕，判定发生在 1.5 秒之后。
 * 这样每个招式都读得出来，玩家能用走位而不是用血量去解。
 *
 * <p>换阶段不重建地形——三块场地是预置好的真空地，换阶段只是把人和虎一起搬过去。
 * 这是本卷最省事也最稳的一刀：地形改造一旦失败（区块没加载、方块被玩家挖了），
 * 整场 Boss 战就变成"站在虚空里打"。
 */
public final class HeartTigerSystem {

    public static final String TIGER_DOWN = "qixia:tiger_down";

    private HeartTigerSystem() {
    }

    public static HeartTigerEntity summon(ServerLevel level, ServerPlayer player) {
        if(level.getDifficulty()==net.minecraft.world.Difficulty.PEACEFUL) {
            QixiaNotice.push(player,Component.literal("和平难度下暂时不能挑战黑心虎。"));return null;
        }
        if(JianghuPosts.throneEmpty(level)){
            var active=JianghuPosts.atAltar(level);
            QixiaNotice.push(player,Component.literal(active==null?"崖前的战斗还未结束，请先靠近黑虎崖。":"黑心虎在血月下等着。")
                    .withStyle(ChatFormatting.GRAY));
            return active;
        }
        BlockPos arena=level.dimension()==QixiaDimension.DIMENSION?
                QixiaDimension.debugStand(level,QixiaDimension.TIGER_PASS):player.blockPosition();
        HeartTigerEntity tiger = HeartTigerEntities.TYPE.get().create(level);
        if (tiger == null) {
            return null;
        }
        BlockPos clear=null;
        for(int j=0;j<28;j++){
            double a=j*Math.PI/14;
            var feet=QixiaDimension.debugStand(level,arena.offset((int)Math.round(Math.cos(a)*6),0,(int)Math.round(Math.sin(a)*6)-6));
            if(Math.abs(feet.getY()-arena.getY())>5||!level.getBlockState(feet.below()).isFaceSturdy(level,feet,net.minecraft.core.Direction.UP))continue;
            var box=tiger.getBoundingBox().move(Vec3.atBottomCenterOf(feet).subtract(tiger.position()));
            if(level.noCollision(tiger,box)&&!level.containsAnyLiquid(box)){clear=feet;break;}
        }
        if(clear==null){QixiaNotice.push(player,Component.literal("崖前没有足够的空地。"));return null;}
        Vec3 spawn=Vec3.atBottomCenterOf(clear);
        tiger.moveTo(spawn.x, spawn.y, spawn.z, 180.0F, 0.0F);
        int participants = Math.max(1, level.getPlayers(p -> p.distanceToSqr(spawn) < 64 * 64).size());
        tiger.applyDifficulty(participants);
        if(!level.addFreshEntity(tiger))return null;
        JianghuPosts.summoned(level,tiger);
        tiger.setTarget(player);

        level.playSound(null, spawn.x, spawn.y, spawn.z, SoundEvents.WITHER_SPAWN,
                SoundSource.HOSTILE, 2.0F, 0.6F);
        for (ServerPlayer nearby : level.getPlayers(p -> p.distanceToSqr(spawn) < 48 * 48)) {
            com.guoman.dimension.volumes.qixia.BattleStory.tiger(nearby,0);
            QixiaNotice.push(nearby, Component.literal("血月被撕开一道口子——黑心虎踏着黑气落下来了。")
                    .withStyle(ChatFormatting.DARK_RED));
        }
        return tiger;
    }

    public static void onPhaseEnter(ServerLevel level, HeartTigerEntity tiger, int index) {
        var participants=level.getPlayers(p->!p.isSpectator()&&p.isAlive()&&p.distanceToSqr(tiger)<48*48);
        for(ServerPlayer player:participants){
            com.guoman.dimension.volumes.qixia.BattleStory.tiger(player,index);
            QixiaNotice.push(player, Component.literal(switch (index) {
                case 1 -> "§4黑心虎的皮毛裂开，黑气换成暗红，掌势愈发凶险。";
                case 2 -> "§4血月压到头顶。黑心虎要拼尽全力了。";
                default -> "§4黑心虎变了。";
            }));
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 44, 4));
        }
    }

    /** 终局：给所有参战者记击杀、发声望、走结尾字幕。 */
    public static void onDefeated(HeartTigerEntity tiger, DamageSource source) {
        if (!(tiger.level() instanceof ServerLevel level)) {
            return;
        }
        // Boss rewards belong to the player who delivered the final damage. Nearby
        // participants still receive the ending演出, but they do not receive the
        // title, reputation, or completion flag merely for being present.
        ServerPlayer finisher = source.getEntity() instanceof ServerPlayer p && !p.isSpectator() ? p : null;
        List<ServerPlayer> participants = level.getPlayers(p -> !p.isSpectator() && p.distanceToSqr(tiger) < 48 * 48);
        for (ServerPlayer player : participants) {
            com.guoman.dimension.volumes.qixia.BattleStory.tiger(player,3);
            QixiaIdentity identity = QixiaPlayerData.identity(player);
            QixiaNotice.push(player, Component.literal("──────────────").withStyle(ChatFormatting.DARK_GRAY));
            QixiaNotice.push(player, Component.literal("黑心虎倒下时，血月退回云里。麒麟血没有落地。")
                    .withStyle(ChatFormatting.GOLD));
            QixiaNotice.push(player, Component.literal(identity == null ? "七剑归鞘。"
                    : "七剑归鞘。" + identity.cn() + "把" + identity.swordCn() + "插回背上，转身走向竹林。")
                    .withStyle(ChatFormatting.GRAY));
            player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        if (finisher != null) {
            QixiaPlayerData.setFlag(finisher, TIGER_DOWN, true);
            QixiaPlayerData.setTitle(finisher, "七侠传人");
            QixiaReputation.add(finisher, 3000, "血月决战");
            QixiaNotice.push(finisher, Component.literal("✦ 最后一击归你：血月决战收益已记入图鉴与行纪。")
                    .withStyle(ChatFormatting.GOLD));
        }
        BladeSignal.shape(level, BladeSignal.RISE, tiger.position(), tiger.position().add(0,6,0), 0xffce64, 2.15f, 22, tiger.getId());
    }
}
