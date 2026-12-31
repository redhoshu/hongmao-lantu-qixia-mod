package com.guoman.dimension.volumes.qixia;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Same inverse cell mapping and local coordinates as the sliced block models. */
final class ForgeCells {
    private static final VoxelShape[][] CELLS=new VoxelShape[54][];
    static {for(int i=0;i<54;i++)CELLS[i]=QixiaShapes.fourWays(north(i));}
    static VoxelShape shape(Direction d,int h,int v){
        int x=h%3-1,z=h/3-1;
        int turns=switch(d){case EAST->1;case SOUTH->2;case WEST->3;default->0;};
        while(turns-->0){int next=z;z=-x;x=next;}
        return QixiaShapes.pick(CELLS[v*9+(z+1)*3+x+1],d);
    }
    private static VoxelShape north(int i){
        return switch(i){
            case 0 -> Shapes.or(Block.box(0.0,0.0,0.0,16.0,8.0,16.0),
                    Block.box(0.0,8.0,0.0,16.0,10.0,16.0),
                    Block.box(0.0,10.0,10.0,16.0,16.0,16.0));
            case 1 -> Shapes.or(Block.box(0.0,0.0,0.0,16.0,8.0,16.0),
                    Block.box(0.0,8.0,0.0,16.0,10.0,16.0),
                    Block.box(0.0,10.0,10.0,4.0,16.0,16.0),
                    Block.box(6.0,10.0,0.0,16.0,16.0,3.0),
                    Block.box(6.0,10.0,3.0,9.0,16.0,16.0),
                    Block.box(9.0,10.0,3.0,16.0,12.0,16.0));
            case 2 -> Shapes.or(Block.box(0.0,0.0,0.0,16.0,8.0,16.0),
                    Block.box(0.0,8.0,0.0,16.0,10.0,16.0),
                    Block.box(0.0,10.0,0.0,16.0,16.0,3.0),
                    Block.box(13.0,10.0,3.0,16.0,16.0,16.0),
                    Block.box(0.0,10.0,3.0,13.0,12.0,16.0));
            case 3 -> Shapes.or(Block.box(0.0,0.0,0.0,16.0,8.0,16.0),
                    Block.box(0.0,8.0,0.0,16.0,10.0,16.0),
                    Block.box(0.0,10.0,0.0,16.0,16.0,14.0));
            case 4 -> Shapes.or(Block.box(0.0,0.0,0.0,16.0,7.5,16.0),
                    Block.box(0.0,7.5,0.0,16.0,8.0,16.0),
                    Block.box(0.0,8.0,0.0,16.0,9.5,16.0),
                    Block.box(0.0,9.5,0.0,16.0,10.0,16.0),
                    Block.box(0.0,10.0,0.0,4.0,16.0,14.0),
                    Block.box(10.0,10.0,12.0,16.0,16.0,16.0),
                    Block.box(6.0,10.0,3.0,16.0,16.0,6.0),
                    Block.box(6.0,10.0,0.0,9.0,16.0,3.0),
                    Block.box(9.0,10.0,0.0,16.0,12.0,3.0));
            case 5 -> Shapes.or(Block.box(0.0,0.0,0.0,16.0,8.0,16.0),
                    Block.box(0.0,8.0,0.0,16.0,10.0,16.0),
                    Block.box(0.0,10.0,12.0,15.0,16.0,16.0),
                    Block.box(0.0,10.0,3.0,16.0,16.0,6.0),
                    Block.box(13.0,10.0,0.0,16.0,16.0,3.0),
                    Block.box(0.0,10.0,0.0,13.0,12.0,3.0),
                    Block.box(0.0,15.0,11.6,4.0,16.0,12.1),
                    Block.box(8.0,15.0,11.6,11.0,16.0,12.1));
            case 6 -> Shapes.or(Block.box(0.0,0.0,0.0,16.0,8.0,16.0),
                    Block.box(0.0,8.0,0.0,16.0,10.0,16.0));
            case 7 -> Shapes.or(Block.box(0.0,0.0,0.0,16.0,8.0,16.0),
                    Block.box(0.0,8.0,0.0,16.0,10.0,16.0),
                    Block.box(10.0,10.0,0.0,16.0,16.0,15.0));
            case 8 -> Shapes.or(Block.box(0.0,0.0,0.0,16.0,8.0,16.0),
                    Block.box(0.0,8.0,0.0,16.0,10.0,16.0),
                    Block.box(0.0,10.0,0.0,15.0,16.0,15.0));
            case 9 -> Shapes.or(Block.box(0.0,0.0,10.0,16.0,16.0,16.0),
                    Block.box(2.0,2.0,8.6,16.0,6.0,10.4),
                    Block.box(2.0,6.0,8.6,6.0,16.0,10.4),
                    Block.box(14.0,6.0,8.6,16.0,16.0,10.4));
            case 10 -> Shapes.or(Block.box(0.0,0.0,10.0,4.0,16.0,16.0),
                    Block.box(0.0,2.0,8.6,2.0,6.0,10.4),
                    Block.box(0.0,6.0,8.6,2.0,16.0,10.4),
                    Block.box(6.0,0.0,0.0,16.0,14.0,3.0),
                    Block.box(6.0,0.0,3.0,9.0,14.0,16.0));
            case 11 -> Shapes.or(Block.box(0.0,0.0,0.0,16.0,13.5,3.0),
                    Block.box(0.0,13.5,0.36,15.64,14.0,2.64),
                    Block.box(13.0,0.0,3.0,16.0,14.0,16.0));
            case 12 -> Shapes.or(Block.box(0.0,0.0,0.0,16.0,16.0,14.0));
            case 13 -> Shapes.or(Block.box(0.0,0.0,0.0,4.0,16.0,14.0),
                    Block.box(10.0,0.0,12.0,16.0,10.0,16.0),
                    Block.box(13.0,10.0,15.0,16.0,16.0,16.0),
                    Block.box(6.0,0.0,3.0,16.0,14.0,6.0),
                    Block.box(6.0,0.0,0.0,9.0,14.0,3.0));
            case 14 -> Shapes.or(Block.box(0.0,0.0,12.0,15.0,10.0,16.0),
                    Block.box(0.0,10.0,15.0,13.0,16.0,16.0),
                    Block.box(0.0,0.0,3.0,16.0,13.5,6.0),
                    Block.box(0.0,13.5,3.36,15.64,14.0,5.64),
                    Block.box(13.0,0.0,0.0,16.0,14.0,3.0),
                    Block.box(0.0,0.0,11.6,4.0,3.0,12.1),
                    Block.box(8.0,0.0,11.6,11.0,3.0,12.1));
            case 16 -> Shapes.or(Block.box(10.0,0.0,0.0,16.0,10.0,15.0),
                    Block.box(13.0,10.0,0.0,16.0,16.0,13.0));
            case 17 -> Shapes.or(Block.box(0.0,0.0,0.0,15.0,10.0,15.0),
                    Block.box(0.0,10.0,0.0,13.0,16.0,13.0));
            case 18 -> Shapes.or(Block.box(0.0,0.0,10.0,16.0,16.0,16.0),
                    Block.box(2.0,12.0,8.6,16.0,16.0,10.4),
                    Block.box(2.0,0.0,8.6,6.0,12.0,10.4),
                    Block.box(14.0,0.0,8.6,16.0,12.0,10.4));
            case 19 -> Shapes.or(Block.box(0.0,0.0,10.0,4.0,16.0,16.0),
                    Block.box(0.0,12.0,8.6,2.0,16.0,10.4),
                    Block.box(0.0,0.0,8.6,2.0,12.0,10.4));
            case 21 -> Shapes.or(Block.box(0.0,0.0,0.0,16.0,16.0,14.0));
            case 22 -> Shapes.or(Block.box(0.0,0.0,0.0,4.0,16.0,14.0),
                    Block.box(13.0,0.0,15.0,16.0,8.0,16.0),
                    Block.box(8.0,8.0,10.0,16.0,16.0,16.0));
            case 23 -> Shapes.or(Block.box(0.0,0.0,15.0,13.0,8.0,16.0),
                    Block.box(0.0,8.0,10.0,16.0,16.0,16.0));
            case 25 -> Shapes.or(Block.box(13.0,0.0,0.0,16.0,8.0,13.0),
                    Block.box(8.0,8.0,0.0,16.0,16.0,16.0));
            case 26 -> Shapes.or(Block.box(0.0,0.0,0.0,13.0,8.0,13.0),
                    Block.box(0.0,8.0,0.0,16.0,16.0,16.0));
            case 27 -> Shapes.or(Block.box(0.0,0.0,10.0,16.0,16.0,16.0));
            case 28 -> Shapes.or(Block.box(0.0,0.0,10.0,4.0,16.0,16.0));
            case 30 -> Shapes.or(Block.box(0.0,0.0,0.0,16.0,16.0,14.0));
            case 31 -> Shapes.or(Block.box(0.0,0.0,0.0,4.0,16.0,14.0),
                    Block.box(12.0,0.0,14.0,16.0,1.6,16.0));
            case 32 -> Shapes.or(Block.box(0.0,0.0,14.0,12.0,1.6,16.0));
            case 34 -> Shapes.or(Block.box(12.0,0.0,0.0,16.0,1.6,13.0));
            case 35 -> Shapes.or(Block.box(0.0,0.0,0.0,12.0,1.6,13.0));
            case 36 -> Shapes.or(Block.box(0.0,0.0,10.0,16.0,2.0,16.0),
                    Block.box(0.0,2.0,9.0,16.0,6.0,16.0),
                    Block.box(3.0,6.0,15.0,16.0,16.0,16.0));
            case 37 -> Shapes.or(Block.box(0.0,0.0,10.0,4.0,2.0,16.0),
                    Block.box(0.0,2.0,9.0,6.0,6.0,16.0),
                    Block.box(0.0,6.0,15.0,1.0,16.0,16.0));
            case 39 -> Shapes.or(Block.box(0.0,0.0,0.0,16.0,2.0,14.0),
                    Block.box(0.0,2.0,0.0,16.0,6.0,15.0),
                    Block.box(3.0,6.0,0.0,16.0,16.0,13.0));
            case 40 -> Shapes.or(Block.box(0.0,0.0,0.0,4.0,2.0,14.0),
                    Block.box(0.0,2.0,0.0,6.0,6.0,15.0),
                    Block.box(0.0,6.0,0.0,1.0,16.0,13.0));
            case 45 -> Shapes.or(Block.box(3.0,0.0,15.0,16.0,12.0,16.0),
                    Block.box(3.0,12.0,15.0,16.0,15.0,16.0),
                    Block.box(3.0,15.0,15.0,16.0,15.72,16.0),
                    Block.box(3.24,15.72,15.24,16.0,16.0,16.0));
            case 46 -> Shapes.or(Block.box(0.0,0.0,15.0,1.0,12.0,16.0),
                    Block.box(0.0,12.0,15.0,1.0,15.0,16.0),
                    Block.box(0.0,15.0,15.0,1.0,15.72,16.0),
                    Block.box(0.0,15.72,15.24,0.76,16.0,16.0));
            case 48 -> Shapes.or(Block.box(3.0,0.0,0.0,16.0,12.0,13.0),
                    Block.box(3.0,12.0,0.0,16.0,15.0,1.0),
                    Block.box(3.0,12.0,11.0,16.0,15.0,13.0),
                    Block.box(3.0,12.0,1.0,5.0,15.0,11.0),
                    Block.box(15.0,12.0,1.0,16.0,15.0,11.0),
                    Block.box(5.0,12.0,1.0,15.0,12.58,11.0),
                    Block.box(5.5,12.58,1.5,14.5,12.8,10.5),
                    Block.box(3.0,15.0,0.0,16.0,15.72,1.0),
                    Block.box(3.24,15.72,0.0,16.0,16.0,0.76),
                    Block.box(3.0,15.0,11.0,16.0,15.72,13.0),
                    Block.box(3.24,15.72,11.24,16.0,16.0,12.76),
                    Block.box(3.0,15.0,1.0,5.0,15.72,11.0),
                    Block.box(3.24,15.72,1.24,4.76,16.0,10.76),
                    Block.box(15.0,15.0,1.0,16.0,15.72,11.0),
                    Block.box(15.24,15.72,1.24,16.0,16.0,10.76));
            case 49 -> Shapes.or(Block.box(0.0,0.0,0.0,1.0,12.0,13.0),
                    Block.box(0.0,12.0,0.0,1.0,15.0,1.0),
                    Block.box(0.0,12.0,11.0,1.0,15.0,13.0),
                    Block.box(0.0,12.0,1.0,1.0,15.0,11.0),
                    Block.box(0.0,15.0,0.0,1.0,15.72,1.0),
                    Block.box(0.0,15.72,0.0,0.76,16.0,0.76),
                    Block.box(0.0,15.0,11.0,1.0,15.72,13.0),
                    Block.box(0.0,15.72,11.24,0.76,16.0,12.76),
                    Block.box(0.0,15.0,1.0,1.0,15.72,11.0),
                    Block.box(0.0,15.72,1.24,0.76,16.0,10.76));
            default -> Shapes.empty();
        };
    }
    private ForgeCells(){}
}
