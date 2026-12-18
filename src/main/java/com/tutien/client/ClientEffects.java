package com.tutien.client;

import com.tutien.ModPackets;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.Vec3d;

import java.util.UUID;

/** Logic chạy mỗi tick phía client: hạt, lịch sử vệt bay, tự thoát thiền khi di chuyển. */
public final class ClientEffects {
    public static void tick(MinecraftClient client) {
        ClientWorld world = client.world;
        ClientPlayerEntity self = client.player;
        if (world == null || self == null || client.isPaused()) return;

        UUID me = self.getUuid();

        // Tự thoát thiền khi bấm di chuyển / nhảy
        if (ClientState.MEDITATING.contains(me)) {
            ClientState.localMeditateTicks++;
            boolean moving = client.options.forwardKey.isPressed()
                    || client.options.backKey.isPressed()
                    || client.options.leftKey.isPressed()
                    || client.options.rightKey.isPressed()
                    || client.options.jumpKey.isPressed();
            if (moving && ClientState.localMeditateTicks > 10) {
                ClientPlayNetworking.send(ModPackets.TOGGLE_MEDITATE_C2S, PacketByteBufs.empty());
                ClientState.localMeditateTicks = -100;
            }
        } else {
            ClientState.localMeditateTicks = 0;
        }

        // Hạt linh khí quanh người đang thiền
        for (UUID id : ClientState.MEDITATING) {
            PlayerEntity p = world.getPlayerByUuid(id);
            if (p == null || p.squaredDistanceTo(self) > 48.0 * 48.0) continue;
            for (int i = 0; i < 3; i++) {
                double ang = world.random.nextDouble() * Math.PI * 2.0;
                double rad = 3.0 + world.random.nextDouble() * 5.0;
                double x = p.getX() + Math.cos(ang) * rad;
                double z = p.getZ() + Math.sin(ang) * rad;
                double y = p.getY() + 0.1 + world.random.nextDouble() * 2.5;
                Vec3d dir = new Vec3d(p.getX() - x, p.getY() + 1.0 - y, p.getZ() - z).normalize().multiply(0.18);
                world.addParticle(ParticleTypes.END_ROD, x, y, z, dir.x, dir.y + 0.01, dir.z);
            }
            // đốm sáng bay lên từ trận pháp
            world.addParticle(ParticleTypes.END_ROD,
                    p.getX() + (world.random.nextDouble() - 0.5) * 3.0, p.getY() + 0.1,
                    p.getZ() + (world.random.nextDouble() - 0.5) * 3.0, 0.0, 0.05, 0.0);
        }

        // Độn Quang: ghi lại lịch sử vị trí để vẽ vệt sáng
        ClientState.localDashActive = false;
        for (ClientState.Dash d : ClientState.DASHES.values()) {
            if (d.active() && d.entityId == self.getId()) ClientState.localDashActive = true;

            Entity e = world.getEntityById(d.entityId);
            if (e == null) continue;
            Vec3d p = e.getPos().add(0, 0.9, 0);
            if (d.startPos == null) d.startPos = e.getPos();

            if (d.active()) {
                if (d.lastPos != null) {
                    Vec3d mv = p.subtract(d.lastPos);
                    if (mv.lengthSquared() > 1.0e-4) d.dir = mv.normalize();
                }
                d.history.addLast(p);
                while (d.history.size() > 34) d.history.removeFirst();

                // vệt sáng tốc độ quanh người bay
                for (int i = 0; i < 3; i++) {
                    double ox = (world.random.nextDouble() - 0.5) * 6.0;
                    double oy = (world.random.nextDouble() - 0.5) * 4.0;
                    double oz = (world.random.nextDouble() - 0.5) * 6.0;
                    world.addParticle(ParticleTypes.END_ROD, p.x + ox, p.y + oy, p.z + oz,
                            -d.dir.x * 0.6, -d.dir.y * 0.6, -d.dir.z * 0.6);
                }
                d.lastPos = p;
            }
        }
    }

    private ClientEffects() {}
}
