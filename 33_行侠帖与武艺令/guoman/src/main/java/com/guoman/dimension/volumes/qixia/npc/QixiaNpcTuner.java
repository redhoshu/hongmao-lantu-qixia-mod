package com.guoman.dimension.volumes.qixia.npc;

import com.guoman.dimension.GuomanMod;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * 离间令的"调参"副业：把一只 NPC 的数值摊在聊天栏里，逐项加减。
 *
 * <p>为什么挂在离间令上而不是新做一件"调试棒"：这东西本来就是魔教的法器，
 * 挑拨谁、让谁长大、让谁软脚，是一路的。玩家手里多一件只在创造模式能挥的令，
 * 比多一件谁也不认识的道具干净。
 *
 * <p>为什么用聊天栏 + 可点击文字，不做 GUI：这套数值全是小数级的加减
 * （段位 ±1、真气 ±10、属性 ±10%），做成界面要一套 MenuType + Screen + 同步包，
 * 而聊天栏一行带一个 {@code RUN_COMMAND} 就能点，改完立刻重开面板看到新值。
 * 单机开创造的人一定开着作弊，联机创造服的人一定是管理——两种情况下
 * {@code /qixia npc tune} 都跑得动。
 *
 * <p>修正值存在实体自己的 {@code persistentData} 里，不是只在内存里加一层：
 * 区块卸载再回来、退出重进，加减过的气血攻击都还在。数值按千分比存整数
 * （{@code 120} = +12%），避免浮点在存档里越算越歪。
 */
public final class QixiaNpcTuner {

    /** 三项属性修正的存档键。 */
    private static final String KEY_HP = "guoman:tune_hp";
    private static final String KEY_ATK = "guoman:tune_atk";
    private static final String KEY_SPD = "guoman:tune_spd";
    /** 已灌进属性的那组千分比的指纹，避免每 tick 重算一遍属性。 */
    private static final String KEY_APPLIED = "guoman:tune_applied";

    /** 千分比下限 / 上限。上限 3.0 倍是给"做 Boss 测试"留的口子。 */
    private static final int MIN_PERMILLE = -800;
    private static final int MAX_PERMILLE = 3000;
    /** 面板上一档是 10（=10%），存进存档按千分比，1 个点换 10 个千分比。 */
    private static final int PERMILLE_PER_POINT = 10;

    private static final ResourceLocation HP_ID = id("npc_tune_hp");
    private static final ResourceLocation ATK_ID = id("npc_tune_atk");
    private static final ResourceLocation SPD_ID = id("npc_tune_spd");

    private QixiaNpcTuner() {
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, path);
    }

    // ------------------------------------------------------------------ 面板

    /** 把一只 NPC 的现状摊成几行，每行后面挂 ±按钮。 */
    public static void openPanel(ServerPlayer player, Mob mob) {
        if (player == null || mob == null) {
            return;
        }
        String uuid = mob.getUUID().toString();
        player.sendSystemMessage(Component.literal("── 调参 · " + mob.getName().getString()
                + " ──").withStyle(ChatFormatting.GOLD));

        int lv = QixiaNpcCultivation.level(mob);
        player.sendSystemMessage(row("段位", lv + " / " + QixiaNpcCultivation.MAX_LEVEL,
                uuid, "lv", "1"));

        player.sendSystemMessage(row("真气", String.format("%.0f / %.0f",
                        QixiaNpcCultivation.qi(mob), QixiaNpcCultivation.maxQi(mob)),
                uuid, "qi", "10"));

        player.sendSystemMessage(row("气血", percent(mob, KEY_HP), uuid, "hp", "10"));
        player.sendSystemMessage(row("攻击", percent(mob, KEY_ATK), uuid, "atk", "10"));
        player.sendSystemMessage(row("脚力", percent(mob, KEY_SPD), uuid, "spd", "10"));

        player.sendSystemMessage(Component.literal("")
                .append(button("[回满血]", "/qixia npc tune " + uuid + " heal 0", ChatFormatting.RED))
                .append(Component.literal(" "))
                .append(button("[满真气]", "/qixia npc tune " + uuid + " qi 999", ChatFormatting.AQUA))
                .append(Component.literal(" "))
                .append(button("[清掉属性加成]", "/qixia npc tune " + uuid + " clear 0", ChatFormatting.GRAY)));

        player.sendSystemMessage(Component.literal("左键仍是挑拨；这一段只在创造模式认人。")
                .withStyle(ChatFormatting.DARK_GRAY));
    }

    /** 一行：名字 + 现值 + 两个按钮。 */
    private static Component row(String label, String value, String uuid, String key, String step) {
        return Component.literal(String.format("%-4s %-12s", label, value))
                .withStyle(ChatFormatting.GRAY)
                .append(button("[-]", "/qixia npc tune " + uuid + " " + key + " -" + step,
                        ChatFormatting.DARK_RED))
                .append(Component.literal(" "))
                .append(button("[+]", "/qixia npc tune " + uuid + " " + key + " " + step,
                        ChatFormatting.DARK_GREEN));
    }

    private static Component button(String label, String command, ChatFormatting color) {
        return Component.literal(label).withStyle(style -> style
                .withColor(color)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command)));
    }

    private static String percent(Mob mob, String key) {
        int permille = mob.getPersistentData().getInt(key);
        if (permille == 0) {
            return "±0%";
        }
        return String.format("%s%d%%", permille > 0 ? "+" : "", permille / 10);
    }

    // ------------------------------------------------------------------ 改动

    /**
     * 改一项。
     *
     * @param key   {@code lv / qi / hp / atk / spd / heal / clear}
     * @param delta 加减量；{@code qi} 传 999 表示灌满，{@code heal} 与 {@code clear} 不看这个数
     * @return 给玩家的一句话（成功或为什么没成）
     */
    public static String tune(Mob mob, String key, int delta) {
        if (mob == null) {
            return "没有这只 NPC。";
        }
        switch (key) {
            case "lv" -> {
                int next = QixiaNpcCultivation.level(mob) + delta;
                QixiaNpcCultivation.setLevel(mob, next);
                return "段位 → " + QixiaNpcCultivation.level(mob);
            }
            case "qi" -> {
                double max = QixiaNpcCultivation.maxQi(mob);
                double next = delta >= 999 ? max : QixiaNpcCultivation.qi(mob) + delta;
                QixiaNpcCultivation.setQi(mob, next);
                return String.format("真气 → %.0f / %.0f", QixiaNpcCultivation.qi(mob), max);
            }
            case "hp", "atk", "spd" -> {
                String tag = "hp".equals(key) ? KEY_HP : "atk".equals(key) ? KEY_ATK : KEY_SPD;
                int current = mob.getPersistentData().getInt(tag);
                int next = Math.max(MIN_PERMILLE, Math.min(MAX_PERMILLE,
                        current + delta * PERMILLE_PER_POINT));
                mob.getPersistentData().putInt(tag, next);
                apply(mob);
                return labelOf(key) + " → " + percent(mob, tag);
            }
            case "heal" -> {
                mob.setHealth(mob.getMaxHealth());
                return "气血回满。";
            }
            case "clear" -> {
                mob.getPersistentData().remove(KEY_HP);
                mob.getPersistentData().remove(KEY_ATK);
                mob.getPersistentData().remove(KEY_SPD);
                apply(mob);
                return "属性加成已清空。";
            }
            default -> {
                return "没有这一项：" + key;
            }
        }
    }

    private static String labelOf(String key) {
        return switch (key) {
            case "hp" -> "气血";
            case "atk" -> "攻击";
            default -> "脚力";
        };
    }

    /**
     * 把三项修正按存档里的千分比重新灌进属性。
     *
     * <p>每次先 removeModifier 再按需 add：同一只 NPC 反复点 + 号时，
     * {@code addOrUpdateTransientModifier} 也成，但先删后加能顺手把"清成 0"这种情况收干净，
     * 不然会留一个 amount=0 的空修正挂在属性上。
     */
    public static void apply(Mob mob) {
        if (mob == null || mob.level().isClientSide) {
            return;
        }
        set(mob, Attributes.MAX_HEALTH, HP_ID, mob.getPersistentData().getInt(KEY_HP));
        set(mob, Attributes.ATTACK_DAMAGE, ATK_ID, mob.getPersistentData().getInt(KEY_ATK));
        set(mob, net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED,
                SPD_ID, mob.getPersistentData().getInt(KEY_SPD));
        mob.getPersistentData().putInt(KEY_APPLIED, stamp(mob));
        // 削了气血上限之后，当前血量可能高于新上限，不夹一下会显示成 40/20
        if (mob.getHealth() > mob.getMaxHealth()) {
            mob.setHealth(mob.getMaxHealth());
        }
    }

    /** 当前这组千分比的指纹：三数一混，值一变指纹就变。 */
    private static int stamp(Mob mob) {
        var data = mob.getPersistentData();
        return data.getInt(KEY_HP) * 31 + data.getInt(KEY_ATK) * 17 + data.getInt(KEY_SPD) * 7 + 1;
    }

    private static void set(Mob mob, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute,
                            ResourceLocation id, int permille) {
        AttributeInstance instance = mob.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        instance.removeModifier(id);
        if (permille != 0) {
            instance.addTransientModifier(new AttributeModifier(
                    id, permille / 1000.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    /** 实体刚进世界时把存档里的修正补上（区块卸载再回来不会丢）。 */
    public static void ensure(Mob mob) {
        if (mob == null || mob.level().isClientSide) {
            return;
        }
        var data = mob.getPersistentData();
        if (!data.contains(KEY_HP) && !data.contains(KEY_ATK) && !data.contains(KEY_SPD)) {
            return;
        }
        if (data.getInt(KEY_APPLIED) != stamp(mob)) {
            apply(mob);
        }
    }

    /** 按 UUID 找人：面板里点的按钮只带 UUID，不带实体引用。 */
    public static Mob find(ServerPlayer player, String rawUuid) {
        if (player == null) {
            return null;
        }
        try {
            java.util.UUID uuid = java.util.UUID.fromString(rawUuid);
            ServerLevel level = player.serverLevel();
            if (level.getEntity(uuid) instanceof Mob mob) {
                return mob;
            }
            // 跨维度兜底：玩家在别处点了按钮时，按全服找一遍
            for (ServerLevel other : player.server.getAllLevels()) {
                if (other.getEntity(uuid) instanceof Mob mob) {
                    return mob;
                }
            }
        } catch (IllegalArgumentException ignored) {
            // 手改档 / 旧按钮：UUID 坏了就当找不到
        }
        return null;
    }
}
