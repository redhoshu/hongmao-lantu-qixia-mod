package com.guoman.dimension.client.rig;
import net.minecraft.world.entity.Mob;
import com.guoman.dimension.volumes.qixia.boss.QixiaFoeEntity;
public final class RoleMotion {
    private RoleMotion(){}
    public static String clip(String rig,Mob actor,String mode){
        String role=rig;
        if(rig.equals("mo_jiao_bing"))
            role=actor instanceof QixiaFoeEntity f?f.variant().id():"lou_luo";
        return "flow_"+role+"_"+mode;
    }
}
