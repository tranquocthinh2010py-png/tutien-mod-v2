package com.tutien.skills;

import com.tutien.ModPackets;
import com.tutien.QiData;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.Box;

/**
 * Thần Thức (phím G): quét 64 block, đếm sinh vật / dân làng / quái vật,
 * cho chúng phát sáng và gửi gói tin để client vẽ xoáy sóng lan ra chân trời.
 */
public final class ThanThucSkill {
    public static final double RADIUS = 64.0;
    private static final int COOLDOWN_TICKS = 140;

    public static void trigger(ServerPlayerEntity player) {
        if (QiData.getSenseCooldown(player.getUuid()) > 0) {
            player.sendMessage(Text.literal("§eThần Thức đang hồi chiêu..."), true);
            return;
        }
        QiData.setSenseCooldown(player.getUuid(), COOLDOWN_TICKS);

        ServerWorld world = player.getServerWorld();
        Box area = player.getBoundingBox().expand(RADIUS);
        int total = 0, villagers = 0, monsters = 0;
        for (LivingEntity entity : world.getEntitiesByClass(LivingEntity.class, area,
                e -> e != player && e.squaredDistanceTo(player) <= RADIUS * RADIUS)) {
            entity.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 160, 0, true, false));
            total++;
            if (entity instanceof VillagerEntity) villagers++;
            if (entity instanceof Monster) monsters++;
        }

        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeDouble(player.getX());
        buf.writeDouble(player.getY() + 0.1);
        buf.writeDouble(player.getZ());
        buf.writeDouble(RADIUS);
        ServerPlayNetworking.send(player, ModPackets.SENSE_PULSE_S2C, buf);

        world.playSound(null, player.getBlockPos(), SoundEvents.BLOCK_BEACON_ACTIVATE,
                SoundCategory.PLAYERS, 1.0f, 1.4f);
        player.sendMessage(Text.literal("§aThần Thức (§e" + (int) RADIUS + " §ablock): §f" + total
                + " sinh vật, " + villagers + " dân làng, " + monsters + " quái vật"), true);
    }

    private ThanThucSkill() {}
}
