package com.guoman.dimension.volumes.qixia.npc;

import com.guoman.dimension.volumes.qixia.fx.BladeSignal;
import com.guoman.dimension.volumes.qixia.combat.CombatStroke;
import com.guoman.dimension.volumes.qixia.npc.NpcStance;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import com.guoman.dimension.volumes.qixia.QixiaNotice;
import com.guoman.dimension.volumes.qixia.QixiaChapters;
import com.guoman.dimension.volumes.qixia.QixiaIdentity;
import com.guoman.dimension.volumes.qixia.QixiaPlayerData;
import com.guoman.dimension.volumes.qixia.QixiaMeetings;
import com.guoman.dimension.volumes.qixia.QixiaTrial;
import com.guoman.dimension.volumes.qixia.fx.QixiaFx;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import java.util.List;
import java.util.UUID;

/**
 * 七侠本体（原作还原模型载体）。
 *
 * <p>它不是"又一个怪"，而是站在次元里的活人：不追击、不移动、打不死，
 * 右键一次就把当前身份的章节目标念给你听。第一次见面给 50 声望，
 * 之后只做提示——这样既不抢章节的主线产出，也不会让玩家靠刷 NPC 刷声望。
 *
 * <p>七个造型的差异全部来自 {@link QixiaIdentity} 与贴图，代码里不写第二份真值表。
 */
public class QixiaHeroEntity extends PathfinderMob implements NpcStance {
    private static final EntityDataAccessor<Byte> CARRY_MODE =
        SynchedEntityData.defineId(QixiaHeroEntity.class,EntityDataSerializers.BYTE);
    @Override public byte carryMode(){return entityData.get(CARRY_MODE);}
    @Override public void carryMode(byte mode){entityData.set(CARRY_MODE,mode);}

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder){
        super.defineSynchedData(builder);
        builder.define(CARRY_MODE,NpcStance.REST);
    }


    /** 每个身份的台词。写成常量而不是配置文件：台词是设定，不该给玩家改。 */
    private static final String[][] LINES = {
            {"虹猫", "长虹出鞘，火照八方。蓝兔守玉蟾宫，莎丽在金鞭溪客栈，大奔在快活林。想找跳跳上宝塔山，求医去六奇阁，听琴去百草谷。胜过的剑友也在原处等你。"},
            {"蓝兔", "冰魄剑不斩无辜。玉蟾宫的雪线之上还有一道石门，凑齐心印它自会开。"},
            {"莎丽", "紫云缠身，缚而后定。别急着砍，先看清对手的出手节奏。"},
            {"大奔", "奔雷剑重，却也最直。血量见底时反倒是我最硬的时候。"},
            {"跳跳", "青光无声。潜行绕背，一剑抵三剑——这是我教你的第一课。"},
            {"逗逗", "雨花剑主杀亦主生。杀完记得把同伴拉起来，这才是医者。"},
            {"达达", "旋风护身。三十秒一层的护盾，扛得住就轮到你出手。"}
    };

    public QixiaHeroEntity(EntityType<? extends QixiaHeroEntity> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.setInvulnerable(false);
        this.setCustomNameVisible(true);
        this.xpReward = 0;
    }

    /** 救援中：目标玩家。null = 平常守在自己地盘的 NPC。 */
    private UUID rescueTarget;
    /** 救援剩余 tick（跟倒地计时同源，先到者触发结算）。 */
    private int rescueTicks;
    /** 救完之后鞠躬告退的倒计时。 */
    private int leaveTicks;
    /** 驻守点：活动范围以它为中心，出走远了会自己走回来。 */
    private BlockPos home;

    /** 挑战中：对手玩家。null = 平常那个打不死的剧情 NPC。 */
    private double normalHealth=120;
    private UUID duelTarget;
    /** 挑战剩余 tick；到点还没赢就算挑战失败。 */
    private int duelTicks;
    /** 挑战已经打了多久，用来给"每 50 tick 出一招"的节奏。 */
    private int duelElapsed;
    /** 结界中心：玩家跑出 32 格判负，免得把人引到天边去打。 */
    private Vec3 duelArena;
    /** 挑战开始前的家，打完放回去。 */
    private BlockPos duelReturnHome;

    public boolean isDueling() {
        return this.duelTarget != null;
    }

    public UUID duelTarget() {
        return this.duelTarget;
    }

    /**
     * 化身"剑影"接受挑战。
     *
     * <p>同一套模型、两种状态：不打的时候是打不死的剧情人物，开打之后是可伤害、会追、
     * 会出招的对手。这样既不给七侠再做一个重复实体，也不用玩家去别的地方找人。
     */
    public void beginDuel(ServerPlayer target, int ticks) {
        endFeud();
        this.duelReturnHome = this.home;
        this.duelTarget = target.getUUID();
        this.duelTicks = ticks;
        this.duelElapsed = 0;
        this.duelArena = this.position();

        this.setInvulnerable(false);
        var maxHealth = this.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth != null) {
            normalHealth=maxHealth.getBaseValue();
            maxHealth.setBaseValue(duelHealth());
        }
        this.setHealth(this.getMaxHealth());
        this.setTarget(target);
        this.setHome(this.blockPosition());
        this.restrictTo(this.blockPosition(), 40);

        // The permanent goal already handles close-range attacks. Repeated trials must not stack goals.
        if (this.level() instanceof ServerLevel server) {
            QixiaFx.core(server, this.position().add(0.0, 1.2, 0.0), identity().color(), 1.4F);
            server.playSound(null, this.blockPosition(), SoundEvents.RAVAGER_ROAR,
                    SoundSource.HOSTILE, 0.9F, 1.3F);
        }
    }

    /** 挑战对象的身板：按身份的攻击力粗算，力士更厚。 */
    private double duelHealth() {
        return switch (identity()) {
            case DABEN -> 95.0D;
            case DADA -> 88.0D;
            case HONGMAO -> 85.0D;
            case SHALI -> 80.0D;
            case LANTU -> 78.0D;
            case DOUDOU -> 75.0D;
            case TIAOTIAO -> 70.0D;
        };
    }

    /** 打完（不论输赢）恢复成剧情 NPC。 */
    public void endDuel() {
        if (this.duelTarget == null) {
            return;
        }
        CombatStroke.cancel(this);
        this.duelTarget = null;
        this.duelTicks = 0;
        this.duelElapsed = 0;
        this.duelArena = null;
        this.setInvulnerable(false);
        this.setTarget(null);
        this.getNavigation().stop();
        var maxHealth = this.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.setBaseValue(normalHealth);
        }
        this.setHealth(this.getMaxHealth());
        if (this.duelReturnHome != null) {
            this.setHome(this.duelReturnHome);
            this.duelReturnHome = null;
        }
        if(getTags().contains("guoman_trial_echo"))discard();
    }

    public void setHome(BlockPos home) {
        this.home = home;
        if (home != null) {
            // 虹猫能走满整块接引平台（半径 9），其他人守自家门前，走 8 格
            int radius = identity() == QixiaIdentity.HONGMAO ? 9 : 8;
            this.restrictTo(home, radius);
        }
    }

    public BlockPos home() {
        return this.home;
    }

    /** 被派到新家（老存档里全挤在行纪碑的七人，用这个各归各处）。 */
    public void relocate(BlockPos post) {
        this.getNavigation().stop();
        this.teleportTo(post.getX() + 0.5D, post.getY(), post.getZ() + 0.5D);
        this.setHome(post);
        if (this.level() instanceof ServerLevel server) {
            QixiaFx.core(server, this.position().add(0.0, 1.0, 0.0), identity().color(), 0.8F);
        }
    }


    /** 被 {@link QixiaRescue} 派出去救人。 */
    public void beginRescue(UUID target, int ticks) {
        endFeud();
        this.rescueTarget = target;
        this.rescueTicks = ticks;
        this.leaveTicks = 0;
    }

    public boolean isRescuing() {
        return this.rescueTarget != null;
    }

    /** 救完了：停步、站定两秒半，然后化光离开。 */
    public void startLeaving() {
        this.rescueTarget = null;
        this.rescueTicks = 0;
        this.leaveTicks = 50;
        this.getNavigation().stop();
        var speed = this.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.setBaseValue(0.0D);
        }
    }

    @Override public net.minecraft.world.entity.HumanoidArm getMainArm() {
        return identity()==QixiaIdentity.SHALI ? net.minecraft.world.entity.HumanoidArm.LEFT
                : net.minecraft.world.entity.HumanoidArm.RIGHT;
    }

    public QixiaIdentity identity() {
        return QixiaHeroEntities.identityOf(this.getType());
    }

    public static AttributeSupplier.Builder attributes() {
        return PathfinderMob.createMobAttributes()
                // v12.1：要跟魔教对打，40 血撑不住黑心虎一巴掌；120 血、6 点攻，七个都能自己撑住一场
                .add(Attributes.MAX_HEALTH, 120.0)
                .add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.52)
                .add(Attributes.FOLLOW_RANGE, 16.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        // v12.1：魔教踏进来就动手；没人的时候仍旧回家、踱步、看人
        this.goalSelector.addGoal(2, new MoveTowardsRestrictionGoal(this, 1.0D));
        this.goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.55D));
        this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
        // v13.0：谁来犯境由阵营规则表说了算（默认就是魔教），不再只认某两个类
        this.targetSelector.addGoal(1, new com.guoman.dimension.volumes.qixia.faction.FactionTargetGoal(this, true));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (this.home != null) {
            tag.putInt("GuomanHomeX", this.home.getX());
            tag.putInt("GuomanHomeY", this.home.getY());
            tag.putInt("GuomanHomeZ", this.home.getZ());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        // Old versions persisted Invulnerable=true on story NPCs.  Clear it on
        // every load so upgrading an existing world also makes heroes
        // attackable instead of requiring a fresh spawn.
        setInvulnerable(false);
        if (tag.contains("GuomanHomeX")) {
            this.setHome(new BlockPos(tag.getInt("GuomanHomeX"), tag.getInt("GuomanHomeY"), tag.getInt("GuomanHomeZ")));
        }
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    /**
     * 剧情 NPC 不接受任何伤害：玩家误伤、岩浆、摔落都不该让一个章节见证者消失。
     *
     * <p>v12.1 例外：魔教打过来的伤照收——阵营互攻是真的打，不是做样子。
     */
    // A direct attack starts a personal feud. It never creates or completes a trial.
    private UUID rival;
    private long rivalUntil;
    public boolean canBeChallengedBy(Player player){
        // A direct hit is now a valid gameplay action.  The old implementation
        // treated rescue/parasol states and the entity invulnerability flag as a
        // blanket protection, which made ordinary NPCs impossible to attack.
        // Scene code can still choose to stop movement or cancel its own action,
        // but damage is never hidden behind a protection check here.
        return player!=null && player.isAlive() && !player.isSpectator() && player.level()==level()
                && (!isDueling() || player.getUUID().equals(duelTarget));
    }

    /** Mark a player or hostile NPC as the current personal feud target. */
    public void markRetaliation(LivingEntity attacker) {
        if (attacker == null || !attacker.isAlive() || attacker == this || attacker.level() != level()) return;
        if (attacker instanceof Player player && !player.isSpectator()) {
            rival = player.getUUID();
            rivalUntil = level().getGameTime() + 240;
        }
        setTarget(attacker);
    }
    public boolean rival(net.minecraft.world.entity.Entity other){
        return rival!=null && other!=null && rival.equals(other.getUUID()) && level().getGameTime()<rivalUntil
                && !isDueling() && !isRescuing();
    }
    private void endFeud(){
        if (rival!=null && getTarget()!=null && rival.equals(getTarget().getUUID())){
            setTarget(null);
            getNavigation().stop();
        }
        rival=null;
    }
    @Override public boolean isInvulnerableTo(DamageSource source) {
        if(source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY))return false;
        // Every ordinary NPC can be damaged by players, hostile NPCs and
        // environmental sources.  Retaliation is handled after a real hit by
        // QixiaNpcTactics, so faction checks must not turn into immunity.
        return false;
    }
    @Override public boolean hurt(DamageSource source,float amount){
        boolean exchange=!isDueling()&&!isRescuing();
        boolean hit=super.hurt(source,amount);
        if(hit && exchange && isAlive() && amount>0 && source.getEntity() instanceof ServerPlayer player
                && !player.isCreative() && canBeChallengedBy(player)){
            markRetaliation(player);
        }
        return hit;
    }

    @Override
    public boolean canBeSeenAsEnemy() {
        return true;
    }

    /** 每秒一圈本色粒子，让"七个人七个颜色"在远处也分得清；救援途中让位给动作。 */
    @Override
    public void aiStep() {
        // Advance on client and server, including while interrupted or outside combat.
        this.updateSwingTime();
        super.aiStep();
        if (!(this.level() instanceof ServerLevel server)) {
            return;
        }
        if(!isDueling() && getTags().contains("guoman_trial_echo")){discard();return;}
        if(rival!=null){
            var player=server.getPlayerByUUID(rival);
            if(player==null || !rival(player) || !player.isAlive() ||
                    player.isSpectator() || player.distanceToSqr(this)>32*32)endFeud();
        }
        if (this.duelTarget != null) {
            tickDuel(server);
            return;
        }
        if (this.rescueTarget != null) {
            tickRescue(server);
            return;
        }
        if (this.leaveTicks > 0) {
            this.leaveTicks--;
            if (this.leaveTicks == 0) {
                vanish(server);
            }
            return;
        }
        if (this.tickCount % 20 == 0) {
            identityAura(server, 5, 0.45F);
        }
        // v16.50：莎莉被马三娘打到残血时，跳跳把她背上就跑（半秒一次判定就够）
        if (this.tickCount % 10 == 0) {
            QixiaPiggyback.tick(server, this);
        }
    }

    /**
     * 挑战中：追人、出招、判负。
     *
     * <p>三条失败线——对手下线、跑出结界、时间到——都走 {@link QixiaTrial#lose}，
     * 免得玩家靠"跑"或"挂机"把一场挑战拖成无解。
     */
    private void tickDuel(ServerLevel server) {
        ServerPlayer target = server.getServer() == null
                ? null
                : server.getServer().getPlayerList().getPlayer(this.duelTarget);
        if (target == null) {
            endDuel();
            return;
        }
        if (target.level()!=server || !target.isAlive() || target.isSpectator()
                || this.duelArena != null && target.distanceToSqr(this.duelArena)>32.0D*32.0D) {
            QixiaTrial.lose(target, identity(), this, "退出了七侠的剑围");
            return;
        }
        if (getTarget()!=target) setTarget(target);
        if (this.duelTicks-- <= 0) {
            QixiaTrial.lose(target, identity(), this, "一炷香烧尽了");
            return;
        }
        this.duelElapsed++;
    }

    /**
     * 被击败：剑影收场、结算胜负，然后<b>不走死亡流程</b>。
     *
     * <p>这一具身子里同住着"剧情 NPC"和"剑影"两个身份：血被打空只是剑影散了，
     * 本尊不该跟着掉进死亡——{@link QixiaTrial#win} 已经把他点亮进可授艺，
     * 席位巡检会把他搬过去。真让他 super.die，刚点亮的席位上就又没人了。
     */
    @Override
    public void die(DamageSource source) {
        if (isDueling()) {
            if (source.getEntity() instanceof ServerPlayer killer) {
                QixiaTrial.win(killer, identity(), this);
            } else {
                endDuel();
            }
            return;
        }
        super.die(source);
    }

    /** 一路小跑到玩家身边；卡住了、或者时间快到了，就闪身过去。 */
    private void tickRescue(ServerLevel server) {        ServerPlayer target = server.getServer() == null
                ? null
                : server.getServer().getPlayerList().getPlayer(this.rescueTarget);
        if (target == null) {
            startLeaving();
            return;
        }
        this.getLookControl().setLookAt(target, 40.0F, 40.0F);
        double dist = this.distanceTo(target);
        if (dist > 2.6D) {
            this.getNavigation().moveTo(target, 1.35D);
        } else {
            this.getNavigation().stop();
        }

        this.rescueTicks--;
        if (this.rescueTicks < 70 && dist > 6.0D) {
            this.teleportTo(target.getX() + 1.3D, target.getY(), target.getZ() + 1.3D);
            server.playSound(null, target.blockPosition(), SoundEvents.ENDERMAN_TELEPORT,
                    SoundSource.NEUTRAL, 0.6F, 1.5F);
            QixiaFx.core(server, this.position().add(0.0, 1.0, 0.0), identity().color(), 0.8F);
            dist = this.distanceTo(target);
        }

        int elapsed = QixiaRescue.downTotal() - this.rescueTicks;
        if ((dist <= 2.9D && elapsed >= 45) || this.rescueTicks <= 0) {
            QixiaRescue.finish(target, identity(), this);
        }
    }

    private void vanish(ServerLevel server) {
        QixiaFx.core(server, this.position().add(0.0, 1.0, 0.0), identity().color(), 1.0F);
        server.playSound(null, this.blockPosition(), SoundEvents.ENDERMAN_TELEPORT,
                SoundSource.NEUTRAL, 0.8F, 1.6F);
        this.discard();
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (this.level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(player instanceof ServerPlayer server)) {
            return InteractionResult.PASS;
        }
        // v12.1：刀已经架上了就不搭话——阵营互攻期间七侠不理人，也不给章节提示
        if (com.guoman.dimension.volumes.qixia.QixiaFactions.inFactionFight(this)) {
            return InteractionResult.PASS;
        }

        QixiaIdentity self = this.identity();
        if(self==QixiaIdentity.HONGMAO&&com.guoman.dimension.volumes.qixia.prologue.EndGuest.deliver(server,this,hand))
            return InteractionResult.SUCCESS;
        QixiaIdentity mine = QixiaPlayerData.identity(server);
        QixiaMeetings.record(server, self);
        var held=server.getItemInHand(hand);
        if(held.is(com.guoman.dimension.volumes.qixia.QixiaItems.CHALLENGE.get())
                ||held.is(com.guoman.dimension.volumes.qixia.QixiaItems.YUJIAN_SCROLL.get())){
            return held.getItem().interactLivingEntity(held,server,this,hand);
        }
        com.guoman.dimension.volumes.qixia.wuyi.Mentors.met(server,this);

        String hint;
        if (mine==null) hint="用七侠身份轮盘选定身份，再回来与我谈谈。";
        else if (isDueling()) hint="这一局还未分出高下。";
        else if (!QixiaTrial.beaten(server,self)) hint="想要切磋，可带七侠试剑帖前来。";
        else hint="你已通过试剑。带上武艺令，我来指点你。";
        com.guoman.dimension.volumes.qixia.QixiaJournal.talk(server,self,LINES[self.ordinal()][1]+"\n"+hint);

        server.level().playSound(null, this.blockPosition(), SoundEvents.VILLAGER_YES,
                SoundSource.NEUTRAL, 0.7F, 1.1F);
        identityAura((ServerLevel) this.level(), 14, 0.7F);
        return InteractionResult.CONSUME;
    }

    private void identityAura(ServerLevel level, int count, float spread) {
        if (count <= 8 && CombatStroke.winding(this)) return;
        BladeSignal.shape(level, count > 8 ? BladeSignal.RISE : BladeSignal.HALO,
                position().add(0,.1,0), getEyePosition(), identity().color(), spread, 9, getId());
    }

    @Override public boolean wantsToPickUp(net.minecraft.world.item.ItemStack incoming) {
        return com.guoman.dimension.volumes.qixia.npc.EquipmentRules.compatible(this,incoming) && super.wantsToPickUp(incoming)
            && canReplaceCurrentItem(incoming,getItemBySlot(getEquipmentSlotForItem(incoming)));
    }
    @Override protected void pickUpItem(net.minecraft.world.entity.item.ItemEntity drop) {
        if (com.guoman.dimension.volumes.qixia.npc.EquipmentRules.permitted(this,drop) && wantsToPickUp(drop.getItem()))super.pickUpItem(drop);
    }
}
