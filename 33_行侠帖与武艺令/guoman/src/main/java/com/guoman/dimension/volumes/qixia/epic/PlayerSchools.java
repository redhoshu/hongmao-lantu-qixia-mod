package com.guoman.dimension.volumes.qixia.epic;

import com.guoman.dimension.GuomanMod;
import yesman.epicfight.api.ex_cap.data.Moveset;
import yesman.epicfight.registry.deferred.MovesetRegister;
import yesman.epicfight.registry.deferred.holders.DeferredMoveset;
import yesman.epicfight.registry.deferred.holders.DeferredWeapon;
import yesman.epicfight.world.capabilities.item.WeaponCapability;
import static yesman.epicfight.world.capabilities.item.CapabilityItem.Styles.*;
import static yesman.epicfight.registry.entries.EpicFightItemCapabilityPresets.*;
import static yesman.epicfight.registry.entries.EpicFightMovesets.*;

/** Weapon-specific basic strings. Guard poses, riding attacks, innate skills and
 * category checks are inherited. Epic Fight still owns inputs and combo resets. */
final class PlayerSchools {
    static final MovesetRegister SETS=MovesetRegister.create(GuomanMod.MOD_ID);
    private PlayerSchools() {}

    static DeferredMoveset set(String name, String school, DeferredMoveset parent) {
        return SETS.registerMoveset(name,()->{
            var hits=SwordSchools.player(school);
            if(hits==null || hits.size()!=5)throw new IllegalStateException("Missing chain for "+school);
            return Moveset.builder().parent(parent).addComboAttacks(hits.get(0),hits.get(1),hits.get(2),
                    hits.get(3),hits.get(4));
        });
    }

    static void bind() {
        longsword("hongmao");
        longsword("dada");
        tachi("lantu");
        tachi("ma_sanniang");
        tachi("mo_dao");
        blade("shali",SWORD,SWORD_1H);
        blade("doudou",SWORD,SWORD_1H);
        blade("zhu_jian",SWORD,SWORD_1H);
        blade("niu_xuanfeng",AXE,AXE_1H);
        var benlei=set("daben","daben",GREATSWORD_2H);
        EpicWeapons.PRESETS.registerWeapon("daben",()->WeaponCapability.builder()
                .parent(GREATSWORD).addMoveset(TWO_HAND,benlei));
        var qing=set("tiaotiao","tiaotiao",UCHIGATANA_BASE);
        var sheath=set("tiaotiao_sheath","tiaotiao",UCHIGATANA_SHEATHED);
        EpicWeapons.PRESETS.registerWeapon("tiaotiao",()->WeaponCapability.builder()
                .parent(UCHIGATANA).addMoveset(TWO_HAND,qing).addMoveset(SHEATH,sheath));
    }
    private static void blade(String school,DeferredWeapon original,DeferredMoveset base) {
        var moves=set(school,school,base);
        EpicWeapons.PRESETS.registerWeapon(school,()->WeaponCapability.builder()
                .parent(original).addMoveset(ONE_HAND,moves));
    }
    private static void longsword(String school) {
        var both=set(school,school,LONGSWORD_2H);
        var one=set(school+"_one",school,LONGSWORD_1H);
        EpicWeapons.PRESETS.registerWeapon(school,()->WeaponCapability.builder()
                .parent(LONGSWORD).addMoveset(ONE_HAND,one).addMoveset(TWO_HAND,both));
    }
    private static void tachi(String school) {
        var both=set(school,school,TACHI_2H);
        var one=set(school+"_one",school,SWORD_1H);
        EpicWeapons.PRESETS.registerWeapon(school,()->WeaponCapability.builder()
                .parent(TACHI).addMoveset(ONE_HAND,one).addMoveset(TWO_HAND,both).addMoveset(SHEATH,both));
    }
}
