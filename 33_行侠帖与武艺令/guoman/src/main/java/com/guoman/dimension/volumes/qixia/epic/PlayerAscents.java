package com.guoman.dimension.volumes.qixia.epic;

import com.guoman.dimension.volumes.qixia.combat.QixiaMotion;
import net.minecraft.server.level.ServerPlayer;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationManager.AnimationBuilder;
import yesman.epicfight.api.animation.types.EntityState;
import yesman.epicfight.api.animation.types.MainFrameAnimation;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import static java.lang.Math.*;

/** Server timeline for learned moves. The EF clip has no collider or movement
 * track. Vanilla collisions apply to the real velocity sent to the player. */
public final class PlayerAscents {
    private PlayerAscents(){}
    private record Form(AnimationAccessor<MainFrameAnimation> clip,int lead,Qinggong.Step style){}
    private static volatile Map<String,Form> forms=Map.of();
    private record Ground(AnimationAccessor<MainFrameAnimation> clip,int lead,int returnTime){}
    private static volatile Map<String,Ground> stances=Map.of();
    private static final class LeadIn extends MainFrameAnimation {
        @Override public void modifyPose(yesman.epicfight.api.animation.types.DynamicAnimation a,
                yesman.epicfight.api.animation.Pose pose,
                yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch<?> actor,float time,float partial){
            super.modifyPose(a,pose,actor,time,partial);
            if(actor.isLogicalClient())BodyTurn.player(actor.getOriginal(),pose,time);
        }
        LeadIn(AnimationAccessor<MainFrameAnimation> clip){
            super(.09f,clip,Armatures.BIPED);
            stateSpectrumBlueprint.clear().newTimePair(0,Float.MAX_VALUE)
                    .addState(EntityState.UPDATE_LIVING_MOTION,false)
                    .addState(EntityState.COMBO_ATTACKS_DOABLE,false)
                    .addState(EntityState.SKILL_EXECUTABLE,false)
                    .addState(EntityState.INACTION,true);
        }
    }
    static void register(AnimationBuilder builder){
        Map<String,Form> map=new HashMap<>();
        try(var file=Objects.requireNonNull(PlayerAscents.class.getResourceAsStream("/guoman/ascents.tsv"));
            var lines=new BufferedReader(new InputStreamReader(file,StandardCharsets.US_ASCII))){
            for(String line;(line=lines.readLine())!=null;){
                if(line.isBlank())continue;
                String[] row=line.split("\t");
                var profile=Objects.requireNonNull(Qinggong.profile(row[0]),row[0]);
                AnimationAccessor<MainFrameAnimation> clip=builder.nextAccessor("qixia/ascent/"+row[0],LeadIn::new);
                var form=new Form(clip,Integer.parseInt(row[1]),profile);
                if(map.put(row[0],form)!=null || form.lead<18 || form.lead>65)throw new IllegalStateException(line);
            }
        }catch(IOException e){throw new UncheckedIOException(e);}
        var floor=new HashMap<String,Ground>();
        try(var file=Objects.requireNonNull(PlayerAscents.class.getResourceAsStream("/guoman/ground_forms.tsv"));
            var lines=new BufferedReader(new InputStreamReader(file,StandardCharsets.US_ASCII))){
            for(String line;(line=lines.readLine())!=null;){
                if(line.isBlank())continue;
                String[] row=line.split("\t");
                if(row.length!=4 || !move(row[0]).isEmpty())throw new IllegalArgumentException(line);
                AnimationAccessor<MainFrameAnimation> clip=builder.nextAccessor("qixia/form/"+row[1],LeadIn::new);
                var pose=new Ground(clip,Integer.parseInt(row[2]),Integer.parseInt(row[3]));
                if(floor.put(row[0],pose)!=null || pose.lead<6 || pose.lead>160 || pose.returnTime<3)
                    throw new IllegalStateException(line);
            }
        }catch(IOException e){throw new UncheckedIOException(e);}
        try(var file=Objects.requireNonNull(PlayerAscents.class.getResourceAsStream("/guoman/follow.tsv"));
            var lines=new BufferedReader(new InputStreamReader(file,StandardCharsets.US_ASCII))){
            for(String line;(line=lines.readLine())!=null;){
                if(line.isBlank())continue;
                String[] row=line.split("\t");
                AnimationAccessor<MainFrameAnimation> clip=builder.nextAccessor("qixia/flow/"+row[1],LeadIn::new);
                var follow=new Ground(clip,Integer.parseInt(row[2]),Integer.parseInt(row[3]));
                var score=Objects.requireNonNull(com.guoman.dimension.volumes.qixia.combat.BladePath.of(row[0]));
                if(follow.returnTime<score.tail()+4)throw new IllegalArgumentException(line);
                floor.put(row[0],follow);
            }
        }catch(IOException e){throw new UncheckedIOException(e);}
        forms=Map.copyOf(map);
        stances=Map.copyOf(floor);
    }
    public static String move(String art){
        return switch(art){
            case "changhong.hongmao_core","changhong.hongmao_ult","huowu.shier","huowu.shisan",
                    "huowu.tianditongshou","changhong.wanfochaozong" -> "fire_wheel";
            case "changhong.feilongzaitian","changhong.caihongmantian" -> "falling_sun";
            case "bingpo.lantu_core","bingpo.lantu_ult","bingpo.bingfengqianli" -> "cold_fall";
            case "bingpo.baifenghuichao","bingpo.tiannvsanhua" -> "moon_cross";
            case "ziyun.shali_core","ziyun.shali_ult" -> "purple_spiral";
            case "ziyun.zixiamantian","ziyun.ziyuntianzhao","ziyun.fengjuancanyun" -> "cloud_hook";
            case "benlei.daben_core","benlei.daben_ult","benlei.leitingwanjun" -> "storm_break";
            case "benlei.qianlongchuhai" -> "cloud_hammer";
            case "qingguang.tiaotiao_core","qingguang.tiaotiao_ult","qingguang.qinglongjiangmo" -> "blue_lightning";
            case "qingguang.yingjichangkong","qingguang.qingguangzaitian" -> "swallow_dive";
            case "yuhua.doudou_core" -> "rain_canopy";
            case "yuhua.dayufenfei","yuhua.baofengzhouyu" -> "rain_drop";
            case "xuanfeng.dada_core","xuanfeng.dada_ult","xuanfeng.fengqiyunyong","xuanfeng.tianxuandizhuan" -> "wind_eye";
            case "xuanfeng.xuanfengsiqi","xuanfeng.fengjuancanyun" -> "bamboo_bend";
            case "mojiao.tianmoluanwu" -> "black_sun";
            case "mojiao.wanqiguizong" -> "demon_palm";
            default -> "";
        };
    }
    public static QixiaMotion timing(String art,QixiaMotion motion){
        var floor=stances.get(art);
        if(floor!=null)return new QixiaMotion(motion.style(),floor.lead+floor.returnTime,motion.chainWindow(),
                motion.chainLength(),motion.pressure(),floor.lead);
        Form form=forms.get(move(art));
        if(form==null || form.lead==motion.contactTick())return motion;
        return new QixiaMotion(motion.style(),form.lead+18,motion.chainWindow(),
                motion.chainLength(),motion.pressure(),form.lead);
    }
    public static boolean hasAnimation(String art){
        return stances.containsKey(art)||forms.containsKey(move(art));
    }
    public static void ground(ServerPlayer p,String art,int ticks,boolean start){
        var clip=stances.get(art);
        if(clip==null || p.connection==null || p.isRemoved() || (start && ticks!=clip.lead))return;
        var patch=EpicFightCapabilities.getServerPlayerPatch(p);
        if(patch==null)return;
        if(start)patch.playAnimationSynchronized(clip.clip,0);
        else patch.stopPlaying(clip.clip);
    }
    public static final class Flight {
        private final Form form;
        private Flight(Form form){this.form=form;}
        public void cancel(ServerPlayer p){
            var patch=EpicFightCapabilities.getServerPlayerPatch(p);
            if(patch!=null && !p.isRemoved() && p.connection!=null)patch.stopPlaying(form.clip);
        }
    }
    public static Flight begin(ServerPlayer p,String art,int ticks){
        if(stances.containsKey(art))return null;
        String motion=move(art);
        if(motion.isEmpty())return null;
        if(com.guoman.dimension.volumes.qixia.QixiaWeaponGrades.isStaff(p.getMainHandItem())){
            if(ticks!=58)return null;
            motion="pillar";
        }
        Form form=forms.get(motion);
        var patch=EpicFightCapabilities.getServerPlayerPatch(p);
        if(patch==null || form==null || form.lead!=ticks)return null;
        patch.playAnimationSynchronized(form.clip,0);
        return new Flight(form);
    }
}
