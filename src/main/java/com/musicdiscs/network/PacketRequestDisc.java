package com.musicdiscs.network;

import com.musicdiscs.common.ServerDownloadManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class PacketRequestDisc implements IMessage {

    public String hash;

    public PacketRequestDisc() {
    }

    public PacketRequestDisc(String hash) {
        this.hash = hash;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        hash = ByteBufUtils.readUTF8String(buf);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        ByteBufUtils.writeUTF8String(buf, hash);
    }

    public static class Handler implements IMessageHandler<PacketRequestDisc, IMessage> {
        @Override
        public IMessage onMessage(PacketRequestDisc message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> ServerDownloadManager.request(player, message.hash));
            return null;
        }
    }
}
