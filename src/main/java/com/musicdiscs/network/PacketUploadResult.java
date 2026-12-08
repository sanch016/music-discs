package com.musicdiscs.network;

import com.musicdiscs.MusicDiscs;
import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class PacketUploadResult implements IMessage {

    public boolean success;
    public String message = "";

    public PacketUploadResult() {
    }

    public PacketUploadResult(boolean success, String message) {
        this.success = success;
        this.message = message == null ? "" : message;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        success = buf.readBoolean();
        message = ByteBufUtils.readUTF8String(buf);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeBoolean(success);
        ByteBufUtils.writeUTF8String(buf, message);
    }

    public static class Handler implements IMessageHandler<PacketUploadResult, IMessage> {
        @Override
        public IMessage onMessage(PacketUploadResult message, MessageContext ctx) {
            MusicDiscs.proxy.handleUploadResult(message.success, message.message);
            return null;
        }
    }
}
