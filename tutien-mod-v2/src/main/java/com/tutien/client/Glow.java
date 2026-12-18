package com.tutien.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/**
 * Bộ vẽ "ánh sáng phát sáng" (additive blending): dải ruy-băng viền mờ + lõi sáng, đĩa sáng.
 * Mọi thứ gom vào một buffer QUADS duy nhất -> chỉ một lần draw mỗi khung hình.
 * Toạ độ truyền vào là toạ độ THẾ GIỚI; class tự trừ vị trí camera.
 */
public final class Glow {
    private final Matrix4f mat;
    private final double cx, cy, cz;
    private BufferBuilder buf;
    private boolean started = false;

    public Glow(Matrix4f mat, Vec3d cam) {
        this.mat = mat;
        this.cx = cam.x;
        this.cy = cam.y;
        this.cz = cam.z;
    }

    public void begin() {
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE);
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
    }

    public void end() {
        if (started) {
            Tessellator.getInstance().draw();
            started = false;
        }
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    private void vtx(double x, double y, double z, float r, float g, float b, float a) {
        if (!started) {
            buf = Tessellator.getInstance().getBuffer();
            buf.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
            started = true;
        }
        buf.vertex(mat, (float) (x - cx), (float) (y - cy), (float) (z - cz)).color(r, g, b, a).next();
    }

    private static float clamp01(double v) {
        return (float) Math.max(0.0, Math.min(1.0, v));
    }

    /**
     * Dải sáng mềm viền: giữa = alpha[i], hai mép = 0.
     * billboard=true: dải luôn quay mặt về camera (tia sáng, vệt bay).
     * billboard=false: dải nằm phẳng theo mặt đất (vòng trận pháp).
     */
    public void ribbon(Vec3d[] p, int n, double[] w, double[] a, float r, float g, float b, boolean billboard) {
        if (n < 2) return;
        double[] sx = new double[n];
        double[] sy = new double[n];
        double[] sz = new double[n];
        for (int i = 0; i < n; i++) {
            Vec3d p0 = p[Math.max(0, i - 1)];
            Vec3d p1 = p[Math.min(n - 1, i + 1)];
            double tx = p1.x - p0.x, ty = p1.y - p0.y, tz = p1.z - p0.z;
            double tl = Math.sqrt(tx * tx + ty * ty + tz * tz);
            if (tl < 1e-9) {
                tx = 1; ty = 0; tz = 0;
            } else {
                tx /= tl; ty /= tl; tz /= tl;
            }
            double ux, uy, uz;
            if (billboard) {
                ux = cx - p[i].x; uy = cy - p[i].y; uz = cz - p[i].z;
            } else {
                ux = 0; uy = 1; uz = 0;
            }
            double qx = ty * uz - tz * uy;
            double qy = tz * ux - tx * uz;
            double qz = tx * uy - ty * ux;
            double ql = Math.sqrt(qx * qx + qy * qy + qz * qz);
            if (ql < 1e-9) {
                qx = -tz; qy = 0; qz = tx;
                ql = Math.sqrt(qx * qx + qz * qz);
                if (ql < 1e-9) {
                    qx = 1; qy = 0; qz = 0; ql = 1;
                }
            }
            sx[i] = qx / ql;
            sy[i] = qy / ql;
            sz[i] = qz / ql;
        }
        for (int i = 0; i < n - 1; i++) {
            int j = i + 1;
            double hi = w[i] * 0.5, hj = w[j] * 0.5;
            float ai = clamp01(a[i]), aj = clamp01(a[j]);
            if (ai <= 0.002f && aj <= 0.002f) continue;
            Vec3d pi = p[i], pj = p[j];

            double lix = pi.x - sx[i] * hi, liy = pi.y - sy[i] * hi, liz = pi.z - sz[i] * hi;
            double rix = pi.x + sx[i] * hi, riy = pi.y + sy[i] * hi, riz = pi.z + sz[i] * hi;
            double ljx = pj.x - sx[j] * hj, ljy = pj.y - sy[j] * hj, ljz = pj.z - sz[j] * hj;
            double rjx = pj.x + sx[j] * hj, rjy = pj.y + sy[j] * hj, rjz = pj.z + sz[j] * hj;

            // nửa trái
            vtx(lix, liy, liz, r, g, b, 0f);
            vtx(pi.x, pi.y, pi.z, r, g, b, ai);
            vtx(pj.x, pj.y, pj.z, r, g, b, aj);
            vtx(ljx, ljy, ljz, r, g, b, 0f);
            // nửa phải
            vtx(pi.x, pi.y, pi.z, r, g, b, ai);
            vtx(rix, riy, riz, r, g, b, 0f);
            vtx(rjx, rjy, rjz, r, g, b, 0f);
            vtx(pj.x, pj.y, pj.z, r, g, b, aj);
        }
    }

    /** Dải sáng 2 lớp: quầng ngoài mờ + lõi trắng hẹp -> cảm giác "phát sáng". */
    public void glowRibbon(Vec3d[] p, int n, double[] w, double[] a, float[] col, boolean billboard) {
        double[] wCore = new double[n];
        double[] aOuter = new double[n];
        double[] aCore = new double[n];
        for (int i = 0; i < n; i++) {
            wCore[i] = w[i] * 0.30;
            aOuter[i] = a[i] * 0.55;
            aCore[i] = a[i];
        }
        ribbon(p, n, w, aOuter, col[0], col[1], col[2], billboard);
        float cr = col[0] + (1f - col[0]) * 0.6f;
        float cg = col[1] + (1f - col[1]) * 0.6f;
        float cb = col[2] + (1f - col[2]) * 0.6f;
        ribbon(p, n, wCore, aCore, cr, cg, cb, billboard);
    }

    /** Đĩa sáng hướng về camera, tâm = alpha, rìa = 0. */
    public void orb(Vec3d c, double radius, float r, float g, float b, double alpha) {
        double dx = cx - c.x, dy = cy - c.y, dz = cz - c.z;
        double dl = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (dl < 1e-6) return;
        dx /= dl; dy /= dl; dz /= dl;
        double rx = -dz, ry = 0, rz = dx;
        double rl = Math.sqrt(rx * rx + rz * rz);
        if (rl < 1e-6) {
            rx = 1; rz = 0; rl = 1;
        }
        rx /= rl; rz /= rl;
        double ux = -rz * dy;
        double uy = rz * dx - rx * dz;
        double uz = rx * dy;

        float a0 = clamp01(alpha);
        int seg = 24;
        for (int i = 0; i < seg; i++) {
            double a1 = Math.PI * 2.0 * i / seg;
            double a2 = Math.PI * 2.0 * (i + 1) / seg;
            double c1 = Math.cos(a1) * radius, s1 = Math.sin(a1) * radius;
            double c2 = Math.cos(a2) * radius, s2 = Math.sin(a2) * radius;
            vtx(c.x, c.y, c.z, r, g, b, a0);
            vtx(c.x + rx * c1 + ux * s1, c.y + ry * c1 + uy * s1, c.z + rz * c1 + uz * s1, r, g, b, 0f);
            vtx(c.x + rx * c2 + ux * s2, c.y + ry * c2 + uy * s2, c.z + rz * c2 + uz * s2, r, g, b, 0f);
            vtx(c.x, c.y, c.z, r, g, b, a0);
        }
    }

    /** Quả cầu năng lượng: quầng màu + lõi sáng + tâm trắng. */
    public void glowOrb(Vec3d c, double radius, float[] col, double alpha) {
        orb(c, radius * 1.7, col[0], col[1], col[2], alpha * 0.45);
        orb(c, radius, col[0] + (1f - col[0]) * 0.5f, col[1] + (1f - col[1]) * 0.5f, col[2] + (1f - col[2]) * 0.5f, alpha * 0.9);
        orb(c, radius * 0.42, 1f, 1f, 1f, alpha);
    }
}
