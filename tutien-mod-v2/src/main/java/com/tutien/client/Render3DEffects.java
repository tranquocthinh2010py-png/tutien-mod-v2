package com.tutien.client;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * Vẽ toàn bộ hiệu ứng 3D phát sáng:
 *  - Thiền (V): trận pháp nhiều lớp + gợn sóng + tia linh khí hội tụ + xoáy mặt đất + cột sáng
 *  - Thần Thức (G): xoáy xanh lan ra chân trời, bám địa hình
 *  - Độn Quang (R): chùm sáng dài + vòng sáng + cầu năng lượng + nổ khi kết thúc
 */
public final class Render3DEffects {
    /** {màu chính, màu phụ, màu nhấn} */
    public static final float[][][] PALETTES = {
            {{0.25f, 1.00f, 0.85f}, {0.40f, 1.00f, 0.50f}, {1.00f, 0.95f, 0.65f}},   // Thanh Ngọc
            {{0.30f, 1.00f, 0.30f}, {0.25f, 0.95f, 0.80f}, {0.95f, 1.00f, 0.70f}},   // Lục
            {{1.00f, 0.80f, 0.30f}, {1.00f, 0.55f, 0.25f}, {1.00f, 1.00f, 0.85f}},   // Kim
            {{0.65f, 0.40f, 1.00f}, {0.35f, 0.55f, 1.00f}, {0.95f, 0.85f, 1.00f}}    // Tử
    };
    public static final String[] THEME_NAMES = {"Thanh Ngọc", "Lục", "Kim", "Tử"};

    private static long lastNs = 0L;

    public static void render(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientWorld world = mc.world;
        if (world == null || mc.player == null || ctx.matrixStack() == null) return;

        long nowNs = System.nanoTime();
        float dt = lastNs == 0L ? 0.016f : (float) Math.min(0.1, (nowNs - lastNs) / 1.0e9);
        lastNs = nowNs;

        long nowMs = System.currentTimeMillis();
        double t = (nowMs % 3_600_000L) / 1000.0;
        float td = ctx.tickDelta();
        Vec3d cam = ctx.camera().getPos();
        float[][] pal = PALETTES[Math.floorMod(ClientState.theme, PALETTES.length)];

        Glow g = new Glow(ctx.matrixStack().peek().getPositionMatrix(), cam);
        g.begin();
        try {
            for (AbstractClientPlayerEntity p : world.getPlayers()) {
                UUID id = p.getUuid();
                float cur = ClientState.INTENSITY.getOrDefault(id, 0f);
                float target = ClientState.MEDITATING.contains(id) ? 1f : 0f;
                cur += (target - cur) * Math.min(1f, dt * (target > cur ? 2.2f : 3.2f));
                if (target == 0f && cur < 0.01f) {
                    ClientState.INTENSITY.remove(id);
                    continue;
                }
                ClientState.INTENSITY.put(id, cur);
                Vec3d pp = p.getLerpedPos(td);
                if (pp.squaredDistanceTo(cam) > 150.0 * 150.0) continue;
                drawMeditation(g, world, pp, t, cur, pal);
            }

            Iterator<ClientState.Pulse> pit = ClientState.PULSES.iterator();
            while (pit.hasNext()) {
                ClientState.Pulse pulse = pit.next();
                if ((nowMs - pulse.startMs) / 1000.0 > 6.5) {
                    pit.remove();
                    continue;
                }
                drawPulse(g, world, pulse, nowMs, t, pal);
            }

            drawDashes(g, world, nowMs, t, td, pal);
        } finally {
            g.end();
        }
    }

    // =====================================================================================
    //  THIỀN - HẤP THỤ LINH KHÍ
    // =====================================================================================
    private static void drawMeditation(Glow g, ClientWorld world, Vec3d pos, double t, float k, float[][] pal) {
        double px = pos.x, pz = pos.z, fy = pos.y + 0.06;
        float[] c1 = pal[0], c2 = pal[1], c3 = pal[2];

        // --- 1) Trận pháp dưới chân -----------------------------------------------------
        ringFlat(g, px, fy, pz, 2.30, 72, 0.11, 0.95 * k, c1);
        ringFlat(g, px, fy, pz, 2.02, 72, 0.04, 0.70 * k, c2);
        ringFlat(g, px, fy, pz, 1.10, 56, 0.06, 0.80 * k, c1);
        ringFlat(g, px, fy, pz, 0.45, 40, 0.05, 0.90 * k, c3);
        star(g, px, fy + 0.01, pz, 1.95, 6, 2, t * 0.45, 0.05, 0.85 * k, c1);
        star(g, px, fy + 0.01, pz, 1.00, 5, 2, -t * 0.75, 0.04, 0.85 * k, c2);

        // vạch phù văn quanh vòng ngoài
        for (int i = 0; i < 36; i++) {
            double ang = Math.PI * 2.0 * i / 36.0 + t * 0.15;
            double len = (i % 3 == 0) ? 0.42 : (i % 3 == 1 ? 0.22 : 0.12);
            double r1 = 2.48, r2 = 2.48 + len;
            line(g, px + Math.cos(ang) * r1, fy, pz + Math.sin(ang) * r1,
                    px + Math.cos(ang) * r2, fy, pz + Math.sin(ang) * r2, 0.05, 0.75 * k, c2);
        }

        // gợn sóng lan ra từ chân (như video)
        for (int j = 0; j < 3; j++) {
            double f = frac(t / 2.8 + j / 3.0);
            double rad = 0.4 + f * 5.0;
            double al = Math.pow(1.0 - f, 1.6) * 0.85 * k;
            ringFlat(g, px, fy, pz, rad, 64, 0.05 + 0.07 * f, al, c1);
        }

        // --- 2) Tia linh khí hội tụ vào người -------------------------------------------
        int streaks = 12;
        for (int s = 0; s < streaks; s++) {
            double L = 0.38;
            double uh = L + frac(t * 0.42 + s * 0.6180339) * (1.0 - L);
            int n = 14;
            Vec3d[] pts = new Vec3d[n];
            double[] w = new double[n];
            double[] a = new double[n];
            double base = s * Math.PI * 2.0 / streaks + s * 0.7;
            for (int i = 0; i < n; i++) {
                double f = i / (double) (n - 1);
                double u = uh - L * (1.0 - f);
                double rad = 0.5 + 9.0 * Math.pow(1.0 - u, 1.6);
                double ang = base + t * 0.8 + u * 7.0;
                double h = 0.15 + (1.0 - (1.0 - u) * (1.0 - u)) * 1.6 + 0.35 * Math.sin(s + t * 1.3);
                pts[i] = new Vec3d(px + Math.cos(ang) * rad, fy + h, pz + Math.sin(ang) * rad);
                w[i] = 0.04 + 0.10 * f;
                double end = uh > 0.88 ? (1.0 - uh) / 0.12 : 1.0;
                a[i] = k * 0.95 * Math.pow(f, 1.4) * end;
            }
            float[] col = (s % 3 == 0) ? c3 : (s % 3 == 1 ? c1 : c2);
            g.glowRibbon(pts, n, w, a, col, true);
        }

        // --- 3) Ba vòng xoắn ốc bay lên quanh người --------------------------------------
        for (int h = 0; h < 3; h++) {
            int n = 24;
            Vec3d[] pts = new Vec3d[n];
            double[] w = new double[n];
            double[] a = new double[n];
            for (int i = 0; i < n; i++) {
                double s = i / (double) (n - 1);
                double ang = h * Math.PI * 2.0 / 3.0 + t * 1.9 + s * 5.5;
                double rad = 0.85 + 0.25 * Math.sin(s * 3.0 + t);
                double bell = Math.sin(s * Math.PI);
                pts[i] = new Vec3d(px + Math.cos(ang) * rad, fy + 0.1 + s * 2.8, pz + Math.sin(ang) * rad);
                w[i] = 0.05 + 0.05 * bell;
                a[i] = k * (0.35 + 0.65 * bell) * (0.6 + 0.4 * Math.sin(t * 3.0 + s * 7.0 + h));
            }
            g.glowRibbon(pts, n, w, a, h == 1 ? c3 : c1, true);
        }

        // --- 4) Xoáy lớn bám mặt đất ----------------------------------------------------
        double rMax = 22.0 * smooth(Math.min(1.0, k * 1.2));
        if (rMax > 3.0) {
            int arms = 4;
            for (int arm = 0; arm < arms; arm++) {
                int n = 60;
                Vec3d[] pts = new Vec3d[n];
                double[] w = new double[n];
                double[] a = new double[n];
                for (int i = 0; i < n; i++) {
                    double s = i / (double) (n - 1);
                    double r = 1.8 + (rMax - 1.8) * s;
                    double ang = arm * Math.PI * 2.0 / arms + t * 0.55 - r * 0.45;
                    double x = px + Math.cos(ang) * r;
                    double z = pz + Math.sin(ang) * r;
                    pts[i] = new Vec3d(x, groundY(world, x, z, fy) + 0.1, z);
                    w[i] = 0.18 + r * 0.035;
                    a[i] = k * 0.55 * Math.pow(1.0 - s, 0.9) * (0.65 + 0.35 * Math.sin(r * 0.7 - t * 3.0));
                }
                g.glowRibbon(pts, n, w, a, (arm % 2 == 0) ? c2 : c1, false);
            }
        }

        // --- 5) Cột sáng mờ ------------------------------------------------------------
        Vec3d[] col = {new Vec3d(px, fy, pz), new Vec3d(px, fy + 10.0, pz)};
        g.glowRibbon(col, 2, new double[]{0.9, 0.5}, new double[]{0.28 * k, 0.0}, c1, true);
    }

    // =====================================================================================
    //  THẦN THỨC
    // =====================================================================================
    private static void drawPulse(Glow g, ClientWorld world, ClientState.Pulse P, long nowMs, double t, float[][] pal) {
        double el = (nowMs - P.startMs) / 1000.0;
        double grow = Math.min(1.0, el / 2.2);
        double e = 1.0 - Math.pow(1.0 - grow, 2.6);
        double R = 2.0 + e * (P.maxRadius - 2.0);
        double fade = el < 4.5 ? 1.0 : Math.max(0.0, 1.0 - (el - 4.5) / 2.0);
        Vec3d o = P.origin;
        double refY = o.y;
        float[] main = pal[0], green = pal[1], core = pal[2];

        // vòng dẫn đầu: nhìn từ thấp sẽ thành vệt sáng ngang chân trời
        ringGround(g, world, o.x, refY, o.z, R, 144, 0.9 + R * 0.045, 0.95 * fade, green, true, 0.35);

        // các vòng đồng tâm phía sau
        for (int i = 1; i <= 6; i++) {
            double rr = R * (1.0 - i * 0.14);
            if (rr < 2.0) break;
            double pulse = 0.55 + 0.45 * Math.sin(t * 2.6 - i * 1.3);
            ringGround(g, world, o.x, refY, o.z, rr, 96, 0.28 + rr * 0.012, 0.65 * fade * pulse,
                    (i % 2 == 0) ? main : green, false, 0.10);
        }

        // xoáy 3 cánh
        for (int arm = 0; arm < 3; arm++) {
            int n = 70;
            Vec3d[] pts = new Vec3d[n];
            double[] w = new double[n];
            double[] a = new double[n];
            for (int i = 0; i < n; i++) {
                double s = i / (double) (n - 1);
                double r = 1.5 + (R - 1.5) * s;
                double ang = arm * Math.PI * 2.0 / 3.0 - t * 1.15 + r * 0.17;
                double x = o.x + Math.cos(ang) * r;
                double z = o.z + Math.sin(ang) * r;
                pts[i] = new Vec3d(x, groundY(world, x, z, refY) + 0.12, z);
                w[i] = 0.30 + r * 0.040;
                a[i] = fade * 0.85 * (1.0 - 0.55 * s) * (0.7 + 0.3 * Math.sin(r * 0.5 - t * 4.0 + arm));
            }
            g.glowRibbon(pts, n, w, a, (arm == 1) ? main : green, false);
        }

        ringFlat(g, o.x, refY + 0.1, o.z, 1.2 + 0.4 * Math.sin(t * 5.0), 40, 0.12, 0.9 * fade, core);
    }

    // =====================================================================================
    //  ĐỘN QUANG
    // =====================================================================================
    private static void drawDashes(Glow g, ClientWorld world, long nowMs, double t, float td, float[][] pal) {
        float[] c1 = pal[0], c2 = pal[1], c3 = pal[2];
        Iterator<ClientState.Dash> it = ClientState.DASHES.values().iterator();
        while (it.hasNext()) {
            ClientState.Dash d = it.next();
            boolean active = d.active();
            double sinceEnd = active ? 0.0 : (nowMs - d.endMs) / 1000.0;
            if (!active && sinceEnd > 1.8) {
                it.remove();
                continue;
            }
            double age = (nowMs - d.startMs) / 1000.0;
            double fade = active ? 1.0 : Math.max(0.0, 1.0 - sinceEnd / 1.5);

            List<Vec3d> list = new ArrayList<>(d.history);
            Entity e = world.getEntityById(d.entityId);
            if (active && e != null) {
                list.add(e.getLerpedPos(td).add(0, 0.9, 0));
            }
            int n = list.size();

            // quả cầu xanh bùng lên lúc xuất phát
            if (d.startPos != null && age < 0.9) {
                double f = age / 0.9;
                Vec3d s0 = d.startPos.add(0, 0.9, 0);
                g.glowOrb(s0, 0.5 + f * 3.2, c2, (1.0 - f) * 0.9);
                ringFlat(g, d.startPos.x, d.startPos.y + 0.08, d.startPos.z, 0.5 + f * 6.0, 48, 0.12, (1.0 - f) * 0.9, c1);
            }

            if (n >= 2) {
                Vec3d[] arr = list.toArray(new Vec3d[0]);
                Vec3d head = arr[n - 1];
                Vec3d back = arr[Math.max(0, n - 4)];
                Vec3d dir = head.subtract(back);
                if (dir.lengthSquared() < 1e-6) dir = d.dir;
                dir = dir.normalize();

                // chùm sáng chính
                double[] w = new double[n];
                double[] a = new double[n];
                for (int i = 0; i < n; i++) {
                    double u = i / (double) (n - 1);
                    w[i] = 0.04 + 0.55 * Math.pow(u, 1.3);
                    a[i] = fade * Math.pow(u, 1.5);
                }
                g.glowRibbon(arr, n, w, a, c1, true);

                // hai sợi xoắn quanh chùm sáng
                Vec3d up = new Vec3d(0, 1, 0);
                Vec3d ub = dir.crossProduct(up);
                if (ub.lengthSquared() < 1e-6) ub = new Vec3d(1, 0, 0);
                ub = ub.normalize();
                Vec3d vb = dir.crossProduct(ub).normalize();
                for (int h = 0; h < 2; h++) {
                    Vec3d[] hp = new Vec3d[n];
                    double[] hw = new double[n];
                    double[] ha = new double[n];
                    for (int i = 0; i < n; i++) {
                        double u = i / (double) (n - 1);
                        double phi = i * 0.75 - t * 14.0 + h * Math.PI;
                        double rad = 0.9 * Math.pow(u, 1.1);
                        hp[i] = arr[i].add(ub.multiply(Math.cos(phi) * rad)).add(vb.multiply(Math.sin(phi) * rad));
                        hw[i] = 0.05 + 0.06 * u;
                        ha[i] = fade * u * 0.9;
                    }
                    g.glowRibbon(hp, n, hw, ha, h == 0 ? c2 : c3, true);
                }

                // đầu chùm: cầu năng lượng + vòng sáng méo
                double pulse = 1.0 + 0.12 * Math.sin(t * 20.0);
                g.glowOrb(head, 0.55 * pulse, c1, fade);
                ringFacing(g, head.add(dir.multiply(0.3)), dir, 1.5, 40, 0.10, 0.95 * fade, c1, t);
                if (n > 8) {
                    ringFacing(g, arr[n - 7], dir, 2.2, 40, 0.07, 0.45 * fade, c1, t + 1.0);
                }
                if (n > 15) {
                    ringFacing(g, arr[n - 14], dir, 2.9, 40, 0.05, 0.25 * fade, c1, t + 2.0);
                }
            }

            // nổ khi kết thúc
            if (!active && d.lastPos != null && sinceEnd < 1.0) {
                double f = sinceEnd / 1.0;
                Vec3d c = d.lastPos;
                g.glowOrb(c, 0.8 + f * 4.0, c2, (1.0 - f) * 0.95);
                ringBillboard(g, c, 1.0 + f * 9.0, 56, 0.25 * (1.0 - f) + 0.05, (1.0 - f) * 0.9, c1);
            }
        }
    }

    // =====================================================================================
    //  HÀM TIỆN ÍCH VẼ
    // =====================================================================================
    private static void ringFlat(Glow g, double cx, double y, double cz, double radius, int seg,
                                 double width, double alpha, float[] col) {
        if (alpha <= 0.003) return;
        int n = seg + 1;
        Vec3d[] p = new Vec3d[n];
        double[] w = new double[n];
        double[] a = new double[n];
        for (int i = 0; i < n; i++) {
            double ang = Math.PI * 2.0 * i / seg;
            p[i] = new Vec3d(cx + Math.cos(ang) * radius, y, cz + Math.sin(ang) * radius);
            w[i] = width;
            a[i] = alpha;
        }
        g.glowRibbon(p, n, w, a, col, false);
    }

    private static void ringGround(Glow g, ClientWorld world, double cx, double refY, double cz, double radius,
                                   int seg, double width, double alpha, float[] col, boolean billboard, double lift) {
        if (alpha <= 0.003) return;
        int n = seg + 1;
        Vec3d[] p = new Vec3d[n];
        double[] w = new double[n];
        double[] a = new double[n];
        for (int i = 0; i < n; i++) {
            double ang = Math.PI * 2.0 * i / seg;
            double x = cx + Math.cos(ang) * radius;
            double z = cz + Math.sin(ang) * radius;
            p[i] = new Vec3d(x, groundY(world, x, z, refY) + lift, z);
            w[i] = width;
            a[i] = alpha;
        }
        g.glowRibbon(p, n, w, a, col, billboard);
    }

    /** Vòng nằm trong mặt phẳng vuông góc hướng bay, hình vuông bo tròn lắc lư (như video). */
    private static void ringFacing(Glow g, Vec3d c, Vec3d dir, double radius, int seg,
                                   double width, double alpha, float[] col, double tt) {
        if (alpha <= 0.003) return;
        Vec3d up = new Vec3d(0, 1, 0);
        Vec3d u = dir.crossProduct(up);
        if (u.lengthSquared() < 1e-6) u = new Vec3d(1, 0, 0);
        u = u.normalize();
        Vec3d v = dir.crossProduct(u).normalize();
        int n = seg + 1;
        Vec3d[] p = new Vec3d[n];
        double[] w = new double[n];
        double[] a = new double[n];
        for (int i = 0; i < n; i++) {
            double phi = Math.PI * 2.0 * i / seg;
            double cs = Math.cos(phi), sn = Math.sin(phi);
            double x = Math.signum(cs) * Math.sqrt(Math.abs(cs));
            double y = Math.signum(sn) * Math.sqrt(Math.abs(sn));
            double rr = radius * (1.0 + 0.07 * Math.sin(3.0 * phi + tt * 8.0));
            p[i] = c.add(u.multiply(x * rr)).add(v.multiply(y * rr));
            w[i] = width;
            a[i] = alpha;
        }
        g.glowRibbon(p, n, w, a, col, true);
    }

    /** Vòng tròn luôn hướng về camera (cho vụ nổ). */
    private static void ringBillboard(Glow g, Vec3d c, double radius, int seg, double width, double alpha, float[] col) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Vec3d cam = mc.gameRenderer.getCamera().getPos();
        Vec3d dir = cam.subtract(c);
        if (dir.lengthSquared() < 1e-6) return;
        dir = dir.normalize();
        ringFacingPlain(g, c, dir, radius, seg, width, alpha, col);
    }

    private static void ringFacingPlain(Glow g, Vec3d c, Vec3d dir, double radius, int seg,
                                        double width, double alpha, float[] col) {
        if (alpha <= 0.003) return;
        Vec3d up = new Vec3d(0, 1, 0);
        Vec3d u = dir.crossProduct(up);
        if (u.lengthSquared() < 1e-6) u = new Vec3d(1, 0, 0);
        u = u.normalize();
        Vec3d v = dir.crossProduct(u).normalize();
        int n = seg + 1;
        Vec3d[] p = new Vec3d[n];
        double[] w = new double[n];
        double[] a = new double[n];
        for (int i = 0; i < n; i++) {
            double phi = Math.PI * 2.0 * i / seg;
            p[i] = c.add(u.multiply(Math.cos(phi) * radius)).add(v.multiply(Math.sin(phi) * radius));
            w[i] = width;
            a[i] = alpha;
        }
        g.glowRibbon(p, n, w, a, col, true);
    }

    private static void line(Glow g, double x1, double y1, double z1, double x2, double y2, double z2,
                             double width, double alpha, float[] col) {
        Vec3d[] p = {new Vec3d(x1, y1, z1), new Vec3d(x2, y2, z2)};
        g.glowRibbon(p, 2, new double[]{width, width}, new double[]{alpha, alpha}, col, false);
    }

    /** Ngôi sao {points/step}: nối đỉnh i với đỉnh i+step (6/2 = hai tam giác, 5/2 = ngũ giác sao). */
    private static void star(Glow g, double cx, double y, double cz, double radius, int points, int step,
                             double rot, double width, double alpha, float[] col) {
        for (int i = 0; i < points; i++) {
            double a1 = rot + Math.PI * 2.0 * i / points;
            double a2 = rot + Math.PI * 2.0 * ((i + step) % points) / points;
            line(g, cx + Math.cos(a1) * radius, y, cz + Math.sin(a1) * radius,
                    cx + Math.cos(a2) * radius, y, cz + Math.sin(a2) * radius, width, alpha, col);
        }
    }

    /** Độ cao mặt đất tại (x, z); nếu quá chênh lệch (núi dốc, tán cây, chunk chưa tải) thì dùng refY. */
    private static double groundY(ClientWorld world, double x, double z, double refY) {
        int top = world.getTopY(Heightmap.Type.MOTION_BLOCKING, MathHelper.floor(x), MathHelper.floor(z));
        double dy = top - refY;
        if (dy > 6.0 || dy < -8.0) return refY;
        return top;
    }

    private static double frac(double x) {
        return x - Math.floor(x);
    }

    private static double smooth(double x) {
        double c = Math.max(0.0, Math.min(1.0, x));
        return c * c * (3.0 - 2.0 * c);
    }

    private Render3DEffects() {}
}
