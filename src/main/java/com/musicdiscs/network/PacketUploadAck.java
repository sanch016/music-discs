package com.musicdiscs.network;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import com.musicdiscs.MusicDiscs;

public class PacketUploadAck implements IMessage {

    public long received;
    public long total;

    public PacketUploadAck() {
    }

    public PacketUploadAck(long received, long total) {
        this.received = received;
        this.total = total;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        received = buf.readLong();
        total = buf.readLong();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeLong(received);
        buf.writeLong(total);
    }

    public static class Handler implements IMessageHandler<PacketUploadAck, IMessage> {
        @Override
        public IMessage onMessage(PacketUploadAck message, MessageContext ctx) {
            MusicDiscs.proxy.handleUploadAck(message.received, message.total);
            return null;
        }
    }
}
