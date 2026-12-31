package com.guoman.dimension.volumes.qixia;

import com.mojang.authlib.GameProfile;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.common.util.FakePlayer;
import static com.guoman.dimension.volumes.qixia.Stage03ServerProbe.verify;

/** Dedicated server checks use the actual registered templates, not a CSV copy. */
public final class Atlas12Probe {
    private Atlas12Probe(){}
    public static void run(ServerLevel l){
        var refs=QixiaScenery.refs();
        verify(refs.size()==38 && QixiaSites.all().size()==38,"atlas12-38-registered");
        Set<String> names=new HashSet<>();
        for(var ref:refs){
            if(!names.add(ref.path()))throw new AssertionError(ref.path());
            var id=ResourceLocation.fromNamespaceAndPath("guoman",ref.path());
            // 七剑山谷是程序生成的场景，尺寸来自 QixiaScenery 的场地档，
            // 其余三十七座仍必须由实际 NBT 模板提供尺寸。
            var template=l.getStructureManager().get(id);
            int width=ref.w(), depth=ref.d();
            if (!ref.path().equals("qixia_seven_sword_valley")) {
                var dim=template.orElseThrow().getSize();
                width=dim.getX(); depth=dim.getZ();
            }
            var site=QixiaSites.of(ref.path());
            if(site==null || width!=ref.w() || depth!=ref.d() || site.cx()!=ref.center().getX()
                    || site.cz()!=ref.center().getZ() || QixiaSites.biomeSiteAt(site.cx(),site.cz())!=site
                    || !ref.plaza().equals(QixiaRoads.nodeOf(ref.path()))
                    || QixiaRingGuide.ringAt(ref.center())!=ref.ring() || QixiaRingGuide.ringAt(ref.plaza())!=ref.ring())
                throw new AssertionError("atlas12-site "+ref);
            for(var b:refs)if(!ref.path().equals(b.path())
                    && Math.abs(b.center().getX()-ref.center().getX())<(ref.w()+b.w())*.5
                    && Math.abs(b.center().getZ()-ref.center().getZ())<(ref.d()+b.d())*.5)
                throw new AssertionError(ref.path()+" overlaps "+b.path());
        }
        verify(true,"atlas12-templates-centres-biomes-chapters-and-plazas");
        var connected=new HashSet<>(List.of("hub"));
        boolean changed;
        do {
            changed=false;
            for(var pair:QixiaRoads.topology()){
                if(connected.contains(pair[0]))changed|=connected.add(pair[1]);
                if(connected.contains(pair[1]))changed|=connected.add(pair[0]);
            }
        }while(changed);
        verify(connected.containsAll(names) && connected.contains("gallery_walk")
            && connected.size()==QixiaRoads.topologyNodes().size(),"atlas12-connected");
        var fake=new FakePlayer(l,new GameProfile(UUID.randomUUID(),"Journey12"));
        String[] homes={"hongmao_villa","yuchan_palace","zixia_cave","benlei_fort","bamboo_shrine","yaowang_valley","xuanfeng_manor"};
        for(var who:QixiaIdentity.values()){
            BlockPos home=QixiaDimension.anchorOf(who);
            fake.setPos(home.getX()+.5,home.getY()+1,home.getZ()+6.5);
            if(!home.equals(QixiaScenery.plazaOf("qixia_"+homes[who.ordinal()])) || QixiaBarrier.blocked(fake))
                throw new AssertionError("atlas12-home "+who);
        }
        verify(QixiaRingGuide.ringAt(QixiaDimension.hubAnchor())==0,"atlas12-seven-homes-and-hub");
        var inn=QixiaScenery.plazaOf("qixia_jinbianxi_kezhan");
        fake.setPos(inn.getX(),inn.getY(),inn.getZ());
        verify(QixiaBarrier.lockedRing(fake)==2,"atlas12-chapter-by-site");
        QixiaPlayerData.setIdentity(fake,QixiaIdentity.LANTU);
        QixiaPlayerData.setChapter(fake,1);
        verify(!QixiaBarrier.blocked(fake),"atlas12-inn-after-chapter-one");
        var yard=QixiaScenery.UMBRELLA_COURT;
        verify(QixiaRingGuide.ringAt(yard.offset(15,0,15))==1 && QixiaScenery.roadProtected(yard.getX(),yard.getZ()),
                "atlas12-umbrella-clearance");
        int east=ShiliGalleryRuntime.X_MAX;
        fake.setPos(east,73,ShiliGalleryRuntime.centerZ(east));
        verify(QixiaBarrier.lockedRing(fake)==3 && east-ShiliGalleryRuntime.X_MIN+1==10000,"atlas12-gallery-extent");
        QixiaPlayerData.setChapter(fake,2);
        verify(!QixiaBarrier.blocked(fake),"atlas12-gallery-reachable");
        fake.setPos(east,73,ShiliGalleryRuntime.Z_BASE+160);
        verify(QixiaBarrier.lockedRing(fake)==QixiaBarrier.EDGE,"atlas12-gallery-edge-intact");
    }
}
