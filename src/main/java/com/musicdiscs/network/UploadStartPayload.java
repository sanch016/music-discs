package com.musicdiscs.network;

import com.musicdiscs.MusicDiscs;
import com.musicdiscs.server.UploadManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record UploadStartPayload(BlockPos pos, String hash, String format, String title, String artist,
                                 long size, long durationMs, int color, int[] palette)
        implements CustomPacketPayload {

    public static final Type<UploadStartPayload> TYPE = new Type<>(MusicDiscs.id("upload_start"));

    public static final StreamCodec<RegistryFriendlyByteBuf, UploadStartPayload> STREAM_CODEC =
            StreamCodec.of(UploadStartPayload::write, UploadStartPayload::read);

    private static void write(RegistryFriendlyByteBuf buf, UploadStartPayload payload) {
        buf.writeBlockPos(payload.pos);
        buf.writeUtf(payload.hash);
        buf.writeUtf(payload.format);
        buf.writeUtf(payload.title);
        buf.writeUtf(payload.artist);
        buf.writeLong(payload.size);
        buf.writeLong(payload.durationMs);
        buf.writeInt(payload.color);
        int length = Math.min(64, payload.palette == null ? 0 : payload.palette.length);
        buf.writeVarInt(length);
        for (int i = 0; i < length; i++) {
            buf.writeInt(payload.palette[i]);
        }
    }

    private static UploadStartPayload read(RegistryFriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        String hash = buf.readUtf();
        String format = buf.readUtf();
        String title = buf.readUtf();
        String artist = buf.readUtf();
        long size = buf.readLong();
        long durationMs = buf.readLong();
        int color = buf.readInt();
        int length = Math.min(64, buf.readVarInt());
        int[] palette = new int[length];
        for (int i = 0; i < length; i++) {
            palette[i] = buf.readInt();
        }
        return new UploadStartPayload(pos, hash, format, title, artist, size, durationMs, color, palette);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(UploadStartPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                UploadManager.start(player, payload);
            }
        });
    }
}
