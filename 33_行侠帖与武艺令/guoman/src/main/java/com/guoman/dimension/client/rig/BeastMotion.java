package com.guoman.dimension.client.rig;

import com.guoman.dimension.volumes.qixia.boss.BeastStrikeGoal.Attack;
import com.guoman.dimension.volumes.qixia.boss.QixiaFoeEntity;

/** Stretch preparation and recoil separately, keeping the jaws shut on the server contact tick. */
final class BeastMotion {
    private BeastMotion() {}
    static boolean apply(QixiaFoeEntity e,RigModel model,RigPose pose,float partial) {
        long stamp=e.beastMotion();
        var move=Attack.decode(stamp);
        if(move==null)return false;
        float time=Math.max(0,(e.level().getGameTime()-(stamp>>>3))+partial);
        if(time>=move.total)return false;
        var base=model.clip("attack");
        if(base==null)return false;
        pose.reset(model);
        float strike=move==Attack.BITE||move==Attack.COIL?.75f:.72f;
        float t=time<move.wind?strike*time/move.wind:
                strike+(base.length-strike)*(time-move.wind)/(move.total-move.wind);
        pose.apply(model,base,t);
        float load=DrawMotion.ease(time,0,move.wind-4)*(1-DrawMotion.ease(time,move.wind-4,move.wind));
        float snap=DrawMotion.ease(time,move.wind-4,move.wind)*(1-DrawMotion.ease(time,move.wind,move.total-3));
        switch(move){
            case BITE -> {
                add(model,pose,"neck_low",-12*load+9*snap,0,0);
                add(model,pose,"head",9*load-6*snap,0,0);
                add(model,pose,"jaw",17*load,0,0);
            }
            case COIL -> {
                float sweep=load*32-snap*21;
                add(model,pose,"neck_base",3,sweep*.73f,load*8);
                add(model,pose,"neck_mid",0,sweep*.58f,-snap*11);
                add(model,pose,"head",snap*5,-sweep*.51f,0);
                for(int i=1;i<10;i++) add(model,pose,"tail_0"+i,0,-sweep*(.25f-i*.015f),0);
            }
            case FANG -> {
                add(model,pose,"fang_r",0,17*load-9*snap,0);
                add(model,pose,"fang_l",0,-17*load+9*snap,0);
                add(model,pose,"fore_r",-17*load+12*snap,13*load,0);
                add(model,pose,"fore_l",-10*load+7*snap,-8*load,0);
            }
            case POUNCE -> {
                add(model,pose,"abdomen",13*load-12*snap,0,0);
                add(model,pose,"thorax",8*load-10*snap,0,0);
                for(String side:new String[]{"l","r"}){
                    add(model,pose,"fore_"+side,-26*load+19*snap,0,0);
                    add(model,pose,"hind_"+side,18*load-12*snap,0,0);
                }
            }
        }
        return true;
    }
    private static void add(RigModel m,RigPose p,String joint,float x,float y,float z) {
        var id=m.indexOf(joint);
        if(id!=null){p.rot[id][0]+=x;p.rot[id][1]+=y;p.rot[id][2]+=z;}
    }
}
