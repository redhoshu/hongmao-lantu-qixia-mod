package com.guoman.dimension.client.fx;

import com.guoman.dimension.volumes.qixia.epic.SwordSchools;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.LivingEntity;
import com.guoman.dimension.client.rig.SevenBlade;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import java.util.LinkedHashMap;

/** A view of the native clip clock. No packets, detached timer, projectile or damage. */
public final class StrikeGlow {
    private StrikeGlow(){}
    private record Cut(float ticks,float load,float active,float reach,float lean,float gain){}
    private static final LinkedHashMap<LivingEntity,Cut> cuts=new LinkedHashMap<>();
    private static float lean(String name){
        return switch(name){
            case "red_thread","second","gate" -> -.25f;
            case "falling_sun","air","fire_wheel" -> 1.18f;
            case "dawn_thrust","dash","burning_sky" -> -1.06f;
            case "third","sunrise" -> .07f;
            default -> .39f;
        };
    }
    private record PlayerCut(SwordSchools.Strike move,float tick,int family,int ink){}
    private static final LinkedHashMap<net.minecraft.world.entity.player.Player,PlayerCut> playerCuts=new LinkedHashMap<>();
    static void players(float partial){
        var mc=Minecraft.getInstance();
        if(mc.player==null||mc.level==null)return;
        collect(mc.player,partial);
        for(var p:mc.level.players()){
            if(playerCuts.size()>=3+BladeLight.quality()*2)break;
            if(p!=mc.player)collect(p,partial);
        }
    }
    private static void collect(net.minecraft.world.entity.player.Player p,float partial){
        var mc=Minecraft.getInstance();
        if(!p.isAlive()||p.isSpectator()||p.isInvisibleTo(mc.player)||p.distanceToSqr(mc.player)>36*36||
            PlayerPaint.active(p)||com.guoman.dimension.client.rig.UnionField.seats(p.getId())>0||
            !com.guoman.dimension.volumes.qixia.epic.EpicWeapons.handles(p.getMainHandItem()))return;
        var patch=EpicFightCapabilities.getPlayerPatch(p);
        if(patch==null||!patch.isEpicFightMode())return;
        var a=patch.getAnimator().getPlayerFor(null);
        if(a==null || !(a.getRealAnimation().get() instanceof yesman.epicfight.api.animation.types.AttackAnimation motion))return;
        var strike=SwordSchools.playerTiming(motion.getRegistryName());if(strike==null)return;
        float tick=20f*net.minecraft.util.Mth.lerp(partial,a.getPrevElapsedTime(),a.getElapsedTime());
        if(tick<0||tick>=strike.ticks())return;
        int blade=SevenBlade.slot(p.getMainHandItem());
        int family=blade>=0?blade:switch(strike.school()){
            case "player_daben_staff"->14;case "player_niu_xuanfeng"->11;case "player_zhu_wujie"->12;
            case "player_ma_sanniang"->13;case "player_mo_dao"->8;default->6;
        };
        int rgb=blade>=0?SevenBlade.ink(blade):switch(family){
            case 14->0xffc44e;case 11->0xff873a;case 12->0x68cef5;case 13->0xe745a2;case 8->0xbf57eb;default->0x90df86;
        };
        playerCuts.put(p,new PlayerCut(strike,tick,family,rgb));
        if(family==0)cuts.put(p,new Cut(tick,strike.load(),strike.active(),(float)strike.engage(),lean(strike.motion()),PlayerSockets.first(p)?.56f:.92f));
    }
    private static final class Swipe extends ArtGeometry{
        Swipe(Matrix4f m,int detail){super(m,detail);}
        void play(PlayerCut cue,PlayerSockets at,float yaw){
            var s=cue.move;
            float f=cue.tick,t=sat((f-s.load()+1.5)/(s.active()+4.5)),w=sat((f-s.load()+4)/4)*(1-t);
            float a=w*(at.first()?.54f:1.0f),r=(float)s.engage(),lean=lean(s.motion());
            if(a<.01f)return;
            int rgb=cue.ink;
            var grip=at.main();var edge=at.tip();
            core(grip,edge,.068f,rgb,a);
            flash(edge,.211f,rgb,.97f*a,t*PI2);
            if(cue.family==0)return;
            boolean returning=s.motion().equals("second"),pole=cue.family==14;
            if(pole)core(grip,mix(grip,edge,-.65f),.074f,rgb,a);
            if(f+2<s.load())return;
            var origin=v(-.66f*s(yaw),1.09f,.66f*c(yaw));
            float dir=returning?-1:1,turn=1.57f+yaw+dir*(4.36f*t-1.43f);
            float width=cue.family==4||cue.family==11?.29f:.207f;
            float stage=sat((f-s.load()+2.26f)/(s.active()+3.81f));
            float intensity=s(stage*3.141593f)*(at.first()?.74f:1.21f);
            cutLine(v(0,1.2f,0),yaw,dir,stage,r*.91f,lean,rgb,intensity);
            // The tip is always anchored. The secondary arc describes the reach of the current stance.
            crescent(origin,r*.81f,r*.79f,turn,dir*2.99f,1.48f,lean,.16f,width,rgb,intensity);
            if(detail>0){
                if(cue.family==5||cue.family==4)bolt(grip,edge,(int)f,.46f,.035f,rgb,a);
                if(cue.family==3||cue.family==1)for(int i=0;i<4;i++){
                    var p=off(edge,c(i*2.41)*t,.72f*t,s(i*2.41)*t);
                    core(p,off(p,.016,.22f,.02),.043f,rgb,a);
                }
                if(cue.family==6||cue.family==2||cue.family==13||pole)
                    crescent(origin,r*.71f,r*.67f,turn-.17f,dir*2.82f,1.59f,lean+.24f,.33f,width*.68f,rgb,.69f*a);
            }
        }
    }
    private record Mark(String name,int family,int ink){}
    private record Frame(Mark mark,float time,float impact,float active,double range){}
    private static final java.util.Map<String,Mark> FINISHERS=java.util.Map.ofEntries(
            java.util.Map.entry("fire_wheel",new Mark("火舞旋风",0,0xff522b)),
            java.util.Map.entry("cold_fall",new Mark("冰天雪地",1,0x4bdcff)),
            java.util.Map.entry("purple_spiral",new Mark("紫气东来",2,0xce72ff)),
            java.util.Map.entry("rain_canopy",new Mark("大雨纷飞",3,0x659aff)),
            java.util.Map.entry("storm_break",new Mark("雷霆万钧",4,0xffbf27)),
            java.util.Map.entry("blue_lightning",new Mark("电闪雷鸣",5,0x55eaff)),
            java.util.Map.entry("wind_eye",new Mark("天旋地转",6,0x6bddcd)),
            java.util.Map.entry("burning_sky",new Mark("火舞旋风",7,0xffcb60)),
            java.util.Map.entry("eclipse",new Mark("黑心煞掌",8,0xd83c77)),
            java.util.Map.entry("black_sun",new Mark("暗无天日",9,0xa42ce4)),
            java.util.Map.entry("demon_palm",new Mark("天魔乱舞",10,0x8646ff)),
            java.util.Map.entry("both_axes",new Mark("力劈华山",11,0xff9c21)),
            java.util.Map.entry("orbit",new Mark("回旋飞锤",12,0xf073aa)),
            java.util.Map.entry("cold_silk",new Mark("蛇形剑",13,0xda52ab)),
            java.util.Map.entry("pillar",new Mark("震山棍",14,0xfca334))
    );
    private static final LinkedHashMap<Mob,Frame> batch=new LinkedHashMap<>();
    public static void sample(Mob actor,ResourceLocation clip,float elapsed) {
        var strike=SwordSchools.find(clip);
        if(strike==null || com.guoman.dimension.volumes.qixia.epic.ArtScore.match(strike)!=null)return;
        var move=FINISHERS.get(strike.motion());
        if(elapsed<0 || elapsed>=strike.ticks())return;
        var mc=Minecraft.getInstance();
        if(actor.level()!=mc.level || mc.player==null || actor.isInvisibleTo(mc.player)
                || mc.level.getEntity(actor.getId())!=actor || mc.player.distanceToSqr(actor)>36*36)return;
        if(strike.school().equals("hongmao")
                && SevenBlade.slot(actor.getMainHandItem())==0 && cuts.size()<8)
            cuts.put(actor,new Cut(elapsed,strike.load(),strike.active(),(float)strike.engage(),lean(strike.motion()),move==null?.94f:.76f));
        if(strike.school().equals("bai_mao")&&!com.guoman.dimension.volumes.qixia.epic.FireDuel.active(actor))
            whiteMove(actor,strike,elapsed);
        if(move==null)return;
        SkillScroll.windUp(actor,move.name,strike.load(),elapsed);
        // White Cat already draws the two hooked flame passes at the blade.
        // Keep the callout but skip the generic screen-crossing stroke.
        if(strike.school().equals("bai_mao"))return;
        if(batch.size()>=switch(BladeLight.quality()){case 0->2;case 1->4;default->8;} && !batch.containsKey(actor))return;
        batch.put(actor,new Frame(move,elapsed,strike.load(),strike.active(),strike.engage()));
    }
    // Re-time the chapter cues against the native contact window, never the wall clock.
    private static void whiteMove(Mob a,SwordSchools.Strike s,float time){
        float l=s.load();
        switch(s.motion()){
            case "old_sun" -> {
                MartialLibrary.layer(a,"fire_open","blade_glint",(time-l*.45f)/(l*.55f+1),-1,.92f);
                MartialLibrary.layer(a,"fire_open","blade_arc",(time-l+2)/(s.active()+6),-1,.91f);
            }
            case "falling_sun" -> {
                MartialLibrary.layer(a,"fire_open","blade_arc",(time-l+1)/(s.active()+5),0xffaf55,.96f);
                MartialLibrary.layer(a,"fire_kick","ground_pulse",(time-.35f)/5.4f,0xffb554,.77f);
                MartialLibrary.layer(a,"fire_kick","foot_sweep",(time-3)/4.5f,-1,.84f);
                // Three alternating boot sweeps. Stay on the brief 168–188 subrange
                // instead of squeezing all 18 kicks into the wind-up of a single strike.
                if(time>=5f&&time<11.6f){
                    float f=174+(time-7)*3;
                    float power=Math.min(1,(11.6f-time)*1.6f);
                    MartialLibrary.layer(a,"fire_kick","kick_train",(f-168)/93,-1,.81f*power);
                    MartialLibrary.layer(a,"fire_kick","kick_impact",(f-172)/87,-1,.8f*power);
                }
            }
            case "gate" -> {
                MartialLibrary.layer(a,"fire_break","blade_arc",(time-l+3)/(s.active()+6),-1,.79f);
                MartialLibrary.layer(a,"fire_open","parry_sparks",(time-l+1)/(s.active()+6),-1,.93f);
            }
            case "burning_sky" -> {
                MartialLibrary.layer(a,"fire_ten","flame_hook",time/(l-2),-1,.98f);
                MartialLibrary.layer(a,"fire_ten","flame_hook.2",(time-l+4)/(s.active()+10),-1,.92f);
                MartialLibrary.layer(a,"fire_ten","blade_arc",(time-l+1)/(s.active()+4),-1,.92f);
                MartialLibrary.layer(a,"fire_cloud","ground_pulse",(time-l-2)/(s.active()+6),-1,.53f);
                MartialLibrary.layer(a,"fire_ten","light_lance",(time-l+1)/(s.active()+9),-1,.68f);
            }
        }
    }
    static boolean ready(){return !playerCuts.isEmpty()||!batch.isEmpty()||!cuts.isEmpty();}
    static void clear(){batch.clear();cuts.clear();playerCuts.clear();}
    static void render(Vec3 eye,Matrix4f camera,float partial){
        for(var e:playerCuts.entrySet()){
            var a=e.getKey();var p=a.getPosition(partial).subtract(eye);
            float yaw=net.minecraft.util.Mth.rotLerp(partial,a.yBodyRotO,a.yBodyRot)*net.minecraft.util.Mth.DEG_TO_RAD;
            var matrix=new Matrix4f(camera).translate((float)p.x,(float)p.y,(float)p.z);
            new Swipe(matrix,p.lengthSqr()>22*22?0:BladeLight.quality()).play(e.getValue(),PlayerSockets.get(a,partial),yaw);
        }
        for(var e:cuts.entrySet()){
            var a=e.getKey();var c=e.getValue();
            if(!a.isAlive()||a.level()!=Minecraft.getInstance().level)continue;
            var p=a.getPosition(partial).subtract(eye);
            float angle=net.minecraft.util.Mth.rotLerp(partial,a.yBodyRotO,a.yBodyRot);
            var axis=new Matrix4f(camera).translate((float)p.x,(float)p.y,(float)p.z)
                    .rotateY((float)Math.toRadians(-angle));
            PrismStyle.slash(axis,c.ticks,c.load,c.active,c.reach,a.getBbHeight(),c.lean,c.gain,BladeLight.quality());
        }
        for(var entry:batch.entrySet()){
            var actor=entry.getKey();var f=entry.getValue();
            if(!actor.isAlive()||actor.level()!=Minecraft.getInstance().level)continue;
            var p=actor.getPosition(partial).subtract(eye);
            float angle=net.minecraft.util.Mth.rotLerp(partial,actor.yBodyRotO,actor.yBodyRot);
            var axis=new Matrix4f(camera).translate((float)p.x,(float)p.y,(float)p.z)
                    .rotateY((float)Math.toRadians(-angle));
            FireLight.accent(axis,f.mark.family,f.time,f.impact,f.active);
            QixiaSwordBurstFx.stroke(axis,f.mark.family,f.mark.ink,f.time,f.impact,f.active,
                    (float)f.range,actor.getBbHeight(),BladeLight.quality());
        }
    }
}
