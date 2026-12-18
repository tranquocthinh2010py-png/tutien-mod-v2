package com.tutien;

import net.minecraft.util.Identifier;

public final class ModPackets {
    // Client -> Server
    public static final Identifier DON_QUANG_C2S = new Identifier("tutien", "don_quang");
    public static final Identifier TOGGLE_MEDITATE_C2S = new Identifier("tutien", "toggle_meditate");
    public static final Identifier THAN_THUC_C2S = new Identifier("tutien", "than_thuc");

    // Server -> Client
    public static final Identifier SYNC_STATE_S2C = new Identifier("tutien", "sync_state");
    public static final Identifier SENSE_PULSE_S2C = new Identifier("tutien", "sense_pulse");
    public static final Identifier DASH_START_S2C = new Identifier("tutien", "dash_start");
    public static final Identifier DASH_END_S2C = new Identifier("tutien", "dash_end");

    private ModPackets() {}
}
