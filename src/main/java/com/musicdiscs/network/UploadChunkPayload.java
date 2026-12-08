package com.musicdiscs.network;

import com.musicdiscs.MusicDiscs;
import com.musicdiscs.server.UploadManager;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record UploadChunkPayload(String hash, int offset, byte[] data) implements CustomPacketPayload {

    public static final Type<UploadChunkPayload> TYPE = new Type<>(MusicDiscs.id("upload_chunk"));

    public static final StreamCodec<RegistryFriendlyByteBuf, UploadChunkPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, payload) -> {
                        buf.writeUtf(payload.hash);
                        buf.writeInt(payload.offset);
                        buf.writeByteArray(payload.data);
                    },
                    buf -> new UploadChunkPayload(buf.readUtf(), buf.readInt(), buf.readByteArray()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(UploadChunkPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                UploadManager.chunk(player, payload);
            }
        });
    }
}
