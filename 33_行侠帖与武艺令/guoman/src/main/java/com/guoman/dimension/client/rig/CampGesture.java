package com.guoman.dimension.client.rig;

import com.guoman.dimension.client.DramaHud;
import com.guoman.dimension.volumes.qixia.fx.Beat;
import com.guoman.dimension.volumes.qixia.npc.CampLife;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.common.util.TriState;
import java.util.*;
import static com.guoman.dimension.client.rig.StageDance.Step.*;

@EventBusSubscriber(modid="guoman", value=Dist.CLIENT)
public final class CampGesture {
    private record Gesture(Beat signal,int start){}
    private static final Map<Mob,Gesture> active=new WeakHashMap<>();
    public static void accept(Entity e,Beat b){
        if(!(e instanceof Mob m))return;
        if(b.value()==CampLife.YIELD)active.remove(m);
        else active.put(m,new Gesture(b,m.tickCount));
    }
    private static Gesture current(Mob m){
        var a=active.get(m);
        if(a!=null && (m.isDeadOrDying() || m.tickCount-a.start>=a.signal.ticks() || m.tickCount<a.start)){
            active.remove(m);return null;
        }
        return a;
    }
    private static boolean playing(Mob m,Gesture a){
        return a!=null && !m.isUsingItem() && !m.swinging && m.hurtTime<=4 && !CastPreview.posed(m)
            && DramaHud.motion(m)==null;
    }
    static Mood face(Mob m){
        var a=current(m);
        if(!playing(m,a))return null;
        return switch(a.signal.value()){
            case CampLife.FLEE -> Mood.SURPRISE;
            case CampLife.PLEA -> Mood.WEAK;
            case CampLife.CALL -> Mood.CAST;
            case CampLife.AID -> Mood.GUARD;
            default -> Mood.ALERT;
        };
    }
    static StageDance.Action action(Mob m,String rig,float partial){
        var a=current(m);
        if(!playing(m,a))return null;
        var phase=a.signal.value();
        float age=m.tickCount-a.start+partial;
        float t=Math.clamp(age/a.signal.ticks(),0f,1f);
        float edge=Math.min(1,(1-t)*6)*Math.min(1,t*6);
        if(phase==CampLife.PLEA){
            return new StageDance.Action(WATCH,KNEEL,edge*(.94f+.06f*(float)Math.sin(age*.28)),0,age);
        }
        if(phase==CampLife.FLEE){
            return new StageDance.Action(RUN_A,RUN_B,.5f+.5f*(float)Math.sin(age*.76),0,age);
        }
        if(phase!=CampLife.ENTER){
            return new StageDance.Action(WATCH,phase==CampLife.CALL?CALL_OUT:SAVE,edge,0,age);
        }
        StageDance.Step first=switch(rig){
            case "hongmao"->LUNGE; case "lantu"->CLOUD; case "daben"->SINK;
            case "dada"->SAVE; case "doudou"->FIRE; case "shali"->LEFT; case "tiaotiao"->TURN;
            case "hei_xinhu"->PALM; case "hei_xiaohu"->GUARD; case "ma_sanniang"->TAKE;
            case "gong_shou"->SET; case "bai_mao"->CLOUD; case "zhu_wujie"->SINK;
            default->switch(Math.floorMod(rig.hashCode(),4)){case 0->SET;case 1->GUARD;case 2->SAVE;default->FIRE;};
        };
        StageDance.Step last=switch(rig){
            case "daben","hei_xinhu","zhu_wujie" -> PALM;
            case "doudou","dada","bai_mao" -> SAVE;
            case "lantu","shali","ma_sanniang" -> LEFT;
            default -> SET;
        };
        if(t<.31f)return new StageDance.Action(WATCH,first,t/.31f,0,age);
        if(t<.68f)return new StageDance.Action(first,last,(t-.31f)/.37f,0,age);
        return new StageDance.Action(last,WATCH,(t-.68f)/.32f,0,age);
    }
    @SubscribeEvent public static void bubble(RenderNameTagEvent event){
        if(!(event.getEntity() instanceof Mob m))return;
        var a=current(m);
        var mc=Minecraft.getInstance();
        if(a==null || mc.player==null || mc.options.hideGui || m.level()!=mc.level || m.isInvisibleTo(mc.player)
                || m.distanceToSqr(mc.player)>20*20 || mc.screen!=null || !mc.player.hasLineOfSight(m))return;
        var b=a.signal;
        String color=switch(b.value()){
            case CampLife.CALL -> "§6";case CampLife.AID -> "§b";case CampLife.PLEA -> "§e";
            case CampLife.FLEE -> "§c";default -> "§a";};
        event.setContent(Component.literal(b.line().isEmpty()?"§f"+b.label():color+b.line()));
        event.setCanRender(TriState.TRUE);
    }
}
