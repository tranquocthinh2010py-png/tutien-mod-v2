package com.tutien.skills;

import com.tutien.QiData;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

/**
 * Thiền hấp thụ linh khí (phím V). Toàn bộ hiệu ứng hình ảnh (trận pháp, tia sáng xoáy, hạt)
 * được vẽ phía client; server chỉ lo cộng linh khí và giữ người chơi lơ lửng nhẹ.
 */
public final class LinhKhiSkill {
    public static void tick(ServerPlayerEntity player, int serverTick) {
        if (!QiData.isMeditating(player.getUuid())) {
            return;
        }

        if (!player.isOnGround() && player.getVelocity().y < 0) {
            player.setVelocity(player.getVelocity().x * 0.5, 0.02, player.getVelocity().z * 0.5);
            player.velocityModified = true;
        }
        player.fallDistance = 0f;

        if (serverTick % 20 == 0) {
            QiData.addQi(player.getUuid(), 10);
            player.sendMessage(Text.literal("§aHấp Thụ Linh Khí... §7Linh khí: §e" + QiData.getQi(player.getUuid())), true);
        }
    }

    private LinhKhiSkill() {}
}
