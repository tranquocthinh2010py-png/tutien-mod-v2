package com.tutien.client;

import net.minecraft.util.math.Vec3d;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Trạng thái phía client (chỉ dùng để vẽ hiệu ứng). */
public final class ClientState {
    /** Những người chơi đang thiền (server gửi xuống). */
    public static final Set<UUID> MEDITATING = new HashSet<>();
    /** Độ đậm của trận pháp theo từng người (0..1) để mờ dần vào / ra. */
    public static final Map<UUID, Float> INTENSITY = new HashMap<>();
    public static final List<Pulse> PULSES = new ArrayList<>();
    public static final Map<Integer, Dash> DASHES = new HashMap<>();

    public static int theme = 0;
    public static int localMeditateTicks = 0;
    public static boolean localDashActive = false;

    public static void reset() {
        MEDITATING.clear();
        INTENSITY.clear();
        PULSES.clear();
        DASHES.clear();
        localMeditateTicks = 0;
        localDashActive = false;
    }

    /** Một lần quét Thần Thức. */
    public static final class Pulse {
        public final Vec3d origin;
        public final long startMs;
        public final double maxRadius;

        public Pulse(Vec3d origin, double maxRadius) {
            this.origin = origin;
            this.maxRadius = maxRadius;
            this.startMs = System.currentTimeMillis();
        }
    }

    /** Một lần Độn Quang (của bản thân hoặc người khác). */
    public static final class Dash {
        public final int entityId;
        public final long startMs = System.currentTimeMillis();
        public long endMs = 0L;
        public Vec3d startPos = null;
        public Vec3d lastPos = null;
        public Vec3d dir = new Vec3d(0, 0, 1);
        public final ArrayDeque<Vec3d> history = new ArrayDeque<>();

        public Dash(int entityId) {
            this.entityId = entityId;
        }

        public boolean active() {
            return endMs == 0L;
        }
    }

    private ClientState() {}
}
