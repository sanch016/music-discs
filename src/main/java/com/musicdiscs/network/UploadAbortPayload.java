package com.musicdiscs.network;

import com.musicdiscs.MusicDiscs;
import com.musicdiscs.server.UploadManager;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record UploadAbortPayload(String hash) implements CustomPacketPayload {

    public static final Type<UploadAbortPayload> TYPE = new Type<>(MusicDiscs.id("upload_abort"));

    public static final StreamCodec<RegistryFriendlyByteBuf, UploadAbortPayload> STREAM_CODEC =
            StreamCodec.of((buf, payload) -> buf.writeUtf(payload.hash),
                    buf -> new UploadAbortPayload(buf.readUtf()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(UploadAbortPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                UploadManager.abort(player, payload.hash);
            }
        });
    }
}
