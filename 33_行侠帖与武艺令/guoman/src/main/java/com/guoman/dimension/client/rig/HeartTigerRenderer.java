package com.guoman.dimension.client.rig;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.client.anim.UltimateKata;
import com.guoman.dimension.client.fx.FormMotion;
import com.guoman.dimension.volumes.qixia.boss.HeartTigerEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.WeakHashMap;

/** The performance rig has two bare paws, a sculpted face and its own palm-strike tracks. */
public final class HeartTigerRenderer extends EntityRenderer<HeartTigerEntity> {
    private static final RigProfile PROFILE = RigProfiles.of("hei_xinhu");
    private static final ResourceLocation RIG = ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, "rig/hei_xinhu.json");
    private static final ResourceLocation SKIN = ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, RigProfiles.texture("hei_xinhu"));
    private final RigMesh skin = new RigMesh();
    private final WeakHashMap<HeartTigerEntity,RigState> states = new WeakHashMap<>();
    private final RigEquipment equipment;
    private RigModel model;
    private RigPose action;
    private RigPose transition;

    public HeartTigerRenderer(EntityRendererProvider.Context context) {
        super(context);
        equipment = new RigEquipment(context, PROFILE.rig());
        shadowRadius = .64f;
    }

    @Override public ResourceLocation getTextureLocation(HeartTigerEntity actor) { return SKIN; }

    @Override
    public void render(HeartTigerEntity actor, float yaw, float partial, PoseStack matrices,
                       MultiBufferSource out, int light) {
        if(FireTheatre.current(actor)==null)super.render(actor, yaw, partial, matrices, out, light);
        equipment.anchor(matrices);
        RigModel active = RigModel.get(RIG);
        if (active == null) return;
        if (model != active) {
            states.clear();
            model = active;
            action = new RigPose(model.bones().length);
            transition = new RigPose(model.bones().length);
        }
        RigState state = states.computeIfAbsent(actor, e -> new RigState(model));
        boolean topple = state.update(model, PROFILE, actor, partial);
        RigPose pose = state.pose();
        CastPreview.apply(actor,model,pose);
        float unit = PROFILE.targetHeight()/model.height();
        boolean equipped = equipment.active(actor) || equipment.hasPins();
        float attack = state.propPhase(model,PROFILE,actor,partial);
        if (equipped) {
            equipment.begin(actor,model,pose,state,partial,unit,
                    CastPreview.posed(actor) ? CastPreview.drawing(actor) : state.attacking(),
                    CastPreview.phase(actor,model,attack));
        }
        if (!equipment.epicPose() && !CastPreview.posed(actor) && actor.isAlive() && !state.staggered()) {
            var live = FormMotion.sample(actor,partial);
            if (live != null) {
                animateCast(pose,live,FormMotion.chargeProgress(actor,partial));
            } else if (actor.isBlocking()) {
                mix(pose,"school_guard",((actor.tickCount+partial)%20)/20,.88f);
            } else if (state.attacking() && !state.winding() && attack>0 && attack<1) {
                mix(pose,state.turning() ? "school_return" : "school_cut",attack,
                        .84f*ramp(attack,0,.15f)*(1-ramp(attack,.72f,1)));
            }
        }
        float brace=com.guoman.dimension.client.chord.GatherView.resistance(actor,partial);
        if(brace>0)mix(pose,"school_guard",((actor.tickCount+partial)%20)/20,brace);
        var fire=equipment.cue();
        if(fire!=null && !fire.theatre()){
            int glow=Math.round(13*FirePose.pulse(fire.f(),1884,1902,2250,2286));
            light=net.minecraft.client.renderer.LightTexture.pack(Math.max(glow,net.minecraft.client.renderer.LightTexture.block(light)),
                    net.minecraft.client.renderer.LightTexture.sky(light));
        }
        Mood mood = Mood.animate(actor,model,pose,state,partial);
        if(fire!=null && mood==Mood.SURPRISE) WhiteSpeech.startle(model,pose,fire.f());
        Integer jaw = model.indexOf("jaw");
        if (jaw != null) {
            float open = Math.clamp(pose.rot[jaw][0]/6,0,1);
            pose.pos[jaw][1] -= .25f*open;
            pose.scl[jaw][1] += .84f*open;
        }
        matrices.pushPose();
        matrices.mulPose(Axis.YP.rotationDegrees(180-FirePose.bodyYaw(actor,partial)));
        matrices.scale(unit,unit,unit);
        if(equipped)equipment.step(matrices,model.height());
        if (topple) matrices.mulPose(Axis.XP.rotationDegrees(-84*Math.min(1,actor.deathTime/12f)));
        matrices.translate(0,-model.foot(),0);
        int overlay = OverlayTexture.pack(OverlayTexture.u(0),OverlayTexture.v(actor.hurtTime>0));
        VertexConsumer buf = out.getBuffer(RenderType.entityCutoutNoCull(SKIN));
        // Finish the skin before any equipment can switch the buffer's render type.
        for (int pass=0; pass<(equipped ? 2 : 1); pass++) {
            for (int i=0; i<model.bones().length; i++) {
                if (model.bones()[i].parent<0)
                    bone(i,actor,matrices,buf,out,pose,mood,light,overlay,unit,pass==1,equipped);
            }
        }
        matrices.popPose();
    }

    private void animateCast(RigPose pose, FormMotion.Pose live, float charge) {
        // The charge packet can hold the final wind key indefinitely until release/cancel.
        boolean loading = live.epic() ? charge>=0 : live.phase()<.41f;
        if (loading) {
            float t = live.epic() ? charge : Math.min(1,live.phase()/.39f);
            mix(pose,"flow_hei_xinhu_wind",t,ramp(t,0,.12f));
            return;
        }
        float hold = live.epic() ? UltimateKata.HOLD : .41f;
        float t = Math.clamp((live.phase()-hold)/(1-hold),0,1);
        // Carry the raised palms into the outward thrust, then let the cloak and arms settle.
        sample(action,"flow_hei_xinhu_wind",1);
        sample(transition,"school_break",.25f+.75f*t);
        action.blend(action,transition,ramp(t,0,.21f));
        sample(transition,"flow_hei_xinhu_break",Math.clamp((t-.37f)/.63f,0,1));
        action.blend(action,transition,.65f*ramp(t,.37f,.80f));
        pose.blend(pose,action,1-ramp(t,.76f,1));
    }

    private static float ramp(float t,float begin,float end) {
        float w = Math.clamp((t-begin)/(end-begin),0,1);
        return w*w*(3-2*w);
    }

    private void mix(RigPose pose,String clip,float phase,float weight) {
        sample(action,clip,phase);
        pose.blend(pose,action,weight);
    }

    private void sample(RigPose dst,String name,float phase) {
        dst.reset(model);
        RigModel.Clip clip = model.clip(name);
        if (clip==null) return;
        float time = clip.length*phase;
        for (var entry : clip.bones.entrySet()) {
            int i = entry.getKey();
            var channels = entry.getValue();
            evaluate(channels[0],time,dst.rot[i]);
            evaluate(channels[1],time,dst.pos[i]);
            evaluate(channels[2],time,dst.scl[i]);
        }
    }

    // Non-uniform Hermite tangents from the supplied performance renderer. Imported
    // absolute channels already include the authored bind rotations.
    private static void evaluate(RigModel.Channel keys,float time,float[] output) {
        if (keys==null || keys.time.length==0) return;
        float[] times = keys.time;
        float[][] values = keys.val;
        int last = times.length-1;
        if (time<=times[0] || time>=times[last]) {
            System.arraycopy(values[time<=times[0]?0:last],0,output,0,3);
            return;
        }
        int j = 1;
        while (j<last && times[j]<time) j++;
        int prev = j-1, left = Math.max(0,j-2), right = Math.min(last,j+1);
        float span = Math.max(.00001f,times[j]-times[prev]);
        float u = Math.clamp((time-times[prev])/span,0,1), sq = u*u, cube = sq*u;
        for (int axis=0; axis<3; axis++) {
            float a = values[prev][axis], b = values[j][axis];
            float m0 = (b-values[left][axis])/Math.max(.00001f,times[j]-times[left]);
            float m1 = (values[right][axis]-a)/Math.max(.00001f,times[right]-times[prev]);
            output[axis] = (2*cube-3*sq+1)*a+(cube-2*sq+u)*span*m0+(-2*cube+3*sq)*b+(cube-sq)*span*m1;
        }
    }

    private void bone(int i, HeartTigerEntity actor, PoseStack ps, VertexConsumer buf, MultiBufferSource out,
                      RigPose pose, Mood mood, int light, int overlay, float unit, boolean items, boolean equipped) {
        RigModel.Bone b = model.bones()[i];
        float[] p = b.pivot, v = pose.pos[i], r = pose.rot[i], s = pose.scl[i];
        ps.pushPose();
        ps.translate(v[0]+p[0],v[1]+p[1],v[2]+p[2]);
        if (r[2]!=0) ps.mulPose(Axis.ZP.rotationDegrees(r[2]));
        if (r[1]!=0) ps.mulPose(Axis.YP.rotationDegrees(r[1]));
        if (r[0]!=0) ps.mulPose(Axis.XP.rotationDegrees(r[0]));
        if (s[0]!=1 || s[1]!=1 || s[2]!=1) ps.scale(s[0],s[1],s[2]);
        ps.translate(-p[0],-p[1],-p[2]);
        if (items) {
            equipment.draw(b.name,actor,ps,out,light,overlay,unit,model,pose);
        } else {
            if (equipped) equipment.capture(actor,b.name,ps);
            skin.portrait=mood;
            for (var box : b.cubes) {
                if (b.name.equals("jaw") && WhiteSpeech.open(equipment.cue())>.01f) continue;
                skin.drawCube(model,box,ps,buf,light,overlay,255,255,255);
            }
            if(b.name.equals("head"))WhiteSpeech.mouth(model,ps,buf,WhiteSpeech.open(equipment.cue()),true,light,overlay);
        }
        for (int child : b.children)
            bone(child,actor,ps,buf,out,pose,mood,light,overlay,unit,items,equipped);
        ps.popPose();
    }
}
