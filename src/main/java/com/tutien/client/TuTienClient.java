package com.tutien.client;

import com.tutien.ModPackets;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

import java.util.UUID;

public class TuTienClient implements ClientModInitializer {
    private static KeyBinding keyDonQuang;
    private static KeyBinding keyLinhKhi;
    private static KeyBinding keyThanThuc;
    private static KeyBinding keyTheme;
    private static KeyBinding keyCamera;

    @Override
    public void onInitializeClient() {
        keyDonQuang = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.tutien.don_quang", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, "category.tutien.skills"));
        keyLinhKhi = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.tutien.linh_khi", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_V, "category.tutien.skills"));
        keyThanThuc = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.tutien.than_thuc", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, "category.tutien.skills"));
        keyTheme = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.tutien.theme", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_B, "category.tutien.skills"));
        keyCamera = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.tutien.camera", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_X, "category.tutien.skills"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.world == null) {
                ClientState.reset();
                CameraController.reset(client);
                return;
            }
            while (keyDonQuang.wasPressed()) {
                ClientPlayNetworking.send(ModPackets.DON_QUANG_C2S, PacketByteBufs.empty());
            }
            while (keyLinhKhi.wasPressed()) {
                ClientPlayNetworking.send(ModPackets.TOGGLE_MEDITATE_C2S, PacketByteBufs.empty());
            }
            while (keyThanThuc.wasPressed()) {
                ClientPlayNetworking.send(ModPackets.THAN_THUC_C2S, PacketByteBufs.empty());
            }
            while (keyTheme.wasPressed()) {
                ClientState.theme = (ClientState.theme + 1) % Render3DEffects.PALETTES.length;
                client.player.sendMessage(Text.literal("§bMàu linh khí: §f"
                        + Render3DEffects.THEME_NAMES[ClientState.theme]), true);
            }
            while (keyCamera.wasPressed()) {
                CameraController.cycle(client);
            }
            ClientEffects.tick(client);
            CameraController.tick(client);
        });

        // Trạng thái thiền của mọi người chơi (để ai cũng thấy trận pháp)
        ClientPlayNetworking.registerGlobalReceiver(ModPackets.SYNC_STATE_S2C, (client, handler, buf, responseSender) -> {
            UUID id = buf.readUuid();
            boolean meditating = buf.readBoolean();
            buf.readInt(); // qi
            client.execute(() -> {
                if (meditating) {
                    ClientState.MEDITATING.add(id);
                    if (client.player != null && id.equals(client.player.getUuid())) {
                        ClientState.localMeditateTicks = 0;
                    }
                } else {
                    ClientState.MEDITATING.remove(id);
                }
            });
        });

        ClientPlayNetworking.registerGlobalReceiver(ModPackets.SENSE_PULSE_S2C, (client, handler, buf, responseSender) -> {
            double x = buf.readDouble();
            double y = buf.readDouble();
            double z = buf.readDouble();
            double maxR = buf.readDouble();
            client.execute(() -> {
                ClientState.PULSES.add(new ClientState.Pulse(new Vec3d(x, y, z), maxR));
                CameraController.startSky();
            });
        });

        ClientPlayNetworking.registerGlobalReceiver(ModPackets.DASH_START_S2C, (client, handler, buf, responseSender) -> {
            int entityId = buf.readInt();
            client.execute(() -> ClientState.DASHES.put(entityId, new ClientState.Dash(entityId)));
        });

        ClientPlayNetworking.registerGlobalReceiver(ModPackets.DASH_END_S2C, (client, handler, buf, responseSender) -> {
            int entityId = buf.readInt();
            client.execute(() -> {
                ClientState.Dash d = ClientState.DASHES.get(entityId);
                if (d != null && d.active()) d.endMs = System.currentTimeMillis();
            });
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientState.reset());

        WorldRenderEvents.AFTER_TRANSLUCENT.register(Render3DEffects::render);
    }
}
