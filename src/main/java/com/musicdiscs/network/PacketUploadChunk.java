package com.musicdiscs.network;

import com.musicdiscs.common.UploadManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class PacketUploadChunk implements IMessage {

    public static final int MAX_CHUNK = 30 * 1024;

    public String hash;
    public int offset;
    public byte[] data;

    public PacketUploadChunk() {
    }

    public PacketUploadChunk(String hash, int offset, byte[] data) {
        this.hash = hash;
        this.offset = offset;
        this.data = data;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        hash = ByteBufUtils.readUTF8String(buf);
        offset = buf.readInt();
        int length = buf.readInt();
        if (length < 0 || length > MAX_CHUNK) {
            throw new IllegalArgumentException("Invalid upload chunk length " + length);
        }
        data = new byte[length];
        buf.readBytes(data);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        ByteBufUtils.writeUTF8String(buf, hash);
        buf.writeInt(offset);
        buf.writeInt(data.length);
        buf.writeBytes(data);
    }

    public static class Handler implements IMessageHandler<PacketUploadChunk, IMessage> {
        @Override
        public IMessage onMessage(PacketUploadChunk message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> UploadManager.chunk(player, message));
            return null;
        }
    }
}
