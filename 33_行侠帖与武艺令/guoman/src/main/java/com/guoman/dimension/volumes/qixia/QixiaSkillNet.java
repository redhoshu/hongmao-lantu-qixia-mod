package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.wuyi.*;
import com.guoman.dimension.volumes.qixia.combat.QixiaArtBook;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import com.guoman.dimension.volumes.qixia.combat.EpicArts;
import com.guoman.dimension.volumes.qixia.fx.BladeSignal;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import java.util.Map;
import java.util.WeakHashMap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** 七剑蓄力由服务端计时。松键出招，负值只取消。 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID)
public final class QixiaSkillNet {

    private QixiaSkillNet() {
    }

    /** {@code start=true} 表示按下，{@code false} 表示松手；{@code ticks} 仅在松手时有意义。 */
    public record QixiaSkillPayload(boolean start, int ticks) implements CustomPacketPayload {

        public static final CustomPacketPayload.Type<QixiaSkillPayload> TYPE =
                new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, "qixia_skill"));

        public static final StreamCodec<RegistryFriendlyByteBuf, QixiaSkillPayload> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.BOOL, QixiaSkillPayload::start,
                        ByteBufCodecs.VAR_INT, QixiaSkillPayload::ticks,
                        QixiaSkillPayload::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    @SubscribeEvent
    public static void onRegister(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(QixiaSkillPayload.TYPE, QixiaSkillPayload.STREAM_CODEC, QixiaSkillNet::handle);
    }

    /** The client only reports the two edges of the key. No vanilla use-item
     * state is entered, so right mouse release cannot fire a sword technique. */
    private record Charge(long begin, int slot, ItemStack weapon, ResourceKey<Level> world,
                          QixiaIdentity owner, Art technique) {
        boolean valid(ServerPlayer p) {
            return p.getMainHandItem()==weapon && p.getInventory().selected==slot
                    && p.level().dimension().equals(world) && QixiaPlayerData.identity(p) == owner
                    && Manual.worn(p) && Manual.current(p)==technique
                    && p.containerMenu == p.inventoryMenu && !p.isUsingItem() && !p.isSleeping()
                    && p.hurtTime == 0 && EpicArts.free(p);
        }
        int elapsed(ServerPlayer p) {
            return (int)(p.level().getGameTime() - begin);
        }
        float strength(int elapsed) {
            return Math.clamp(elapsed/(float)QixiaArts.FULL_CHARGE_TICKS,.4F,1.0F);
        }
    }
    private static final Map<ServerPlayer,Charge> DOWN = new WeakHashMap<>();

    public static boolean charging(ServerPlayer player) {
        return DOWN.containsKey(player);
    }
    private static void handle(QixiaSkillPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer p)) return;
            if (payload.start()) {
                if(DOWN.containsKey(p)||!Manual.worn(p))return;
                Art art=Manual.current(p);
                if(art==null){p.displayClientMessage(Component.literal("武艺令尚未选招，潜行按技能键调整。"),true);return;}
                var charge=new Charge(p.level().getGameTime(),p.getInventory().selected,
                        p.getMainHandItem(),p.level().dimension(),QixiaPlayerData.identity(p),art);
                if(charge.valid(p)){
                    if(art.charge())DOWN.put(p,charge);
                    else if(art.perform(p,1))Letters.changed(p);
                }
                return;
            }
            // Consume first. Aborts, repeated release packets and item swaps cannot replay a cast.
            var charge = DOWN.remove(p);
            if (charge == null || payload.ticks() < 0 || !charge.valid(p)) return;
            int elapsed = charge.elapsed(p);
            if (elapsed >= 0 && elapsed < 72000)
                if(charge.technique().perform(p,charge.strength(elapsed)))Letters.changed(p);
        });
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) DOWN.remove(p);
    }
    @SubscribeEvent public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        var charge = DOWN.get(p);
        if (charge == null) return;
        int age = charge.elapsed(p);
        if (!charge.valid(p) || age < 0 || age >= 72000) {
            DOWN.remove(p);
            return;
        }
        var tech = charge.technique();
        var identity = QixiaIdentity.byName(tech.teacher());
        int color=identity==null?QixiaArtBook.colorOf(tech.move()):identity.color();
        float fraction = Math.min(1f, age/(float)QixiaArts.FULL_CHARGE_TICKS);
        if (age % 6 == 0) {
            var start = p.getEyePosition().add(0,-.32,0);
            new BladeSignal(BladeSignal.FOCUS, p.getId(), -1, color, 0xffefbf,
                    start, start.add(p.getLookAngle().scale(1.25)),.44f + .36f * fraction,
                    6, identity==null?7:identity.ordinal()).send(p.serverLevel());
        }
        if (age > 0 && age <= QixiaArts.FULL_CHARGE_TICKS && age % 10 == 0)
            p.serverLevel().playSound(null,p.getX(),p.getY(),p.getZ(),chargeSound(identity),
                    SoundSource.PLAYERS,.35f,.7f + fraction*.9f);
        if (age % (fraction < 1 ? 2 : 10) == 0) {
            int cost=tech.classic()==null?tech.qi():Math.max(1,Math.round(tech.qi()*charge.strength(age)*(charge.owner()==identity?1f:1.2f)));
            int fill = Math.round(8*fraction);
            String bar = "§b" + tech.name() + "  " + "▮".repeat(fill) + "▯".repeat(8-fill) +
                    "  §f" + Math.round(100*fraction) + "%   §7内力 " + cost +
                    (QixiaQi.get(p) < cost ? " §c不足" : fraction >= 1 ? "  §e松开出招" : "");
            p.displayClientMessage(Component.literal(bar),true);
        }
    }
    private static net.minecraft.sounds.SoundEvent chargeSound(QixiaIdentity identity) {
        if(identity==null)return SoundEvents.ENDERMAN_AMBIENT;
        return switch (identity) {
            case HONGMAO -> SoundEvents.FIRECHARGE_USE;
            case LANTU -> SoundEvents.PLAYER_HURT_FREEZE;
            case SHALI -> SoundEvents.AMETHYST_BLOCK_CHIME;
            case DABEN -> SoundEvents.LIGHTNING_BOLT_IMPACT;
            case DOUDOU -> SoundEvents.BREWING_STAND_BREW;
            case TIAOTIAO -> SoundEvents.ARROW_SHOOT;
            case DADA -> SoundEvents.BREEZE_SHOOT;
        };
    }

}
