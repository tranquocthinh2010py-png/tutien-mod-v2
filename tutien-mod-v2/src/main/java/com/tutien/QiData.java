package com.tutien;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class QiData {
    private static final Map<UUID, Integer> QI_MAP = new ConcurrentHashMap<>();
    private static final Map<UUID, Boolean> MEDITATE_MAP = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> SENSE_COOLDOWN = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> DASH_TICKS = new ConcurrentHashMap<>();

    public static int getQi(UUID uuid) {
        return QI_MAP.getOrDefault(uuid, 100);
    }

    public static void addQi(UUID uuid, int amount) {
        QI_MAP.put(uuid, Math.max(0, getQi(uuid) + amount));
    }

    public static boolean isMeditating(UUID uuid) {
        return MEDITATE_MAP.getOrDefault(uuid, false);
    }

    public static void setMeditating(UUID uuid, boolean value) {
        MEDITATE_MAP.put(uuid, value);
    }

    public static int getSenseCooldown(UUID uuid) {
        return SENSE_COOLDOWN.getOrDefault(uuid, 0);
    }

    public static void setSenseCooldown(UUID uuid, int ticks) {
        SENSE_COOLDOWN.put(uuid, Math.max(0, ticks));
    }

    public static int getDashTicks(UUID uuid) {
        return DASH_TICKS.getOrDefault(uuid, 0);
    }

    public static void setDashTicks(UUID uuid, int ticks) {
        DASH_TICKS.put(uuid, Math.max(0, ticks));
    }

    public static void clear(UUID uuid) {
        MEDITATE_MAP.remove(uuid);
        SENSE_COOLDOWN.remove(uuid);
        DASH_TICKS.remove(uuid);
    }

    private QiData() {}
}
