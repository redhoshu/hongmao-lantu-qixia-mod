package com.guoman.dimension.volumes.qixia;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;
import static com.guoman.dimension.volumes.qixia.Stage03ServerProbe.verify;

final class Stage16TerrainProbe {
    static void run(ServerLevel w)throws Exception{
        int low=4096,high=-4096;
        var heights=new java.util.TreeSet<Integer>();
        var biomes=new java.util.TreeSet<String>();
        var b=new StringBuilder("x,z,y,biome\n");
        var sampler=w.getChunkSource().randomState().sampler();
        for(int z=-1840;z<=1840;z+=92)for(int x=-3328;x<=3328;x+=104){
            int y=QixiaSiteShelf.naturalHeight(w,x,z);
            String id=w.getChunkSource().getGenerator().getBiomeSource().getNoiseBiome(x>>2,y>>2,z>>2,sampler)
                    .unwrapKey().orElseThrow().location().toString();
            b.append(x+","+z+","+y+","+id+"\n");
            low=Math.min(low,y);high=Math.max(high,y);heights.add(y);biomes.add(id);
        }
        java.nio.file.Files.writeString(java.nio.file.Path.of("land15.csv"),b);
        verify(high-low>=24 && heights.size()>=20 && biomes.size()>=8,
                "terrain relief="+low+".."+high+" heights="+heights.size()+" climates="+biomes.size());
        int all=0;
        for(var ref:QixiaScenery.refs()){
            var p=ref.plaza();
            int top=QixiaSiteShelf.naturalHeight(w,p.getX(),p.getZ()+6);
            if(Math.abs(top-p.getY())>2)throw new AssertionError("landing "+ref.path()+" y="+top);
            all++;
        }
        verify(all==38,"natural-landing-38");
        BlockPos anchor=QixiaDimension.hubAnchor();
        QixiaDimension.ensurePlatform(w,anchor,null);
        BlockPos f=anchor.offset(0,0,-6);
        verify(!(w.getBlockState(f).getBlock() instanceof QixiaBlocks.QixiaPortalBlock),"no-return-frame");
        var base=new BlockPos(115,251,8);
        for(int x=-2;x<=2;x++)for(int y=-1;y<=3;y++)
            w.setBlock(base.offset(x,y,-6),Blocks.OBSIDIAN.defaultBlockState(),2);
        verify(!QixiaDimension.clearLegacyFrame(w,base) && w.getBlockState(base.offset(2,1,-6)).is(Blocks.OBSIDIAN),"skip-user-frame");
        for(int x=-1;x<=1;x++)for(int y=0;y<=2;y++)
            w.setBlock(base.offset(x,y,-6),QixiaBlocks.PORTAL.get().defaultBlockState(),2);
        verify(QixiaDimension.clearLegacyFrame(w,base) && w.getBlockState(base.offset(0,1,-6)).isAir(),"recognize-old-owned-portal");
        for(int x=-2;x<=2;x++)w.setBlock(base.offset(x,-1,-6),Blocks.AIR.defaultBlockState(),2);
    }
}
