package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.client.fx.*;
import com.guoman.dimension.volumes.qixia.combat.CombatStroke;
import com.guoman.dimension.volumes.qixia.fx.*;
import com.guoman.dimension.volumes.qixia.npc.*;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.Vec3;

/** Integrated QA only. Real tracking and packet delivery, staged targeting, no changes to persistent combat data. */
final class Stage11Field {
    // Supervise the suspended sparring fixtures from a clear, disposable camera perch.
    // Tree canopies in random spawn chunks can otherwise genuinely block a weapon exchange.
    private static net.minecraft.core.BlockPos perch;
    private static Vec3 home;
    static void perch(MinecraftServer server,boolean enter){
        if(!server.isSingleplayer()||server.getPlayerCount()!=1)return;
        var p=server.getPlayerList().getPlayers().getFirst();var l=p.serverLevel();
        if(enter){
            home=p.position();
            perch=new net.minecraft.core.BlockPos(p.getBlockX(),l.getMaxBuildHeight()-40,p.getBlockZ());
            if(!l.isEmptyBlock(perch))throw new AssertionError("occupied camera perch");
            l.setBlockAndUpdate(perch,net.minecraft.world.level.block.Blocks.GLASS.defaultBlockState());
            p.teleportTo(perch.getX()+.5,perch.getY()+1.,perch.getZ()+.5);
        }else if(home!=null){
            p.teleportTo(home.x,home.y,home.z);
            if(l.getBlockState(perch).is(net.minecraft.world.level.block.Blocks.GLASS))l.removeBlock(perch,false);
            home=null;
        }
    }
    static volatile boolean request;
    static volatile int actor=-1,index=-1;
    static int poseMask,lightMask;
    private static final String[] MOBS={"hero_hongmao","hero_lantu","hero_shali","hero_daben","hero_doudou",
        "hero_tiaotiao","hero_dada","hei_xiaohu","hero_hongmao"};
    private static Mob m;
    private static int tick;
    private static Vec3 end;
    private static final int[] frames=new int[10];
    static void server(MinecraftServer server){
        if(!request||!server.isSingleplayer()||server.getPlayerCount()!=1)return;
        var p=server.getPlayerList().getPlayers().getFirst();
        var level=p.serverLevel();
        int i=tick/36,t=tick%36;
        if(i==10){request=false;return;}
        boolean local=i==9;
        var art=Stage11Board.ARTS[local?1:i];
        if(t==0){
            Vec3 origin=p.getEyePosition().add(1.41,4,5.2);
            if(!local){
                m=Stage08Probe.mob(level,MOBS[i]);
                m.setNoAi(true);m.setNoGravity(true);
                m.moveTo(origin.x,origin.y,origin.z,117,0);
                QixiaNpcLoadout.ensure(m);m.setAggressive(true);
                ((NpcStance)m).carryMode(NpcStance.READY);
                level.addFreshEntity(m);
            }
            actor=local?p.getId():m.getId();index=i;
            end=local?p.getEyePosition().add(p.getLookAngle().scale(4.6)):origin.add(-3.22,.96,0);
        }
        LivingEntity who=local?p:m;
        if(!local){
            m.setDeltaMovement(Vec3.ZERO);m.setYRot(117);m.setYBodyRot(117);m.setYHeadRot(117);
            ((NpcStance)m).carryMode(NpcStance.READY);
        }
        if(t==6&&local&&p.hasPermissions(2)){
            server.getCommands().performPrefixedCommand(p.createCommandSourceStack(),"qixiafx form baifeng");
            System.out.println("QA11-PREVIEW command");
        }
        if(t==6&&(!local||!p.hasPermissions(2)))CombatStroke.wind(who,art,-1,1f,10,end);
        if(t==16&&(!local||!p.hasPermissions(2)))CombatStroke.resolve(who,end,()->{});
        if(t==35&&!local)m.discard();
        tick++;
    }
    static String sample(Minecraft mc){
        int i=index;
        if(i<0||mc.level==null||!(mc.level.getEntity(actor) instanceof LivingEntity e))return null;
        var pose=FormMotion.sample(e,0);
        if(pose==null||pose.form()!=InkPath.of(Stage11Board.ARTS[i==9?1:i]))return null;
        if(BladeLight.active(actor,BladeSignal.FOCUS))poseMask|=1<<i;
        if(BladeLight.active(actor,BladeSignal.CAST))lightMask|=1<<i;
        float phase=pose.phase();
        int band=phase<.2?0:phase<.36?1:phase<.47?2:phase<.61?3:phase<.76?4:5;
        if((frames[i]&(1<<band))!=0)return null;
        frames[i]|=1<<band;
        return "world11-"+i+"-"+band;
    }
}
