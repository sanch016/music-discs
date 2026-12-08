package com.musicdiscs.network;

import com.musicdiscs.MusicDiscs;
import com.musicdiscs.client.DownloadManager;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record DiscChunkPayload(String hash, String format, long total, int offset, byte[] data)
        implements CustomPacketPayload {

    public static final Type<DiscChunkPayload> TYPE = new Type<>(MusicDiscs.id("disc_chunk"));

    public static final StreamCodec<RegistryFriendlyByteBuf, DiscChunkPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, payload) -> {
                        buf.writeUtf(payload.hash);
                        buf.writeUtf(payload.format);
                        buf.writeLong(payload.total);
                        buf.writeInt(payload.offset);
                        buf.writeByteArray(payload.data);
                    },
                    buf -> new DiscChunkPayload(buf.readUtf(), buf.readUtf(), buf.readLong(), buf.readInt(),
                            buf.readByteArray()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(DiscChunkPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> DownloadManager.onChunk(payload));
    }
}
