package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.framework.registry.GuomanRegistries;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.List;

/**
 * 七侠行纪（v11）：一本能翻的书。
 *
 * <p>不写教程腔。"打开界面，点击按钮"这种话没人爱看；写的是走这一趟会遇到什么、
 * 哪一步容易卡住、卡住了该去哪儿。全书二十七页，左一页右一页地翻。
 */
public final class QixiaGuide {

    private QixiaGuide() {
    }

    /** 一页：小标题 + 若干行。行不折行，宽了会自动按字数断。 */
    public record Page(String head, List<String> lines) {
    }

    public static final List<Page> PAGES = List.of(

            new Page("开卷", List.of(
                    "这一卷里有两条路：一条在七侠的山里，一条在果宝的械城里。",
                    "两条路各走各的，道具不互通，但都从同一道裂缝进去。",
                    "先在山里站住脚，再谈械城。山里教你的东西更基础。")),

            new Page("进门", List.of(
                    "找一块平地，手上攒够次元碎片，对着地面用。裂缝撑开，站进去等一会儿。",
                    "裂缝上方要有空。压在石头底下，它撑不开。",
                    "第一次进去，身上什么都没有。这是正常的——山里不认空手的人，但它会给把素剑。")),

            new Page("认门", List.of(
                    "山里七位，各守一处。走进去会看见碑，碑上刻着名字、剑、属性和一句心法。",
                    "站着别动，看碑。看完再决定拜哪一位。",
                    "拜了就不能随便换。心印刻上去，是要还的。")),

            new Page("试剑", List.of(
                    "试剑簿记着你跟谁打过、赢过几场。空手翻不开，得站在碑前。",
                    "请教一剑是单挑：赢了给信物，输了不掉东西，只掉面子。",
                    "求艺是问路：问对了，她告诉你下一步去哪儿；问错了，她让你再想想。")),

            new Page("打铁", List.of(
                    "锻造台要四件料：刃、格、柄、穗。四件都从山里捡，捡不全就打不出好东西。",
                    "料决定三样：伤害、耐久、出手快慢。穗管的是别的东西——自己试。",
                    "三锤落定，剑认你。白给的那把素剑不算，那不算你打的。")),

            new Page("刻铭", List.of(
                    "剑脊上能刻字，最多五道，每道三级。字不是附魔，附魔是给货加属性；刻铭是给你的剑认字。",
                    "铭剑台左边放剑，右边放刻石。几块石就是几级——三块到顶。",
                    "刻上去容易，磨下来难：磨平不退石，字也不会回来。想清楚再落刀。")),

            new Page("附魔", List.of(
                    "七把剑、七件侠装、果宝四件套，都进得了附魔台；锋利、耐久、保护那一套照旧管用。",
                    "台上还会摇出十道本命铭。剑上七道，一门剑一道：长虹的火、冰魄的冻、紫云的紫气、"
                            + "雨花的瓣、奔雷的走雷、青光的掠影、旋风的卷叶。一把剑只认一道，多了一道会顶掉另一道。",
                    "甲上三道：侠骨（血少了才绷起来）、护体真气（先用内力顶，顶不住才掉血）、"
                            + "果汁回流（打倒的东西榨成汁回充果宝甲）。前两道互斥；果汁回流只认果宝甲。",
                    "刻铭和附魔是两笔账：剑脊上的字照刻，台上附的魔照附，互不顶。")),

            new Page("台上", List.of(
                    "附魔台只认两件事：这东西本身值不值得附（七剑十五、侠装十二），和这道铭认不认它。",
                    "书架铺满十五个才有三十级。剑铭三十级能摇到三级；甲铭书架不够只到二级。",
                    "剑铭也能抄成书：拿本书去附，再把书按到剑上。抄错了别硬按，铁砧会越修越贵。",
                    "已经附上的铭，tooltip 末尾会单起一段「本命剑铭」，写清它到底干什么，"
                            + "不必记——刀砍下去自然会知道。")),

            new Page("酿酒", List.of(
                    "酒坛三口：粮、曲、味。粮和曲缺一不可，味随便，味决定出什么酒。",
                    "盖上就等，六十秒。人可以走开，坛子自己发。回来起酒，一次三杯。",
                    "八个味八种酒。配不上味的，出来是浊酒——能喝，别多喝。")),

            new Page("酒与醉", List.of(
                    "酒给的是短的力气：二十秒到半分钟，过后就没了。",
                    "凉的、烈的、甜的，各有各的用处。雪魄下矿，烧刀子打架，桂花酿赶路。",
                    "三杯上头。上头不是好事：眼前两片天，脚下拌蒜。坐一会儿就好。")),

            new Page("招式", List.of(
                    "手持武艺令右键师父请教，右键空处可配招。在背包佩令，七格可混配招式与心法。",
                    "招式吃内力。内力见底，招式使不出来，只能拿剑砍。",
                    "每放一次涨一分熟练。熟练五档：初学、初通、娴熟、精纯、圆满，",
                    "每档伤害多 8%，冷却同时按熟练线性削短，圆满那一档没有间隔。",
                    "别把内力一次掏空。留一口气，退得回来。")),

            new Page("械城", List.of(
                    "果宝那边是另一套：果汁、机甲、合体阵。果汁是血，也是子弹。",
                    "一台机甲要有圣果令、零件、果核，还有同类果实。凑齐了才组得起来。",
                    "破损的机甲修不好就别硬开，开出去是给对面送。")),

            new Page("合体", List.of(
                    "合体阵要七台，阵底下 5×5 铺平，缺一块就散。",
                    "全员确认，读条，倒计时。中途下机、掉能量、超员，都会散。",
                    "七色莲珠各一颗是门槛，只验不收。凑不齐，阵不认。")),

            new Page("妖物", List.of(
                    "猪无戒抡钉耙，力气大、转身慢，绕到背后砍。",
                    "牛旋风抱柱劈，沉肩那一下往侧面闪；残血暴怒别硬顶。",
                    "黑小虎一掌带抓，手上起风就退半步；黑心虎三阶段，血月下脚下会裂。",
                    "巨蟒身长八丈，两门绝招：尾巴昂起来半息就是「巨尾拍击」，"
                            + "五格内一扫，越近越疼，人被掀飞还带一层缓慢；身子盘紧、吐信是要「巨尾缠绕」，"
                            + "被卷住就几乎动不了，每秒被勒一下。挣开两条路：连打它十几点血，或撑够五息被甩出去。",
                    "七彩蜘蛛成群，先踩小的。")),

            new Page("御剑", List.of(
                    "御剑不是七剑里的招，是虹猫自己练出来的。想学，得当面求他。",
                    "一张纸、两枚金锭、点青金石、一根羽毛，能抄一份「御剑心诀」。",
                    "拿着心诀对虹猫右键，东西留下，人学会。他会给你一枚御剑符。",
                    "学会后按「御剑」键（默认 J）起剑，再按一次收剑；不耗真气、不必握剑，创造模式免学。")),

            new Page("丹道", List.of(
                    "丹炉是摆在地上的，越用越老：赤铜、斑铜、青铜、玄铜，四品，颜色一路变深。",
                    "三炉升二品，六炉升三品，十炉升四品。品越高火候越短，到了三品还会多出一颗。",
                    "料一味一味丢进去，凑齐了自己起火。空手一按：有丹取丹，没丹看炉况。",
                    "真气丹扩丹田，每颗五点，没有上限；回气丹五息回满，不吃饱食。")),

            new Page("吃气", List.of(
                    "真气不是白来的：自然回气要耗谷气，饱食掉到六格以下，一点不回。",
                    "所以打久了要吃东西——这和刀剑耐久是两笔账。",
                    "回气丹补的是「现在」，真气丹补的是「以后」。前者救急，后者攒家底。")),

            new Page("敌我", List.of(
                    "谁打谁不是写死的，是一张表：七侠、魔教、妖兽，各在一边。",
                    "表能改。存档里丢一份数据包，写着谁是哪边、谁跟谁结仇，/reload 就生效。",
                    "/qixia faction 能看到眼下这张表长什么样。",
                    "黑心虎坐镇黑虎崖。出发前备好丹药，留足真气。")),

            new Page("伞坊听钟", List.of(
                    "沿玉蟾宫向东寻伞坊。右键敲钟，踏上伞阵，助虹猫破开黑小虎的护势。",
                    "近身一击破一重，飞伞命中破两重。盯紧上方紫条，等蓝兔来援。",
                    "想先看招式，潜行敲钟。和平难度只观演。")),

            new Page("借伞还招", List.of(
                    "紫光聚起，正面迎住来伞。主手空着，按住潜行，伞便落进掌中。",
                    "对准黑小虎，松开潜行，右键掷回。没接住也可捡起落地的伞。",
                    "手中已有伞，潜行按住右键可挡招。人在空中，撑伞能缓降。")),

            new Page("灵溪调息", List.of(
                    "灵溪玉璧会应声寻侠。轻按右键，循玉光找四十八格内的七侠。",
                    "落地潜行，按住右键静坐三秒。玉光合拢，恢复至多三十真气，解虚弱与缓慢。",
                    "动身或受伤会散功。调息成功，二十秒后可再用。")),

            new Page("紫绳与蓝玉", List.of(
                    "持竹子右键达达，听他讲欢欢的玉佩。选定身份，走到本线第二章。",
                    "到十里画廊，握竹循光，潜行右键白石路。先找紫绳，再向东寻玉。",
                    "带竹子回去复命。把纪念玉佩放在副手，脱战后在七侠次元缓缓回血。")),

            new Page("竹林清音", List.of(
                    "持七弦琴按演奏键，默认 Z。点弦或按 ASDFGHJK 拨音，左右方向键换曲，空格听示范。",
                    "自由弹奏不耗真气。退出琴谱，长按右键击敌，潜行时可护持同伴。",
                    "想听达达弹琴，手持线右键请他。")),

            new Page("结伴同行", List.of(
                    "带一块玉蟾桂花糕，亲手交给马三娘或白衣魔教小兵。剧情中先别打搅他们。",
                    "结伴后空手右键打开车万女仆面板，选择任务、安排作息。",
                    "把武器和工具放在主手，补给放入背包。")),

            new Page("剑冢悟道", List.of(
                    "持紫云剑潜行右键莎丽。主手拿左手剑谱，副手执剑，到断臂山洞右键读谱。",
                    "再到断臂山。低头探地，抬头挑月，回身平视。每式右键，听剑鸣。",
                    "悟剑后把剑留在副手，腾出主手，在七侠界对空右键出招。")),

            new Page("水火开门", List.of(
                    "到快活林，清醒时手持奔雷棍，潜行右键地面。水火棍是开阵的钥匙。",
                    "去陵园前先收好酒葫芦，空葫芦也别带。循西水、东火、北雷依次点地。",
                    "若失了水火棍，回快活林，以奔雷棍再试。")),

            new Page("收卷", List.of(
                    "山里的路走完，械城的门才开。这不是设计上的刁难，是顺序。",
                    "走完记得回来看碑。碑上会多一句话。",
                    "这一卷到这儿。下一卷在写。"))
    );

    public static final DeferredItem<Item> BOOK = GuomanRegistries.ITEMS.register("qixia_guide_book",
            () -> new GuideBook(new Item.Properties().stacksTo(1)));

    public static final DeferredHolder<MenuType<?>, MenuType<QixiaGuideMenu>> MENU =
            GuomanRegistries.MENUS.register("qixia_guide",
                    () -> net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(
                            (id, inv, buf) -> new QixiaGuideMenu(id, inv)));

    public static void init() {
    }

    /** 一本旧书。右键翻开，翻到哪页算哪页。 */
    public static final class GuideBook extends Item {

        GuideBook(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!level.isClientSide && player instanceof ServerPlayer server) {
                server.openMenu(new SimpleMenuProvider(
                        (id, inv, p) -> new QixiaGuideMenu(id, inv),
                        Component.literal("七侠行纪")));
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines,
                                    TooltipFlag flag) {
            lines.add(Component.literal("右击翻开。十二页，讲的是这一趟怎么走。")
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    /** 空菜单：只为了让服务端能开一个界面，里面没有格子。 */
    public static final class QixiaGuideMenu extends AbstractContainerMenu {

        public QixiaGuideMenu(int id, Inventory inventory) {
            super(MENU.get(), id);
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }

        @Override
        public ItemStack quickMoveStack(Player player, int index) {
            return ItemStack.EMPTY;
        }
    }
}
