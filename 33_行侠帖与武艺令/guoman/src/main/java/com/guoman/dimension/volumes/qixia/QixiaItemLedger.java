package com.guoman.dimension.volumes.qixia;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Runtime hints and the dedicated-server inventory report use one set of descriptions.
 * Existing dynamic descriptions for forged parts, books, wine vessels etc. stay authoritative. */
@EventBusSubscriber(modid="guoman")
public final class QixiaItemLedger {
    private QixiaItemLedger() {}
    record Note(String action,String feedback,String change,String limit,boolean hint) {}
    private static Note keep(String a,String fx,String limit) {
        return new Note(a,fx,"保留原功能",limit,false);
    }
    private static Note tip(String a,String fx,String limit) {
        return new Note(a,fx,"补用途说明",limit,true);
    }
    private static Note add(String a,String fx,String limit) {
        return new Note(a,fx,"补交互、反馈、配方和说明",limit,true);
    }

    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent event) {
        var id=BuiltInRegistries.ITEM.getKey(event.getItemStack().getItem());
        if(id==null || !id.getNamespace().equals("guoman"))return;
        var n=lookup(id.getPath());
        if(n==null || !n.hint) return;
        event.getToolTip().add(Component.literal(n.action).withStyle(ChatFormatting.AQUA));
        event.getToolTip().add(Component.literal(n.limit).withStyle(ChatFormatting.GRAY));
        String craft=recipe(id.getPath());
        if(!craft.isEmpty())event.getToolTip().add(Component.literal(craft).withStyle(ChatFormatting.DARK_AQUA));
    }

    static String recipe(String path) {
        return switch(path) {
            case "qixia_ambush_relic" -> "也可花 1 件合成灵溪玉璧";
            case "qixia_dada_qin" -> "制琴 · 线×3、海晶碎片×2、竹板×3";
            case "qixia_bajiao_shan" -> "制扇 · 纸×4、竹子×2、黄色染料、线";
            case "qixia_lingxi_yubi" -> "寻侠用具 · 伏击战利品、紫水晶碎片×2、海晶砂粒×2";
            case "qixia_zhaohunyin_jieyao" -> "调药 · 玻璃瓶、蜜脾、蒲公英、发光浆果";
            case "qixia_liuxing_chui" -> "制锤 · 铁锭×4、铁粒×2、锁链";
            case "qixia_silk_parasol" -> "制伞 · 粉红色羊毛×3、竹子×2、线×2";
            case "qixia_zhu_jian" -> "制剑 · 竹子×2、木棍、线";
            default -> "";
        };
    }

    static Note lookup(String path) {
        if (path.equals("bai_mao_sword")) return tip("白猫随身佩剑，可施展通用剑法","单手剑招","铁剑耐久，无法发动七剑合璧");
        if (!path.startsWith("qixia_"))return null;
        String key=path.substring(6);
        if(key.startsWith("egg_"))return keep("对地使用生成对应生物","实体出现","遵循刷怪蛋规则");
        if(key.startsWith("raiment_"))return keep("穿戴侠装获得护甲与对应属性","装备外观与属性栏","胸甲位");
        if(key.startsWith("token_"))return keep(key.endsWith("_xinyin")?"收录剑魂心印，集七枚开启山门":"收集并登记角色信物",
                "信物图鉴进度","任务与收集物，不额外消耗");
        if(key.equals("wuyi_ling"))return keep("右键配招，向师父请教","背包令位、七格配招","主动与心法共用七格");
        if(key.startsWith("part_"))return keep("装入锻造台，四件齐备后合剑","锻造进度","材质由单件组件记录");
        if(key.startsWith("mark_"))return keep("用铭剑台将铭文刻入兵器","剑铭和战斗效果","服从可刻条件");
        if(key.startsWith("vat_"))return tip("放在蒸馏出液口前接酒","缸内液面与容量","容量随酒缸材质变化");
        if(key.endsWith("_altar"))return tip("摆放对应的七剑剑台","剑台立体模型","装饰陈设，按放置方向朝向");
        if(key.startsWith("benlei_staff"))return new Note("双手握棍，按攻击键连续出招","棍势与雷光","补有效命中磨损和说明","近战命中损耗 1 点耐久",true);
        if(key.startsWith("wine_gourd"))return new Note("对酒缸接酒或倒回，满器右键饮用","按酒种和精酿级数生效","喝完或倒回均保留葫芦材质和改名","每口 750 mB，材质决定 1 至 7 份容量",false);
        if(key.equals("wine_bottle") || key.equals("wine_bowl"))return new Note("盛装酒液，满器右键饮用","按酒种和精酿级数生效","装酒和清空保留改名",key.equals("wine_bowl")?"每份 500 mB，基础时长 ×1.0":"每份 750 mB，基础时长 ×1.4",false);
        if(key.startsWith("wine_"))return switch(key.substring(5)){
            case "shaodaozi" -> keep("饮用增加力量","力量状态","积累醉意");
            case "nverhong" -> keep("饮用缓慢恢复生命","生命恢复状态","积累醉意");
            case "zhuyeqing" -> keep("饮用抵抗伤害","抗性提升","积累醉意");
            case "guihuayun" -> keep("饮用抗火并充饥","抗火与饱和","积累醉意");
            case "qingmei" -> keep("饮用提升移速","迅捷状态","积累醉意");
            case "xuepo" -> keep("饮用夜视、潜水","夜视和水下呼吸","积累醉意");
            case "zuixian" -> keep("饮用强化攻防","力量与伤害吸收","醉意较重");
            case "zhuojiu" -> keep("饮用浊酒","饥饿状态","失败酒，醉意较重");
            default -> null;
        };
        if (key.contains("_sword")) {
            if(key.equals("shexing_sword"))return tip("太刀连击，可施展通用剑法","蛇形剑影","不替代指定七剑的要求");
            boolean grade=key.contains("_sword_");
            return new Note(grade?"按攻击键连击，品级影响剑技":"本命剑，按攻击键连击，技能键蓄力",
                    "对应剑色的挥击与碰撞","补有效命中磨损","普通近战命中减 1 耐久，术法不额外扣除",false);
        }
        return switch(key) {
            case "bajiao_shan" -> add("右键扇风退敌，同时扑灭身上的火","金叶风弧、风声","前方 5 格内至多 6 敌，冷却 2.5 秒");
            case "lingxi_yubi" -> new Note("右键寻侠，潜行按住右键静坐调息","玉光入怀，回气并解除虚弱和缓慢","新增盘坐与调息","寻侠限已加载的48格内，调息3秒，移动或受伤中断",true);
            case "water_fire_staff" -> new Note("双手长兵连击，潜行以棍点机关","水火交汇引动雷光","快活林悟棍，陵园开锁","带酒葫芦会触动机关",true);
            case "left_manual" -> new Note("主手读谱，副手执紫云剑","剑冢认谱，山中悟出反手剑","断臂山修习","向莎丽请教后，在七侠次元使用",true);
            case "huanhuan_jade" -> new Note("持竹子拜访达达，寻回失玉后领取","蓝玉护身，副手佩戴恢复气血","新增个人寻玉委托","七侠次元生效，每人首次完成可领",true);
            case "zhaohunyin_jieyao" -> add("右键解除中毒、凋零、失明、黑暗与反胃","青碧灵光、服药声","无症状不消耗，冷却 2 秒，不消丹毒");
            case "liuxing_chui" -> new Note("双锤回旋，沿用史诗战斗重武器招式","金索甩出，回锤震响","补攻速、伤害、耐久、击退、配方与说明","近战命中损耗 1 点耐久，可配合鞭法",true);
            case "zhu_jian" -> new Note("单手连击，轻便的木质练功剑","竹青剑光","补配方和用途说明","按木剑耐久消耗",true);
            case "silk_parasol" -> new Note("右键飞掷，潜行右键开伞格挡或飘落","旋伞、紫电、金色反击","新增实体与招架、掉落、伞坊实战","落地可捡，格挡时正面拦截",false);
            case "dada_qin" -> new Note("持琴按 Z 自由弹奏，右键攻敌，潜行抚琴护脉","竹叶翠环与琴弦音","新增古琴、配方、八音与演奏姿态","八音各 3 真气，攻距 7 格，护脉 5 格",false);
            case "xuanfeng_axe" -> tip("史诗战斗斧技 · 近身破势","斧刃落击，崩石扬尘","斧刃耐久 640");
            case "mo_dao" -> tip("主手挥刀，近身劈斩","暗色刀光","按兵器耐久消耗");
            case "foe_bow" -> tip("按住右键开弓，松手射箭","弓弦声与箭矢","需要可用箭矢");
            case "thunder_bomb" -> tip("右键抛出霹雳雷","投射和命中反馈","每次一枚，冷却 1 秒");
            case "fei_dao" -> tip("左键短刃近砍，右键掷刀","飞刀与破空声","投掷消耗一把，冷却 0.5 秒");
            case "medic_pouch" -> new Note("右键恢复生命，清除中毒与凋零","疗伤灵光与再生","修正主副手破损提示并补说明","耗 1 耐久，冷却 10 秒",true);
            case "ambush_relic" -> tip("收集后兑换缺失的信物","图鉴登记","用 /qixia codex missing 查看缺件");
            case "forge_hammer" -> new Note("对锻造台右键锤打、合剑","锻造台敲击和进度","补成功磨损和说明","有效锤击耗 1 耐久，空炉或失败不耗",true);
            case "qu" -> tip("与粮食一起投入酒坊","发酵进度","酿造材料，不能直接饮用");
            case "maid_cake" -> tip("右键马三娘或魔教小兵结伴，对地可召侍从","空手右键打开车万女仆面板","对合适的角色使用");
            case "altar" -> tip("放置后右键祭坛","祭坛交互界面","遵循祭坛原有条件");
            case "arena_core" -> tip("放置后空手右键开启擂台","擂台挑战反馈","遵循挑战判定与胜负记录");
            case "brew_keg" -> tip("投入粮食、酒曲等原料酿酒","发酵与出酒","空手操作酒坊");
            case "inscribe_table" -> tip("放置铭剑台，为兵器刻铭","铭剑台反馈","需留出多格空间");
            case "forge" -> keep("锻造和装配兵器","锤击、进度及结构提示","按锻造台检查条件操作");
            case "alchemy_furnace" -> keep("配料、控火炼丹","炉火与炼丹进度","按丹炉结构和配方操作");
            case "still" -> keep("蒸馏塔出液口","结构检查和出液","需组成蒸馏塔");
            case "still_kit" -> keep("量地并搭建蒸馏塔","投影和材料检查","需材料和可用空间");
            case "training_dummy" -> tip("对地放置木桩，试招检验伤害","受击和伤害反馈","留出立桩空间");
            case "wheel" -> keep("选择或查看侠客身份与阵营","身份界面","重选需要洗心丹");
            case "map" -> keep("展开山河图","地图界面","沿用原地图功能");
            case "mirror" -> keep("开启通往七侠次元的门","门扉与投影","受维度和场地限制");
            case "guide_book" -> keep("翻阅七侠行纪","书页","阅读道具");
            case "bestiary" -> keep("查看图鉴，潜行观察生物","图鉴与收录进度","沿用图鉴解锁条件");
            case "challenge" -> keep("持帖向七侠试剑，空中右键查进度","试剑簿与挑战","需合适的挑战对象");
            case "yulin_whistle" -> keep("吹笛召玉麒麟","坐骑出现","按原次元条件召唤");
            case "yujian_scroll" -> keep("持心诀向虹猫求教","学习提示","拜师道具");
            case "yujian_talisman" -> keep("右键起剑或收剑","飞行与收剑","需学御剑");
            case "incite_token" -> keep("创造模式对战调试","点名和交战反馈","仅创造，切换模式、离线或离开次元撤令");
            case "zhenqi_dan" -> keep("服用提高真气上限","真气变化提示","积累丹毒");
            case "huiqi_dan" -> keep("服用持续补充真气","回气提示","积累丹毒");
            case "ximai_dan" -> keep("服用清除部分丹毒","丹毒变化提示","不同于普通解毒");
            case "xixin_dan" -> keep("潜行右键重置身份","重置提示","影响阵营和章节");
            case "wudao_stone" -> keep("潜行右键精进已学招式","提升熟练度","需先佩令选招");
            default -> null;
        };
    }
}
