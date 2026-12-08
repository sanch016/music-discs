package com.musicdiscs.network;

import com.musicdiscs.MusicDiscs;
import com.musicdiscs.client.audio.AudioEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record PlayPayload(BlockPos pos, String id, String format, long durationMs, long elapsedMs)
        implements CustomPacketPayload {

    public static final Type<PlayPayload> TYPE = new Type<>(MusicDiscs.id("play"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PlayPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, payload) -> {
                        buf.writeBlockPos(payload.pos);
                        buf.writeUtf(payload.id);
                        buf.writeUtf(payload.format);
                        buf.writeLong(payload.durationMs);
                        buf.writeLong(payload.elapsedMs);
                    },
                    buf -> new PlayPayload(buf.readBlockPos(), buf.readUtf(), buf.readUtf(),
                            buf.readLong(), buf.readLong()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PlayPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> AudioEngine.play(payload.pos, payload.id, payload.format,
                payload.durationMs, payload.elapsedMs));
    }
}
