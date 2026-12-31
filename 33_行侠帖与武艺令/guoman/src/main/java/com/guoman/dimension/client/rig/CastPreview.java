package com.guoman.dimension.client.rig;

import java.util.WeakHashMap;
import net.minecraft.world.entity.Mob;
import com.guoman.dimension.volumes.qixia.fx.InkPath;

/** Only affects the detached models owned by the journal or the render test. */
public final class CastPreview {
    private record Frame(String clip,float seconds,boolean strike){}
    private static final WeakHashMap<Mob,Frame> frames=new WeakHashMap<>();
    private static final WeakHashMap<Mob,Float> reaching=new WeakHashMap<>();
    private static final WeakHashMap<Mob,org.joml.Vector3f[]> blades=new WeakHashMap<>();
    // Save the solved sword ends in actor-local coordinates for all three gallery cameras.
    static void measureSword(Mob actor,org.joml.Matrix4f unview,org.joml.Matrix4f weapon,int slot,float height){
        var f=frames.get(actor);
        if(f==null||!f.strike||height<=0||blades.containsKey(actor))return;
        var matrix=new org.joml.Matrix4f().rotateY((actor.yBodyRot-180)*(float)(Math.PI/180.0)).mul(unview).mul(weapon);
        var ends=new org.joml.Vector3f[]{
            matrix.transformPosition(0,SevenBlade.tip(slot),0,new org.joml.Vector3f()).div(height),
            matrix.transformPosition(0,-SevenBlade.tail(slot),0,new org.joml.Vector3f()).div(height)};
        if(ends[0].isFinite()&&ends[1].isFinite())blades.put(actor,ends);
    }
    public static org.joml.Vector3f[] swordEnds(Mob actor){return blades.get(actor);}
    record Form(InkPath form,float phase){}
    private static final WeakHashMap<Mob,Form> forms=new WeakHashMap<>();
    /** Apply after show() to sample a full signature move on a detached journal actor. */
    public static void form(Mob npc,InkPath form,float phase){
        if(form==null || !Float.isFinite(phase))forms.remove(npc);
        else forms.put(npc,new Form(form,Math.clamp(phase,0f,1f)));
    }
    static Form formOf(Mob e){return forms.get(e);}
    /** Deterministic preview of the back-to-palm path. Negative clears it. */
    public static void reach(Mob npc,float progress){
        if(progress<0 || !Float.isFinite(progress))reaching.remove(npc);
        else reaching.put(npc,Math.min(1f,progress));
    }
    static float reachOf(Mob npc){return reaching.getOrDefault(npc,-1f);}
    static boolean posed(Mob e){return frames.containsKey(e);}
    static boolean turn(Mob e,boolean live){
        var f=frames.get(e);
        return f==null?live:f.clip.endsWith("_turn");
    }
    static boolean wind(Mob e,boolean live){
        var f=frames.get(e);
        return f==null?live:f.clip.endsWith("_wind");
    }
    public static void show(Mob npc,String clip,float seconds){
        show(npc,clip,seconds,false);
    }
    // Profile clips have distinct names (e.g. attack_thunder_cut, swing:sword).
    // The gallery knows when it picked an armed pose; do not infer this from the name alone.
    public static void show(Mob npc,String clip,float seconds,boolean strike){
        forms.remove(npc);
        reaching.remove(npc);blades.remove(npc);
        if(clip==null) frames.remove(npc);
        else frames.put(npc,new Frame(clip,seconds,strike));
    }
    static void apply(Mob npc,RigModel model,RigPose pose) {
        Frame frame=frames.get(npc);
        if(frame==null)return;
        var clip=model.clip(frame.clip);
        if(clip==null)return;
        pose.reset(model);
        pose.apply(model,clip,frame.seconds%Math.max(.05f,clip.length));
    }
    static boolean drawing(Mob e){
        var f=frames.get(e);
        return f!=null && (f.strike||f.clip.endsWith("_lead")||f.clip.endsWith("_turn")||f.clip.endsWith("_wind")||f.clip.equals("attack"));
    }
    static float phase(Mob e,RigModel model,float fallback){
        var f=frames.get(e);
        if(f==null)return fallback;
        var clip=model.clip(f.clip);
        if(clip==null||!(f.strike||f.clip.endsWith("_lead")||f.clip.endsWith("_turn")||f.clip.equals("attack")))return 0;
        return (f.seconds/Math.max(.05f,clip.length))%1f;
    }
    /** Measure a frozen creature at its real pose, not its (often much smaller) collision box.
     * Returns the eight corners of each solid in units of actor height; called on selection only. */
    public static org.joml.Vector3f[] corners(Mob actor,RigModel model,String focus){
        var pose=new RigPose(model.bones().length);
        pose.reset(model);
        apply(actor,model,pose);
        var transforms=new org.joml.Matrix4f[model.bones().length];
        var points=new java.util.ArrayList<org.joml.Vector3f>();
        float radians=(float)(Math.PI/180.0);
        for(int i=0;i<transforms.length;i++){
            var bone=model.bones()[i];
            var tx=new org.joml.Matrix4f();
            if(bone.parent>=0&&bone.parent<i)tx.set(transforms[bone.parent]);
            transforms[i]=tx;
            var p=bone.pivot;
            var r=pose.rot[i];
            var s=pose.scl[i];
            var t=pose.pos[i];
            tx.translate(p[0],p[1],p[2]).rotateZYX(r[2]*radians,r[1]*radians,r[0]*radians)
              .scale(s[0],s[1],s[2]).translate(t[0]-p[0],t[1]-p[1],t[2]-p[2]);
            if(focus!=null&&!bone.name.equals(focus))continue;
            for(var box:bone.cubes){
                var mat=new org.joml.Matrix4f(tx);
                p=box.pivot;r=box.rot;
                mat.translate(p[0],p[1],p[2]).rotateZYX(r[2]*radians,r[1]*radians,r[0]*radians).translate(-p[0],-p[1],-p[2]);
                for(int corner=0;corner<8;corner++){
                    var v=new org.joml.Vector3f((corner&1)==0?box.min[0]:box.max[0],(corner&2)==0?box.min[1]:box.max[1],(corner&4)==0?box.min[2]:box.max[2]);
                    mat.transformPosition(v);
                    points.add(v.sub(0,model.foot(),0).div(Math.max(model.height(),1)));
                }
            }
        }
        return points.toArray(org.joml.Vector3f[]::new);
    }
    private CastPreview(){}
}
