package com.guoman.dimension.client.rig;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import java.util.*;

/** Split the original string cuboid at the nock. Keep both limb tips fixed, also under resource reload. */
final class BowString extends BakedModelWrapper<BakedModel> {
    private static final BakedModel[] FRAMES=new BakedModel[98];
    private static BakedModel source;
    private final List<BakedQuad> quads;
    private BowString(BakedModel base,List<BakedQuad> quads){super(base);this.quads=quads;}

    static BakedModel frame(BakedModel base,float tension,boolean left,boolean arrow){
        if(!arrow && tension<=0)return base;
        if(source!=base){
            source=base;
            Arrays.fill(FRAMES,null);
        }
        int index=Math.round(tension*48)+(left?49:0);
        if(FRAMES[index]!=null)return FRAMES[index];
        var list=new ArrayList<BakedQuad>();
        int count=0;
        for(var face:base.getQuads(null,null,RandomSource.create(42))){
            int[] original=face.getVertices();
            if(!string(original)){list.add(face);continue;}
            count++;
            for(int half=0;half<2;half++){
                int[] vertex=original.clone();
                for(int p=0;p<vertex.length;p+=vertex.length/4){
                    float y=Float.intBitsToFloat(vertex[p+1]);
                    if((y>.5f)==(half==1))continue;
                    vertex[p]=Float.floatToRawIntBits(Float.intBitsToFloat(vertex[p])-.23f*tension);
                    vertex[p+1]=Float.floatToRawIntBits(.555f);
                    vertex[p+2]=Float.floatToRawIntBits(Float.intBitsToFloat(vertex[p+2])+(left?.055f:-.055f));
                }
                list.add(new BakedQuad(vertex,face.getTintIndex(),face.getDirection(),face.getSprite(),face.isShade(),face.hasAmbientOcclusion()));
            }
        }
        // A resource pack with another bow layout must never lose arbitrary faces.
        return FRAMES[index]=count==6?new BowString(base,List.copyOf(list)):base;
    }
    private static boolean string(int[] vertex){
        for(int i=0;i<vertex.length;i+=vertex.length/4){
            float x=Float.intBitsToFloat(vertex[i])*16;
            float y=Float.intBitsToFloat(vertex[i+1])*16;
            if(x<4.11f || x>4.4f || Math.abs(Math.abs(y-8)-6.82f)>.01f)return false;
        }
        return true;
    }
    @Override public List<BakedQuad> getQuads(BlockState state,Direction direction,RandomSource random){
        return direction==null?quads:List.of();
    }
    @Override public BakedModel applyTransform(ItemDisplayContext display,PoseStack pose,boolean left){
        originalModel.applyTransform(display,pose,left);
        return this;
    }
    @Override public List<BakedModel> getRenderPasses(ItemStack item,boolean fabulous){return List.of(this);}
}
