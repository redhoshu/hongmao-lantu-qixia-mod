package com.guoman.dimension.client.bestiary;
// Ported from the supplied Astral Journey r582 bestiary, MC 1.21.1.

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.CatVariant;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.animal.FrogVariant;
import net.minecraft.world.entity.animal.MushroomCow;
import net.minecraft.world.entity.animal.Panda;
import net.minecraft.world.entity.animal.Parrot;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.TropicalFish;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.animal.horse.Variant;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.item.DyeColor;

import java.util.List;
import java.util.Optional;

final class BestiaryVariants {
    static List<String> labels(String id) {
        return switch (id) {
            case "axolotl" -> List.of("粉红", "野生", "金色", "青色", "蓝色");
            case "cat" -> List.of("虎斑", "西服", "橘猫", "暹罗", "英短", "三花", "波斯", "布偶", "白猫", "Jellie", "黑猫");
            case "creeper" -> List.of("普通", "闪电");
            case "frog" -> List.of("温带", "暖带", "寒带");
            case "fox" -> List.of("红狐", "雪狐");
            case "goat" -> List.of("普通", "尖叫");
            case "horse" -> List.of("白色", "奶油", "栗色", "棕色", "黑色", "灰色", "深棕");
            case "llama", "trader_llama" -> List.of("奶油", "白色", "棕色", "灰色");
            case "magma_cube", "slime" -> List.of("大", "中", "小");
            case "mooshroom" -> List.of("红色", "棕色");
            case "panda" -> List.of("普通", "慵懒", "忧心", "顽皮", "棕色", "虚弱", "凶猛");
            case "parrot" -> List.of("红蓝", "蓝色", "绿色", "青色", "灰色");
            case "rabbit" -> List.of("棕色", "白色", "黑色", "黑白", "金色", "花斑", "杀手兔");
            case "sheep", "shulker" -> List.of("默认", "橙色", "品红", "淡蓝", "黄色", "黄绿", "粉红", "灰色", "淡灰", "青色", "紫色", "蓝色", "棕色", "绿色", "红色", "黑色", "白色");
            case "tropical_fish" -> List.of("花纹 1", "花纹 2", "花纹 3", "花纹 4", "花纹 5", "花纹 6", "花纹 7", "花纹 8", "花纹 9", "花纹 10", "花纹 11", "花纹 12");
            default -> List.of();
        };
    }

    static void apply(LivingEntity sample, int i) {
        if (sample instanceof Slime slime) slime.setSize(4 >> i, true);
        if (sample instanceof Axolotl axolotl) axolotl.setVariant(Axolotl.Variant.values()[i]);
        if (sample instanceof Fox fox) fox.setVariant(Fox.Type.values()[i]);
        if (sample instanceof Frog frog) frog.setVariant(BuiltInRegistries.FROG_VARIANT.getHolderOrThrow(List.of(FrogVariant.TEMPERATE, FrogVariant.WARM, FrogVariant.COLD).get(i)));
        if (sample instanceof Goat goat) goat.setScreamingGoat(i == 1);
        if (sample instanceof Horse horse) horse.setVariant(Variant.values()[i]);
        if (sample instanceof Llama llama) llama.setVariant(Llama.Variant.values()[i]);
        if (sample instanceof Parrot parrot) parrot.setVariant(Parrot.Variant.values()[i]);
        if (sample instanceof Rabbit rabbit) rabbit.setVariant(Rabbit.Variant.values()[i]);
        if (sample instanceof MushroomCow cow) cow.setVariant(MushroomCow.MushroomType.values()[i]);
        if (sample instanceof Panda panda) {
            Panda.Gene gene = Panda.Gene.values()[i];
            panda.setMainGene(gene);
            panda.setHiddenGene(gene);
            panda.setAttributes();
        }
        if (sample instanceof Cat cat) {
            var keys = List.of(CatVariant.TABBY, CatVariant.BLACK, CatVariant.RED, CatVariant.SIAMESE,
                    CatVariant.BRITISH_SHORTHAIR, CatVariant.CALICO, CatVariant.PERSIAN, CatVariant.RAGDOLL,
                    CatVariant.WHITE, CatVariant.JELLIE, CatVariant.ALL_BLACK);
            cat.setVariant(BuiltInRegistries.CAT_VARIANT.getHolderOrThrow(keys.get(i)));
        }
        if (sample instanceof Sheep sheep) sheep.setColor(DyeColor.byId(i == 16 ? 0 : i));
        if (sample instanceof Shulker shulker) shulker.setVariant(i == 0 ? Optional.empty() : Optional.of(DyeColor.byId(i == 16 ? 0 : i)));
        if (sample instanceof Creeper creeper && i == 1) {
            CompoundTag data = new CompoundTag();
            data.putBoolean("powered", true);
            creeper.readAdditionalSaveData(data);
        }
        if (sample instanceof TropicalFish fish) {
            var pattern = TropicalFish.Pattern.values()[i];
            var variant = new TropicalFish.Variant(pattern, DyeColor.byId((i * 5 + 1) % 16), DyeColor.byId((i * 3 + 9) % 16));
            CompoundTag data = new CompoundTag();
            data.putInt("Variant", variant.getPackedId());
            fish.readAdditionalSaveData(data);
        }
    }

    private BestiaryVariants() { }
}
