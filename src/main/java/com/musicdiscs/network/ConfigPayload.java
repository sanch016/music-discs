package com.musicdiscs.network;

import com.musicdiscs.MusicDiscs;
import com.musicdiscs.client.ClientConfig;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ConfigPayload(int maxFileMb, int maxDurationMinutes, boolean onlyOps, int playRadius)
        implements CustomPacketPayload {

    public static final Type<ConfigPayload> TYPE = new Type<>(MusicDiscs.id("config"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ConfigPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, payload) -> {
                        buf.writeVarInt(payload.maxFileMb);
                        buf.writeVarInt(payload.maxDurationMinutes);
                        buf.writeBoolean(payload.onlyOps);
                        buf.writeVarInt(payload.playRadius);
                    },
                    buf -> new ConfigPayload(buf.readVarInt(), buf.readVarInt(), buf.readBoolean(),
                            buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ConfigPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            ClientConfig.maxFileMb = payload.maxFileMb;
            ClientConfig.maxDurationMinutes = payload.maxDurationMinutes;
            ClientConfig.onlyOps = payload.onlyOps;
            ClientConfig.playRadius = payload.playRadius;
        });
    }
}
