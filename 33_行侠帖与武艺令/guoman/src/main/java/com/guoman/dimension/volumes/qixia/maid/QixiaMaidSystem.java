package com.guoman.dimension.volumes.qixia.maid;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.init.InitDataAttachment;
import com.github.tartaricacid.touhoulittlemaid.init.InitEntities;
import com.guoman.dimension.GuomanMod;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;

/** Only converts the story character. TLM owns the entity, AI, inventory, persistence and UI. */
public final class QixiaMaidSystem {
    private QixiaMaidSystem() {}

    // Only upgrade a byte-for-byte copy of the original installed skin archive.
    // Renaming the zip would register two models under each of the same four IDs.
    private static final String ORIGINAL_PACK="e5fb90bf9c6c43cb44fb1ee0fb65c1e3ad6d7f9f3483e4a620650f5dc0276d3c";
    private static boolean original(byte[] bytes) {
        try {
            return ORIGINAL_PACK.equals(java.util.HexFormat.of().formatHex(
                    java.security.MessageDigest.getInstance("SHA-256").digest(bytes)));
        } catch (java.security.NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    static void install(Path folder,byte[] next) throws IOException {
        var pack=folder.resolve("guoman_qixia_native_1.zip");
        Files.createDirectories(folder);
        boolean replace=Files.exists(pack,LinkOption.NOFOLLOW_LINKS);
        if(replace){
            if(!Files.isRegularFile(pack,LinkOption.NOFOLLOW_LINKS)||Files.size(pack)>4194304)return;
            var old=Files.readAllBytes(pack);
            if(Arrays.equals(old,next))return;
            if(!original(old)){
                GuomanMod.LOGGER.info("保留自定义七侠同行模型包 {}",pack);
                return;
            }
        }
        Path staged=Files.createTempFile(folder,"guoman-qixia-",".tmp");
        try{
            Files.write(staged,next);
            if(!replace)Files.move(staged,pack);
            else {
                try{Files.move(staged,pack,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
                catch(java.nio.file.AtomicMoveNotSupportedException ex){
                    Files.move(staged,pack,StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }finally{Files.deleteIfExists(staged);}
    }

    public static void init(IEventBus modEventBus) {
        QixiaMaidItems.init();
        // TLM scans its external model directory during resource loading on both sides.
        var folder = FMLPaths.GAMEDIR.get().resolve("tlm_custom_pack");
        try (var src = QixiaMaidSystem.class.getResourceAsStream("/assets/guoman/guoman_qixia_native.zip")) {
            if (src == null) throw new IOException("Missing guoman_qixia_native.zip");
            install(folder,src.readAllBytes());
        } catch (IOException e) {
            GuomanMod.LOGGER.warn("无法安装七侠女仆模型包 {}", folder, e);
        }
    }

    public static void dress(EntityMaid maid, QixiaMaidModels model) {
        maid.setModelId("guoman_qixia:" + model.rig());
        maid.setCustomName(Component.literal(model.cn()));
        maid.getPersistentData().putBoolean("guoman:qixia_ally", true);
    }

    public static EntityMaid spawnAt(ServerLevel level, Vec3 at, float yaw,
                                     QixiaMaidModels model, ServerPlayer owner) {
        var limit = owner.getData(InitDataAttachment.MAID_NUM);
        if (!owner.isCreative() && !limit.canAdd()) {
            owner.sendSystemMessage(Component.translatable("message.touhou_little_maid.owner_maid_num.can_not_add",
                    limit.get(), limit.getMaxNum()));
            return null;
        }
        var maid = InitEntities.MAID.get().create(level);
        if (maid == null) return null;
        maid.moveTo(at.x, at.y, at.z, yaw, 0.0F);
        maid.setYHeadRot(yaw);
        maid.setYBodyRot(yaw);
        maid.finalizeSpawn(level, level.getCurrentDifficultyAt(maid.blockPosition()), MobSpawnType.SPAWN_EGG, null);
        maid.tame(owner);
        dress(maid, model);
        maid.setPersistenceRequired();
        if (!level.addFreshEntity(maid)) return null;
        if (!owner.isCreative()) limit.add();
        return maid;
    }

    public static EntityMaid spawnInFront(ServerPlayer player, QixiaMaidModels model) {
        Vec3 at = player.position().add(player.getLookAngle().scale(3.0D));
        return spawnAt(player.serverLevel(), at, player.getYRot() + 180.0F, model, player);
    }
}
