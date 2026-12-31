package com.guoman.dimension.volumes.qixia.npc;

import com.guoman.dimension.volumes.qixia.QixiaIdentity;
import com.guoman.dimension.volumes.qixia.QixiaItems;
import com.guoman.dimension.volumes.qixia.QixiaWeaponGrades;
import com.guoman.dimension.volumes.qixia.boss.QixiaFoeEntity;
import com.guoman.dimension.volumes.qixia.cast.QixiaCastEntity;
import com.guoman.dimension.volumes.qixia.cast.QixiaCastRole;
import com.guoman.dimension.volumes.qixia.combat.QixiaArms;
import com.guoman.dimension.volumes.qixia.combat.QixiaArtBook;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/** Initial equipment is assigned once on the server. Later slot changes belong to the entity.
 *  Skill ownership and proficiency are separate from the item displayed by the client. */
public final class QixiaNpcLoadout {

    /** 存档里"段位已给过"的标记（与 {@code QixiaNpcCultivation} 同一个键）。 */
    private static final String KEY_LV = "guoman:npc_lv";

    private static final Map<String, QixiaArms.Grip> GRIP = new HashMap<>();

    private QixiaNpcLoadout() {
    }

    // ------------------------------------------------------------------ 对外两步

    /** 每 tick 调一次，幂等：补段位、补兵器。 */
    public static void ensure(Mob mob) {
        if (mob == null || mob.level().isClientSide) {
            return;
        }
        applyStartingLevel(mob);
        restoreIfSheathed(mob);
        ensureArmed(mob);
    }

    private static void applyStartingLevel(Mob mob) {
        if (mob.getPersistentData().contains(KEY_LV)) {
            // 玩家用离间令调过段位就尊重它，不再按表覆盖
            return;
        }
        int lv = startingLevel(mob);
        if (lv > 1) {
            float fraction=mob.getHealth()/mob.getMaxHealth();
            QixiaNpcCultivation.setLevel(mob, lv);
            if(mob instanceof QixiaCastEntity)
                mob.setHealth(fraction*mob.getMaxHealth());
        }
    }

    private static void ensureArmed(Mob mob) {
        if(mob instanceof QixiaFoeEntity f && f.variant()==com.guoman.dimension.volumes.qixia.boss.QixiaFoeVariant.NIU_XUANFENG)
            com.guoman.dimension.volumes.qixia.QixiaFoeGear.equip(f);
        var tag=mob.getPersistentData();
        if(tag.getBoolean("guoman:equipped08")){
            if(mob instanceof QixiaHeroEntity h && h.identity()==QixiaIdentity.DADA && !tag.getBoolean("guoman:qin13"))
                issueQin(h);
            return;
        }
        if(isClawing(mob))return;
        tag.putBoolean("guoman:equipped08",true);
        if (EquipmentRules.human(mob)) {
            mob.setCanPickUpLoot(true);
            initial(mob);
        }
    }
    // Detached guide previews and live spawns start with the same main weapon.
    private static void issueQin(QixiaHeroEntity mob) {
        mob.getPersistentData().putBoolean("guoman:qin13",true);
        if (mob.getOffhandItem().isEmpty() && !mob.getMainHandItem().is(QixiaItems.QIN.get())){
            mob.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(QixiaItems.QIN.get()));
            mob.setDropChance(EquipmentSlot.OFFHAND,0f);
        }
    }

    public static void initial(Mob mob) {
        if(mob instanceof QixiaHeroEntity h && h.identity()==QixiaIdentity.DADA)issueQin(h);
        if (mob instanceof QixiaCastEntity cast && cast.role()==QixiaCastRole.DA_BEN_GANNIAN
                && mob.getOffhandItem().isEmpty() && (mob.getMainHandItem().isEmpty() || mob.getMainHandItem().is(Items.BOWL))) {
            // Keep the wine bowl in a real slot. The training sword is not the story relic.
            var bowl=mob.getMainHandItem().isEmpty()?new ItemStack(Items.BOWL):mob.getMainHandItem();
            mob.setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);
            mob.setItemSlot(EquipmentSlot.OFFHAND,bowl);
            mob.setDropChance(EquipmentSlot.OFFHAND,0);
        }
        if (!mob.getMainHandItem().isEmpty())return;
        Item want=wantedItem(mob);
        if (want!=null && want!=Items.AIR) {
            mob.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(want));
            mob.setDropChance(EquipmentSlot.MAINHAND,0f);
        }
    }

    // ------------------------------------------------------------------ 招式归属

    /**
     * 这个人该会谁家的招（喂给 {@link QixiaArtBook#byOwner}）。
     *
     * @return 招式 owner 键；{@code null} 表示"没有配招"（妖物与坐骑走自己的技能）
     */
    public static String ownerOf(Mob mob) {
        if (mob instanceof QixiaHeroEntity hero) {
            return hero.identity().cn();
        }
        if (mob instanceof QixiaCastEntity cast) {
            return castOwner(cast.role());
        }
        if (mob instanceof QixiaFoeEntity foe) {
            return switch (foe.variant()) {
                case LOU_LUO, YING_WEI, MO_JIAO_NV, MO_JIAO_JIN, MO_JIAO_MU, MO_JIAO_SHUI, MO_JIAO_HUO,
                     MO_JIAO_TU, ZHENG_PAI_BING -> "牛旋风";   // 杂兵扛斧，低级斧招正好配段位
                case ZHU_WUJIE -> "猪无戒";
                case NIU_XUANFENG -> "牛旋风";
                case HEI_XIAOHU -> "黑小虎";
                case JU_MANG, QI_CAI_ZHU -> null;             // 蛇蛛有自己的技能表
                // v16.59：四类专兵各操本行（弓、雷、药、飞刀），不套别家的招式
                case GONG_SHOU, LEI_SHOU, YI_SHI, CHI_HOU -> null;
            };
        }
        if (mob instanceof QixiaElder) {
            return "白猫";
        }
        if (mob instanceof com.guoman.dimension.volumes.qixia.boss.HeartTigerEntity) {
            return "黑心虎";                                 // 魔功七式，空手
        }
        return null;
    }

    private static String castOwner(QixiaCastRole role) {
        return switch (role) {
            case MA_SANNIANG -> "马三娘";
            case HEIHU_GUARD -> "黑小虎";
            case MO_JIAO_XIAOBING -> "牛旋风";
            case DA_BEN_GANNIAN -> "大奔";
            case ZI_TU_SHINV -> "蓝兔";
        };
    }

    // ------------------------------------------------------------------ 兵器

    /**
     * 这只 NPC 手上该拿什么。
     *
     * @return 想要的物品；{@link Items#AIR} 表示应当空手；{@code null} 表示不干预
     */
    public static Item wantedItem(Mob mob) {
        if (mob instanceof QixiaHeroEntity h)
            return QixiaWeaponGrades.swordOf(h.identity(), QixiaWeaponGrades.Grade.TRUE).get();
        if (mob instanceof QixiaElder) return QixiaItems.ELDER_SWORD.get();
        if (mob instanceof QixiaCastEntity c) return switch(c.role()){
            case MA_SANNIANG -> QixiaWeaponGrades.sword("qixia_shexing_sword",gradeFor(mob)).get();
            case MO_JIAO_XIAOBING,HEIHU_GUARD -> com.guoman.dimension.volumes.qixia.QixiaFoeGear.MO_DAO.get();
            case DA_BEN_GANNIAN -> QixiaWeaponGrades.swordOf(QixiaIdentity.DABEN,QixiaWeaponGrades.Grade.IRON).get();
            default -> null;
        };
        if (mob instanceof QixiaFoeEntity f) return com.guoman.dimension.volumes.qixia.QixiaFoeGear.standard(f).getItem();
        return null;
    }

    /**
     * 这只 NPC 该拿哪一档兵器。
     *
     * <p>按血量分：小兵木/石，影卫与护法铁，大块头金起、血过三百给钻石；
     * 七侠（{@link QixiaHeroEntity}）一律真品——他们是这七把剑的正主。
     */
    public static QixiaWeaponGrades.Grade gradeFor(Mob mob) {
        if (mob instanceof QixiaHeroEntity) {
            return QixiaWeaponGrades.Grade.TRUE;
        }
        float hp = mob.getMaxHealth();
        if (hp >= 300.0F) {
            return QixiaWeaponGrades.Grade.DIAMOND;
        }
        if (hp >= 120.0F) {
            return QixiaWeaponGrades.Grade.GOLD;
        }
        if (hp >= 45.0F) {
            return QixiaWeaponGrades.Grade.IRON;
        }
        if (hp >= 24.0F) {
            return QixiaWeaponGrades.Grade.STONE;
        }
        return QixiaWeaponGrades.Grade.WOOD;
    }

    /** 池子里哪种握法最多；全是空手招就空手。 */
    private static QixiaArms.Grip gripOf(String owner) {
        return GRIP.computeIfAbsent(owner, key -> {
            QixiaArtBook.ensureLoaded();
            Map<QixiaArms.Grip, Integer> count = new EnumMap<>(QixiaArms.Grip.class);
            for (QixiaArtBook.ArtDef def : QixiaArtBook.byOwner(key)) {
                if (def.passive()) {
                    continue;
                }
                QixiaArms.Grip grip = def.arms().grip();
                if (grip == QixiaArms.Grip.BARE) {
                    continue;                                // 空手招不参与"这人用什么兵器"的投票
                }
                count.merge(grip, 1, Integer::sum);
            }
            QixiaArms.Grip best = QixiaArms.Grip.BARE;
            int top = 0;
            for (Map.Entry<QixiaArms.Grip, Integer> entry : count.entrySet()) {
                if (entry.getValue() > top) {
                    top = entry.getValue();
                    best = entry.getKey();
                }
            }
            return best;
        });
    }

    private static QixiaIdentity identityOf(Mob mob) {
        if (mob instanceof QixiaHeroEntity hero) {
            return hero.identity();
        }
        // 非七侠却抽到"七侠剑"的（理论上没有），给一柄长虹剑兜底
        return QixiaIdentity.HONGMAO;
    }

    // ------------------------------------------------------------------ 紫云剑独占

    /** 上次扫玩家背包的游戏刻；二十刻扫一次，没人拿就一直 false。 */
    private static long ziyunScanAt = Long.MIN_VALUE;
    private static boolean ziyunInPlayerBag = false;

    /**
     * 紫云剑全服只有一柄：玩家背包（含副手）里有一把，马三娘手上就不能再有。
     *
     * <p>扫背包每二十刻一次，玩家再多也是几十个格子的事；不节流的话每只 NPC 每刻都扫一遍太浪费。
     */
    public static boolean ziyunTakenByPlayer(Mob mob) {
        if (!(mob.level() instanceof net.minecraft.server.level.ServerLevel sl)) {
            return false;
        }
        long now = sl.getGameTime();
        if (now - ziyunScanAt >= 20 || now < ziyunScanAt) {
            ziyunScanAt = now;
            Item ziyun = QixiaItems.sword(QixiaIdentity.SHALI).get();
            ziyunInPlayerBag = false;
            for (net.minecraft.server.level.ServerPlayer player : sl.getServer().getPlayerList().getPlayers()) {
                if (holds(player, ziyun)) {
                    ziyunInPlayerBag = true;
                    break;
                }
            }
        }
        return ziyunInPlayerBag;
    }

    private static boolean holds(net.minecraft.server.level.ServerPlayer player, Item item) {
        for (ItemStack stack : player.getInventory().items) {
            if (stack.getItem() == item) {
                return true;
            }
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (stack.getItem() == item) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ 收剑出爪

    /** 收爪持续多久（刻）。三十刻 = 一秒半，够打一套也够看清她把剑收回腰间。 */
    private static final int CLAW_TICKS = 30;
    private static final String KEY_CLAW = "guoman:claw_until";

    /** 剑是不是正收在左手（这段主手必须空着）。 */
    public static boolean isClawing(Mob mob) {
        long until = mob.getPersistentData().getLong(KEY_CLAW);
        return until > 0 && mob.level().getGameTime() < until;
    }

    /**
     * 马三娘选中徒手招时把剑收进左手。
     *
     * <p>破一次"一手一械"是为了还原原著：她的千手观音、分筋错骨手都是空手使的，
     * 而她同时又是使剑的人——所以是"收剑、出爪、还剑"，而不是一手剑一手爪。
     * 左手已有东西就作罢，这一招照旧用剑打（不硬抢玩家塞给她的东西）。
     */
    public static void sheathIfClaw(Mob mob, QixiaArtBook.ArtDef def) {
        if (def.arms().grip() != QixiaArms.Grip.BARE) {
            return;
        }
        if (!(mob instanceof QixiaCastEntity cast) || cast.role() != QixiaCastRole.MA_SANNIANG) {
            return;
        }
        ItemStack hand = mob.getMainHandItem();
        if (hand.isEmpty() || hand.getItem()!=wantedItem(mob) || !mob.getOffhandItem().isEmpty()) {
            return;
        }
        mob.setItemSlot(EquipmentSlot.OFFHAND, hand.copy());
        mob.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        mob.setDropChance(EquipmentSlot.OFFHAND, 0.0F);
        mob.getPersistentData().putLong(KEY_CLAW, mob.level().getGameTime() + CLAW_TICKS);
        NpcStance.update(mob);
    }

    /** 爪收完，剑回右手。 */
    public static void restoreIfSheathed(Mob mob) {
        long until = mob.getPersistentData().getLong(KEY_CLAW);
        if (until <= 0 || mob.level().getGameTime() < until) {
            return;
        }
        mob.getPersistentData().remove(KEY_CLAW);
        ItemStack off = mob.getOffhandItem();
        if (off.isEmpty() || !mob.getMainHandItem().isEmpty()) {
            return;
        }
        mob.setItemSlot(EquipmentSlot.MAINHAND, off.copy());
        mob.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        mob.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
    }

    // ------------------------------------------------------------------ 冷却

    /**
     * 这一式在这只 NPC 身上要等多久。
     *
     * <p>自己人折半、下限四十 tick，不然站桩发呆；妖物按原值——它们的血条与阶段机是调好的，
     * 技能只当"拌招"，不能抢了近战与阶段技的节奏。
     */
    public static int cooldownOf(Mob mob, QixiaArtBook.ArtDef def) {
        if (mob instanceof com.guoman.dimension.volumes.qixia.boss.HeartTigerEntity) {
            // 教主有自己一套阶段技，招谱里的魔功只当补充，间隔再放宽一倍
            return Math.max(120, def.cd() * 2);
        }
        if (mob instanceof QixiaFoeEntity) {
            return Math.max(60, def.cd());
        }
        return Math.max(40, def.cd() / 2);
    }

    // ------------------------------------------------------------------ 启动自检

    /**
     * 一行体检：人名 → 兵器 → 该段位下放得出的招数。
     *
     * <p>配错的典型症状是"招式 0 式"——兵器给错、或者段位卡在 tier 下面，
     * 启动日志里扫一眼就能发现，不用等进游戏看 NPC 站桩。
     */
    public static String audit() {
        QixiaArtBook.ensureLoaded();
        StringBuilder sb = new StringBuilder();
        for (QixiaIdentity id : QixiaIdentity.all()) {
            appendAudit(sb, new String[]{id.cn()}, gripOf(id.cn()).cn(), 7,
                    def -> def.arms().grip() == gripOf(id.cn()));
        }
        // v16.70：马三娘手上是木勺，只放空手掌法；紫云剑归莎丽本命
        appendAudit(sb, new String[]{"马三娘"}, "空手（木勺）", 5,
                def -> def.arms().grip() == QixiaArms.Grip.BARE);
        appendAudit(sb, new String[]{"莎丽"}, "紫云剑", 5,
                def -> def.arms().grip() == QixiaArms.Grip.SWORD
                        || def.arms().grip() == QixiaArms.Grip.SEVEN_SWORD);
        Map<String, Integer> others = new java.util.LinkedHashMap<>();
        others.put("黑小虎", 7);
        others.put("牛旋风", 6);
        others.put("猪无戒", 6);
        others.put("黑心虎", 8);
        others.put("逗逗", 5);
        others.forEach((name, lv) -> appendAudit(sb, new String[]{name}, gripOf(name).cn(), lv,
                def -> def.arms().grip() == gripOf(name)));
        return sb.toString();
    }

    private static void appendAudit(StringBuilder sb, String[] owners, String weaponCn, int lv,
                                    java.util.function.Predicate<QixiaArtBook.ArtDef> allow) {
        int usable = 0;
        for (String owner : owners) {
            for (QixiaArtBook.ArtDef def : QixiaArtBook.byOwner(owner)) {
                if (def.passive() || def.tier() > lv) {
                    continue;
                }
                if (!allow.test(def)) {
                    continue;
                }
                usable++;
            }
        }
        if (!sb.isEmpty()) {
            sb.append(" · ");
        }
        sb.append(String.join("/", owners)).append('→').append(weaponCn).append(' ').append(usable).append(" 式");
    }

    // ------------------------------------------------------------------ 起手段位

    /**
     * 起手段位。段位卡 tier，所以这一列等于"这人能放到第几重的招"。
     *
     * <p>七侠给 7：本门剑法到 t4、合璧技到 t6 全开，是"成名高手"该有的手感。
     * 杂兵给 2：只放得出最低两档，打起来仍然像群演。
     */
    public static int startingLevel(Mob mob) {
        if (mob instanceof QixiaHeroEntity) {
            return 7;
        }
        if (mob instanceof QixiaCastEntity cast) {
            return switch (cast.role()) {
                case MA_SANNIANG -> 5;
                case HEIHU_GUARD -> 5;
                case MO_JIAO_XIAOBING -> 2;
                case DA_BEN_GANNIAN, ZI_TU_SHINV -> 2;
            };
        }
        if (mob instanceof QixiaFoeEntity foe) {
            return switch (foe.variant()) {
                case LOU_LUO -> 2;
                case YING_WEI -> 3;
                case ZHU_WUJIE -> 6;
                case NIU_XUANFENG -> 6;
                case HEI_XIAOHU -> 7;
                case JU_MANG -> 5;
                case QI_CAI_ZHU -> 4;
                case MO_JIAO_NV, MO_JIAO_JIN, MO_JIAO_MU, MO_JIAO_SHUI, MO_JIAO_HUO, MO_JIAO_TU -> 2;
                case ZHENG_PAI_BING -> 3;
                case GONG_SHOU, LEI_SHOU, YI_SHI, CHI_HOU -> 2;
            };
        }
        if (mob instanceof com.guoman.dimension.volumes.qixia.boss.HeartTigerEntity) {
            return 8;
        }
        if (mob instanceof QixiaElder) {
            return 5;
        }
        return 1;
    }
}

