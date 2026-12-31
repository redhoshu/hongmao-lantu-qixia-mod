package com.guoman.dimension.volumes.qixia;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BambooLeaves;
import net.minecraft.world.level.block.state.properties.Half;

/** 玉蟾宫东侧伞坊。台基整平后一次铺设，重播不重置场地。 */
final class UmbrellaYard {
    private static final int PINK=0, GOLD=1, BLUE=2, RED=3, VIOLET=4;
    private static final BlockState HANGING = Blocks.LANTERN.defaultBlockState()
            .setValue(LanternBlock.HANGING,true);
    private static final BlockState BEAM_X = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState()
            .setValue(RotatedPillarBlock.AXIS,Direction.Axis.X);
    private static final BlockState BEAM_Z = BEAM_X.setValue(RotatedPillarBlock.AXIS,Direction.Axis.Z);
    private final ServerLevel level;
    private final BlockPos center = QixiaScenery.UMBRELLA_COURT;

    private UmbrellaYard(ServerLevel level) { this.level=level; }

    static void build(ServerLevel level) {
        var yard=new UmbrellaYard(level);
        yard.pond();
        yard.workshop();
        for (int side : new int[]{-1,1}) yard.veranda(side);
        yard.stand();
    }

    private void put(int x,int y,int z,BlockState state) {
        // Column shaping already loaded these chunks. Send client deltas but avoid cascading
        // fluid/shape updates while neighbouring cells of a complete row are still empty.
        level.setBlock(center.offset(x,y,z),state,Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE
                | Block.UPDATE_SUPPRESS_DROPS);
    }
    private void put(int x,int y,int z,Block block) {
        put(x,y,z,block.defaultBlockState());
    }
    private void pole(int x,int z,int from,int to,Block block) {
        for(int y=from;y<=to;y++) put(x,y,z,block);
    }
    private void silk(int x,int z,int y,int color) {
        pole(x,z,1,y-1,Blocks.DARK_OAK_FENCE);
        put(x,y,z,PaperParasol.silk(color));
    }

    private void pond(){
        for(int x=-10;x<=10;x++) for(int z=-7;z<=6;z++){
            boolean light=(Math.abs(x)==9 || Math.abs(x)==5 || x==0) && Math.floorMod(z,4)==2;
            put(x,-1,z,light ? Blocks.SEA_LANTERN :
                    ((x*x+z*z)%7<2 ? Blocks.PRISMARINE_BRICKS : Blocks.PRISMARINE));
            put(x,0,z,Blocks.WATER);
        }
        for(int x=-10;x<=10;x++) {
            put(x,0,7,BEAM_X);
            put(x,0,-8,BEAM_X);
        }
        // Canonical choreography line. Do not stagger these five caps: all feet are at C.y + 4.
        for(int x=-6;x<=6;x+=3) silk(x,0,3,x==-3 ? BLUE : x==3 ? GOLD : PINK);
        for(int s:new int[]{-1,1}){
            silk(s*9,0,3,s<0 ? GOLD : BLUE);
            silk(s*8,-5,5,s<0 ? RED : GOLD);
            silk(s*5,-4,2,s<0 ? PINK : BLUE);
            silk(s*2,-6,4,s<0 ? GOLD : PINK);
            silk(s*8,4,2,s<0 ? VIOLET : RED);
            silk(s*4,4,2,s<0 ? PINK : GOLD);
        }
        silk(0,4,2,BLUE);
        for(int s:new int[]{-1,1}) {
            put(10*s,1,-3,Blocks.LILY_PAD);
            put(10*s,1,2,Blocks.LILY_PAD);
            put(6*s,1,6,Blocks.LILY_PAD);
        }
    }

    /** Main hall, north. A timber lattice leaves views through to the bamboo behind. */
    private void workshop() {
        for(int x=-15;x<=15;x++){
            int edge=Math.abs(x);
            for(int z=-15;z<=-9;z++) put(x,0,z,z==-15 || edge==15 ? BEAM_X : Blocks.BAMBOO_MOSAIC.defaultBlockState());
            if (edge<=2) {
                // A backlit lozenge in the workshop screen, framed by two vermilion posts.
                for(int y=1;y<=4;y++){
                    int radius=edge+Math.abs(y-3);
                    put(x,y,-14,radius==0 ? Blocks.SHROOMLIGHT :
                            radius==1 ? Blocks.BAMBOO_MOSAIC :
                            radius==2 ? Blocks.STRIPPED_MANGROVE_LOG : Blocks.STRIPPED_BAMBOO_BLOCK);
                }
            } else if(edge%7==0) {
                column(x,-14);
                column(x,-9);
            } else {
                pole(x,-14,1,edge%7==1 || edge%7==6 ? 4 : 2,Blocks.STRIPPED_BAMBOO_BLOCK);
            }
            put(x,5,-9,BEAM_X);
            put(x,5,-14,BEAM_X);
            if(edge%7==3 || edge==0) put(x,4,-9,HANGING);
            if(edge>1 && (edge%7==1 || edge%7==6)) {
                put(x,4,-9,Blocks.DARK_OAK_STAIRS.defaultBlockState()
                        .setValue(StairBlock.FACING,(edge%7==1)==(x>0) ? Direction.WEST : Direction.EAST)
                        .setValue(StairBlock.HALF,Half.TOP));
            }
            for(int d=-4;d<=4;d++){
                int z=-12+d;
                int lift=edge==15 ? 1 : 0;
                if(Math.abs(d)==4) {
                    put(x,6+lift,z,Blocks.DEEPSLATE_TILE_SLAB);
                    if(lift>0) put(x,7,z+Integer.signum(d),Blocks.DEEPSLATE_TILE_STAIRS.defaultBlockState()
                            .setValue(StairBlock.FACING,d>0? Direction.SOUTH:Direction.NORTH));
                } else if(d==0) {
                    put(x,8,z,Blocks.WARPED_PLANKS);
                    put(x,9,z,edge>=14 ? Blocks.DEEPSLATE_TILES : Blocks.DEEPSLATE_TILE_SLAB);
                } else {
                    int y=6+(3-Math.abs(d));
                    put(x,y,z,Blocks.WARPED_STAIRS.defaultBlockState()
                            .setValue(StairBlock.FACING,d>0 ? Direction.NORTH : Direction.SOUTH));
                    if(edge==15) put(x,y+1,z,Blocks.DEEPSLATE_TILE_SLAB);
                    if(edge%7==0 && Math.abs(d)==2) put(x,6,z,BEAM_Z);
                }
            }
        }
        for(int x:new int[]{-14,-7,0,7,14}) {
            for(int z=-13;z<-9;z++) put(x,5,z,BEAM_Z);
            for(int z=-13;z<=-11;z++) put(x,6,z,BEAM_Z);
            put(x,7,-12,BEAM_Z);
        }
        for(int x:new int[]{-10,-4,4,10}) silk(x,-11,3,x==-4 || x==10 ? PINK : VIOLET);
        for(int x=-14;x<=14;x+=2) bamboo(x,-17,10+Math.floorMod(x*7,8));
    }

    private void column(int x,int z) {
        put(x,1,z,Blocks.POLISHED_ANDESITE);
        pole(x,z,2,4,Blocks.STRIPPED_MANGROVE_LOG);
        put(x,5,z,Blocks.DARK_OAK_PLANKS);
    }

    /** East/west drying racks. The west aisle at z=7..11 connects to the palace. */
    private void veranda(int s) {
        for(int z=-8;z<=6;z++){
            for(int i=11;i<=15;i++) put(i*s,0,z,i==11 || i==15 ? BEAM_Z : Blocks.SPRUCE_PLANKS.defaultBlockState());
            if(Math.floorMod(z+8,7)==0) {
                column(11*s,z);
                column(15*s,z);
                for(int i=12;i<=14;i++)put(i*s,5,z,BEAM_X);
                put(13*s,6,z,Blocks.DARK_OAK_PLANKS);
            } else {
                pole(15*s,z,1,2+(z&1),Blocks.BAMBOO_BLOCK);
            }
            for(int i:new int[]{11,15}) {
                put(i*s,5,z,BEAM_Z);
                if(z==-5 || z==3) put(i*s,4,z,HANGING);
            }
        }
        for(int z=-7;z<=7;z++) for(int d=-3;d<=3;d++){
            int x=(13+d)*s;
            if(Math.abs(d)==3) put(x,z==7?7:6,z,Blocks.DEEPSLATE_TILE_SLAB);
            else if(d==0) {
                put(x,7,z,Blocks.WARPED_PLANKS);
                put(x,8,z,z==7 ? Blocks.DEEPSLATE_TILES : Blocks.DEEPSLATE_TILE_SLAB);
            } else {
                int y=8-Math.abs(d);
                put(x,y,z,Blocks.WARPED_STAIRS.defaultBlockState()
                        .setValue(StairBlock.FACING,s*d>0 ? Direction.WEST:Direction.EAST));
                if(z==7) put(x,y+1,z,Blocks.DEEPSLATE_TILE_SLAB);
            }
        }
        for(int z=-6;z<=6;z+=4) silk(13*s,z,3,Math.floorMod(z*s+1,5));
        for(int z=-14;z<=14;z+=2) {
            if(s<0 && z>=4 && z<=10) continue;
            bamboo(s*(17+Math.floorMod(z/2,2)),z,6+Math.floorMod(z*5+s,7));
        }
    }

    private void bamboo(int x,int z,int height){
        put(x,0,z,Blocks.PODZOL);
        var stem=Blocks.BAMBOO.defaultBlockState().setValue(BambooStalkBlock.AGE,1)
                .setValue(BambooStalkBlock.STAGE,1);
        for(int i=1;i<=height;i++) put(x,i,z,stem.setValue(BambooStalkBlock.LEAVES,
                i>height-2 ? BambooLeaves.LARGE : i==height-2 ? BambooLeaves.SMALL : BambooLeaves.NONE));
    }

    private void stand() {
        for(int x=-18;x<=15;x++)for(int z=8;z<=12;z++){
            if(Math.abs(x)>6) {
                put(x,0,z,z==8 || z==12 ? BEAM_X : Blocks.SPRUCE_PLANKS.defaultBlockState());
                continue;
            }
            put(x,1,z,Blocks.STONE_BRICKS);
            put(x,2,z,Math.abs(x)==6 || z==8 || z==12 ? Blocks.DARK_OAK_PLANKS :
                    x==0 || z==10 ? Blocks.BAMBOO_MOSAIC : Blocks.SPRUCE_PLANKS);
        }
        for(int s:new int[]{-1,1}){
            for(int z=9;z<=11;z++){
                var stair=Blocks.SPRUCE_STAIRS.defaultBlockState()
                        .setValue(StairBlock.FACING,s<0 ? Direction.EAST : Direction.WEST);
                put(8*s,1,z,stair);
                put(7*s,1,z,Blocks.STONE_BRICKS);
                put(7*s,2,z,stair);
            }
            for(int z:new int[]{8,12}) {
                put(6*s,3,z,Blocks.DARK_OAK_FENCE);
                put(6*s,4,z,Blocks.LANTERN);
            }
            for(int x=4;x<=12;x+=2) bamboo(x*s,15+(x%3),4+x%5);
        }
        for(int x=-2;x<=2;x++){
            var stair=Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.NORTH);
            put(x,1,14,stair);
            put(x,1,13,Blocks.STONE_BRICKS);
            put(x,2,13,stair);
        }
        put(-2,3,10,Blocks.BELL.defaultBlockState().setValue(BellBlock.FACING,Direction.EAST));
    }
}
