package com.musicdiscs.network;

import com.musicdiscs.MusicDiscs;
import com.musicdiscs.client.audio.AudioEngine;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record PortablePlayPayload(int entityId, String id, String format, long durationMs, long elapsedMs,
                                  int volume) implements CustomPacketPayload {

    public static final Type<PortablePlayPayload> TYPE = new Type<>(MusicDiscs.id("portable_play"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PortablePlayPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, payload) -> {
                        buf.writeVarInt(payload.entityId);
                        buf.writeUtf(payload.id);
                        buf.writeUtf(payload.format);
                        buf.writeLong(payload.durationMs);
                        buf.writeLong(payload.elapsedMs);
                        buf.writeVarInt(payload.volume);
                    },
                    buf -> new PortablePlayPayload(buf.readVarInt(), buf.readUtf(), buf.readUtf(),
                            buf.readLong(), buf.readLong(), buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PortablePlayPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> AudioEngine.playPortable(payload.entityId, payload.id,
                payload.format, payload.durationMs, payload.elapsedMs, payload.volume / 100.0F));
    }
}
