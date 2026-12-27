package com.guoman.dimension.client.fx;

import com.guoman.dimension.volumes.qixia.combat.TriggeredPerformanceForm;
import com.guoman.dimension.volumes.qixia.combat.TriggeredPerformanceRules;
import com.guoman.dimension.volumes.qixia.fx.BladeSignal;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Extra layered sword-light pass adapted from the trigger-performance shader language. */
public final class TriggeredPerformanceFx {
    private TriggeredPerformanceFx() {}

    public static void accept(Entity caster, int identity, float charge) {
        if (!(caster instanceof LivingEntity living)) return;
        var form = TriggeredPerformanceForm.fromIdentity(identity);
        float scale = TriggeredPerformanceRules.scale(form, charge);
        Vec3 origin = living.position().add(0, living.getBbHeight() * .56, 0);
        Vec3 look = living.getLookAngle().normalize();
        Vec3 tip = origin.add(look.scale(Math.max(1.45, 1.45 + form.reach() * .045)));
        BladeLight.classic(caster, form.color(), charge);
        BladeLight.accept(new BladeSignal(BladeSignal.FOCUS, caster.getId(), -1, form.color(), 0xffefbf,
                origin, origin.add(look.scale(1.22)), scale * .72f,
                Math.max(8, form.windup()), caster.getId() * 37 + identity));
        if (form.tier() >= 2) {
            BladeLight.accept(new BladeSignal(form == TriggeredPerformanceForm.THUNDER ? BladeSignal.THUNDERBOMB : BladeSignal.HALO,
                    caster.getId(), -1, form.color(), 0xfff6d0, origin, tip, scale,
                    TriggeredPerformanceRules.EFFECT_LIFETIME_TICKS, caster.getId() * 53 + identity));
        }
    }

    public static void enhance(BladeSignal signal) {
        if (signal == null || signal.actor() < 0) return;
        var world = Minecraft.getInstance().level;
        if (world == null) return;
        Entity caster = world.getEntity(signal.actor());
        if (!(caster instanceof LivingEntity living)) return;
        var form = signal.color() == TriggeredPerformanceForm.THUNDER.color()
                ? TriggeredPerformanceForm.THUNDER : TriggeredPerformanceForm.ART;
        Vec3 start = living.position().add(0, living.getBbHeight() * .56, 0);
        Vec3 end = signal.end();
        if (signal.kind() == BladeSignal.FOCUS) {
            BladeLight.accept(new BladeSignal(BladeSignal.RISE, signal.actor(), signal.target(),
                    form.color(), 0xfff1c6, start, end, signal.scale() * .52f, 10,
                    signal.variation() + 7));
        } else if (signal.kind() == BladeSignal.HEAVY || signal.kind() == BladeSignal.CRUSH) {
            BladeLight.accept(new BladeSignal(BladeSignal.HALO, signal.actor(), signal.target(),
                    form.color(), 0xfff1c6, start, end, signal.scale() * .64f, 12,
                    signal.variation() + 11));
        }
    }
}
