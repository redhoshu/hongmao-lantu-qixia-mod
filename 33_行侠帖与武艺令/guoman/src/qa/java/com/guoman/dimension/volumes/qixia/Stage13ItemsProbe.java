package com.guoman.dimension.volumes.qixia;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import static com.guoman.dimension.volumes.qixia.Stage03ServerProbe.verify;

public final class Stage13ItemsProbe {
    private Stage13ItemsProbe(){}
    private static final InteractionHand HAND=InteractionHand.MAIN_HAND;
    private static final Path REPORT=Path.of("stage13-items.csv");

    private static String row(Object... columns){
        var text=new StringJoiner(",");
        for(var column:columns)text.add("\""+column.toString().replace("\"","\"\"")+"\"");
        return text+"\r\n";
    }

    private static void export() throws Exception {
        var csv=new StringBuilder("\uFEFF");
        csv.append(row("物品ID","中文名","实现类","最大堆叠","基础耐久","稀有度","玩家主手基础攻击（含基础1）","玩家主手攻速（含基础4）","默认属性修正（原始增量）",
                "功能","效果或反馈","本轮处理","限制","本轮补充配方","模型文件"));
        JsonObject lang;
        try (var stream=Stage13ItemsProbe.class.getResourceAsStream("/assets/guoman/lang/zh_cn.json")){
            lang=stream==null?new JsonObject():JsonParser.parseReader(
                    new InputStreamReader(stream,StandardCharsets.UTF_8)).getAsJsonObject();
        }
        var ids=BuiltInRegistries.ITEM.keySet().stream().filter(id->id.getNamespace().equals("guoman")).sorted().toList();
        List<String> unknown=new ArrayList<>();
        for(var id:ids){
            Item item=BuiltInRegistries.ITEM.get(id);
            ItemStack stack=new ItemStack(item);
            var note=QixiaItemLedger.lookup(id.getPath());
            String desc=stack.getDescriptionId();
            if(!lang.has(desc))desc="item.guoman."+id.getPath();
            if(!lang.has(desc) && lang.has("block.guoman."+id.getPath()))desc="block.guoman."+id.getPath();
            String name=lang.has(desc)?lang.get(desc).getAsString():desc;
            var stats=new StringJoiner(" | ");
            double attack=1,speed=4;
            boolean weapon=false;
            for(var entry:stack.getAttributeModifiers().modifiers()){
                var m=entry.modifier();
                if (entry.slot()==net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND
                        && m.operation()==net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE) {
                    if(entry.attribute().equals(Attributes.ATTACK_DAMAGE)){attack+=m.amount();weapon=true;}
                    if(entry.attribute().equals(Attributes.ATTACK_SPEED))speed+=m.amount();
                }
                stats.add(entry.attribute().value().getDescriptionId()+" "+m.amount()+" "+m.operation()+" @"+entry.slot());
            }
            if(note==null){
                unknown.add(id.toString());
                note=new QixiaItemLedger.Note("待核实","待核实","需人工核对","未分类",false);
            }
            var model=Stage13ItemsProbe.class.getResource("/assets/guoman/models/item/"+id.getPath()+".json");
            csv.append(row(id,name,item.getClass().getName(),stack.getMaxStackSize(),stack.getMaxDamage(),
                    stack.getRarity(),weapon?String.format(Locale.ROOT,"%.2f",attack):"",
                    weapon?String.format(Locale.ROOT,"%.2f",speed):"",stats.length()==0?"无默认修正":stats,note.action(),note.feedback(),
                    note.change(),note.limit(),QixiaItemLedger.recipe(id.getPath()),model!=null?"存在":"另查渲染注册"));
        }
        Files.writeString(REPORT,csv,StandardCharsets.UTF_8);
        System.out.println("QA13-ITEMS "+ids.size()+" file="+REPORT.toAbsolutePath()+" unknown="+unknown);
        verify(!ids.isEmpty() && unknown.isEmpty(),"all-registered-item-functions-"+ids.size());
    }

    private static boolean use(FakePlayer user) {
        var event=new PlayerInteractEvent.RightClickItem(user,HAND);
        NeoForge.EVENT_BUS.post(event);
        return event.isCanceled() && event.getCancellationResult().consumesAction();
    }

    private static void vessels(ServerLevel level, FakePlayer user) {
        var vessels = new ArrayList<Item>(List.of(Items.BOWL, Items.GLASS_BOTTLE, QixiaWineVessels.GOURD.get()));
        for (var material : QixiaWeaponGrades.Grade.values()) {
            if (material != QixiaWeaponGrades.Grade.TRUE) vessels.add(QixiaWeaponGrades.gourd(material).get());
        }
        for (Item vessel : vessels) {
            var empty = new ItemStack(vessel);
            empty.set(DataComponents.CUSTOM_NAME, Component.literal("快活林旧藏"));
            int volume = vessel == Items.BOWL ? 500 : 750;
            var tank = new FluidTank(volume);
            tank.setFluid(QixiaWineFluids.stack("shaodaozi", volume));
            var filled = QixiaWineVessels.fillFrom(empty, tank, 3);
            var id = BuiltInRegistries.ITEM.getKey(vessel).getPath();
            verify(tank.isEmpty() && QixiaWineVessels.gradeOf(filled)==3
                    && "shaodaozi".equals(QixiaWineVessels.wineOf(filled))
                    && QixiaWineVessels.pourInto(filled,tank) && tank.getFluidAmount()==volume,
                    "wine-fill-pour-"+id);
            var restored = QixiaWineVessels.emptyOf(filled);
            verify(ItemStack.matches(empty,restored) && QixiaWineVessels.gradeOf(filled)==3
                    && !restored.has(QixiaWineVessels.WINE.get()) && !restored.has(QixiaWineVessels.GRADE.get()),
                    "wine-keep-container-and-name-"+id);
            if (vessel == QixiaWeaponGrades.gourd(QixiaWeaponGrades.Grade.NETHERITE).get()) {
                var drink = QixiaWineVessels.fillFrom(restored,tank);
                verify(QixiaWineVessels.gradeOf(drink)==0, "wine-refill-no-aged-bonus");
                user.setItemInHand(HAND,drink);
                var result = drink.getItem().use(level,user,HAND);
                verify(result.getResult().consumesAction() && drink.isEmpty() && ItemStack.matches(empty,result.getObject()),
                        "wine-drink-keep-named-netherite");
                user.setItemInHand(HAND,ItemStack.EMPTY);
            }
        }
    }

    public static void run(ServerLevel level){
        try { export(); } catch(Exception e){throw new AssertionError("item report",e);}
        for (String key : List.of("bajiao_shan","lingxi_yubi","zhaohunyin_jieyao","zhu_jian","liuxing_chui","dada_qin")) {
            var id=net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("guoman","qixia_"+key);
            var recipe=level.getRecipeManager().byKey(id).orElseThrow().value();
            verify(recipe.getResultItem(level.registryAccess()).is(BuiltInRegistries.ITEM.get(id))
                    && level.getServer().getAdvancements().get(id.withPrefix("recipes/"))!=null,
                    "recipe-and-unlock-"+key);
        }
        var user=new FakePlayer(level,new GameProfile(UUID.randomUUID(),"RelicProbe"));
        user.setPos(87.5,level.getMaxBuildHeight()-15,87.5);
        user.setYRot(0);user.setXRot(0);
        user.getAbilities().instabuild=false;
        level.getChunkAt(user.blockPosition());
        var meteor=new ItemStack(QixiaItems.METEOR.get());
        var stats=meteor.getAttributeModifiers().modifiers();
        verify(meteor.getMaxDamage()==720 && meteor.isDamageableItem()
                && stats.stream().anyMatch(x->x.attribute().equals(Attributes.ATTACK_DAMAGE) && x.modifier().amount()==7)
                && stats.stream().anyMatch(x->x.attribute().equals(Attributes.ATTACK_SPEED) && x.modifier().amount()<0)
                && QixiaRelics.needsWear(meteor)
                && !QixiaRelics.needsWear(new ItemStack(QixiaItems.BAMBOO.get())),
                "meteor-attributes-wear-and-no-double-wood-sword");
        var antidote=new ItemStack(QixiaItems.ANTIDOTE.get(),3);
        user.setItemInHand(HAND,antidote);
        verify(!use(user)&&antidote.getCount()==3,"antidote-keep-when-healthy");
        user.addEffect(new MobEffectInstance(MobEffects.POISON,120));
        user.addEffect(new MobEffectInstance(MobEffects.BLINDNESS,120));
        user.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED,120));
        verify(use(user) && !user.hasEffect(MobEffects.POISON) && !user.hasEffect(MobEffects.BLINDNESS)
                && user.hasEffect(MobEffects.MOVEMENT_SPEED) && antidote.getCount()==2,"antidote-selective-no-buff-loss");
        user.addEffect(new MobEffectInstance(MobEffects.POISON,120));
        verify(!use(user) && user.hasEffect(MobEffects.POISON) && antidote.getCount()==2,"antidote-cooldown");
        user.removeAllEffects();
        user.setItemInHand(HAND,new ItemStack(QixiaItems.JADE.get()));
        int chapter=QixiaPlayerData.chapterIndex(user), seals=QixiaPlayerData.xinyinCount(user);
        verify(use(user) && user.getCooldowns().isOnCooldown(QixiaItems.JADE.get()) && !use(user),"jade-query-cooldown");
        verify(QixiaPlayerData.chapterIndex(user)==chapter && QixiaPlayerData.xinyinCount(user)==seals
                && QixiaPlayerData.tokenCount(user)==0,"jade-no-story-or-token-progress");
        var front=EntityType.ZOMBIE.create(level);
        var back=EntityType.ZOMBIE.create(level);
        var sheep=EntityType.SHEEP.create(level);
        front.setPos(user.position().add(0,0,3));
        back.setPos(user.position().add(0,0,-3));
        sheep.setPos(user.position().add(0,0,2));
        verify(QixiaRelics.canFan(user,front) && !QixiaRelics.canFan(user,back)
                && !QixiaRelics.canFan(user,sheep),"fan-sector-and-neutral-protection");
        user.setItemInHand(HAND,new ItemStack(QixiaItems.FAN.get()));
        user.setRemainingFireTicks(100);
        verify(use(user) && !user.isOnFire() && !use(user),"fan-extinguish-and-cooldown");
        user.setItemInHand(HAND,new ItemStack(QixiaItems.AMBUSH_RELIC.get()));
        var relicEvent=new PlayerInteractEvent.RightClickItem(user,HAND);
        QixiaRelics.use(relicEvent);
        verify(!relicEvent.isCanceled(),"quest-material-left-untouched");
        vessels(level,user);
    }
}
