package com.guoman.dimension.volumes.qixia.fx;

import com.guoman.dimension.framework.registry.GuomanRegistries;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * 七侠剑法的两类自定义粒子（方案 8.8）。
 *
 * <p>参考《小翔的修仙世界》的做法：贴图只有一张<b>白色软光核</b>，颜色完全靠运行时染色。
 * 那边 {@code textures/particle/qi.png} 就是 16×16 的白色小图，七种灵气共用它，
 * 由 {@code ambient_qi_*.json} 指向同一张图、Java 侧按元素着色。
 *
 * <p>所以我们这里也只做两张图：
 * <ul>
 *   <li>{@code qixia_glow}：软光核，剑气、气劲、治疗都用它（染色）；</li>
 *   <li>{@code qixia_shard}：方块状碎屑，命中时从被打的方块上崩下来（染色）。</li>
 * </ul>
 *
 * <p>颜色走 {@link GlowOption} 里的 int，不进贴图——七个角色只需要两张 PNG。
 */
public final class QixiaParticles {

    private QixiaParticles() {
    }

    /** 只为了让类在 RegisterEvent 之前完成静态注册（延迟注册表需要早于事件装载）。 */
    public static void init() {
    }

    public static final DeferredHolder<ParticleType<?>, ParticleType<GlowOption>> GLOW =
            GuomanRegistries.PARTICLE_TYPES.register("qixia_glow", () -> new ParticleType<>(true) {
                @Override
                public MapCodec<GlowOption> codec() {
                    return GlowOption.CODEC;
                }

                @Override
                public StreamCodec<? super RegistryFriendlyByteBuf, GlowOption> streamCodec() {
                    return GlowOption.STREAM_CODEC;
                }
            });

    public static final DeferredHolder<ParticleType<?>, ParticleType<ShardOption>> SHARD =
            GuomanRegistries.PARTICLE_TYPES.register("qixia_shard", () -> new ParticleType<>(true) {
                @Override
                public MapCodec<ShardOption> codec() {
                    return ShardOption.CODEC;
                }

                @Override
                public StreamCodec<? super RegistryFriendlyByteBuf, ShardOption> streamCodec() {
                    return ShardOption.STREAM_CODEC;
                }
            });

    /** 软光核：颜色 + 大小 + 寿命（tick）。 */
    public record GlowOption(int color, float scale, int life) implements ParticleOptions {

        public static final MapCodec<GlowOption> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codec.INT.fieldOf("color").forGetter(GlowOption::color),
                Codec.FLOAT.optionalFieldOf("scale", 1.0F).forGetter(GlowOption::scale),
                Codec.INT.optionalFieldOf("life", 16).forGetter(GlowOption::life)
        ).apply(instance, GlowOption::new));

        public static final StreamCodec<ByteBuf, GlowOption> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, GlowOption::color,
                ByteBufCodecs.FLOAT, GlowOption::scale,
                ByteBufCodecs.VAR_INT, GlowOption::life,
                GlowOption::new);

        @Override
        public ParticleType<?> getType() {
            return GLOW.get();
        }
    }

    /** 碎屑：颜色 + 大小，寿命固定 24 tick。 */
    public record ShardOption(int color, float scale) implements ParticleOptions {

        public static final MapCodec<ShardOption> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codec.INT.fieldOf("color").forGetter(ShardOption::color),
                Codec.FLOAT.optionalFieldOf("scale", 0.14F).forGetter(ShardOption::scale)
        ).apply(instance, ShardOption::new));

        public static final StreamCodec<ByteBuf, ShardOption> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, ShardOption::color,
                ByteBufCodecs.FLOAT, ShardOption::scale,
                ShardOption::new);

        @Override
        public ParticleType<?> getType() {
            return SHARD.get();
        }
    }
}
