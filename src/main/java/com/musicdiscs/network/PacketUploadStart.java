package com.musicdiscs.network;

import com.musicdiscs.common.UploadManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class PacketUploadStart implements IMessage {

    public BlockPos pos;
    public String hash;
    public String format;
    public String title;
    public String artist;
    public long size;
    public long durationMs;
    public int color;
    public int[] palette = new int[0];

    public PacketUploadStart() {
    }

    public PacketUploadStart(BlockPos pos, String hash, String format, String title, String artist,
                             long size, long durationMs, int color) {
        this(pos, hash, format, title, artist, size, durationMs, color, new int[0]);
    }

    public PacketUploadStart(BlockPos pos, String hash, String format, String title, String artist,
                             long size, long durationMs, int color, int[] palette) {
        this.pos = pos;
        this.hash = hash;
        this.format = format;
        this.title = title;
        this.artist = artist;
        this.size = size;
        this.durationMs = durationMs;
        this.color = color;
        this.palette = palette == null ? new int[0] : palette;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        pos = BlockPos.fromLong(buf.readLong());
        hash = ByteBufUtils.readUTF8String(buf);
        format = ByteBufUtils.readUTF8String(buf);
        title = ByteBufUtils.readUTF8String(buf);
        artist = ByteBufUtils.readUTF8String(buf);
        size = buf.readLong();
        durationMs = buf.readLong();
        color = buf.readInt();
        int paletteLength = buf.readByte() & 0xFF;
        if (paletteLength > 64) {
            throw new IllegalArgumentException("Invalid palette length " + paletteLength);
        }
        palette = new int[paletteLength];
        for (int i = 0; i < paletteLength; i++) {
            palette[i] = buf.readInt();
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeLong(pos.toLong());
        ByteBufUtils.writeUTF8String(buf, hash);
        ByteBufUtils.writeUTF8String(buf, format);
        ByteBufUtils.writeUTF8String(buf, title);
        ByteBufUtils.writeUTF8String(buf, artist);
        buf.writeLong(size);
        buf.writeLong(durationMs);
        buf.writeInt(color);
        int paletteLength = palette == null ? 0 : Math.min(64, palette.length);
        buf.writeByte(paletteLength);
        for (int i = 0; i < paletteLength; i++) {
            buf.writeInt(palette[i]);
        }
    }

    public static class Handler implements IMessageHandler<PacketUploadStart, IMessage> {
        @Override
        public IMessage onMessage(PacketUploadStart message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> UploadManager.start(player, message));
            return null;
        }
    }
}
