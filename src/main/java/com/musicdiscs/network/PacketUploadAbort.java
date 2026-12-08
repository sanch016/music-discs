package com.musicdiscs.network;

import com.musicdiscs.common.UploadManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class PacketUploadAbort implements IMessage {

    public String hash;

    public PacketUploadAbort() {
    }

    public PacketUploadAbort(String hash) {
        this.hash = hash;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        int length = buf.readInt();
        if (length < 0 || length > 128) {
            throw new IllegalArgumentException("Invalid hash length");
        }
        byte[] bytes = new byte[length];
        buf.readBytes(bytes);
        hash = new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        byte[] bytes = hash.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        buf.writeInt(bytes.length);
        buf.writeBytes(bytes);
    }

    public static class Handler implements IMessageHandler<PacketUploadAbort, IMessage> {
        @Override
        public IMessage onMessage(PacketUploadAbort message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> UploadManager.abort(player, message.hash));
            return null;
        }
    }
}
