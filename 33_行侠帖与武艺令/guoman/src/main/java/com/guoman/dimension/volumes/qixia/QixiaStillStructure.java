package com.guoman.dimension.volumes.qixia;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * 蒸馏塔的形制（v16.29）：三三见方，四层高，只用原版方块。
 *
 * <p>出液口是这座塔唯一自己的一块砖：它在底层正前方，塔身往它背后长。
 * 底下正中煨着高炉（地灶），高炉上两根中空的"甑"（空气柱），顶上一块泥砖封口——
 * 蒸汽从甑里上来，从出液口那截铜嘴滴下去。
 *
 * <pre>
 *   俯视（↑ 出液口朝向）：
 *     泥 泥 泥      ← 后墙
 *     泥 灶 泥      ← 高炉是灶
 *     泥 口 泥      ← 出液口在自己这面墙的正中
 * </pre>
 *
 * <p>四层：第 0 层是灶与出液口，第 1、2 层是甑（中空），第 3 层是封顶的泥砖。
 */
public final class QixiaStillStructure {

    public static final int LAYERS = 4;
    public static final int WIDTH = 3;
    public static final int DEPTH = 3;

    /** 检查结果：空串表示成形。 */
    public static final String OK = "";
    public static final String NO_BRICK = "缺泥砖";
    public static final String NO_FURNACE = "缺高炉";
    public static final String CLOGGED = "甑堵了";

    /** 这一格该是什么。投影照着它画，检查也照着它查。 */
    public enum Part {
        /** 出液口自己那块铜嘴。 */
        SPOUT,
        /** 地灶，得是高炉。 */
        FURNACE,
        /** 甑：必须空着。 */
        HOLLOW,
        /** 墙与顶：泥砖。 */
        BRICK
    }

    private QixiaStillStructure() {
    }

    /** 逐格问：这块该放什么。 */
    public static Part partAt(int dx, int dy, int back) {
        if (dy == 0 && dx == 0 && back == 0) {
            return Part.SPOUT;
        }
        boolean core = dx == 0 && back == 1;
        if (dy == 0 && core) {
            return Part.FURNACE;
        }
        if (core && dy > 0 && dy < LAYERS - 1) {
            return Part.HOLLOW;
        }
        return Part.BRICK;
    }

    /** 局部坐标 → 世界坐标。dx 左右、dy 高、back 向塔身深处。 */
    public static BlockPos at(BlockPos spout, Direction facing, int dx, int dy, int back) {
        return spout.relative(facing.getClockWise(), dx)
                .relative(facing.getOpposite(), back)
                .above(dy);
    }

    /** The outlet and its actual orientation are part of the recipe. */
    public static String check(Level level, BlockPos spout, Direction facing) {
        var plan=QixiaProjection.plan(QixiaProjection.Kind.STILL,spout,facing);
        var report=QixiaProjection.inspect(level,plan);
        if(report.complete())return OK;
        for(var sample:report.samples()){
            if(sample.mark()==QixiaProjection.Mark.RIGHT)continue;
            return switch(sample.cell().role()){
                case CORE -> sample.mark()==QixiaProjection.Mark.TURN ? "出液口朝向错误" : "缺出液口";
                case HEAT -> NO_FURNACE;
                case AIR -> CLOGGED;
                default -> NO_BRICK;
            };
        }
        return OK;
    }

    /** 地灶点着没有：高炉燃着才算有火。 */
    public static boolean lit(Level level, BlockPos spout, Direction facing) {
        BlockState state = level.getBlockState(at(spout, facing, 0, 0, 1));
        return state.is(Blocks.BLAST_FURNACE) && state.getValue(BlockStateProperties.LIT);
    }

    /** 塔顶：吐白汽的地方。 */
    public static BlockPos crown(BlockPos spout, Direction facing) {
        return at(spout, facing, 0, LAYERS, 1);
    }
}
