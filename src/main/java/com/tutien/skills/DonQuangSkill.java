package com.tutien.skills;

import com.tutien.ModPackets;
import com.tutien.QiData;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

import java.util.UUID;

/**
 * Độn Quang (phím R): hoá thành chùm sáng bay thẳng theo hướng nhìn trong ~3.5 giây.
 * Bấm R lần nữa để dừng sớm.
 */
public final class DonQuangSkill {
    public static final int COST = 10;
    public static final int DURATION_TICKS = 70;   // phải < 80 tick để server không kick vì "flying"
    public static final double SPEED = 1.5;        // block / tick

    public static void trigger(ServerPlayerEntity player) {
        UUID id = player.getUuid();

        if (QiData.getDashTicks(id) > 0) {
            stop(player);
            return;
        }

        int qi = QiData.getQi(id);
        if (qi < COST) {
            player.sendMessage(Text.literal("§cKhông đủ Linh Khí! (Cần " + COST + ")"), true);
            return;
        }
        QiData.addQi(id, -COST);
        QiData.setMeditating(id, false);
        QiData.setDashTicks(id, DURATION_TICKS);
        player.setNoGravity(true);
        player.fallDistance = 0f;

        ServerWorld world = player.getServerWorld();
        world.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_ENDER_DRAGON_FLAP,
                SoundCategory.PLAYERS, 1.2f, 1.6f);
        world.playSound(null, player.getBlockPos(), SoundEvents.BLOCK_BEACON_POWER_SELECT,
                SoundCategory.PLAYERS, 1.0f, 1.8f);
        player.sendMessage(Text.literal("§bĐộn Quang! §7Linh khí: §e" + QiData.getQi(id)), true);

        sendToNearby(player, ModPackets.DASH_START_S2C);
    }

    public static void tick(ServerPlayerEntity player) {
        UUID id = player.getUuid();
        int left = QiData.getDashTicks(id);
        if (left <= 0) return;

        Vec3d look = player.getRotationVector().normalize();
        player.setVelocity(look.multiply(SPEED));
        player.velocityModified = true;
        player.fallDistance = 0f;

        QiData.setDashTicks(id, left - 1);
        if (left - 1 <= 0) {
            stop(player);
        }
    }

    private static void stop(ServerPlayerEntity player) {
        QiData.setDashTicks(player.getUuid(), 0);
        player.setNoGravity(false);
        player.setVelocity(player.getVelocity().multiply(0.15));
        player.velocityModified = true;
        player.fallDistance = 0f;

        player.getServerWorld().playSound(null, player.getBlockPos(), SoundEvents.ENTITY_GENERIC_EXPLODE,
                SoundCategory.PLAYERS, 0.35f, 2.0f);
        sendToNearby(player, ModPackets.DASH_END_S2C);
    }

    private static void sendToNearby(ServerPlayerEntity player, net.minecraft.util.Identifier channel) {
        for (ServerPlayerEntity other : player.getServerWorld().getPlayers()) {
            if (other.squaredDistanceTo(player) > 128.0 * 128.0) continue;
            PacketByteBuf out = PacketByteBufs.create();
            out.writeInt(player.getId());
            ServerPlayNetworking.send(other, channel, out);
        }
    }

    private DonQuangSkill() {}
}
