package com.musicdiscs.network;

import com.musicdiscs.MusicDiscs;
import com.musicdiscs.client.audio.AudioEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record StopPayload(BlockPos pos) implements CustomPacketPayload {

    public static final Type<StopPayload> TYPE = new Type<>(MusicDiscs.id("stop"));

    public static final StreamCodec<RegistryFriendlyByteBuf, StopPayload> STREAM_CODEC =
            StreamCodec.of((buf, payload) -> buf.writeBlockPos(payload.pos),
                    buf -> new StopPayload(buf.readBlockPos()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(StopPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> AudioEngine.stop(payload.pos));
    }
}
