package com.guoman.dimension.volumes.qixia.epic;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.QixiaWeaponGrades;
import com.guoman.dimension.volumes.qixia.boss.HeartTigerEntity;
import com.guoman.dimension.volumes.qixia.boss.QixiaFoeEntity;
import com.guoman.dimension.volumes.qixia.cast.QixiaCastEntity;
import com.guoman.dimension.volumes.qixia.npc.QixiaElder;
import com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntity;
import net.minecraft.world.entity.Mob;
import yesman.epicfight.api.animation.AnimationManager;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.property.AnimationProperty.AttackAnimationProperty;
import yesman.epicfight.api.animation.property.AnimationProperty.AttackPhaseProperty;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.ComboAttackAnimation;
import yesman.epicfight.api.collider.Collider;
import yesman.epicfight.api.utils.math.ValueModifier;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.registry.entries.EpicFightSounds;
import yesman.epicfight.world.capabilities.entitypatch.HumanoidMobPatch;
import yesman.epicfight.world.entity.ai.goal.CombatBehaviors;
import yesman.epicfight.world.entity.ai.goal.CombatBehaviors.Behavior;
import yesman.epicfight.world.entity.ai.goal.CombatBehaviors.BehaviorSeries;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * A shared choreography index. Only immutable clip definitions are shared.
 * Each AI gets a fresh combo pointer and its own cooldowns through Epic Fight.
 */
public final class SwordSchools {
    private SwordSchools() {}
    public record Strike(String school, String motion, int load, int active, int recovery,
                         String kind, String support, AnimationAccessor<AttackAnimation> animation) {
        public String id() { return "qixia/" + school + "/" + motion; }
        public int ticks() { return load + active + recovery; }
        public boolean left() { return kind.equals("left") || kind.equals("axe_left"); }
        public double engage() {
            return switch (kind) {
                case "chain" -> 3.05;
                case "pole" -> 2.74;
                case "palm", "claw" -> school.contains("xinhu") ? 2.42 : 1.76;
                case "short" -> 1.88;
                case "heavy","axe","axe_left" -> 2.45;
                default -> 2.23;
            };
        }
        private Collider collider() {
            // Local -Z is the weapon axis. Sample the actual swept arc, never the whole radius.
            return switch (kind) {
                case "chain" -> new HandSweep(6,.29,.34,1.05,-1.09);
                case "pole" -> new HandSweep(6,.24,.29,.92,-.82);
                case "palm","claw" -> school.equals("hei_xinhu")
                        ? new HandSweep(4,.44,.44,.61,-.47)
                        : new HandSweep(4,.32,.35,.4,-.27);
                case "short" -> new HandSweep(4,.28,.33,.52,-.34);
                case "heavy","axe","axe_left" -> new HandSweep(5,.36,.48,.81,-.63);
                default -> new HandSweep(5,.27,.34,.72,-.55);
            };
        }

        private ComboAttackAnimation playerClip(AnimationAccessor<ComboAttackAnimation> accessor) {
            var attack=new ComboAttackAnimation(.075f,(load-2)/20f,load/20f,(load+active)/20f,
                    (ticks()-2)/20f,collider(),Armatures.BIPED.get().toolR,accessor,Armatures.BIPED);
            attack.addProperty(AttackAnimationProperty.ATTACK_SPEED_FACTOR,.5f);
            attack.addProperty(AttackAnimationProperty.BASIS_ATTACK_SPEED,switch(kind){
                case "pole","heavy","chain","axe" -> 1.1f;
                case "short" -> 2.0f;
                default -> 1.6f;
            });
            return attack;
        }
        private AttackAnimation create(AnimationAccessor<AttackAnimation> accessor) {
            var armature = Armatures.BIPED.get();
            AttackAnimation attack= new Qinggong.Attack(this,collider(),left()?armature.toolL:armature.toolR,accessor);
            // Do not let a high-damage boss' equipment compress its defensive window.
            attack.addProperty(AttackAnimationProperty.ATTACK_SPEED_FACTOR,0f);
            attack.addProperty(AttackPhaseProperty.DAMAGE_MODIFIER,ValueModifier.multiplier(
                    load>=16 ? .96f : load<=9 ? .59f : .74f));
            if (kind.equals("palm") || kind.equals("claw") || kind.equals("pole") || kind.equals("chain")) {
                attack.addProperty(AttackPhaseProperty.SWING_SOUND, EpicFightSounds.WHOOSH_ROD.get());
                attack.addProperty(AttackPhaseProperty.HIT_SOUND, EpicFightSounds.BLUNT_HIT_HARD.get());
            }
            return attack;
        }
    }

    private static volatile Map<String,List<AnimationAccessor<ComboAttackAnimation>>> combos=Map.of();
    public static List<AnimationAccessor<ComboAttackAnimation>> player(String key){return combos.get(key);}
    private static volatile Map<String,List<Strike>> schools = Map.of();
    public static Map<String,List<Strike>> all() { return schools; }
    private static volatile Map<String,Strike> playerTiming=Map.of();
    public static Strike playerTiming(net.minecraft.resources.ResourceLocation id){
        return id!=null && GuomanMod.MOD_ID.equals(id.getNamespace())?playerTiming.get(id.getPath()):null;
    }
    private static volatile Map<String,Strike> byPath=Map.of();
    public static Strike find(net.minecraft.resources.ResourceLocation id){
        return id!=null && GuomanMod.MOD_ID.equals(id.getNamespace())?byPath.get(id.getPath()):null;
    }
    static void register(AnimationManager.AnimationRegistryEvent event) {
        event.newBuilder(GuomanMod.MOD_ID, builder -> {
            var playerStrikes=new LinkedHashMap<String,Strike>();
            var playerClips=new LinkedHashMap<String,List<AnimationAccessor<ComboAttackAnimation>>>();
            var staged = new LinkedHashMap<String,List<Strike>>();
            Set<String> ids = new HashSet<>();
            try (var stream = Objects.requireNonNull(GuomanMod.class.getResourceAsStream("/guoman/combat.tsv"),
                    "Missing guoman/combat.tsv");
                 var input = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                for (String s;(s=input.readLine())!=null;) {
                    if(s.isBlank() || s.startsWith("#"))continue;
                    String[] f=s.split("\t");
                    var spec=new Strike(f[0],f[1],Integer.parseInt(f[2]),Integer.parseInt(f[3]),
                            Integer.parseInt(f[4]),f[5],f[6],null);
                    if(!ids.add(spec.id()) || spec.load()<3 || spec.active()<2 || spec.recovery()<5)
                        throw new IllegalArgumentException("Invalid combat row "+s);
                    if(spec.school().startsWith("player_")){
                        playerStrikes.put(spec.id(),spec);
                        var anim=builder.nextAccessor(spec.id(),spec::playerClip);
                        playerClips.computeIfAbsent(spec.school().substring(7),k->new ArrayList<>()).add(anim);
                        continue;
                    }
                    var entry=ArtScore.match(spec);
                    if(entry!=null && (spec.load()!=entry.load() || spec.active()!=entry.active() || spec.ticks()!=entry.ticks()))
                        throw new IllegalStateException("Stale combat clock "+spec.id());
                    var clip=builder.nextAccessor(spec.id(),spec::create);
                    var move=new Strike(spec.school(),spec.motion(),spec.load(),spec.active(),
                            spec.recovery(),spec.kind(),spec.support(),clip);
                    staged.computeIfAbsent(move.school(), k->new ArrayList<>()).add(move);
                }
            } catch(IOException ex) { throw new UncheckedIOException(ex); }
            staged.replaceAll((k,v)->List.copyOf(v));
            var lookup=new HashMap<String,Strike>();
            staged.values().forEach(list->list.forEach(s->lookup.put(s.id(),s)));
            byPath=Map.copyOf(lookup);
            schools=Collections.unmodifiableMap(staged);
            playerClips.replaceAll((k,v)->List.copyOf(v));
            playerTiming=Map.copyOf(playerStrikes);
            combos=Collections.unmodifiableMap(playerClips);
            PlayerAscents.register(builder);
        });
    }

    public static String school(Mob actor) {
        if (QixiaWeaponGrades.isStaff(actor.getMainHandItem())) return "daben_staff";
        if (actor instanceof QixiaHeroEntity h) return h.identity().id();
        if (actor instanceof QixiaFoeEntity f) return f.variant().id();
        if (actor instanceof QixiaCastEntity c) return c.role().id();
        if (actor instanceof QixiaElder) return "bai_mao";
        if (actor instanceof HeartTigerEntity) return "hei_xinhu";
        throw new IllegalArgumentException("No school for " + actor.getType());
    }

    public static List<Strike> strikes(Mob actor) {
        return Objects.requireNonNull(schools.get(school(actor)), "Missing moves for "+actor.getType());
    }

    private static Behavior.Builder<HumanoidMobPatch<?>> step(Strike s, boolean followUp) {
        return Behavior.<HumanoidMobPatch<?>>builder().behavior(p -> ((EpicNpcPatches.Patch<?>)p).commit(s,followUp))
                .withinDistance(0,followUp?s.engage():Qinggong.startRange(s)).custom(patch -> {
                    var mob=patch.getOriginal();
                    var target=mob.getTarget();
                    return ((EpicNpcPatches.Patch<?>)patch).ready(s,followUp) && target!=null && target.isAlive() && mob.hasLineOfSight(target)
                            && Math.abs(mob.getY()-target.getY())<1.55 && Qinggong.runway(mob,target,s);
                });
    }
    // These are edges, not indexes. Changing a clip's order cannot silently give
    // one actor a different combo. Each edge rechecks spacing and line of sight.
    private static String connection(String id) {
        return switch(id) {
            case "sunrise" -> "red_thread";        // lift into crossing cut
            case "frost_reel" -> "ice_needle";     // catch blade, then thrust
            case "cloud_hook" -> "lotus_prick";    // left-hand low-to-high
            case "earth_split" -> "thunder_gate";
            case "butt_end" -> "bank_sweep";
            case "green_shadow" -> "flash_return";
            case "rain_lift" -> "rain_drop";
            case "string_draw" -> "silk_note";
            case "gate" -> "falling_sun";
            case "false_cloud" -> "hidden_needle";
            case "cross_guard" -> "hilt";
            case "lotus_block" -> "ribbon";
            case "breaking_fang" -> "tiger_claw";
            case "cape_cut" -> "swift_palm";
            case "ox_right" -> "ox_left";
            case "leg_snare" -> "counterweight";
            default -> "";
        };
    }

    static CombatBehaviors.Builder<HumanoidMobPatch<?>> ai(Mob mob) {
        var list=strikes(mob);
        var ai=CombatBehaviors.<HumanoidMobPatch<?>>builder();
        for(var s:list){
            String next=connection(s.motion());
            // EF's native cooldown advances only while the patch is actionable.
            // Real-time limits for heavy strokes are kept on the individual patch.
            var series=BehaviorSeries.<HumanoidMobPatch<?>>builder()
                    .weight(!next.isEmpty()?3.75f:s.load()>=16?1.85f:2.5f)
                    .looping(false).canBeInterrupted(false).cooldown(2).nextBehavior(step(s,false));
            if(!next.isEmpty()){
                var finish=list.stream().filter(v->v.motion().equals(next)).findFirst()
                        .orElseThrow(()->new IllegalArgumentException("Missing continuation "+s.id()+" -> "+next));
                series.nextBehavior(step(finish,true));
            }
            ai.newBehaviorSeries(series);
        }
        return ai;
    }
}
