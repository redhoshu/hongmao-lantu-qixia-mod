package com.guoman.dimension.volumes.qixia;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.List;

/**
 * 营造尺（v16.36）：一把照着塔样做好的尺子，右键就地起一座蒸馏塔。
 *
 * <p>塔的形制跟投影用的是同一份 {@link QixiaStillStructure}，所以"看到什么"和"盖出来什么"
 * 一定是同一座塔，不会画一套、盖一套。
 *
 * <p>料是自己出的：三十二块泥砖、一台高炉、一只出液口，缺一样就不动工，
 * 并且当场报出缺几块——比让你摆一半才发现少两块强。
 */
public class QixiaStillKitItem extends Item {

    /** 一座塔要的泥砖数（36 格里去掉出液口、高炉、两口甑）。 */
    public static final int BRICKS_NEEDED = 32;
    public static final int FURNACES_NEEDED = 1;

    public QixiaStillKitItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        Level level = context.getLevel();
        if (player == null) {
            return InteractionResult.PASS;
        }
        var contextForBlock=new net.minecraft.world.item.context.BlockPlaceContext(context);
        BlockPos spout=contextForBlock.getClickedPos();
        Direction facing=contextForBlock.getHorizontalDirection().getOpposite();
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        return build(level, player, spout, facing);
    }

    /**
     * 就地起塔。公开出来是为了让命令、探针和以后的一键修复都能走同一条路。
     *
     * @param spout  出液口要落的位置
     * @param facing 出液口朝向（酒淌出去的那一面），塔身往它的反方向长
     */
    public static InteractionResult build(Level level, Player player, BlockPos spout, Direction facing) {
        var plan=QixiaProjection.plan(QixiaProjection.Kind.KIT,spout,facing);
        var report=QixiaProjection.inspect(level,plan);
        if(!report.canBuild()){
            for(var sample:report.samples()) {
                if(sample.mark()==QixiaProjection.Mark.RIGHT || sample.mark()==QixiaProjection.Mark.MISSING)continue;
                String why=switch(sample.mark()){
                    case BODY -> "有人挡住塔身";
                    case BOUNDARY -> "已超出建造范围";
                    default -> sample.cell().role()==QixiaProjection.Role.FOUNDATION ? "先垫平实地" : "请清空塔身";
                };
                return say(player,why+" · "+sample.cell().pos().toShortString(),ChatFormatting.RED);
            }
            return say(player,"请先清空塔身，再用营造尺。",ChatFormatting.RED);
        }
        for(var cell:plan.cells())if(cell.role()!=QixiaProjection.Role.FOUNDATION
                && !level.mayInteract(player,cell.pos()))
            return say(player,"此处不能营造。",ChatFormatting.RED);

        // 三、点料
        Item brick = Blocks.MUD_BRICKS.asItem();
        Item furnace = Blocks.BLAST_FURNACE.asItem();
        Item spoutItem = QixiaStillBlock.STILL_ITEM.get();
        int haveBricks = count(player, brick);
        int haveFurnaces = count(player, furnace);
        int haveSpouts = count(player, spoutItem);
        if (haveBricks < BRICKS_NEEDED || haveFurnaces < FURNACES_NEEDED || haveSpouts < 1) {
            StringBuilder sb = new StringBuilder("料不够：");
            boolean first = true;
            if (haveBricks < BRICKS_NEEDED) {
                sb.append("泥砖还差 ").append(BRICKS_NEEDED - haveBricks).append(" 块");
                first = false;
            }
            if (haveFurnaces < FURNACES_NEEDED) {
                if (!first) {
                    sb.append("、");
                }
                sb.append("高炉还差 ").append(FURNACES_NEEDED - haveFurnaces).append(" 台");
                first = false;
            }
            if (haveSpouts < 1) {
                if (!first) {
                    sb.append("、");
                }
                sb.append("出液口还差 1 只");
            }
            return say(player, sb.toString(), ChatFormatting.RED);
        }
        // Restore the actual spout's tank and progress, just like manual placement.
        ItemStack saved=java.util.stream.Stream.concat(player.getInventory().items.stream(),
                player.getInventory().offhand.stream()).filter(s->s.is(spoutItem)).findFirst().orElseThrow().copyWithCount(1);
        var previous=new java.util.LinkedHashMap<BlockPos,net.minecraft.world.level.block.state.BlockState>();
        for(var cell:plan.cells()){
            if(cell.role()==QixiaProjection.Role.FOUNDATION || cell.role()==QixiaProjection.Role.AIR)continue;
            previous.put(cell.pos(),level.getBlockState(cell.pos()));
            if(!level.setBlock(cell.pos(),cell.wanted(),Block.UPDATE_ALL))break;
        }
        if(!QixiaStillStructure.check(level,spout,facing).isEmpty()){
            previous.forEach((p,state)->level.setBlock(p,state,Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS));
            return say(player,"营造中断，材料未扣除。",ChatFormatting.RED);
        }
        QixiaStillItem.restore(level,spout,saved);
        take(player,brick,BRICKS_NEEDED);
        take(player,furnace,FURNACES_NEEDED);
        take(player,spoutItem,1);
        say(player, "塔起了。灶上添炭、甑里上料，火一着就开蒸。", ChatFormatting.GREEN);
        return InteractionResult.CONSUME;
    }

    private static InteractionResult say(Player player, String text, ChatFormatting color) {
        player.displayClientMessage(Component.literal(text).withStyle(color), false);
        return InteractionResult.CONSUME;
    }

    public static int count(Player player, Item item) {
        int n = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(item)) {
                n += stack.getCount();
            }
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (stack.is(item)) {
                n += stack.getCount();
            }
        }
        return n;
    }

    private static void take(Player player, Item item, int amount) {
        int left = amount;
        left = eat(player.getInventory().items, item, left);
        if (left > 0) {
            left = eat(player.getInventory().offhand, item, left);
        }
    }

    private static int eat(java.util.List<ItemStack> slots, Item item, int left) {
        for (ItemStack stack : slots) {
            if (left <= 0) {
                break;
            }
            if (!stack.is(item)) {
                continue;
            }
            int n = Math.min(left, stack.getCount());
            stack.shrink(n);
            left -= n;
        }
        return left;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip,
                                TooltipFlag flag) {
        tooltip.add(Component.literal("对着地一量，塔自己起来").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("· 三格见方、四层高，出液口朝着你")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("· 耗：泥砖 32、高炉 1、出液口 1")
                .withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.literal("· 料不齐不动工，会报还差几块")
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
