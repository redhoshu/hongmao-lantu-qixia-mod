package com.guoman.dimension.client.rig;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.client.DramaHud;
import com.guoman.dimension.client.fx.BladeLight;
import com.guoman.dimension.client.fx.FormMotion;
import com.guoman.dimension.volumes.qixia.fx.Beat;
import com.guoman.dimension.volumes.qixia.npc.NpcStance;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.Locale;
import java.util.WeakHashMap;

/** Client-only. The expression is a single front UV selection on the existing face, never a second skin. */
public enum Mood {
    IDLE, TALK, FRIENDLY, SURPRISE, ALERT, FIGHT, HURT, GUARD, WEAK, DEAD, CAST, BLINK;

    final String uv = name().toLowerCase(Locale.ROOT);
    private record Cue(Mood mood, int start, int duration) {}
    private static final WeakHashMap<Mob, Mood> pinned = new WeakHashMap<>();
    private static final WeakHashMap<Mob, Cue> cues = new WeakHashMap<>();

    /** Preview / stage direction. Pass null to return to live decisions. */
    public static void override(Mob actor, Mood mood) {
        if (mood == null) pinned.remove(actor);
        else pinned.put(actor, mood);
    }

    /** Limited duration in the actor's own ticks. */
    public static void cue(Mob actor, Mood mood, int ticks) {
        if (ticks <= 0 || mood == null) cues.remove(actor);
        else cues.put(actor, new Cue(mood,actor.tickCount,ticks));
    }

    public static Mood current(Mob actor) {
        return decide(actor, null, 0);
    }

    private static Mood decide(Mob actor, RigState state, float partial) {
        if(com.guoman.dimension.client.chord.GatherView.resistance(actor,partial)>0)return GUARD;
        var film=FirePose.sample(actor,partial);
        if(film!=null)return FirePose.face(film);
        var recital=UmbrellaPlay.live(actor);
        if(recital!=null)return recital.face();
        if (actor.isDeadOrDying() || actor.deathTime > 0) return DEAD;
        Mood fixed = pinned.get(actor);
        boolean posed = CastPreview.posed(actor);
        if (fixed != null && actor.level().getEntity(actor.getId()) != actor) return fixed;
        if (actor.hurtTime > 0) return HURT;
        var art=ArtPose.sample(actor,partial);
        if(art!=null)return art.face();
        if (QinPerformance.active(actor)) return CAST;
        var social=CampGesture.face(actor);if(social!=null)return social;
        Cue cue = cues.get(actor);
        int age = cue == null ? -1 : actor.tickCount - cue.start;
        if (cue != null && (age < 0 || age >= cue.duration)) {
            cues.remove(actor);
            cue = null;
        }
        var beat = DramaHud.motion(actor);
        if (beat != null && beat.kind() == Beat.BREAK) return WEAK;
        if (actor.isBlocking() || cue != null && cue.mood == GUARD) return GUARD;
        if (cue != null && (cue.mood == CAST || cue.mood == HURT || cue.mood == WEAK)) return cue.mood;
        if (beat != null && beat.kind() == Beat.ART || CastPreview.formOf(actor) != null
                || FormMotion.sample(actor,partial) != null) return CAST;
        if (actor.swinging || BladeLight.latest(actor) < 7 || actor.isAggressive()
                || actor.getTarget() != null || (posed ? CastPreview.drawing(actor) : state != null && state.attacking()))
            return FIGHT;
        if (actor.getHealth() <= actor.getMaxHealth() * .24f) return WEAK;
        if (beat != null || actor instanceof NpcStance stance && stance.carryMode() != NpcStance.REST)
            return ALERT;
        if (fixed != null) return fixed;
        if (cue != null) return cue.mood;
        if (!posed && state != null) {
            String clip = state.action();
            if (clip.contains("cast") || clip.contains("thunder")) return CAST;
            if (clip.contains("guard") || clip.contains("protect") || clip.contains("block")) return GUARD;
            if (clip.contains("hurt") || clip.contains("recoil") || clip.equals("attacked")) return HURT;
            if (clip.contains("surprise") || clip.contains("shock") || clip.contains("awkward")) return SURPRISE;
            if (clip.contains("angry") || clip.contains("stern") || clip.contains("ready")) return ALERT;
            if (clip.contains("laugh") || clip.contains("smile") || clip.contains("cheerful")
                    || clip.contains("wink") || clip.contains("salute") || clip.contains("gentle")) return FRIENDLY;
            if (clip.contains("tired") || clip.contains("sorrow")) return WEAK;
        }
        return IDLE;
    }

    static Mood animate(Mob actor, RigModel model, RigPose pose, RigState state, float partial) {
        Mood m = decide(actor, state, partial);
        int frame = Math.floorMod(actor.tickCount + actor.getId()*19, 99);
        if (!pinned.containsKey(actor) && SevenStage.current(actor)==null && FirePose.sample(actor,partial)==null) {
            if (m == IDLE && frame < 3) m = BLINK;
            if (m == TALK && frame % 7 < 3) m = IDLE;
        }
        float effort = switch (m) {
            case FIGHT -> 1f;
            case GUARD, CAST -> .8f;
            case ALERT -> .45f;
            case HURT, WEAK, DEAD -> -.45f;
            case SURPRISE -> -.9f;
            case FRIENDLY -> -.55f;
            default -> 0;
        };
        // These bones have physical volume on the older rigs. Keep the pupils behind the lids.
        pose(model,pose,"brow_r",0, 11*effort,1);
        pose(model,pose,"brow_l",0,-11*effort,1);
        pose(model,pose,"eyebrows_box1_1",0, 12*effort,1);
        pose(model,pose,"eyebrows_box1_2",0,-12*effort,1);
        pose(model,pose,"head_box10_1",0, 8*effort,1);
        pose(model,pose,"head_box10_2",0,-8*effort,1);
        pose(model,pose,"muzzle_box1_1",0, 9*effort,1);
        pose(model,pose,"muzzle_box1_2",0,-9*effort,1);
        pose(model,pose,"slanted_brow_1",0, 7*effort,1);
        pose(model,pose,"slanted_brow_2",0,-7*effort,1);
        pose(model,pose,"brow_1",0, 10*effort,1);
        pose(model,pose,"brow_2",0,-10*effort,1);
        float aperture = switch (m) {
            case DEAD, BLINK -> .08f;
            case WEAK, HURT -> .53f;
            case GUARD, FIGHT -> .84f;
            case SURPRISE -> 1.10f;
            default -> 1;
        };
        pose(model,pose,"eye_r",0,0,aperture);
        pose(model,pose,"eye_l",0,0,aperture);
        if (model.indexOf("gaze_r") != null) pose(model,pose,"eyes",0,0,aperture);
        float jaw = switch (m) {
            case TALK -> 4 + 2*(float)Math.sin((actor.tickCount+partial)*.88);
            case HURT, SURPRISE, CAST -> 6;
            case FIGHT -> 2;
            default -> 0;
        };
        pose(model,pose,"jaw",jaw,0,1);
        if (m == DEAD || m == WEAK || m == HURT || m == SURPRISE) {
            float nod = m == DEAD ? 13 : m == SURPRISE ? -6 : m == HURT ? -3 : 5;
            pose(model,pose,"head",nod,0,1);
            pose(model,pose,"Head",nod,0,1);
            pose(model,pose,"Shali_head",nod,0,1);
            pose(model,pose,"Tiaotiao_head",nod,0,1);
        }
        return m;
    }

    private static void pose(RigModel model, RigPose pose, String bone, float x, float z, float scale) {
        Integer i = model.indexOf(bone);
        if (i == null) return;
        pose.rot[i][0] += x;
        pose.rot[i][2] += z;
        pose.scl[i][1] *= scale;
    }

    @EventBusSubscriber(modid=GuomanMod.MOD_ID,value=Dist.CLIENT)
    public static final class Dialogue {
        @SubscribeEvent
        public static void talk(PlayerInteractEvent.EntityInteract e) {
            if (!e.getEntity().level().isClientSide || !(e.getTarget() instanceof Mob actor)
                    || !(actor instanceof NpcStance)) return;
            if (actor instanceof TamableAnimal pet && pet.isOwnedBy(e.getEntity()))
                cue(actor, FRIENDLY, 28);
            else cue(actor, TALK, 32);
        }
    }
}
