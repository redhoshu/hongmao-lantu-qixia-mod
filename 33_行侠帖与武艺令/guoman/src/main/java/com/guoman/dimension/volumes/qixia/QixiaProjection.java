package com.guoman.dimension.volumes.qixia;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.shapes.CollisionContext;

/** Player-built structures. Each cell is a real placement or a gameplay constraint, never an
 * approximate bounding box. Lives on both logical sides; does not load any rendering classes. */
public final class QixiaProjection {
    private QixiaProjection() {}

    public enum Kind { FORGE, ALCHEMY, INSCRIBE, STILL, KIT, VESSEL, RIFT }
    public enum Role { CORE, PART, BRICK, HEAT, AIR, FOUNDATION, PORTAL }
    public enum Mark { RIGHT, MISSING, WRONG, TURN, BODY, BOUNDARY, UNLOADED }
    public record Cell(BlockPos pos, BlockState wanted, Role role) {}
    public record Sample(Cell cell, Mark mark) {}
    public record Plan(Kind kind, BlockPos origin, Direction facing, List<Cell> cells) {
        public Plan {
            origin=origin.immutable();
            cells=List.copyOf(cells);
        }
        public int firstLayer(){ return kind==Kind.KIT ? -1 : 0; }
        public int lastLayer(){
            return switch(kind){
                case FORGE -> QixiaForgeBlock.HEIGHT-1;
                case ALCHEMY -> QixiaAlchemyFurnace.HEIGHT-1;
                case INSCRIBE -> QixiaInscribeTable.HEIGHT-1;
                case STILL, KIT -> QixiaStillStructure.LAYERS-1;
                case VESSEL -> 0;
                case RIFT -> QixiaMirrorItem.HEIGHT-1;
            };
        }
        public boolean singleItem(){return kind==Kind.FORGE || kind==Kind.ALCHEMY || kind==Kind.INSCRIBE || kind==Kind.VESSEL;}
    }
    public record Report(Plan plan, List<Sample> samples, int right, int missing, int wrong) {
        public boolean complete(){return missing==0 && wrong==0;}
        /** A core item places its whole footprint. A partial old structure is never consumed. */
        public boolean canBuild(){
            if(plan.kind==Kind.RIFT)return missing>=QixiaMirrorItem.MIN_BLOCKS;
            if(wrong>0)return false;
            if(plan.kind==Kind.KIT)return missing==QixiaStillKitItem.BRICKS_NEEDED+QixiaStillKitItem.FURNACES_NEEDED+1;
            return plan.singleItem() && missing==samples.size();
        }
    }

    public static boolean supported(ItemStack stack){
        if(stack.getItem() instanceof QixiaStillKitItem || stack.getItem() instanceof QixiaMirrorItem)return true;
        if(!(stack.getItem() instanceof BlockItem b))return false;
        return kind(b.getBlock())!=null;
    }

    private static Kind kind(Block b){
        if(b instanceof QixiaForgeBlock)return Kind.FORGE;
        if(b instanceof QixiaAlchemyFurnace)return Kind.ALCHEMY;
        if(b instanceof QixiaInscribeTable)return Kind.INSCRIBE;
        if(b instanceof QixiaStillBlock)return Kind.STILL;
        if(b instanceof QixiaBrewKeg || b instanceof QixiaVatBlock)return Kind.VESSEL;
        return null;
    }

    /** getClickedPos handles all six clicked faces and replaceable blocks. */
    public static Plan fromItem(BlockPlaceContext ctx){
        ItemStack stack=ctx.getItemInHand();
        Direction face=ctx.getHorizontalDirection().getOpposite();
        if(stack.getItem() instanceof QixiaStillKitItem)return plan(Kind.KIT,ctx.getClickedPos(),face);
        if(stack.getItem() instanceof QixiaMirrorItem)return rift(ctx.getPlayer());
        if(!(stack.getItem() instanceof BlockItem b))return null;
        Kind k=kind(b.getBlock());
        if(k==null)return null;
        return k==Kind.VESSEL ? vessel(ctx.getClickedPos(),face,b.getBlock()) : plan(k,ctx.getClickedPos(),face);
    }

    /** Resolve a hit on a remote part back to the true origin, including rotated tables. */
    public static Plan existing(Level level,BlockPos clicked){
        BlockState s=level.getBlockState(clicked);
        BlockPos p=clicked;
        if(s.getBlock() instanceof QixiaForgePart) p=QixiaForgePart.corePos(clicked,s);
        else if(s.getBlock() instanceof QixiaAlchemyFurnace.Part) p=QixiaAlchemyFurnace.findCore(level,clicked);
        else if(s.getBlock() instanceof QixiaInscribeTable)p=QixiaInscribeTable.originOf(clicked,s);
        if(p==null || !level.hasChunkAt(p))return null;
        s=level.getBlockState(p);
        Kind k=kind(s.getBlock());
        if(k==null)return null;
        Direction d=s.getValue(BlockStateProperties.HORIZONTAL_FACING);
        return k==Kind.VESSEL ? vessel(p,d,s.getBlock()) : plan(k,p,d);
    }

    private static Plan vessel(BlockPos p,Direction d,Block b){
        return new Plan(Kind.VESSEL,p,d,List.of(new Cell(p.immutable(),
                b.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,d),Role.CORE)));
    }

    public static Plan rift(Player player){
        if(player==null || player.level().dimension().equals(QixiaDimension.DIMENSION))return null;
        Direction d=player.getDirection();
        return plan(Kind.RIFT,player.blockPosition().relative(d,QixiaMirrorItem.AHEAD),d);
    }

    public static Plan plan(Kind kind,BlockPos anchor,Direction facing){
        if(!facing.getAxis().isHorizontal())throw new IllegalArgumentException("Horizontal facing required");
        BlockPos p=anchor.immutable();
        List<Cell> cells=new ArrayList<>();
        switch(kind){
            case FORGE -> {
                int span=QixiaForgeBlock.SPAN;
                for(int y=0;y<QixiaForgeBlock.HEIGHT;y++) for(int z=-span;z<=span;z++) for(int x=-span;x<=span;x++){
                    if(ForgeCells.shape(facing,3*(z+1)+x+1,y).isEmpty())continue;
                    boolean core=x==0 && y==0 && z==0;
                    cells.add(new Cell(p.offset(x,y,z),core ?
                            QixiaForgeBlock.FORGE.get().defaultBlockState().setValue(QixiaForgeBlock.FACING,facing) :
                            QixiaForgePart.stateFor(x,z,y,facing),core ? Role.CORE : Role.PART));
                }
            }
            case ALCHEMY -> {
                int r=QixiaAlchemyFurnace.RADIUS;
                for(int y=0;y<QixiaAlchemyFurnace.HEIGHT;y++) for(int x=-r;x<=r;x++) for(int z=-r;z<=r;z++){
                    boolean core=x==0 && y==0 && z==0;
                    cells.add(new Cell(p.offset(x,y,z),core ?
                            QixiaAlchemyFurnace.FURNACE.get().defaultBlockState().setValue(QixiaAlchemyFurnace.FACING,facing) :
                            QixiaAlchemyFurnace.PART.get().defaultBlockState(),core ? Role.CORE : Role.PART));
                }
            }
            case INSCRIBE -> {
                for(int i=0;i<QixiaInscribeTable.PARTS;i++){
                    BlockState part=QixiaInscribeTable.TABLE.get().defaultBlockState()
                            .setValue(QixiaInscribeTable.FACING,facing).setValue(QixiaInscribeTable.PART,i);
                    cells.add(new Cell(QixiaInscribeTable.offsetOf(p,facing,i),part,i==0?Role.CORE:Role.PART));
                }
            }
            case STILL, KIT -> {
                for(int y=kind==Kind.KIT?-1:0;y<QixiaStillStructure.LAYERS;y++)
                    for(int x=-1;x<=1;x++) for(int z=0;z<QixiaStillStructure.DEPTH;z++){
                        BlockPos at=QixiaStillStructure.at(p,facing,x,y,z);
                        if(y<0)cells.add(new Cell(at,Blocks.STONE.defaultBlockState(),Role.FOUNDATION));
                        else cells.add(switch(QixiaStillStructure.partAt(x,y,z)){
                            case BRICK -> new Cell(at,Blocks.MUD_BRICKS.defaultBlockState(),Role.BRICK);
                            case HOLLOW -> new Cell(at,Blocks.AIR.defaultBlockState(),Role.AIR);
                            case FURNACE -> new Cell(at,Blocks.BLAST_FURNACE.defaultBlockState(),Role.HEAT);
                            case SPOUT -> new Cell(at,QixiaStillBlock.STILL.get().defaultBlockState()
                                    .setValue(QixiaStillBlock.FACING,facing),Role.CORE);
                        });
                    }
            }
            case RIFT -> {
                for(int x=-QixiaMirrorItem.HALF_WIDTH;x<=QixiaMirrorItem.HALF_WIDTH;x++)
                    for(int y=0;y<QixiaMirrorItem.HEIGHT;y++)
                        cells.add(new Cell(p.relative(facing.getClockWise(),x).above(y),
                                QixiaBlocks.RIFT.get().defaultBlockState(),Role.PORTAL));
            }
            case VESSEL -> throw new IllegalArgumentException("Specify the actual vessel block");
        }
        return new Plan(kind,p,facing,cells);
    }

    private static boolean valid(Level level,BlockPos p){
        return !level.isOutsideBuildHeight(p) && level.getWorldBorder().isWithinBounds(p);
    }
    public static boolean free(Level level,Cell cell){
        BlockPos p=cell.pos;
        if(!valid(level,p))return false;
        BlockState s=level.getBlockState(p);
        return s.isAir() || (s.canBeReplaced() && !s.hasBlockEntity());
    }

    private static Mark mark(Level level,Plan plan,Cell cell,boolean laying){
        BlockPos p=cell.pos;
        if(!valid(level,p))return Mark.BOUNDARY;
        if(level.isClientSide && !level.hasChunkAt(p))return Mark.UNLOADED;
        BlockState s=level.getBlockState(p);
        if(cell.role==Role.FOUNDATION)return !s.isAir() && s.isSolid()?Mark.RIGHT:Mark.WRONG;
        if(cell.role==Role.AIR)return s.isAir()?Mark.RIGHT:Mark.WRONG;
        if(s.is(cell.wanted.getBlock())){
            if(laying && (plan.kind==Kind.KIT || cell.role==Role.PART))return Mark.WRONG;
            if(s.hasProperty(BlockStateProperties.HORIZONTAL_FACING) && cell.role!=Role.HEAT
                    && s.getValue(BlockStateProperties.HORIZONTAL_FACING)!=plan.facing)return Mark.TURN;
            if(cell.role==Role.PART && s!=cell.wanted)return Mark.WRONG;
            return Mark.RIGHT;
        }
        if(!free(level,cell))return Mark.WRONG;
        if(laying && cell.role!=Role.PORTAL && !level.isUnobstructed(cell.wanted,p,CollisionContext.empty()))return Mark.BODY;
        return Mark.MISSING;
    }

    public static Report inspect(Level level,Plan plan){
        boolean laying=plan.kind==Kind.KIT || (plan.singleItem() && plan.cells.stream()
                .noneMatch(c->c.role==Role.CORE && level.getBlockState(c.pos).is(c.wanted.getBlock())));
        List<Sample> samples=new ArrayList<>(plan.cells.size());
        int right=0,missing=0;
        for(Cell c:plan.cells){
            Mark mark=mark(level,plan,c,laying);
            if(mark==Mark.RIGHT)right++;
            if(mark==Mark.MISSING)missing++;
            samples.add(new Sample(c,mark));
        }
        return new Report(plan,List.copyOf(samples),right,missing,samples.size()-right-missing);
    }

    /** Used on placement and on legacy saves. Never replace an existing block entity. */
    static void fillParts(Level level,Plan plan){
        for(Cell c:plan.cells)if(c.role==Role.PART && free(level,c))
            level.setBlock(c.pos,c.wanted,Block.UPDATE_ALL);
    }
}
