package com.guoman.dimension.nativeqa;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.boss.*;
import com.guoman.dimension.volumes.qixia.cast.*;
import com.guoman.dimension.volumes.qixia.epic.*;
import com.guoman.dimension.volumes.qixia.npc.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import java.util.*;

@EventBusSubscriber(modid=GuomanMod.MOD_ID,value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class StylePreview {
    private static final boolean ON=System.getenv("GUOMAN_FILM")==null && "NativeTest".equals(System.getProperty("guoman.nativePreview"))
            && "1".equals(System.getenv("GUOMAN_SCHOOLS"));
    private static final boolean SIDE="1".equals(System.getenv("GUOMAN_SIDE"));
    private static final int LENGTH=62;
    private static final List<EntityType<? extends Mob>> types = new ArrayList<>();
    private static final List<Mob> actors=new ArrayList<>();
    private static int time=-136,wait;
    private static volatile String mark="";
    private static volatile boolean ended, titles;
    private static final boolean ALL="1".equals(System.getenv("GUOMAN_ALL"));
    private static final Set<String> verified=new HashSet<>();
    private static void info(String s){System.out.println("[SwordPreview] "+s);}
    private static final int PICK=Integer.parseInt(System.getenv().getOrDefault("GUOMAN_STRIKE","0"));
    private static void stage(ServerLevel level,ServerPlayer player){
        for(var e:level.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(-16,259,-16,16,274,12)))e.discard();
        for(int x=-12;x<=12;x++)for(int z=-14;z<=6;z++) {
            var tile = (x==0||z==-4)?Blocks.POLISHED_ANDESITE:
                    (Math.abs(x)==6||z==-10?Blocks.DEEPSLATE_BRICKS:Blocks.STONE_BRICKS);
            level.setBlockAndUpdate(new BlockPos(x,262,z),tile.defaultBlockState());
            if(z==-10){
                level.setBlockAndUpdate(new BlockPos(x,263,z),Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                if(x%4==0)for(int h=264;h<270;h++)
                    level.setBlockAndUpdate(new BlockPos(x,h,z),Blocks.STRIPPED_MANGROVE_LOG.defaultBlockState());
                if(Math.abs(x)%4==2) level.setBlockAndUpdate(new BlockPos(x,264,z),Blocks.LANTERN.defaultBlockState());
                for(int dz=-1;dz<=1;dz++)level.setBlockAndUpdate(new BlockPos(x,269,z+dz),Blocks.DARK_PRISMARINE.defaultBlockState());
            }
        }
        player.setGameMode(GameType.CREATIVE);player.getAbilities().flying=false;player.onUpdateAbilities();
        player.setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);player.setItemSlot(EquipmentSlot.OFFHAND,ItemStack.EMPTY);
        level.setDayTime(4200);level.setWeatherParameters(10000,0,false,false);
        player.teleportTo(level,.5,263,.5,180,PICK==3?-7:10);
        QixiaHeroEntities.types().values().forEach(h->types.add(h.get()));
        types.add(QixiaElder.TYPE.get());
        types.add(HeartTigerEntities.type());
        types.add(QixiaFoeEntities.type(QixiaFoeVariant.HEI_XIAOHU));
        types.add(QixiaFoeEntities.type(QixiaFoeVariant.NIU_XUANFENG));
        types.add(QixiaFoeEntities.type(QixiaFoeVariant.ZHU_WUJIE));
        types.add(QixiaCastEntities.types().get(QixiaCastRole.MA_SANNIANG).get());
        types.add(QixiaHeroEntities.type(QixiaIdentity.DABEN));
        QixiaCastEntities.types().forEach((role,h)->{if(!types.contains(h.get()))types.add(h.get());});
        QixiaFoeEntities.types().forEach((role,h)->{if(role!=QixiaFoeVariant.JU_MANG&&role!=QixiaFoeVariant.QI_CAI_ZHU&&!types.contains(h.get()))types.add(h.get());});
    }
    @SubscribeEvent public static void server(ServerTickEvent.Post e){
        if(!ON||ended||e.getServer().getPlayerList().getPlayers().isEmpty())return;
        if(!e.getServer().getWorldPath(LevelResource.ROOT).normalize().endsWith("NativeTest"))return;
        var p=e.getServer().getPlayerList().getPlayers().getFirst();
        if(p.tickCount<20)return;
        ServerLevel l=p.serverLevel();
        try{
            if(++time==-130)stage(l,p);
            if(time==-88 || time==-32)p.teleportTo(l,.5,263,.5,180,PICK==3?-7:10);
            if(time<0)return;
            int section=time/LENGTH, tick=time%LENGTH;
            // 31 + 31 + 16 + 14 distinct strikes. Repeat only the seven named
            // pairs for one pass with move titles and HUD visible.
            int pick=ALL?(section<16?0:section<32?1:section<41?2:3):PICK;
            int page=ALL?section-(section<16?0:section<32?16:section<41?32:section<48?41:48):section;
            titles=ALL && section>=48;
            if(ALL && section==55){
                actors.forEach(Entity::discard);actors.clear();
                info((verified.size()==92?"PASS ":"FAIL ")+"unique="+verified.size()+" sections="+section);
                ended=true;return;
            }
            if(tick==0){
                actors.forEach(Entity::discard);actors.clear();
                if(page*2>=types.size() || page>=Integer.parseInt(System.getenv().getOrDefault("GUOMAN_PAGES","16"))){
                    info("PASS pages="+page);ended=true;return;
                }
                for(int col=0;col<2 && page*2+col<types.size();col++){
                    int id=page*2+col;
                    var a=types.get(id).create(l);
                    a.setInvulnerable(true);a.setPersistenceRequired();
                    float angle=SIDE? -78:(col==0? -20 : 20);
                    double gap=(page==5 || SIDE)?2.32:1.67;
                    a.moveTo(.5+(col==0?-gap:gap),263,page==5||SIDE||PICK==3?-5.42:-4.1,angle,0);
                    a.yHeadRot=a.yBodyRot=angle;
                    QixiaNpcLoadout.initial(a);
                    if(a instanceof QixiaFoeEntity f)QixiaFoeGear.equip(f);
                    if(id==13)a.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(QixiaFoeGear.BENLEI_STAFF.get()));
                    l.addFreshEntity(a);actors.add(a);
                    info(page+" "+id+" "+SwordSchools.school(a)+" "+a.getMainHandItem());
                }
            }
            for(int i=0;i<actors.size();i++){
                var a=actors.get(i);
                a.goalSelector.removeAllGoals(g->true);a.targetSelector.removeAllGoals(g->true);
                a.setTarget(null);a.setAggressive(true);a.getNavigation().stop();
                if(a instanceof NpcStance st)st.carryMode(NpcStance.READY);
                var patch=EpicFightCapabilities.getEntityPatch(a,EpicNpcPatches.Patch.class);
                var list=SwordSchools.strikes(a);var attack=list.get(pick%list.size());
                if(tick==13){
                    patch.playAnimationSynchronized(attack.animation(),0);
                    info("play "+attack.id()+" contact="+attack.load());
                }
                if(tick==13+attack.load()+1) {
                    String id=String.valueOf(patch.getAnimator().getPlayerFor(null).getRealAnimation().get().getRegistryName());
                    if(id.endsWith(attack.id()))verified.add(id);
                    info((id.endsWith(attack.id())?"PASS ":"FAIL ")+id);
                }
            }
            if(tick>=13 && tick<=55 && (PICK==3||ALL||tick%2==0||tick==23||tick==27))
                mark=(titles?4:pick)+"_"+page+"_"+(tick-13);
        }catch(Throwable ex){info("FAIL "+ex);ex.printStackTrace();ended=true;}
    }
    private static String prev="";
    @SubscribeEvent public static void client(ClientTickEvent.Post e) {
        if(!ON)return;
        Minecraft mc=Minecraft.getInstance();
        if(ended||++wait>6000){mc.stop();return;}
        if(mc.level==null||mc.player==null||mc.getOverlay()!=null)return;
        mc.options.hideGui=!titles && !"1".equals(System.getenv("GUOMAN_TITLES"));
        mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
        String s=mark;
        if(!s.isEmpty()&&!prev.equals(s)){
            prev=s;
            Screenshot.grab(mc.gameDirectory,(SIDE?"side_":ALL?"take_":"school_")+s+".png",mc.getMainRenderTarget(),msg->{});
        }
    }
}
