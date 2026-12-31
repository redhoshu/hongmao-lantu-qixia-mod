package com.guoman.dimension.client.bestiary;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.animal.Panda;
import net.minecraft.world.entity.animal.Parrot;
import net.minecraft.world.entity.animal.PolarBear;
import net.minecraft.world.entity.animal.Pufferfish;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.entity.animal.Turtle;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.animal.sniffer.Sniffer;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.Pillager;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import java.util.ArrayList;
import java.util.List;

/** 只驱动渲染用状态，不将样本加入世界，不执行实体 tick、AI、伤害或生成代码。 */
final class FieldPoses {
    private static final PreviewState LAYING_EGG = new PreviewState(Turtle.class, "LAYING_EGG");
    private static final PreviewState SPELL = new PreviewState(net.minecraft.world.entity.monster.SpellcasterIllager.class, "DATA_SPELL_CASTING_ID");
    private static final PreviewState CREEPER_SWELL = new PreviewState(Creeper.class, "swell");
    private static final PreviewState CREEPER_LAST_SWELL = new PreviewState(Creeper.class, "oldSwell");
    private static final PreviewState WITCH_DRINKING = new PreviewState(Witch.class, "DATA_USING_ITEM");
    private static final PreviewState BEE_ROLL = new PreviewState(Bee.class, "rollAmount");
    private static final PreviewState BEE_LAST_ROLL = new PreviewState(Bee.class, "rollAmountO");
    private static final PreviewState SHULKER_PEEK = new PreviewState(net.minecraft.world.entity.monster.Shulker.class, "currentPeekAmount");
    private static final PreviewState SHULKER_LAST_PEEK = new PreviewState(net.minecraft.world.entity.monster.Shulker.class, "currentPeekAmountO");
    private static final PreviewState WATER = new PreviewState(Entity.class, "wasTouchingWater");
    private static final PreviewState HORSE_REAR = new PreviewState(AbstractHorse.class, "standAnim");
    private static final PreviewState HORSE_LAST_REAR = new PreviewState(AbstractHorse.class, "standAnimO");
    private static final PreviewState HORSE_EAT = new PreviewState(AbstractHorse.class, "eatAnim");
    private static final PreviewState HORSE_LAST_EAT = new PreviewState(AbstractHorse.class, "eatAnimO");
    private static final PreviewState POLAR_REAR = new PreviewState(PolarBear.class, "clientSideStandAnimation");
    private static final PreviewState POLAR_LAST_REAR = new PreviewState(PolarBear.class, "clientSideStandAnimationO");
    private static final PreviewState GOLEM_ATTACK = new PreviewState(net.minecraft.world.entity.animal.IronGolem.class, "attackAnimationTick");
    private static final PreviewState GOLEM_FLOWER = new PreviewState(net.minecraft.world.entity.animal.IronGolem.class, "offerFlowerTick");
    private static final PreviewState RAVAGER_ATTACK = new PreviewState(net.minecraft.world.entity.monster.Ravager.class, "attackTick");
    private static final PreviewState RAVAGER_STUN = new PreviewState(net.minecraft.world.entity.monster.Ravager.class, "stunnedTick");
    private static final PreviewState RAVAGER_ROAR = new PreviewState(net.minecraft.world.entity.monster.Ravager.class, "roarTick");
    private static final PreviewState HOGLIN_ATTACK = new PreviewState(net.minecraft.world.entity.monster.hoglin.Hoglin.class, "attackAnimationRemainingTicks");
    private static final PreviewState ZOGLIN_ATTACK = new PreviewState(net.minecraft.world.entity.monster.Zoglin.class, "attackAnimationRemainingTicks");
    private static final PreviewState RABBIT_JUMP = new PreviewState(net.minecraft.world.entity.animal.Rabbit.class, "jumpTicks");
    private static final PreviewState RABBIT_JUMP_LENGTH = new PreviewState(net.minecraft.world.entity.animal.Rabbit.class, "jumpDuration");
    private static final PreviewState FOX_CROUCH = new PreviewState(Fox.class, "crouchAmount");
    private static final PreviewState FOX_LAST_CROUCH = new PreviewState(Fox.class, "crouchAmountO");
    private static final PreviewState GUARDIAN_SPIKES = new PreviewState(net.minecraft.world.entity.monster.Guardian.class, "clientSideSpikesAnimation");
    private static final PreviewState GUARDIAN_LAST_SPIKES = new PreviewState(net.minecraft.world.entity.monster.Guardian.class, "clientSideSpikesAnimationO");
    private static final PreviewState GUARDIAN_TAIL = new PreviewState(net.minecraft.world.entity.monster.Guardian.class, "clientSideTailAnimation");
    private static final PreviewState GUARDIAN_LAST_TAIL = new PreviewState(net.minecraft.world.entity.monster.Guardian.class, "clientSideTailAnimationO");

    enum Action {
        IDLE("待机"), WALK("行走"), FLY("飞行"), SWIM("游泳"), HOP("跳跃"),
        ATTACK("近战"), BOW("拉弓"), CROSSBOW("装填弩"), CAST("施法"), CHARGE("蓄力"),
        HURT("受击"), SIT("坐下"), STAND("站起"), DASH("冲刺"), EAT("进食"),
        DIG("挖掘"), SNIFF("嗅探"), SCENT("搜寻气味"), RISE("起身"), HAPPY("开心"),
        EMERGE("钻出地面"), BURROW("钻回地底"), ROAR("咆哮"), SONIC("音波攻击"),
        CROAK("鸣叫"), TONGUE("伸舌"), PUFF("膨胀"), DANCE("舞蹈"),
        POUNCE("扑跳"), CROUCH("伏低"), CLIMB("攀爬"), CARRY("搬方块"), STARE("凝视"),
        LAY("产卵"), REAR("扬蹄"), STING("蛰刺"), DIVE("俯冲"), BREATH("吐息姿态"), PLAY_DEAD("装死"),
        PERCH("栖停姿态"), ENRAGE("护甲状态"), SLEEP("倒挂"), BACK("仰躺"),
        PEEK("开壳"), SPIKES("展开尖刺"), FLOWER("献花"), STUN("眩晕"), ROLL("蜷缩");
        final String label;
        Action(String label) { this.label = label; }
    }

    static List<Action> actions(String id, boolean canAttack) {
        List<Action> list = new ArrayList<>(List.of(Action.IDLE));
        switch (id) {
            case "breeze" -> add(list,Action.DASH,Action.HOP,Action.CHARGE,Action.CAST);
            case "armadillo" -> add(list,Action.WALK,Action.ROLL,Action.PEEK,Action.RISE);
            case "ender_dragon" -> add(list, Action.FLY, Action.DIVE, Action.PERCH, Action.BREATH);
            case "allay", "parrot", "piglin" -> {
                add(list, id.equals("allay") ? Action.FLY : Action.WALK, Action.DANCE);
                if (id.equals("parrot")) add(list, Action.FLY, Action.SIT);
                if (id.equals("piglin")) add(list, Action.ATTACK, Action.CROSSBOW);
            }
            case "bat" -> add(list, Action.FLY, Action.SLEEP);
            case "bee" -> add(list, Action.FLY, Action.STING);
            case "blaze", "vex" -> add(list, Action.FLY, Action.ATTACK);
            case "ghast" -> add(list, Action.FLY, Action.CHARGE);
            case "phantom" -> add(list, Action.FLY, Action.DIVE);
            case "wither" -> add(list, Action.FLY, Action.CHARGE, Action.ENRAGE);
            case "frog" -> add(list, Action.WALK, Action.HOP, Action.SWIM, Action.CROAK, Action.TONGUE);
            case "camel" -> add(list, Action.WALK, Action.SIT, Action.STAND, Action.DASH);
            case "sniffer" -> add(list, Action.WALK, Action.SCENT, Action.SNIFF, Action.DIG, Action.RISE, Action.HAPPY);
            case "warden" -> add(list, Action.WALK, Action.ATTACK, Action.SNIFF, Action.ROAR, Action.SONIC, Action.EMERGE, Action.BURROW);
            case "rabbit", "slime", "magma_cube" -> add(list, Action.HOP);
            case "shulker" -> add(list, Action.PEEK);
            case "guardian", "elder_guardian" -> add(list, Action.SWIM, Action.SPIKES);
            case "ravager" -> add(list, Action.WALK, Action.ATTACK, Action.STUN, Action.ROAR);
            case "iron_golem" -> add(list, Action.WALK, Action.ATTACK, Action.FLOWER);
            case "hoglin", "zoglin", "vindicator", "zombified_piglin", "piglin_brute", "wither_skeleton", "husk", "zombie", "zombie_villager" -> add(list, Action.WALK, Action.ATTACK);
            case "pufferfish" -> add(list, Action.SWIM, Action.PUFF);
            case "turtle" -> add(list, Action.WALK, Action.SWIM, Action.LAY);
            case "drowned" -> add(list, Action.WALK, Action.SWIM, Action.ATTACK);
            case "axolotl" -> add(list, Action.WALK, Action.SWIM, Action.ATTACK, Action.PLAY_DEAD);
            case "squid", "glow_squid", "cod", "tropical_fish", "salmon", "tadpole", "dolphin" -> add(list, Action.SWIM);
            case "fox" -> add(list, Action.WALK, Action.SIT, Action.CROUCH, Action.POUNCE, Action.ATTACK);
            case "panda" -> add(list, Action.WALK, Action.BACK, Action.ATTACK);
            case "horse", "donkey", "mule", "skeleton_horse", "zombie_horse", "llama", "trader_llama" -> add(list, Action.WALK, Action.HOP, Action.EAT, Action.REAR);
            case "creeper" -> add(list, Action.WALK, Action.CHARGE);
            case "spider", "cave_spider" -> add(list, Action.WALK, Action.CLIMB, Action.ATTACK);
            case "enderman" -> add(list, Action.WALK, Action.CARRY, Action.STARE, Action.ATTACK);
            case "skeleton", "stray", "bogged", "illusioner" -> {
                add(list, Action.WALK, Action.BOW);
                if (id.equals("illusioner")) add(list, Action.CAST);
            }
            case "pillager" -> add(list, Action.WALK, Action.CROSSBOW);
            case "evoker" -> add(list, Action.WALK, Action.CAST);
            case "witch" -> add(list, Action.WALK, Action.EAT);
            case "cat", "wolf" -> {
                add(list, Action.WALK, Action.SIT);
                if (id.equals("wolf")) add(list, Action.ATTACK);
            }
            case "polar_bear" -> add(list, Action.WALK, Action.REAR, Action.ATTACK);
            default -> {
                add(list, Action.WALK);
                if (canAttack || id.equals("iron_golem") || id.equals("goat")) add(list, Action.ATTACK);
            }
        }
        add(list, Action.HURT);
        return List.copyOf(list);
    }

    private static void add(List<Action> list, Action... actions) { list.addAll(List.of(actions)); }

    static void setup(LivingEntity sample,String id) {
        // 远离当前世界中的实体与方块对渲染器的取样；仅用于图鉴的原版实体原型。
        sample.setPos(0, sample.level().getMaxBuildHeight() + 8, 0);
        sample.setSilent(true);
        sample.setYRot(180);
        sample.setYBodyRot(180);
        sample.yBodyRotO = 180;
        sample.setYHeadRot(180);
        sample.yHeadRotO = 180;
        sample.setOldPosAndRot();
        switch (id) {
            case "skeleton", "stray", "bogged", "illusioner" -> equip(sample, Items.BOW.getDefaultInstance());
            case "pillager" -> equip(sample, Items.CROSSBOW.getDefaultInstance());
            case "wither_skeleton", "piglin_brute", "vindicator", "zombified_piglin", "piglin", "vex" -> equip(sample,
                    (switch (id) {
                        case "piglin_brute", "piglin", "zombified_piglin" -> Items.GOLDEN_SWORD;
                        case "wither_skeleton" -> Items.STONE_SWORD;
                        case "vex" -> Items.IRON_SWORD;
                        default -> Items.IRON_AXE;
                    }).getDefaultInstance());
            default -> { }
        }
        if (sample instanceof Slime slime) slime.setSize(4, true);
        if (sample instanceof Camel camel) camel.idleAnimationState.start(0);
    }
    private static void equip(LivingEntity entity, ItemStack stack) { entity.setItemSlot(EquipmentSlot.MAINHAND, stack); }

    static void apply(LivingEntity sample, Action action, int time) {
        sample.tickCount = time;
        boolean moving = switch (action) {
            case WALK, SWIM, FLY, HOP, DASH, CLIMB, DIVE, POUNCE -> true;
            default -> false;
        };
        sample.walkAnimation.update(moving ? action == Action.DASH ? 1 : 0.56f : 0, 0.65f);
        sample.setOnGround(action != Action.FLY && action != Action.SWIM && action != Action.HOP);
        sample.setSwimming(action == Action.SWIM);
        WATER.set(sample, action == Action.SWIM || action == Action.PLAY_DEAD || sample.getType().getCategory() == net.minecraft.world.entity.MobCategory.WATER_CREATURE
                || sample.getType().getCategory() == net.minecraft.world.entity.MobCategory.WATER_AMBIENT);
        if (sample instanceof net.minecraft.world.entity.animal.axolotl.Axolotl axolotl) axolotl.setPlayingDead(action == Action.PLAY_DEAD);
        float swing = time % 24 / 12f;
        sample.attackAnim = sample.oAttackAnim = (action == Action.ATTACK && swing <= 1) ? swing : 0;
        sample.hurtTime = action == Action.HURT && time % 26 < 10 ? 10 - time % 26 : 0;
        if (sample instanceof Mob mob) {
            mob.setAggressive(action == Action.BOW || action == Action.ATTACK);
        }
        if (action == Action.BOW || action == Action.CROSSBOW || (sample instanceof Witch && action == Action.EAT)) {
            if (sample instanceof Piglin && action == Action.CROSSBOW && time == 1) equip(sample, Items.CROSSBOW.getDefaultInstance());
            if (sample instanceof Witch && action == Action.EAT && time == 1) equip(sample, Items.POTION.getDefaultInstance());
            if (!sample.isUsingItem()) sample.startUsingItem(InteractionHand.MAIN_HAND);
        }
        if (sample instanceof Pillager pillager) pillager.setChargingCrossbow(action == Action.CROSSBOW);
        if (sample instanceof Piglin piglin) {
            piglin.setChargingCrossbow(action == Action.CROSSBOW);
            piglin.setDancing(action == Action.DANCE);
        }
        if (sample instanceof Warden warden) {
            loop(warden.attackAnimationState, action == Action.ATTACK, time, 22);
            loop(warden.sniffAnimationState, action == Action.SNIFF, time, 90);
            loop(warden.roarAnimationState, action == Action.ROAR, time, 75);
            loop(warden.sonicBoomAnimationState, action == Action.SONIC, time, 64);
            loop(warden.emergeAnimationState, action == Action.EMERGE, time, 140);
            loop(warden.diggingAnimationState, action == Action.BURROW, time, 115);
        }
        if (sample instanceof Sniffer sniffer) {
            loop(sniffer.scentingAnimationState, action == Action.SCENT, time, 100);
            loop(sniffer.sniffingAnimationState, action == Action.SNIFF, time, 90);
            loop(sniffer.diggingAnimationState, action == Action.DIG, time, 180);
            loop(sniffer.risingAnimationState, action == Action.RISE, time, 50);
            loop(sniffer.feelingHappyAnimationState, action == Action.HAPPY, time, 75);
        }
        if (sample instanceof Camel camel) {
            loop(camel.sitAnimationState, action == Action.SIT && time % 80 < 36, time, 80);
            loop(camel.sitPoseAnimationState, action == Action.SIT && time % 80 >= 36, time, 80);
            loop(camel.sitUpAnimationState, action == Action.STAND, time, 76);
            loop(camel.dashAnimationState, action == Action.DASH, time, 30);
        }
        if (sample instanceof Frog frog) {
            loop(frog.jumpAnimationState, action == Action.HOP, time, 22);
            loop(frog.croakAnimationState, action == Action.CROAK, time, 50);
            loop(frog.tongueAnimationState, action == Action.TONGUE, time, 27);
            loop(frog.swimIdleAnimationState, action == Action.SWIM, time, 62);
        }
        if (sample instanceof EnderDragon dragon) {
            float pace = switch (action) { case PERCH -> 0.035f; case DIVE -> 0.205f; case BREATH -> 0.125f; default -> 0.095f; };
            dragon.oFlapTime = (time - 1) * pace;
            dragon.flapTime = time * pace;
            // 原版龙以历史轨迹驱动颈尾。插值环填满同一条局部周期曲线，避免 tick 真实 AI。
            for (int i = 0; i < dragon.positions.length; i++) {
                int lag = (dragon.posPointer - i) & 63;
                dragon.positions[i][0] = 7 * Mth.sin((time - lag) * 0.085f);
                dragon.positions[i][1] = (action == Action.DIVE ? 0.7 : 0.12) * Mth.sin((time - lag) * 0.12f);
            }
        }
        if (sample instanceof Slime slime) {
            slime.oSquish = slime.squish;
            slime.squish = action == Action.HOP ? 0.50f * Mth.sin(time * 0.36f) : 0;
        }
        if (sample instanceof Squid squid) {
            squid.oldTentacleAngle = squid.tentacleAngle;
            squid.tentacleAngle = 0.65f + 0.6f * Mth.sin(time * (action == Action.SWIM ? .26f : .11f));
        }
        if (sample instanceof Pufferfish puff) puff.setPuffState(action == Action.PUFF ? time % 90 / 30 : 0);
        if (sample instanceof Ghast ghast) ghast.setCharging(action == Action.CHARGE && time % 29 >= 10);
        if (sample instanceof WitherBoss wither) {
            wither.setInvulnerableTicks(action == Action.CHARGE ? 40 - time % 40 : 0);
            wither.setHealth(action == Action.ENRAGE ? wither.getMaxHealth() * 0.45f : wither.getMaxHealth());
        }
        if (sample instanceof EnderMan ender) {
            ender.setCarriedBlock(action == Action.CARRY ? Blocks.GRASS_BLOCK.defaultBlockState() : null);
            if (action == Action.STARE && !ender.hasBeenStaredAt()) ender.setBeingStaredAt();
        }
        if (sample instanceof Spider spider) spider.setClimbing(action == Action.CLIMB);
        if (sample instanceof Fox fox) {
            fox.setSitting(action == Action.SIT);
            fox.setIsCrouching(action == Action.CROUCH);
            fox.setIsPouncing(action == Action.POUNCE);
        }
        if (sample instanceof TamableAnimal pet) pet.setInSittingPose(action == Action.SIT);
        if (sample instanceof Panda panda) panda.setOnBack(action == Action.BACK);
        if (sample instanceof AbstractHorse horse) {
            horse.setEating(action == Action.EAT);
            horse.setStanding(action == Action.REAR);
        }
        if (sample instanceof PolarBear bear) bear.setStanding(action == Action.REAR);
        if (sample instanceof Turtle turtle) LAYING_EGG.synced(turtle, action == Action.LAY);
        if (sample instanceof Parrot parrot) {
            parrot.setRecordPlayingNearby(BlockPos.ZERO, action == Action.DANCE);
            parrot.flap = time * .84f;
            parrot.oFlap = (time - 1) * .84f;
            parrot.flapSpeed = parrot.oFlapSpeed = action == Action.FLY ? 1f : .12f;
        }
        if (sample instanceof Allay allay) allay.setDancing(action == Action.DANCE);
        if (sample instanceof net.minecraft.world.entity.ambient.Bat bat) bat.setResting(action == Action.SLEEP);
        if (sample instanceof net.minecraft.world.entity.monster.Vex vex) vex.setIsCharging(action == Action.ATTACK);
        if (sample instanceof net.minecraft.world.entity.monster.SpellcasterIllager) SPELL.synced(sample, (byte) (action == Action.CAST ? 2 : 0));
        if (sample instanceof Witch) WITCH_DRINKING.synced(sample, action == Action.EAT);
        if (sample instanceof Creeper && action == Action.CHARGE) {
            int swell = time % 26;
            CREEPER_SWELL.set(sample, swell);
            CREEPER_LAST_SWELL.set(sample, Math.max(0, swell - 1));
        }
        if (sample instanceof Bee && action == Action.STING) {
            BEE_ROLL.set(sample, Math.max(0f, Mth.sin(time * .22f)));
            BEE_LAST_ROLL.set(sample, Math.max(0f, Mth.sin((time - 1) * .22f)));
        }
        if (sample instanceof net.minecraft.world.entity.monster.Shulker && action == Action.PEEK) {
            SHULKER_PEEK.set(sample, 0.5f - 0.47f * Mth.cos(time * .12f));
            SHULKER_LAST_PEEK.set(sample, 0.5f - 0.47f * Mth.cos((time - 1) * .12f));
        }
        if (sample instanceof net.minecraft.world.entity.monster.Guardian) {
            float speed = action == Action.SWIM ? .36f : .13f;
            GUARDIAN_TAIL.set(sample, time * speed);
            GUARDIAN_LAST_TAIL.set(sample, (time - 1) * speed);
            float spikes = action == Action.SPIKES ? .5f - .5f * Mth.cos(time * .14f) : .4f;
            GUARDIAN_SPIKES.set(sample, spikes);
            GUARDIAN_LAST_SPIKES.set(sample, spikes);
        }
        float wave = .5f - .5f * Mth.cos(time * .20f);
        if (sample instanceof AbstractHorse) {
            HORSE_REAR.set(sample, action == Action.REAR ? wave : 0f);
            HORSE_LAST_REAR.set(sample, action == Action.REAR ? wave : 0f);
            HORSE_EAT.set(sample, action == Action.EAT ? wave : 0f);
            HORSE_LAST_EAT.set(sample, action == Action.EAT ? wave : 0f);
        }
        if (sample instanceof PolarBear && action == Action.REAR) {
            POLAR_REAR.set(sample, 6 * wave);
            POLAR_LAST_REAR.set(sample, (6 * (.5f - .5f * Mth.cos((time - 1) * .20f))));
        }
        if (sample instanceof net.minecraft.world.entity.animal.IronGolem) {
            GOLEM_ATTACK.set(sample, action == Action.ATTACK ? Math.max(0, 10 - time % 24) : 0);
            GOLEM_FLOWER.set(sample, action == Action.FLOWER ? 100 : 0);
        }
        if (sample instanceof net.minecraft.world.entity.monster.Ravager) {
            RAVAGER_ATTACK.set(sample, action == Action.ATTACK ? Math.max(0, 10 - time % 23) : 0);
            RAVAGER_STUN.set(sample, action == Action.STUN ? Math.max(0, 40 - time % 55) : 0);
            RAVAGER_ROAR.set(sample, action == Action.ROAR ? Math.max(0, 20 - time % 42) : 0);
        }
        int toss = action == Action.ATTACK ? Math.max(0, 10 - time % 22) : 0;
        if (sample instanceof net.minecraft.world.entity.monster.hoglin.Hoglin) HOGLIN_ATTACK.set(sample, toss);
        if (sample instanceof net.minecraft.world.entity.monster.Zoglin) ZOGLIN_ATTACK.set(sample, toss);
        if (sample instanceof net.minecraft.world.entity.animal.Rabbit && action == Action.HOP) {
            RABBIT_JUMP_LENGTH.set(sample, 20);
            RABBIT_JUMP.set(sample, time % 20);
        }
        if (sample instanceof Fox && (action == Action.CROUCH || action == Action.POUNCE)) {
            FOX_CROUCH.set(sample, 3 * wave);
            FOX_LAST_CROUCH.set(sample, 3 * wave);
        }
        if (action == Action.DASH) sample.setPose(Pose.STANDING);

        if(sample instanceof net.minecraft.world.entity.monster.breeze.Breeze b){
            loop(b.idle,action==Action.IDLE,time,32);
            loop(b.slide,action==Action.DASH,time,20);
            loop(b.longJump,action==Action.HOP,time,24);
            loop(b.inhale,action==Action.CHARGE,time,27);
            loop(b.shoot,action==Action.CAST,time,19);
        }
        if(sample instanceof net.minecraft.world.entity.animal.armadillo.Armadillo a){
            if(time==1) a.switchToState(switch(action){
                case ROLL -> net.minecraft.world.entity.animal.armadillo.Armadillo.ArmadilloState.ROLLING;
                case PEEK -> net.minecraft.world.entity.animal.armadillo.Armadillo.ArmadilloState.SCARED;
                case RISE -> net.minecraft.world.entity.animal.armadillo.Armadillo.ArmadilloState.UNROLLING;
                default -> net.minecraft.world.entity.animal.armadillo.Armadillo.ArmadilloState.IDLE;
            });
            loop(a.rollUpAnimationState,action==Action.ROLL,time,32);
            loop(a.peekAnimationState,action==Action.PEEK,time,44);
            loop(a.rollOutAnimationState,action==Action.RISE,time,40);
        }
    }
    private static void loop(AnimationState state, boolean active, int time, int cycle) {
        if (!active) state.stop();
        else if (!state.isStarted() || time % cycle == 0) state.start(time);
    }
}
