package com.guoman.dimension.volumes.qixia.boss;

import com.guoman.dimension.volumes.qixia.fx.Echoes;
import com.guoman.dimension.volumes.qixia.QixiaNotice;

import com.guoman.dimension.volumes.qixia.QixiaChapterSystem;
import com.guoman.dimension.volumes.qixia.QixiaCodex;
import com.guoman.dimension.volumes.qixia.QixiaIdentity;
import com.guoman.dimension.volumes.qixia.QixiaItems;
import com.guoman.dimension.volumes.qixia.QixiaFoeGear;
import com.guoman.dimension.volumes.qixia.QixiaPlayerData;
import com.guoman.dimension.volumes.qixia.QixiaReputation;
import com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * 敌方单位的生成与结算（方案 7.3）。
 *
 * <p>所有"打死以后世界怎么变"都收在这一个文件里：章节计数、剧情信物、战利品、声望。
 * 这样章节表只写"要杀什么"，实体只写"怎么打"，结算只写"给了什么"，三边不会互相猜。
 */
public final class QixiaFoeSystem {

    private QixiaFoeSystem() {
    }

    /**
     * 这片地界允不允许魔教出人（v16.59）。
     *
     * <p>规矩是死的：主世界、下界、末地一只都不刷，想打魔教就得推门进七侠世界。
     * 劫村、堵路、驻守、光效四条线全部先问这一句，免得某一条漏了又冒出来。
     */
    public static boolean isFoeTerritory(ServerLevel level) {
        return level.dimension().equals(com.guoman.dimension.volumes.qixia.QixiaDimension.DIMENSION);
    }

    public static QixiaFoeEntity spawn(ServerLevel level, QixiaFoeVariant variant, Vec3 pos) {
        return spawn(level, variant, pos.x, pos.y, pos.z);
    }

    public static QixiaFoeEntity spawn(ServerLevel level, QixiaFoeVariant variant,
                                       double x, double y, double z) {
        QixiaFoeEntity foe = QixiaFoeEntities.type(variant).create(level);
        if (foe == null) {
            return null;
        }
        foe.moveTo(x, y, z, level.getRandom().nextFloat() * 360.0F, 0.0F);
        outfit(level,foe);
        return level.addFreshEntity(foe)?foe:null;
    }

    public static void outfit(ServerLevel level,QixiaFoeEntity foe){
        QixiaFoeGrade.roll(level.getRandom(), gradeFloor(foe.variant())).apply(foe);
        QixiaFoeGear.equip(foe);
    }

    /** 强制某一档（命令、剧情演出、自检用）。 */
    public static QixiaFoeEntity spawn(ServerLevel level, QixiaFoeVariant variant,
                                       double x, double y, double z, QixiaFoeGrade grade) {
        QixiaFoeEntity foe = spawn(level, variant, x, y, z);
        if (foe != null && grade != null) {
            grade.apply(foe);
        }
        return foe;
    }

    /**
     * 这个变体摇资质的底线。
     *
     * <p>小兵从"一无是处"摇起，谁都可能撞上一个能打的；头目不许摇成杂鱼——
     * 猪无戒、牛旋风、巨蟒这条线最低千载难逢，黑小虎是少主，最低万众瞩目。
     */
    private static QixiaFoeGrade gradeFloor(QixiaFoeVariant variant) {
        return switch (variant) {
            case HEI_XIAOHU -> QixiaFoeGrade.WAN_ZHONG_ZHU_MU;
            case ZHU_WUJIE, NIU_XUANFENG, JU_MANG, QI_CAI_ZHU -> QixiaFoeGrade.QIAN_ZAI_NAN_FENG;
            case YING_WEI -> QixiaFoeGrade.BAI_LI_TIAO_YI;
            default -> null;
        };
    }

    // ------------------------------------------------------------------ 随从编制

    private static final String KEY_ESCORT_OWNER = "guoman:escort_owner";

    /** 把随从挂到某个头目名下。 */
    public static void bindEscort(QixiaFoeEntity escort, LivingEntity leader) {
        if (escort == null || leader == null) {
            return;
        }
        escort.getPersistentData().putUUID(KEY_ESCORT_OWNER, leader.getUUID());
    }

    /** 这只随从的头目是谁；不是随从、或头目已死/卸载就返回 null。 */
    @Nullable
    public static LivingEntity escortOwner(QixiaFoeEntity escort) {
        net.minecraft.nbt.CompoundTag tag = escort.getPersistentData();
        if (!tag.hasUUID(KEY_ESCORT_OWNER)) {
            return null;
        }
        java.util.UUID id = tag.getUUID(KEY_ESCORT_OWNER);
        if (!(escort.level() instanceof ServerLevel level)) {
            return null;
        }
        Entity found = level.getEntity(id);
        return found instanceof LivingEntity living && living.isAlive() ? living : null;
    }

    /**
     * 头目身边排一队随从。
     *
     * <p>按圆周均分站位，每个落点先找能站的地面（{@code QixiaHeroEntities.standAt}），
     * 找不到就贴着头目站——宁可挤一下，也不要刷进岩壁里。
     */
    public static int spawnEscorts(ServerLevel level, LivingEntity leader, QixiaFoeVariant variant,
                                   int count, double radius) {
        if (leader == null || count <= 0) {
            return 0;
        }
        int made = 0;
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2.0 * i / count + level.getRandom().nextDouble() * 0.3;
            BlockPos raw = BlockPos.containing(
                    leader.getX() + Math.cos(angle) * radius,
                    leader.getY(),
                    leader.getZ() + Math.sin(angle) * radius);
            Vec3 pos = Vec3.atBottomCenterOf(raw);
            QixiaFoeEntity escort = spawnFor(level, variant, pos, null);
            if (escort == null) {
                continue;
            }
            bindEscort(escort, leader);
            made++;
        }
        return made;
    }

    /** 三个头目各自带多少人：猪无戒爱摆排场，黑小虎走精兵，教主亲卫最厚。 */
    public static int escortCount(QixiaFoeVariant boss) {
        return switch (boss) {
            case ZHU_WUJIE -> 4;
            case HEI_XIAOHU -> 3;
            case NIU_XUANFENG -> 2;
            default -> 0;
        };
    }

    /** 头目 + 随从一起落地：所有随从锁定同一个目标。 */
    public static QixiaFoeEntity spawnWithEscorts(ServerLevel level, QixiaFoeVariant bossVariant,
                                                  Vec3 pos, LivingEntity target) {
        QixiaFoeEntity boss = spawnFor(level, bossVariant, pos, target);
        if (boss == null) {
            return null;
        }
        // v16.59：亲兵不再是清一色近战——猪无戒带两名喽啰 + 一名雷手 + 一名医师，
        // 黑小虎走"两影卫 + 一弓手"的精兵路数，牛旋风身边一个跟班一个斥候
        QixiaFoeVariant[] roster = switch (bossVariant) {
            case ZHU_WUJIE -> new QixiaFoeVariant[]{QixiaFoeVariant.LOU_LUO, QixiaFoeVariant.LOU_LUO,
                    QixiaFoeVariant.LEI_SHOU, QixiaFoeVariant.YI_SHI};
            case HEI_XIAOHU -> new QixiaFoeVariant[]{QixiaFoeVariant.YING_WEI, QixiaFoeVariant.YING_WEI,
                    QixiaFoeVariant.GONG_SHOU};
            case NIU_XUANFENG -> new QixiaFoeVariant[]{QixiaFoeVariant.LOU_LUO, QixiaFoeVariant.CHI_HOU};
            default -> new QixiaFoeVariant[0];
        };
        int count = roster.length;
        double front=target==null ? Math.PI*.5:Math.atan2(target.getZ()-boss.getZ(),target.getX()-boss.getX());
        Vec3 forward=new Vec3(Math.cos(front),0,Math.sin(front));
        Vec3 side=new Vec3(-forward.z,0,forward.x);
        for (int i = 0; i < count; i++) {
            Vec3 at=boss.position().add(side.scale((i%2==0?-1:1)*3.25)).add(forward.scale(i<2?2.5:-3.5));
            QixiaFoeEntity escort = spawnFor(level, roster[i], at, target);
            if (escort != null) {
                bindEscort(escort, boss);
            }
        }
        return boss;
    }

    public static QixiaFoeEntity spawnFor(ServerLevel level, QixiaFoeVariant variant, Vec3 pos,
                                          net.minecraft.world.entity.LivingEntity target) {
        return spawnAt(level,variant,pos,target,false);
    }

    /** Contract opponents use the authored base stats for that role. The grade roll is
     * for wandering elites. Applying it here could give the first scout 320 HP. */
    public static QixiaFoeEntity spawnChallenger(ServerLevel level,QixiaFoeVariant variant,Vec3 pos,ServerPlayer owner){
        return spawnAt(level,variant,pos,owner,true);
    }

    private static QixiaFoeEntity spawnAt(ServerLevel level,QixiaFoeVariant variant,Vec3 pos,
                                           @Nullable LivingEntity target,boolean contract){
        var foe=QixiaFoeEntities.type(variant).create(level);
        if(foe==null)return null;
        var feet=com.guoman.dimension.volumes.qixia.PostFooting.find(level,foe,BlockPos.containing(pos),3,5);
        if(feet==null)return null;
        Vec3 stand=Vec3.atBottomCenterOf(feet);
        float yaw=target==null ? level.getRandom().nextFloat()*360f :
                (float)Math.toDegrees(Math.atan2(stand.x-target.getX(),target.getZ()-stand.z));
        foe.moveTo(stand.x,stand.y,stand.z,yaw,0);
        foe.setYBodyRot(yaw);foe.setYHeadRot(yaw);
        if(contract){
            QixiaFoeGear.equip(foe);
            int cultivation=switch(variant){
                case ZHU_WUJIE, NIU_XUANFENG -> 5;
                case HEI_XIAOHU -> 6;
                case YING_WEI -> 2;
                default -> 1;
            };
            com.guoman.dimension.volumes.qixia.npc.QixiaNpcCultivation.setLevel(foe,cultivation);
            foe.setHealth(foe.getMaxHealth());
        }else outfit(level,foe);
        if(!level.addFreshEntity(foe))return null;
        if(target!=null)foe.setTarget(target);
        return foe;
    }

    public static final String RING="guoman:arena_opponent";

    public static QixiaFoeEntity spawnZhuWujie(ServerLevel level, Vec3 center, ServerPlayer target) {
        if(level.getDifficulty()==net.minecraft.world.Difficulty.PEACEFUL)return null;
        // A single challenger. Patrols and the actual commander at the palace don't score arena rewards.
        var actor=spawnFor(level,QixiaFoeVariant.ZHU_WUJIE,center,target);
        if(actor!=null){
            actor.getPersistentData().putUUID(RING,target.getUUID());
            actor.setCustomName(Component.literal("猪无戒 · 擂台战影"));
        }
        return actor;
    }

    public static void ambush(ServerLevel level, ServerPlayer player, int count) {
        com.guoman.dimension.volumes.qixia.FieldPatrol.deploy(level,player,
                com.guoman.dimension.volumes.qixia.FieldPatrol.Kind.SHADOW,count);
    }

    public static void onKilled(QixiaFoeEntity foe, DamageSource source) {
        if (!(foe.level() instanceof ServerLevel level)) {
            return;
        }
        if(!com.guoman.dimension.volumes.qixia.journey.RoadBattle.settle(foe,source))return;
        Entity attacker = source.getEntity();
        if (!(attacker instanceof ServerPlayer player)) {
            return;
        }
        QixiaFoeVariant variant = foe.variant();
        QixiaChapterSystem.onFoeKilled(player, variant.id());
        QixiaReputation.add(player, variant.isBossLike() ? 150 : 15, variant.cn());

        dropRelic(level, foe);
        switch (variant) {
            case YING_WEI -> grantTokenIfPossible(player, QixiaIdentity.LANTU, QixiaItems.KIND_SUISHEN, "影卫身上搜出");
            case NIU_XUANFENG -> grantTokenIfPossible(player, QixiaIdentity.DABEN, QixiaItems.KIND_CANPIAN,
                    "从牛旋风的双斧上崩下一块");
            case ZHU_WUJIE -> {
                boolean challenge=foe.getPersistentData().hasUUID(RING)&&player.getUUID().equals(foe.getPersistentData().getUUID(RING));
                boolean siege=player.level().dimension()==com.guoman.dimension.volumes.qixia.QixiaDimension.DIMENSION&&
                    com.guoman.dimension.volumes.qixia.QixiaScenery.plazaOf("qixia_yuchan_palace").closerToCenterThan(foe.position(),146);
                if((!siege&&!challenge)||QixiaPlayerData.flag(player,QixiaPlayerData.ARENA_WIN))break;
                QixiaPlayerData.setFlag(player, QixiaPlayerData.ARENA_WIN, true);
                QixiaPlayerData.setTitle(player, "擂台魁首");
                QixiaNotice.push(player, Component.literal("★ 击败了猪无戒。称号解锁：「擂台魁首」")
                        .withStyle(ChatFormatting.GOLD));
                QixiaReputation.add(player, 300, "擂台魁首");
            }
            case HEI_XIAOHU -> QixiaReputation.add(player, 100, "击退黑小虎");
            case JU_MANG -> {
                QixiaReputation.add(player, 120, "斩蟒");
                QixiaNotice.push(player, Component.literal("巨蟒松了口，盘着的身体慢慢摊开。")
                        .withStyle(ChatFormatting.GRAY));
            }
            case QI_CAI_ZHU -> QixiaReputation.add(player, 40, "扫蛛");
            default -> {
            }
        }
    }

    private static void grantTokenIfPossible(ServerPlayer player, QixiaIdentity owner, String kind, String reason) {
        QixiaCodex.grant(player, owner, kind, reason);
    }

    private static void dropRelic(ServerLevel level, QixiaFoeEntity foe) {
        // 资质越好，身上越可能揣着东西：超凡入圣基本必掉
        QixiaFoeGrade grade = QixiaFoeGrade.of(foe);
        boolean contract=com.guoman.dimension.volumes.qixia.journey.RoadBattle.challenger(foe);
        float chance = contract ? (foe.variant().isBossLike()?1f:.35f)
                                : (float)Math.min(.95,.35*grade.xpMul());
        if (foe.getRandom().nextFloat() < chance) {
            net.minecraft.world.entity.item.ItemEntity drop = new net.minecraft.world.entity.item.ItemEntity(level,
                    foe.getX(), foe.getY() + 0.5, foe.getZ(), new ItemStack(QixiaItems.AMBUSH_RELIC.get()));
            if(contract)drop.setTarget(com.guoman.dimension.volumes.qixia.journey.RoadBattle.owner(foe));
            drop.setDefaultPickUpDelay();
            level.addFreshEntity(drop);
        }
    }
}
