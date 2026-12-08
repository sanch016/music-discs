package com.musicdiscs.network;

import com.musicdiscs.MusicDiscs;
import com.musicdiscs.server.ServerDownloadManager;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record RequestDiscPayload(String hash) implements CustomPacketPayload {

    public static final Type<RequestDiscPayload> TYPE = new Type<>(MusicDiscs.id("request_disc"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RequestDiscPayload> STREAM_CODEC =
            StreamCodec.of((buf, payload) -> buf.writeUtf(payload.hash),
                    buf -> new RequestDiscPayload(buf.readUtf()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RequestDiscPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                ServerDownloadManager.request(player, payload.hash);
            }
        });
    }
}
