package com.guoman.dimension.client.rig;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 骨骼动作配方表（v12 起八套，v19 加女仆包两套共十套）：高矮胖瘦在这里定，动作名对应 Blockbench 里作者起的名字。
 *
 * <p>targetHeight = 0 表示"贴着碰撞箱长"，适合猪无戒、巨蟒这些直接量产的敌人；
 * 玉麒麟写成 2.5 是因为它的碰撞箱只有 1.9 高，照碰撞箱缩会把它缩成小马驹。
 */
public final class RigProfiles {

    private static final Map<String, RigProfile> ALL = new LinkedHashMap<>();

    static {
        // 白猫：引路的老剑客。站着、走、点了头就抱拳；没有挨打和倒地（他不下场）
        for (String id:List.of("bai_mao","dada","zhu_wujie","mo_jiao_jin","mo_jiao_nv","gong_shou")) {
            float height=switch(id){
                case "bai_mao"->1.95f; case "dada"->1.65f; case "zhu_wujie"->1.60f;
                case "mo_jiao_nv"->1.68f;case "gong_shou"->1.78f;default->1.75f;
            };
            put(new RigProfile(id,height,"idle","walk","run","attack","hurt",null,"salute",
                List.of("look","salute","face_smile","face_angry","face_blink","face_proud","face_surprise","face_stern","face_sly")));
        }
        put(new RigProfile("hei_xiaohu", 2.00F, "idle", "walk", null,
                "palm_strike", "hit_recoil", "death", "fury"));
        put(new RigProfile("hei_xinhu", 2.50F, "idle", "walk", null,
                "attack", null, null, null));
        
        put(new RigProfile("niu_xuanfeng", 3.10F, "idle", "walk", null,
                "attack", null, null, "low_health_fury"));
        // 巨蟒按设定卡拉到 8 格身长：模型 47 单位高、全展 115 单位长，
        // 3.26/47 的缩放正好让身长落在 8.08 格（原来 2.30 只有 5.5 格，看着像条小蛇）
        put(new RigProfile("ju_mang", 3.26F, "idle", "walk", null,
                "attack", "hurt", "death", "tongue_flick"));
        put(new RigProfile("qi_cai_zhu", 1.40F, "idle", "walk", null,
                "attack", null, "death", "expression"));
        put(new RigProfile("qi_lin", 2.30F, "idle", "walk", "run",
                null, null, null, "joyful"));
        // v19：车万女仆模型包转进来的两套（TLM geo -> guoman_rig，见 tools/tlm_geo2rig.py）
        // 动画名保留作者原样，"swing:sword" 里的冒号在 clip 名里是合法字符
        put(new RigProfile("mo_jiao_xiaobing", 1.85F, "idle", "walk", null,
                "swing:sword", "attacked", null, "swing_hand"));
        // 目标高 2.15：47.6 单位里顶上 12 单位是兔耳，按住 1.72 算会让身体只剩 1.26 格
        put(new RigProfile("zi_tu_shi_nv", 2.15F, "idle", "walk", null,
                "swing:sword", "attacked", "death", "salute"));
        // 大奔干娘：19 个 cube 撑出来的市井老太太（93 元素 / 107 骨头 / 21 段动画），
        // 特殊位给 serve_wine（端酒），站着招呼用 beckon
        put(new RigProfile("da_ben_ganniang", 1.90F, "idle", "walk", null,
                "attack", "hurt", null, "serve_wine"));
        // 阶段 04 的独立造型。身高包含帽顶、耳尖和头饰，沿用既有实体 ID 和碰撞箱。
        for (String id : List.of("lantu","doudou","ma_sanniang")) {
            float height = switch (id) {
                case "lantu" -> 2.00F;
                case "doudou" -> 1.60F;
                default -> 1.70F;
            };
            put(new RigProfile(id, height, "idle", "walk", "run",
                    "attack","hurt",null,"salute",switch(id) {
                        case "doudou" -> List.of("scratch","medicine","cower","face_nervous","face_surprise","face_proud","look","salute");
                        case "lantu" -> List.of("strings","protect","gentle","face_wink","face_smile","face_stern","look","salute");
                        default -> List.of("flute","fan","feint","face_sly","face_smile","face_angry","look","salute");
                    }));
        }
        put(new RigProfile("heihu_guard", 2.00F, "idle", "walk", null,
                "palm_strike", "hit_recoil", "death", "fury"));
        // v16.50：GPT 版那几副一直没进项目的精细骨骼（169/86/188/82/49 元素那批）。
        // 表情段全收进 emotes，站着的时候自己抽一段放
        put(new RigProfile("hongmao", 1.75F, "idle", "walk", null,
                "attack", null, null, "combat_ready",
                List.of("face_angry", "face_cheerful", "face_sinister", "face_stern",
                        "face_shocked", "face_tired", "face_tearful", "face_smug",
                        "face_awkward", "face_warm_smile",
                        "cross_guard", "present_sword", "welcome_wave", "cast_spell")));
        put(new RigProfile("daben", 1.90F, "idle_shoulder", "walk", null,
                "attack_thunder_cut", "hurt_exhausted", null, "call_the_thunder",
                List.of("face_goofy", "face_smug", "face_tender", "face_stunned",
                        "face_fierce", "face_cheer", "face_deadpan", "face_tears",
                        "gourd_toast", "proud_belly_laugh", "sheepish_scratch", "listening")));
        // 跳跳：瘦，背人姿势由 RigState 在 isVehicle 时整段占住
        put(new RigProfile("tiaotiao", 1.85F, "idle", "walk", null,
                "attack", null, null, "cast",
                List.of("expression_stern", "expression_angry", "expression_cheerful",
                        "expression_sinister", "expression_shocked", "expression_tired",
                        "expression_tears", "expression_smug", "expression_awkward",
                        "expression_gentle", "wave", "ready", "guard")));
        put(new RigProfile("shali", 1.65F, "idle", "walk", null,
                "attack", null, null, "cast",
                List.of("expression_stern", "expression_angry", "expression_cheerful",
                        "expression_sinister", "expression_shocked", "expression_tired",
                        "expression_tears", "expression_smug", "expression_awkward",
                        "expression_gentle", "wave", "ready", "guard")));
        // 通用反派基础：魔教杂兵、护法全借这一副，压暗换色当不同职位
        put(new RigProfile("fan_pai_base", 1.85F, "idle", "walk", null,
                "attack", null, null, "cast",
                List.of("present_blade", "ready", "block", "beckon", "work")));
        // 魔教小兵本体（49 元素 / 4 段）：只有站走打挨，没有倒地，死了就直接倒
        put(new RigProfile("mo_jiao_bing", 1.75F, "idle", "walk", null,
                "attack", "hurt", null, null));
    }

    private RigProfiles() {
    }

    private static void put(RigProfile profile) {
        ALL.put(profile.rig(), profile);
    }

    public static RigProfile of(String rig) {
        return ALL.get(rig);
    }

    public static String texture(String rig) {
        return "textures/entity/qixia/" + rig + ".png";
    }
}
