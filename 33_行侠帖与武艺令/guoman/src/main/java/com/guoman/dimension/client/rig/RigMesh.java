package com.guoman.dimension.client.rig;

import com.guoman.dimension.GuomanMod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import org.jetbrains.annotations.Nullable;

/** Shared skinned box and wedge pass for living entities and the independent union stage. */
final class RigMesh {
    Mood portrait = Mood.IDLE;
    int skinAlpha = 255;
    void drawCube(RigModel model, RigModel.Cube cube, PoseStack poseStack, VertexConsumer vc,
                          int light, int overlay, int r, int g, int b) {
        poseStack.pushPose();
        float[] cr = cube.rot;
        if (cr[0] != 0.0F || cr[1] != 0.0F || cr[2] != 0.0F) {
            poseStack.translate(cube.pivot[0], cube.pivot[1], cube.pivot[2]);
            if (cr[2] != 0.0F) {
                poseStack.mulPose(Axis.ZP.rotationDegrees(cr[2]));
            }
            if (cr[1] != 0.0F) {
                poseStack.mulPose(Axis.YP.rotationDegrees(cr[1]));
            }
            if (cr[0] != 0.0F) {
                poseStack.mulPose(Axis.XP.rotationDegrees(cr[0]));
            }
            poseStack.translate(-cube.pivot[0], -cube.pivot[1], -cube.pivot[2]);
        }
        float x0 = cube.min[0];
        float y0 = cube.min[1];
        float z0 = cube.min[2];
        float x1 = cube.max[0];
        float y1 = cube.max[1];
        float z1 = cube.max[2];
        PoseStack.Pose p = poseStack.last();

        quad(model, p, vc, cube.faces.getOrDefault(portrait.uv, cube.faces.get("north")), light, overlay, r, g, b,
                x1, y1, z0, x0, y1, z0, x0, y0, z0, x1, y0, z0, 0, 0, -1);
        quad(model, p, vc, cube.faces.get("south"), light, overlay, r, g, b,
                x0, y1, z1, x1, y1, z1, x1, y0, z1, x0, y0, z1, 0, 0, 1);
        quad(model, p, vc, cube.faces.get("east"), light, overlay, r, g, b,
                x1, y1, z1, x1, y1, z0, x1, y0, z0, x1, y0, z1, 1, 0, 0);
        quad(model, p, vc, cube.faces.get("west"), light, overlay, r, g, b,
                x0, y1, z0, x0, y1, z1, x0, y0, z1, x0, y0, z0, -1, 0, 0);
        quad(model, p, vc, cube.faces.get("up"), light, overlay, r, g, b,
                x1, y1, z1, x0, y1, z1, x0, y1, z0, x1, y1, z0, 0, 1, 0);
        quad(model, p, vc, cube.faces.get("down"), light, overlay, r, g, b,
                x1, y0, z0, x0, y0, z0, x0, y0, z1, x1, y0, z1, 0, -1, 0);
        poseStack.popPose();
    }

    void drawPoly(RigModel model, RigModel.Poly poly, PoseStack poseStack, VertexConsumer vc,
                          int light, int overlay, int r, int g, int b) {
        PoseStack.Pose p = poseStack.last();
        float[] v = poly.v;
        float[] uv = poly.uv;
        // 法线只影响光照方向，楔形面用顶点叉积算一个够用的
        float ax = v[3] - v[0];
        float ay = v[4] - v[1];
        float az = v[5] - v[2];
        float bx = v[6] - v[0];
        float by = v[7] - v[1];
        float bz = v[8] - v[2];
        float nx = ay * bz - az * by;
        float ny = az * bx - ax * bz;
        float nz = ax * by - ay * bx;
        float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len < 0.0001F) {
            nx = 0.0F;
            ny = 1.0F;
            nz = 0.0F;
        } else {
            nx /= len;
            ny /= len;
            nz /= len;
        }
        for (int i = 0; i < 4; i++) {
            vert(p, vc, light, overlay, r, g, b,
                    v[i * 3], v[i * 3 + 1], v[i * 3 + 2],
                    uv[i * 2] / model.texWidth(), uv[i * 2 + 1] / model.texHeight(), nx, ny, nz);
        }
    }

    private void quad(RigModel model, PoseStack.Pose p, VertexConsumer vc, @Nullable float[] uv,
                      int light, int overlay, int r, int g, int b,
                      float ax, float ay, float az, float bx, float by, float bz,
                      float cx, float cy, float cz, float dx, float dy, float dz,
                      float nx, float ny, float nz) {
        if (uv == null) {
            return;
        }
        float u0 = uv[0] / model.texWidth();
        float v0 = uv[1] / model.texHeight();
        float u1 = uv[2] / model.texWidth();
        float v1 = uv[3] / model.texHeight();
        vert(p, vc, light, overlay, r, g, b, ax, ay, az, u0, v0, nx, ny, nz);
        vert(p, vc, light, overlay, r, g, b, bx, by, bz, u1, v0, nx, ny, nz);
        vert(p, vc, light, overlay, r, g, b, cx, cy, cz, u1, v1, nx, ny, nz);
        vert(p, vc, light, overlay, r, g, b, dx, dy, dz, u0, v1, nx, ny, nz);
    }

    private void vert(PoseStack.Pose pose, VertexConsumer vc, int light, int overlay,
                             int r, int g, int b,
                             float x, float y, float z, float u, float v,
                             float nx, float ny, float nz) {
        vc.addVertex(pose.pose(), x, y, z)
                .setColor(r, g, b, skinAlpha)
                .setUv(u, v)
                .setUv1(overlay & 0xFFFF, (overlay >> 16) & 0xFFFF)
                .setUv2(light & 0xFFFF, (light >> 16) & 0xFFFF)
                .setNormal(pose, nx, ny, nz);
    }
}
