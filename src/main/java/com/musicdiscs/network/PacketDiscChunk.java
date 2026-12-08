package com.musicdiscs.network;

import com.musicdiscs.MusicDiscs;
import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class PacketDiscChunk implements IMessage {

    public String hash;
    public String format;
    public long total;
    public int offset;
    public byte[] data;

    public PacketDiscChunk() {
    }

    public PacketDiscChunk(String hash, String format, long total, int offset, byte[] data) {
        this.hash = hash;
        this.format = format;
        this.total = total;
        this.offset = offset;
        this.data = data;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        hash = ByteBufUtils.readUTF8String(buf);
        format = ByteBufUtils.readUTF8String(buf);
        total = buf.readLong();
        offset = buf.readInt();
        int length = buf.readInt();
        if (length < 0 || length > 64 * 1024) {
            throw new IllegalArgumentException("Invalid disc chunk length " + length);
        }
        data = new byte[length];
        buf.readBytes(data);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        ByteBufUtils.writeUTF8String(buf, hash);
        ByteBufUtils.writeUTF8String(buf, format);
        buf.writeLong(total);
        buf.writeInt(offset);
        buf.writeInt(data.length);
        buf.writeBytes(data);
    }

    public static class Handler implements IMessageHandler<PacketDiscChunk, IMessage> {
        @Override
        public IMessage onMessage(PacketDiscChunk message, MessageContext ctx) {
            MusicDiscs.proxy.handleDiscChunk(message);
            return null;
        }
    }
}
