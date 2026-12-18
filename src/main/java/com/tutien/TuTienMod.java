package com.tutien;

import com.tutien.skills.DonQuangSkill;
import com.tutien.skills.LinhKhiSkill;
import com.tutien.skills.ThanThucSkill;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

public class TuTienMod implements ModInitializer {
    private int serverTick = 0;

    @Override
    public void onInitialize() {
        ServerPlayNetworking.registerGlobalReceiver(ModPackets.DON_QUANG_C2S, (server, player, handler, buf, responseSender) ->
                server.execute(() -> {
                    DonQuangSkill.trigger(player);
                    broadcastState(server, player);
                }));

        ServerPlayNetworking.registerGlobalReceiver(ModPackets.TOGGLE_MEDITATE_C2S, (server, player, handler, buf, responseSender) ->
                server.execute(() -> {
                    if (QiData.getDashTicks(player.getUuid()) > 0) return;
                    boolean next = !QiData.isMeditating(player.getUuid());
                    QiData.setMeditating(player.getUuid(), next);
                    broadcastState(server, player);
                }));

        ServerPlayNetworking.registerGlobalReceiver(ModPackets.THAN_THUC_C2S, (server, player, handler, buf, responseSender) ->
                server.execute(() -> ThanThucSkill.trigger(player)));

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            serverTick++;
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                int cd = QiData.getSenseCooldown(player.getUuid());
                if (cd > 0) QiData.setSenseCooldown(player.getUuid(), cd - 1);
                DonQuangSkill.tick(player);
                LinhKhiSkill.tick(player, serverTick);
            }
        });

        // Người mới vào server: gửi cho họ trạng thái thiền của những người đang thiền
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity joined = handler.player;
            for (ServerPlayerEntity other : server.getPlayerManager().getPlayerList()) {
                if (QiData.isMeditating(other.getUuid()) || other == joined) {
                    ServerPlayNetworking.send(joined, ModPackets.SYNC_STATE_S2C, stateBuf(other));
                }
            }
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            ServerPlayerEntity left = handler.player;
            QiData.setMeditating(left.getUuid(), false);
            broadcastState(server, left);
            QiData.clear(left.getUuid());
        });
    }

    private static PacketByteBuf stateBuf(ServerPlayerEntity subject) {
        PacketByteBuf out = PacketByteBufs.create();
        out.writeUuid(subject.getUuid());
        out.writeBoolean(QiData.isMeditating(subject.getUuid()));
        out.writeInt(QiData.getQi(subject.getUuid()));
        return out;
    }

    /** Gửi trạng thái thiền / linh khí của `subject` cho tất cả người chơi (để ai cũng thấy trận pháp). */
    public static void broadcastState(MinecraftServer server, ServerPlayerEntity subject) {
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            ServerPlayNetworking.send(p, ModPackets.SYNC_STATE_S2C, stateBuf(subject));
        }
    }
}
