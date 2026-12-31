package com.guoman.dimension.volumes.qixia.epic;

import com.guoman.dimension.GuomanMod;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import yesman.epicfight.EpicFight;
import yesman.epicfight.gameasset.ColliderPreset;
import yesman.epicfight.network.EpicFightNetworkManager;
import yesman.epicfight.registry.deferred.ItemPresetRegister;
import yesman.epicfight.registry.entries.*;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.capabilities.item.CapabilityItem;
import yesman.epicfight.world.capabilities.item.WeaponCapability;

@EventBusSubscriber(modid=GuomanMod.MOD_ID)
public final class EpicWeapons {
    private EpicWeapons() {}
    public static final ItemPresetRegister PRESETS = ItemPresetRegister.create(GuomanMod.MOD_ID);
    static {
        PlayerSchools.bind();
        var staff=PlayerSchools.set("staff","daben_staff",EpicFightMovesets.SPEAR_2H);
        var flail=PlayerSchools.set("meteor","zhu_wujie",EpicFightMovesets.GREATSWORD_2H);
        PRESETS.registerWeapon("staff", () -> WeaponCapability.builder()
                .category(CapabilityItem.WeaponCategories.SPEAR).collider(ColliderPreset.SPEAR)
                .swingSound(EpicFightSounds.WHOOSH_ROD).hitSound(EpicFightSounds.BLUNT_HIT)
                .canBePlacedOffhand(false).reach(1.2f).setTierValues(0,0d,0d,0d)
                .addMoveset(CapabilityItem.Styles.TWO_HAND,staff)
                .addConditionals(EpicFightProviderConditionals.DEFAULT_2H_WIELD_STYLE)
                .addTag(EpicFight.identifier("spear")));
        PRESETS.registerWeapon("meteor", () -> WeaponCapability.builder()
                .parent(EpicFightItemCapabilityPresets.GREATSWORD).addMoveset(CapabilityItem.Styles.TWO_HAND,flail)
                .swingSound(EpicFightSounds.WHOOSH_ROD).hitSound(EpicFightSounds.BLUNT_HIT_HARD).reach(1.15f));
    }

    public static boolean handles(ItemStack stack) {
        if(stack.isEmpty()) return false;
        var id=BuiltInRegistries.ITEM.getKey(stack.getItem());
        if(!GuomanMod.MOD_ID.equals(id.getNamespace())) return false;
        String path=id.getPath();
        return path.contains("_sword") || path.contains("_staff") || switch(path) {
            case "qixia_mo_dao", "qixia_liuxing_chui", "qixia_xuanfeng_axe", "qixia_zhu_jian", "qixia_foe_bow" -> true;
            default -> false;
        };
    }

    private static final String INTRO="guoman:epic_training_25";
    @SubscribeEvent public static void cloned(net.neoforged.neoforge.event.entity.player.PlayerEvent.Clone e) {
        if(e.getOriginal().getPersistentData().getBoolean(INTRO))e.getEntity().getPersistentData().putBoolean(INTRO,true);
    }
    @SubscribeEvent public static void firstWeapon(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.tickCount<15 || p.isSpectator()
                || p.getPersistentData().getBoolean(INTRO) || !handles(p.getMainHandItem())) return;
        var patch=EpicFightCapabilities.getServerPlayerPatch(p);
        if (patch==null) return;
        if(!patch.isEpicFightMode())patch.toEpicFightMode(true);
        beginner(patch,SkillSlots.GUARD,EpicFightSkills.GUARD.get());
        beginner(patch,SkillSlots.DODGE,EpicFightSkills.STEP.get());
        p.getPersistentData().putBoolean(INTRO,true);
        p.displayClientMessage(net.minecraft.network.chat.Component.literal("§6初入江湖  §f已切换至史诗战斗，可在按键设置中查看格挡和闪避"),true);
    }
    private static void beginner(ServerPlayerPatch patch, SkillSlots slot, Skill skill) {
        var container=patch.getPlayerSkills().getSkillContainerFor(slot);
        if(!container.isEmpty() || !container.canEquip(skill) || !container.setSkill(skill))return;
        patch.getPlayerSkills().addLearnedSkill(skill);
        EpicFightNetworkManager.sendToPlayer(container.createSyncPacketToLocalPlayer(),patch.getOriginal());
        EpicFightNetworkManager.sendToAllPlayerTrackingThisEntity(container.createSyncPacketToRemotePlayer(),patch.getOriginal());
    }
}
