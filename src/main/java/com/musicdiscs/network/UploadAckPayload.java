package com.musicdiscs.network;

import com.musicdiscs.MusicDiscs;
import com.musicdiscs.client.UploadClient;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record UploadAckPayload(long received, long total) implements CustomPacketPayload {

    public static final Type<UploadAckPayload> TYPE = new Type<>(MusicDiscs.id("upload_ack"));

    public static final StreamCodec<RegistryFriendlyByteBuf, UploadAckPayload> STREAM_CODEC =
            StreamCodec.of((buf, payload) -> {
                buf.writeLong(payload.received);
                buf.writeLong(payload.total);
            }, buf -> new UploadAckPayload(buf.readLong(), buf.readLong()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(UploadAckPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> UploadClient.onAck(payload.received, payload.total));
    }
}
