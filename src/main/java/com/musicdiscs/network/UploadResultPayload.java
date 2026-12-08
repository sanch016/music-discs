package com.musicdiscs.network;

import com.musicdiscs.MusicDiscs;
import com.musicdiscs.client.UploadClient;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record UploadResultPayload(boolean success, String message) implements CustomPacketPayload {

    public static final Type<UploadResultPayload> TYPE = new Type<>(MusicDiscs.id("upload_result"));

    public static final StreamCodec<RegistryFriendlyByteBuf, UploadResultPayload> STREAM_CODEC =
            StreamCodec.of((buf, payload) -> {
                buf.writeBoolean(payload.success);
                buf.writeUtf(payload.message);
            }, buf -> new UploadResultPayload(buf.readBoolean(), buf.readUtf()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(UploadResultPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> UploadClient.onResult(payload.success, payload.message));
    }
}
