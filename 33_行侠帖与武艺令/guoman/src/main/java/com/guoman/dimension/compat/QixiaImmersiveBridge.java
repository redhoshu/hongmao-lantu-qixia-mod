package com.guoman.dimension.compat;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.QixiaDimension;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import qouteall.imm_ptl.core.api.PortalAPI;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.q_misc_util.my_util.DQuaternion;

/**
 * 沉浸式传送门（Immersive Portals）桥接：把同心镜开的紫光门升级成"真门"。
 *
 * <p>这个类**只在 IP 已加载时才会被 Class.forName 载入**（见 {@link QixiaPortals}），
 * 所以没装 IP 的玩家不会碰到 NoClassDefFoundError。
 *
 * <p>做三件事：在门洞中心放一个 3×3 的跨维度 portal、目的地指向七侠接引台、
 * 再建一道反向门，让玩家从两边都能看见对面世界并直接走过去。
 */
public final class QixiaImmersiveBridge {

    private QixiaImmersiveBridge() {
    }

    /** @param base 3×3 门洞的左下角（第一格） */
    public static boolean open(ServerLevel level, BlockPos base, ServerPlayer player) {
        if (level.dimension().equals(QixiaDimension.DIMENSION)) {
            // 次元内不建跨维度门（镜像在次元里是"送回原处"，不走门）
            return false;
        }
        Vec3 center = new Vec3(base.getX() + 0.5D, base.getY() + 1.5D, base.getZ() + 0.5D);
        // 门面朝玩家视线方向：先立成竖直门（X-Y 平面，法线 +Z），再绕 Y 轴转到玩家朝向
        DQuaternion rot = DQuaternion.rotationByDegrees(new Vec3(0.0D, 1.0D, 0.0D), player.getYRot());
        Portal portal = new Portal(Portal.ENTITY_TYPE, level);
        PortalAPI.setPortalPositionOrientationAndSize(portal, center, rot, 3.0D, 3.0D);
        // 正交形状用「世界坐标」划一块 3×3 的薄板；只给位置和尺寸时 IP 拿到的是退化形状，画不出来
        AABB area = new AABB(center.x - 1.5D, center.y - 1.5D, center.z - 0.05D,
                center.x + 1.5D, center.y + 1.5D, center.z + 0.05D);
        PortalAPI.setPortalOrthodoxShape(portal, Direction.SOUTH, area);
        portal.setDestinationDimension(QixiaDimension.DIMENSION);
        // 接引台中心，正对两列七侠
        portal.setDestination(new Vec3(0.5D, 97.0D, 7.5D));
        portal.setIsVisible(true);
        portal.setInteractable(true);
        // 先真正 spawn 进世界，再登记为全局门（只登记不 spawn 的话实体不在世界里，客户端拿不到）
        level.addFreshEntity(portal);
        PortalAPI.addGlobalPortal(level, portal);
        PortalAPI.createReversePortal(portal);
        // 自检日志：门到底有没有进世界、面朝哪
        int nearby = level.getEntitiesOfClass(Portal.class, new AABB(center, center).inflate(10.0D)).size();
        GuomanMod.LOGGER.info("[IP] 门已建 center={} alive={} visible={} size={}x{} dest={} destDim={} 附近门数={}",
                center, portal.isAlive(), portal.isVisible(), portal.getWidth(), portal.getHeight(),
                portal.getDestination(), portal.getDestDim().location(), nearby);
        return true;
    }
}

