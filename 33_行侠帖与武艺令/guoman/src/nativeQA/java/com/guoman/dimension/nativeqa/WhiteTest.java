package com.guoman.dimension.nativeqa;

import com.guoman.dimension.volumes.qixia.QixiaIdentity;
import com.guoman.dimension.volumes.qixia.QixiaItems;
import com.guoman.dimension.volumes.qixia.QixiaWeaponGrades;
import com.guoman.dimension.volumes.qixia.bestiary.FieldIndex;
import com.guoman.dimension.volumes.qixia.combat.QixiaArms;
import com.guoman.dimension.volumes.qixia.epic.*;
import com.guoman.dimension.volumes.qixia.npc.NpcStance;
import com.guoman.dimension.volumes.qixia.npc.QixiaElder;
import com.guoman.dimension.volumes.qixia.npc.QixiaNpcLoadout;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.gametest.*;
import java.util.HashSet;
import java.util.Set;

@GameTestHolder("guoman")
@PrefixGameTestTemplate(false)
public final class WhiteTest {
    @GameTest(template="native_arena",batch="white_score",timeoutTicks=40)
    public static void elder_sidearm(GameTestHelper h){
        var cat=h.spawn(QixiaElder.TYPE.get(),5,3,5);
        QixiaNpcLoadout.ensure(cat);
        var sword=cat.getMainHandItem();
        var iron=new ItemStack(Items.IRON_SWORD);
        h.assertTrue(sword.is(QixiaItems.ELDER_SWORD.get()) && cat.getOffhandItem().isEmpty()
                && sword.getMaxDamage()==iron.getMaxDamage()
                && java.util.Objects.equals(sword.get(DataComponents.ATTRIBUTE_MODIFIERS),iron.get(DataComponents.ATTRIBUTE_MODIFIERS)),
                "Expected a single iron-tier sidearm");
        h.assertTrue(NpcStance.wearable(sword) && EpicWeapons.handles(sword)
                && QixiaArms.of(new QixiaArms.ArtSpec("any_sword","","","")).matches(sword)
                && FieldIndex.byItem(sword.getItem())==FieldIndex.get("item/bai_mao_sword")
                && FieldIndex.byItem(sword.getItem())!=null, "Ordinary sword, back carry or collection unavailable");
        h.assertTrue(QixiaWeaponGrades.swordIdentity(sword)==null && !QixiaWeaponGrades.isGradedSword(sword)
                && !QixiaArms.anySevenSword().matches(sword)
                && !sword.is(TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("guoman","qixia_swords"))),
                "Sidearm admitted as a legendary weapon");
        for(var id:QixiaIdentity.all())
            h.assertTrue(!QixiaArms.ofSword(id).matches(sword),"Sidearm opened "+id+" skill or union");
        var input=CraftingInput.of(2,3,java.util.List.of(ItemStack.EMPTY,new ItemStack(Items.IRON_INGOT),
                new ItemStack(Items.COPPER_INGOT),new ItemStack(Items.IRON_INGOT),
                new ItemStack(Items.YELLOW_WOOL),new ItemStack(Items.STICK)));
        var craft=h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING,input,h.getLevel());
        h.assertTrue(craft.isPresent()&&ItemStack.matches(sword,
            craft.get().value().assemble(input,h.getLevel().registryAccess())), "Sidearm crafting result");
        var moves=new HashSet<String>();
        for(var strike:SwordSchools.strikes(cat))moves.add(strike.motion());
        h.assertTrue(moves.equals(Set.of("old_sun","gate","falling_sun","burning_sky")), "Elder lost moves "+moves);
        h.assertTrue(reload(h,cat,false).getMainHandItem().is(QixiaItems.ELDER_SWORD.get()),"Lost sidearm on reload");

        var original=new ItemStack(QixiaItems.sword(QixiaIdentity.HONGMAO).get());
        cat.setItemSlot(EquipmentSlot.MAINHAND,original);
        cat.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(Items.SHIELD));
        var migrated=reload(h,cat,true);
        h.assertTrue(migrated.getMainHandItem().is(QixiaItems.ELDER_SWORD.get())
                && migrated.getOffhandItem().is(Items.SHIELD),"Legacy conversion or offhand failed");
        migrated.setItemSlot(EquipmentSlot.MAINHAND,original.copy());
        h.assertTrue(reload(h,migrated,false).getMainHandItem().is(original.getItem()),"Overrode later manual edit");
        cat.setDropChance(EquipmentSlot.MAINHAND,2f);
        h.assertTrue(reload(h,cat,true).getMainHandItem().is(original.getItem()),"Replaced pickup equipment");
        cat.setDropChance(EquipmentSlot.MAINHAND,0f);
        original.set(DataComponents.CUSTOM_NAME,Component.literal("私藏"));
        h.assertTrue(ItemStack.isSameItemSameComponents(reload(h,cat,true).getMainHandItem(),original),
                "Replaced a customized legacy weapon");
        cat.setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);
        h.assertTrue(reload(h,cat,true).getMainHandItem().isEmpty(),"Rearmed a disarmed elder");
        cat.discard();
        System.out.println("[WhiteTest] PASS elder sidearm, crafting, four moves, no union, reload and legacy equipment");
        h.succeed();
    }

    private static QixiaElder reload(GameTestHelper h,QixiaElder source,boolean legacy){
        var tag=source.saveWithoutId(new CompoundTag());
        if(legacy)tag.remove("guoman:elder_sword_v1");
        var copy=new QixiaElder(QixiaElder.TYPE.get(),h.getLevel());
        copy.load(tag);
        QixiaNpcLoadout.ensure(copy);
        return copy;
    }

    @GameTest(template="native_arena",batch="white_score",timeoutTicks=40)
    public static void film_clock_and_effects(GameTestHelper h){
        int count=0,holds=0,frame=0;
        var variants=new HashSet<String>();
        if(WhiteScore.chapter(0)!=null||WhiteScore.chapter(15)!=null||WhiteScore.get(null)!=null
              ||WhiteScore.get("not_an_art")!=null||WhiteScore.all().size()!=14){
            h.fail("invalid chapter lookup");return;
        }
        for(int i=1;i<=14;i++){
            var ch=WhiteScore.chapter(i);
            if(ch.first()!=frame || WhiteScore.get(ch.key())!=ch || ch.at(0)!=frame || ch.at(1)!=ch.last() ||
                    ch.contains(ch.last()+1)||ch.contains(frame-1)||ch.cue(null)!=null||ch.cue("missing")!=null){
                h.fail("bad chapter "+i);return;
            }
            for(var p:ch.layers()){
                variants.add(p.shape());count++;
                if(p.strength(p.on())!=0||p.strength(p.off())!=0||p.strength(p.rise())!=p.power()
                   ||p.progress(p.on()-1)!=0||p.progress(p.off()+1)!=1||ch.cue(ch.cueName(p))!=p||ch.label(p).isBlank()){
                    h.fail("pulse "+p);return;
                }
            }
            for(;frame<=ch.last();frame++){
                var f=WhiteTiming.cel(frame);
                if(f!=frame)holds++;
                if(!ch.contains(f)||WhiteScore.at(frame+.984375f)!=ch||f>frame||WhiteTiming.cel(f)!=f
                        ||WhiteTiming.mouth(frame)<0||WhiteTiming.mouth(frame)>1){
                    h.fail("exposure "+frame);return;
                }
                for(int b=0;b<3;b++){
                    if(!(Math.abs(WhiteTiming.grade(frame,b))<=.163f)||WhiteTiming.grade(frame,b)!=WhiteTiming.grade((int)f,b)){
                        h.fail("grade on hold "+frame);return;
                    }
                }
            }
        }
        int voices=0;
        for(int i=0;i<198;i++)for(boolean tiger:new boolean[]{false,true}){
            if(WhiteCalls.at(i,tiger)!=null)voices++;
            for(int third=0;third<3;third++){
                float a=i+third/3f;
                float v=WhiteCalls.mouth(a,tiger);
                if(v<0||v>1||v>0&&WhiteCalls.mouth(a,!tiger)>0){h.fail("voice overlap "+a);return;}
            }
        }
        if(voices!=5||WhiteCalls.mouth(169,false)<.2f){h.fail("voice timing");return;}
        var strike=WhiteScore.get("fire_strike");
        if(frame!=2584||frame*1470!=3798480||count!=85||variants.size()!=36||holds<100||
                FireCloud.RADIUS!=250||FireCloud.DIAMETER!=500||FireCloud.radius(1526)!=250||
                WhiteScore.defender(strike.cue("gold_fist"))||WhiteScore.defender(strike.cue("light_lance.2"))||
                !WhiteScore.defender(WhiteScore.get("fire_guard").cue("mist_dome"))){
            h.fail("coverage "+count+" / "+variants.size()+" frames="+frame+" holds="+holds);return;
        }
        int saved=ArtScore.all().stream().mapToInt(t->t.layers().length).sum();
        if(saved!=61){h.fail("seven layers "+saved);return;}
        System.out.println("[WhiteTest] PASS 14 cuts / "+frame+" frames incl. "+holds+" holds, 3798480 PCM, "+
                 count+" cues / "+variants.size()+" shapes, seven="+saved+", canopy="+FireCloud.DIAMETER);
        h.succeed();
    }
}
