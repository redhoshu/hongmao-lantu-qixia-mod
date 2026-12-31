package com.guoman.dimension.volumes.qixia;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 形状小工具：把"朝北画好的"碰撞形状转成四向。
 *
 * <p>方块模型会跟着 blockstate 的 y 旋转走，{@code VoxelShape} 不会——不自己转，
 * 缸口、炉口这类前后不对称的形状就会指着错的方向。
 */
public final class QixiaShapes {

    private QixiaShapes() {
    }

    /** 返回 4 个变体，下标 0 北、1 东、2 南、3 西。 */
    public static VoxelShape[] fourWays(VoxelShape north) {
        VoxelShape[] out = new VoxelShape[4];
        out[0] = north.optimize();
        out[1] = rot(out[0]);
        out[2] = rot(out[1]);
        out[3] = rot(out[2]);
        return out;
    }

    public static VoxelShape pick(VoxelShape[] four, Direction facing) {
        return four[switch (facing) {
            case EAST -> 1;
            case SOUTH -> 2;
            case WEST -> 3;
            default -> 0;
        }];
    }

    /**
     * 把一个大形状裁进某一格里：多格方块（3×3×6 的铸剑台）的占位格各拿自己那一份，
     * 占位格就不会拖着一个整格空气墙。
     *
     * @param shape 整块形状，单位 1/16 格，坐标允许为负、允许超过 16
     * @param dx    该格相对主块的水平偏移（格），主块的 x 起算点算 0
     * @param dz    同上，z 方向
     * @param v     该格相对主块的竖直偏移（格）
     * @return 落在 {@code [0,16]³} 里的那部分，可能是空形状
     */
    public static VoxelShape slice(VoxelShape shape, int dx, int dz, int v) {
        double x0 = dx * 16.0D, y0 = v * 16.0D, z0 = dz * 16.0D;
        VoxelShape out = Shapes.empty();
        for (AABB a : shape.toAabbs()) {
            double ax0 = Math.max(a.minX * 16.0D, x0), ay0 = Math.max(a.minY * 16.0D, y0), az0 = Math.max(a.minZ * 16.0D, z0);
            double ax1 = Math.min(a.maxX * 16.0D, x0 + 16.0D), ay1 = Math.min(a.maxY * 16.0D, y0 + 16.0D), az1 = Math.min(a.maxZ * 16.0D, z0 + 16.0D);
            if (ax1 - ax0 <= 1.0E-4D || ay1 - ay0 <= 1.0E-4D || az1 - az0 <= 1.0E-4D) {
                continue;
            }
            out = Shapes.or(out, Block.box(ax0 - x0, ay0 - y0, az0 - z0, ax1 - x0, ay1 - y0, az1 - z0));
        }
        return out.optimize();
    }

    /** 绕 Y 轴转 90°：{@code (x, z) -> (16 - z, x)}。 */
    private static VoxelShape rot(VoxelShape shape) {
        VoxelShape out = Shapes.empty();
        for (AABB a : shape.toAabbs()) {
            out = Shapes.or(out, Block.box(
                    16.0D - a.maxZ * 16.0D, a.minY * 16.0D, a.minX * 16.0D,
                    16.0D - a.minZ * 16.0D, a.maxY * 16.0D, a.maxX * 16.0D));
        }
        return out.optimize();
    }
}
