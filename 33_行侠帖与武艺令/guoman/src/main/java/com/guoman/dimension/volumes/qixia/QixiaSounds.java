package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class QixiaSounds {
    private QixiaSounds(){}
    public static SoundEvent effect(String name) {
        return net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.get(
            ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID,name));
    }
    public static void register(IEventBus bus){
        var events=DeferredRegister.create(Registries.SOUND_EVENT,GuomanMod.MOD_ID);
        for(String name:new String[]{"portal.cross","music.explore","npc.greet","ui.page","action.contact","qin.pluck","silk.spiral","silk.snap","silk.hiss","silk.shock","staff.plant","staff.sweep","meteor.cast","melee.break","thunder.crack","art.gather","combat.draw","combat.cut","combat.thrust","combat.block","combat.parry","combat.shatter","combat.impact","combat.step","combat.windup","combat.smash","blade.changhong","blade.bingpo","blade.ziyun","blade.yuhua","blade.benlei","blade.qingguang","blade.xuanfeng","blade.union",
                "huowu.tiger_guard","huowu.tiger_advance","huowu.tiger_break","huowu.cat_blades","huowu.cat_storm","huowu.cat_charge","huowu.cat_spiral","huowu.tiger_warning","huowu.cat_reply","huowu.cat_fire","huowu.cat_wind","huowu.cat_dive","huowu.cat_leap","huowu.spiral","huowu.crash","huowu.split","huowu.ward",
                "huowu.film_mix","huowu.film_voice","huowu.film_bed",
                "huowu.live_huo","huowu.live_feng","huowu.live_what","huowu.live_reply","huowu.live_dive","huowu.live_rush","huowu.live_pillar","huowu.live_blast","huowu.live_ash",
                "huowu.swing_old_sun","huowu.swing_gate","huowu.swing_falling_sun","huowu.swing_burning_sky"})
            events.register(name,() -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID,name)));
        events.register(bus);
    }
}

