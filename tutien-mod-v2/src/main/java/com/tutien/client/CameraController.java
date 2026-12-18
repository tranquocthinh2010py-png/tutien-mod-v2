package com.tutien.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Camera điện ảnh giống video:
 *  mode 1/3 = tắt (camera thường)
 *  mode 2/3 = quỹ đạo quanh người khi thiền, camera đuổi theo sau lưng khi Độn Quang
 *  mode 3/3 = như 2/3, và khi Thần Thức thì camera bay lên trời nhìn thẳng xuống
 */
public final class CameraController {
    public static int mode = 3;
    private static final String[] MODE_NAMES = {"Tắt", "Quỹ đạo", "Từ trên trời"};
    private static final long SKY_MS = 5200L;
    private static final double SKY_HEIGHT = 22.0;
    private static final double ORBIT_DIST = 6.5;

    private static long skyStartMs = 0L;
    private static boolean forced = false;
    private static Perspective saved = Perspective.FIRST_PERSON;
    private static double smoothW = 0.0;
    private static int lastType = 0;     // 1 = quỹ đạo, 2 = trên trời
    private static long lastNs = 0L;

    public static void cycle(MinecraftClient c) {
        mode = mode % 3 + 1;
        if (c.player != null) {
            c.player.sendMessage(Text.literal("§bCamera Thần Thức: §f" + MODE_NAMES[mode - 1] + " §7(" + mode + "/3)"), true);
        }
    }

    public static void startSky() {
        if (mode >= 3) skyStartMs = System.currentTimeMillis();
    }

    public static void reset(MinecraftClient c) {
        if (forced && c.options != null) {
            c.options.setPerspective(saved);
        }
        forced = false;
        skyStartMs = 0L;
        smoothW = 0.0;
        lastType = 0;
    }

    private static boolean skyActive(long now) {
        return mode >= 3 && skyStartMs != 0L && now - skyStartMs < SKY_MS;
    }

    private static boolean orbitActive(MinecraftClient c) {
        return mode >= 2 && c.player != null && ClientState.MEDITATING.contains(c.player.getUuid());
    }

    private static boolean chaseActive() {
        return mode >= 2 && ClientState.localDashActive;
    }

    /** Mỗi tick: bật góc nhìn thứ ba khi cần để thấy nhân vật, trả lại khi xong. */
    public static void tick(MinecraftClient c) {
        if (c.player == null) return;
        long now = System.currentTimeMillis();
        boolean want = orbitActive(c) || skyActive(now) || chaseActive();
        if (want && !forced) {
            Perspective cur = c.options.getPerspective();
            if (cur.isFirstPerson()) {
                saved = cur;
                c.options.setPerspective(Perspective.THIRD_PERSON_BACK);
                forced = true;
            }
        } else if (!want && forced) {
            c.options.setPerspective(saved);
            forced = false;
        }
    }

    /**
     * Được CameraMixin gọi mỗi khung hình. Trả về {x, y, z, yaw, pitch} nếu cần ghi đè camera, ngược lại null.
     */
    public static double[] compute(float td, Vec3d vanillaPos, float vanillaYaw, float vanillaPitch) {
        MinecraftClient c = MinecraftClient.getInstance();
        if (c.player == null) return null;

        long now = System.currentTimeMillis();
        long nowNs = System.nanoTime();
        double dt = lastNs == 0L ? 0.016 : Math.min(0.1, (nowNs - lastNs) / 1.0e9);
        lastNs = nowNs;

        int type = 0;
        if (skyActive(now)) type = 2;
        else if (orbitActive(c)) type = 1;

        double target = type != 0 ? 1.0 : 0.0;
        if (type != 0) lastType = type;
        smoothW += (target - smoothW) * Math.min(1.0, dt * 3.2);
        if (type == 0 && smoothW < 0.004) {
            smoothW = 0.0;
            return null;
        }
        double w = smoothW * smoothW * (3.0 - 2.0 * smoothW);

        Vec3d pp = c.player.getLerpedPos(td);
        Vec3d center = pp.add(0, 1.0, 0);
        double x, y, z;
        float yaw, pitch;

        if (lastType == 2) {
            x = center.x;
            y = center.y + SKY_HEIGHT;
            z = center.z;
            yaw = c.player.getYaw();
            pitch = 89.0f;
        } else {
            double phi = (now / 1000.0) * 0.40;
            x = center.x + Math.cos(phi) * ORBIT_DIST;
            y = center.y + 1.6;
            z = center.z + Math.sin(phi) * ORBIT_DIST;
            double dx = center.x - x, dy = center.y - y, dz = center.z - z;
            double hl = Math.sqrt(dx * dx + dz * dz);
            yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
            pitch = (float) Math.toDegrees(Math.atan2(-dy, hl));
        }

        double ox = MathHelper.lerp(w, vanillaPos.x, x);
        double oy = MathHelper.lerp(w, vanillaPos.y, y);
        double oz = MathHelper.lerp(w, vanillaPos.z, z);
        float oyaw = MathHelper.lerpAngleDegrees((float) w, vanillaYaw, yaw);
        float opitch = MathHelper.lerp((float) w, vanillaPitch, pitch);
        return new double[]{ox, oy, oz, oyaw, opitch};
    }

    private CameraController() {}
}
