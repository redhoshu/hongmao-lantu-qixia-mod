package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import com.mojang.serialization.MapCodec;
import java.util.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Runs on density lattice points, before vanilla interpolation. No chunk access, seed lookup
 * or mutable level state on worldgen threads. Underground caves continue under the sites.
 */
public record QixiaLandform(DensityFunction terrain) implements DensityFunction {
    private static final MapCodec<QixiaLandform> MAP = DensityFunction.HOLDER_HELPER_CODEC
            .fieldOf("terrain").xmap(QixiaLandform::new, QixiaLandform::terrain);
    private static final KeyDispatchDataCodec<QixiaLandform> CODEC = KeyDispatchDataCodec.of(MAP);
    private static final DeferredRegister<MapCodec<? extends DensityFunction>> TYPES =
            DeferredRegister.create(Registries.DENSITY_FUNCTION_TYPE, GuomanMod.MOD_ID);
    static void register(IEventBus bus) {
        TYPES.register("site_grade", () -> MAP);
        TYPES.register(bus);
    }
    @Override public KeyDispatchDataCodec<? extends DensityFunction> codec(){ return CODEC; }
    @Override public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new QixiaLandform(terrain.mapAll(visitor)));
    }
    @Override public void fillArray(double[] dst, ContextProvider provider) {
        terrain.fillArray(dst, provider);
        for (int i=0;i<dst.length;i++) dst[i]=blend(provider.forIndex(i), dst[i]);
    }
    @Override public double compute(FunctionContext point) { return blend(point, terrain.compute(point)); }
    @Override public double minValue() { return Math.min(-5,terrain.minValue()); }
    @Override public double maxValue() { return Math.max(5,terrain.maxValue()); }

    private record Bench(int x0,int x1,int z0,int z1,int floor,int skirt) {
        double distance(int x,int z){
            int dx=Math.max(0,Math.max(x0-x,x-x1)), dz=Math.max(0,Math.max(z0-z,z-z1));
            return Math.sqrt((double)dx*dx+(double)dz*dz);
        }
    }
    private static long key(int x,int z) { return ((long)x<<32) ^ (z&0xffffffffL); }
    private static final class Index {
        static final Map<Long,List<Bench>> cells = new HashMap<>();
        static void add(Bench b) {
            int r=b.skirt+16;
            for(int i=(b.x0-r)>>8;i<=(b.x1+r)>>8;i++)
                for(int j=(b.z0-r)>>8;j<=(b.z1+r)>>8;j++)
                    cells.computeIfAbsent(key(i,j),k->new ArrayList<>()).add(b);
        }
        static {
            for(var s: QixiaScenery.boxes()){
                int x=s.ox(),z=s.oz(),cx=x+s.w()/2,gate=z+s.d()+16;
                add(new Bench(x-6,x+s.w()+5,z-6,z+s.d()+5,s.oy(),s.oy()>80?92:69));
                add(new Bench(cx-6,cx+6,gate-14,gate+10,s.oy(),51));
            }
            var p=QixiaScenery.UMBRELLA_COURT;
            add(new Bench(p.getX()-20,p.getX()+20,p.getZ()-21,p.getZ()+20,p.getY(),64));
            add(new Bench(p.getX()-82,p.getX(),p.getZ()-4,p.getZ()+4,p.getY(),47));
            add(new Bench(-13,13,-18,13,96,78));
            for(int x:new int[]{-80,80})add(new Bench(x-11,x+11,159,181,96,71));
        }
    }
    private static double blend(FunctionContext point,double raw){
        int x=point.blockX(),z=point.blockZ(),y=point.blockY();
        if(y<=31)return raw;
        var bucket=Index.cells.get(key(x>>8,z>>8));
        if(bucket==null)return raw;
        double w=0;
        int floor=0;
        for(Bench b:bucket){
            double d=b.distance(x,z);
            if(d>b.skirt+12)continue;
            double rim=b.skirt+7*Math.sin(x*.045+z*.027)+4*Math.sin(z*.082-x*.039);
            double a=1-smooth((d-3)/(rim-3));
            if(a>w){w=a;floor=b.floor;}
        }
        if(w==0)return raw;
        w*=smooth((y-31)/24d);
        double pad=Math.clamp((floor+.35-y)*.081,-5,5);
        return raw+(pad-raw)*w;
    }
    private static double smooth(double x){ x=Math.clamp(x,0,1);return x*x*(3-2*x); }
}
