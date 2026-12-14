package com.musicdiscs.network;

import com.musicdiscs.MusicDiscs;
import com.musicdiscs.client.audio.AudioEngine;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record PortableStopPayload(int entityId) implements CustomPacketPayload {

    public static final Type<PortableStopPayload> TYPE = new Type<>(MusicDiscs.id("portable_stop"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PortableStopPayload> STREAM_CODEC =
            StreamCodec.of((buf, payload) -> buf.writeVarInt(payload.entityId),
                    buf -> new PortableStopPayload(buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PortableStopPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> AudioEngine.stopPortable(payload.entityId));
    }
}
