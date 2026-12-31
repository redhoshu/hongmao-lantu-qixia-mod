package com.guoman.dimension.client.rig;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import org.joml.Vector3f;
import java.util.*;

/** Tint indices in celadon.py encode the 16 rope points and two ends.
 * A model reload owns a new bounded frame cache. No global actor or timer state. */
@EventBusSubscriber(modid="guoman",value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
public final class MeteorModel extends BakedModelWrapper<BakedModel> {
    private final BakedModel[] frames=new BakedModel[48];
    private final ItemOverrides overrides=new ItemOverrides(){
        @Override public BakedModel resolve(BakedModel base,ItemStack item,ClientLevel level,LivingEntity actor,int seed){
            if(actor==null || !actor.swinging || actor.swingingArm==null ||
                    !ItemStack.isSameItemSameComponents(item,actor.getItemInHand(actor.swingingArm))) return MeteorModel.this;
            return frame(actor.getAttackAnim(Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false)));
        }
    };
    private MeteorModel(BakedModel original){super(original);}
    @SubscribeEvent public static void bake(ModelEvent.ModifyBakingResult event){
        var id=ModelResourceLocation.inventory(ResourceLocation.fromNamespaceAndPath("guoman","qixia_liuxing_chui"));
        event.getModels().computeIfPresent(id,(key,model)->new MeteorModel(model));
    }
    @Override public ItemOverrides getOverrides(){return overrides;}
    private final BakedModel[] weights=new BakedModel[2];
    public BakedModel weight(int index){
        if(weights[index]==null){
            var faces=new ArrayList<BakedQuad>();
            for(var q:originalModel.getQuads(null,null,RandomSource.create(42))){
                if(q.getTintIndex()==(index==0?9:19))
                    faces.add(new BakedQuad(q.getVertices(),-1,q.getDirection(),q.getSprite(),q.isShade(),q.hasAmbientOcclusion()));
            }
            weights[index]=new Frame(originalModel,List.copyOf(faces));
        }
        return weights[index];
    }
    public BakedModel frame(float t){
        int k=Math.round(Math.clamp(t,0f,1f)*frames.length);
        if(k==0||k==frames.length) return originalModel;
        if(frames[k]==null)frames[k]=bakeFrame((double)k/frames.length);
        return frames[k];
    }
    private static final Vector3f[][] tips=new Vector3f[2][49];
    public static Vector3f tip(float phase,int side){
        int i=side<0?0:1,k=Math.round(Math.clamp(phase,0f,1f)*48);
        if(tips[i][k]==null)tips[i][k]=solve(k/48d,side,null);
        return new Vector3f(tips[i][k]);
    }
    private static Vector3f solve(double t,int side,Vector3f[] move){
        double arc=2*Math.PI*t*t*(3-2*t), weight=Math.sin(Math.PI*t);
        int offset=side<0?0:10;
        double x=0,y=0,z=0;
        for(int i=0;i<8;i++){
            double a=arc+weight*(.7*side-.104*i+.24*Math.sin(arc-.31*i+side));
            double b=weight*.49*Math.sin(arc+.21*i+side);
            double dx=.68*side,dy=-.37*side-.7*(Math.sin((i+1)*Math.PI/8)-Math.sin(i*Math.PI/8));
            double rx=dx*Math.cos(a)-dy*Math.sin(a),ry=dx*Math.sin(a)+dy*Math.cos(a);
            double sx=rx*Math.cos(b),sz=rx*Math.sin(b), j=i+.5;
            if(move!=null)move[offset+1+i]=delta(x+.5*sx-side*.68*j,y+.5*ry+side*.37*j+.7*Math.sin(Math.PI*j/8),z+.5*sz);
            x+=sx;y+=ry;z+=sz;
        }
        if(move!=null)move[offset+9]=delta(x-side*5.44,y+side*2.96,z);
        return delta(x,y,z);
    }
    private BakedModel bakeFrame(double t){
        Vector3f[] move=new Vector3f[20];
        solve(t,-1,move);solve(t,1,move);
        var quads=new ArrayList<BakedQuad>();
        for(var q:originalModel.getQuads(null,null,RandomSource.create(42))){
            int tag=q.getTintIndex();
            if(tag<0||tag>=move.length||move[tag]==null){quads.add(q);continue;}
            var d=move[tag];int[] v=q.getVertices().clone();
            for(int p=0;p<v.length;p+=v.length/4)for(int a=0;a<3;a++)
                v[p+a]=Float.floatToRawIntBits(Float.intBitsToFloat(v[p+a])+d.get(a));
            quads.add(new BakedQuad(v,-1,q.getDirection(),q.getSprite(),q.isShade(),q.hasAmbientOcclusion()));
        }
        return new Frame(originalModel,List.copyOf(quads));
    }
    private static Vector3f delta(double x,double y,double z){return new Vector3f((float)x,(float)y,(float)z).mul(1/16f);}
    private static final class Frame extends BakedModelWrapper<BakedModel>{
        private final List<BakedQuad> faces;
        Frame(BakedModel model,List<BakedQuad> faces){super(model);this.faces=faces;}
        @Override public List<BakedQuad> getQuads(BlockState state,Direction dir,RandomSource random){
            return dir==null?faces:List.of();
        }
        @Override public List<BakedModel> getRenderPasses(ItemStack stack,boolean fabulous){return List.of(this);}
        @Override public BakedModel applyTransform(ItemDisplayContext ctx,PoseStack ps,boolean left){
            BakedModel regular=originalModel.applyTransform(ctx,ps,left);
            return switch(ctx){case GUI,GROUND,FIXED->regular;default->this;};
        }
    }
}
