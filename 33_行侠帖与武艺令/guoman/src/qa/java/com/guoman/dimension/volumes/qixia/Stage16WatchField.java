package com.guoman.dimension.volumes.qixia;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.*;
import net.minecraft.core.BlockPos;
import com.guoman.dimension.volumes.qixia.npc.*;

/** Runs only in the disposable QA save. Observes natural spawns, never calls spawn() on the tour. */
final class Stage16WatchField {
    private record View(String site,int x,int y,int z,int tx,int ty,int tz) {}
    private static final View[] route={
        new View("heihu_ya",0,9,24,0,2,7),
        new View("yuchan_palace",-33,6,27,-52,1,14),
        new View("jinbianxi_kezhan",24,10,28,35,6,19),
        new View("zhaozedi",16,14,28,16,7,8),
        new View("hongmao_villa",0,6,21,0,2,11),
        new View("liuqi_ge",1,7,23,0,5,19),
        new View("baota_shan",2,13,26,3,11,20),
        new View("baicao_gu",4,7,13,10,5,10),
        new View("kuailelin",-4,6,20,0,4,13),
        new View("seven_hall",0,8,36,0,3,15),
        new View("jade_gate",0,11,18,0,6,4),
        new View("taohualin",20,12,25,20,5,10),
        new View("chuanyun_dong",0,10,30,0,5,15),
        new View("duanbi_shan",0,10,28,0,5,12),
        new View("shili_gallery",23,9,-6,37,3,-6),
        new View("yezhulin",4,8,24,4,4,13),
        new View("zhangqi",6,9,28,8,6,16),
        new View("hanbing_cave",10,7,-5,24,2,-5),
        new View("shuilian_cave",-26,8,28,-26,3,12),
        new View("longquan_pubu",12,12,18,24,7,18)
    };
    private static final String ONLY=System.getenv("GUOMAN_ONLY_POSTS15");
    private static boolean on(View v){return ONLY==null||ONLY.isBlank()||Arrays.asList(ONLY.split(",")).contains(v.site);}
    private static final StringBuilder csv=new StringBuilder("site,post,actor,order,rank,x,y,z,yaw,ok\n");
    private static final Map<String,UUID> tags=new LinkedHashMap<>();
    private static int k,delay,wait;
    private static volatile int step;
    private static ServerLevel restore;
    private static Vec3 pos;
    private static float yaw,pitch;
    private static CameraType cam;
    private static boolean hide,may,fly,inst;
    private static GameType game;
    private static long day;
    private static String path(){return "qixia_"+route[k].site;}
    private static void snap(Minecraft mc,String file)throws IOException{
        try(var im=Screenshot.takeScreenshot(mc.getMainRenderTarget())){
            im.writeToFile(new File(mc.gameDirectory,"watches15-"+file+".png"));
        }
    }
    private static void locate(ServerPlayer p,ServerLevel w){
        var b=QixiaSites.of(path());var v=route[k];
        Vec3 eye=new Vec3(b.cx()+v.x+.5,b.padY()+1+v.y,b.cz()+v.z+.5);
        Vec3 t=new Vec3(b.cx()+v.tx+.5,b.padY()+1+v.ty,b.cz()+v.tz+.5).subtract(eye.add(0,1.62,0));
        float heading=(float)Math.toDegrees(Math.atan2(-t.x,t.z));
        float incline=(float)-Math.toDegrees(Math.atan2(t.y,t.horizontalDistance()));
        p.teleportTo(w,eye.x,eye.y,eye.z,heading,incline);
        p.getAbilities().flying=true;p.onUpdateAbilities();
        w.setDayTime(2400);
        System.out.println("QA15-TOUR "+path()+" at "+eye);
    }
    private static boolean inspect(ServerLevel w,boolean last){
        var book=Watchbook.get(w);
        var slots=JianghuRoster.at(path());
        var missing=new ArrayList<String>();
        for(var s:slots)if(JianghuPosts.member(w,s)==null)missing.add(s.key());
        if(!missing.isEmpty()&&!last)return false;
        if(!missing.isEmpty())System.out.println("QA06-FAIL missing "+path()+" "+missing+" built="+book.sites.get(path()));
        var occupants=new HashSet<BlockPos>();
        for(var s:slots){
            var m=JianghuPosts.member(w,s);if(m==null)continue;
            var feet=JianghuPosts.home(m);
            boolean valid=m.isAlive()&&feet!=null&&occupants.add(feet)
                    && w.getBlockState(feet.below()).isFaceSturdy(w,feet.below(),net.minecraft.core.Direction.UP)
                    && w.noCollision(m,m.getBoundingBox().move(Vec3.atBottomCenterOf(feet).subtract(m.position())).deflate(.02))
                    && w.getBlockState(feet).getFluidState().isEmpty();
            if(!valid)System.out.println("QA06-FAIL invalid post "+s.key()+" "+feet+" "+m.position());
            tags.put(s.key(),m.getUUID());
            csv.append(s.site()).append(',').append(s.key()).append(',').append(s.actor()).append(',')
                .append(s.order()).append(',').append(s.rank()).append(',').append(feet.getX()).append(',')
                .append(feet.getY()).append(',').append(feet.getZ()).append(',').append(s.yaw()).append(',').append(valid).append('\n');
            var around=w.getEntitiesOfClass(Mob.class,new AABB(feet).inflate(72),
                    x->x.isAlive()&&s.key().equals(JianghuPosts.key(x)));
            if(around.size()!=1)System.out.println("QA06-FAIL duplicate "+s.key()+" "+around.size());
        }
        try{Files.writeString(Path.of("watch15.csv"),csv.toString());}catch(Exception e){throw new RuntimeException(e);}
        System.out.println("QA06-PASS watch15-"+path()+" observed="+(slots.size()-missing.size())+"/"+slots.size());
        return true;
    }
    static boolean sample(Minecraft mc)throws Exception {
        if(!"1".equals(System.getenv("GUOMAN_WATCH15")))return true;
        var host=mc.getSingleplayerServer();
        if(host==null||mc.player==null||mc.getOverlay()!=null)return false;
        var p=host.getPlayerList().getPlayer(mc.player.getUUID());if(p==null)return false;
        if(step==0){
            if(mc.screen!=null)return false;
            hide=mc.options.hideGui;cam=mc.options.getCameraType();
            mc.options.hideGui=true;mc.options.setCameraType(CameraType.FIRST_PERSON);
            step=-1;host.execute(()->{
                restore=p.serverLevel();pos=p.position();yaw=p.getYRot();pitch=p.getXRot();game=p.gameMode.getGameModeForPlayer();
                may=p.getAbilities().mayfly;fly=p.getAbilities().flying;inst=p.getAbilities().instabuild;
                var w=host.getLevel(QixiaDimension.DIMENSION);day=w.getDayTime();
                p.setGameMode(GameType.CREATIVE);p.getAbilities().flying=true;p.onUpdateAbilities();step=1;
            });
        }else if(step==1){
            while(k<route.length&&!on(route[k]))k++;
            if(k==route.length){
                step=-1;host.execute(()->{
                    var w=host.getLevel(QixiaDimension.DIMENSION);
                    if(tags.size()!=new HashSet<>(tags.values()).size()||ONLY==null&&tags.size()!=JianghuRoster.all().size())
                        throw new AssertionError("watch15 actor total "+tags.size());
                    System.out.println("QA06-PASS watch15-unique "+tags.size());
                    var book=Watchbook.get(w);
                    tags.forEach((key,id)->{
                        if(!id.equals(book.posts.get(key).actor()))throw new AssertionError("missing after unload "+key);
                    });
                    if(ONLY==null)p.getPersistentData().putInt("qa15_posts",tags.size());
                    System.out.println("QA06-PASS watch15-after-unload "+tags.size());
                    p.teleportTo(restore,pos.x,pos.y,pos.z,yaw,pitch);
                    p.setGameMode(game);p.getAbilities().mayfly=may;p.getAbilities().flying=fly;
                    p.getAbilities().instabuild=inst;p.onUpdateAbilities();w.setDayTime(day);step=4;
                });
                mc.options.hideGui=hide;mc.options.setCameraType(cam);wait=0;
            }else {
                delay=wait=0;step=-1;host.execute(()->{locate(p,host.getLevel(QixiaDimension.DIMENSION));step=2;});
            }
        }else if(step==2){
            if(++wait%10!=0 || wait<92)return false;
            step=-1;host.execute(()->{
                if(inspect(p.serverLevel(),wait>430))step=3;else step=2;
            });
        }else if(step==3){
            if(++delay<38)return false;
            snap(mc,route[k].site);k++;step=1;
        }else if(step==4 && ++wait>130){
            return true;
        }
        return false;
    }
}
