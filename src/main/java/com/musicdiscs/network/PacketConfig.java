package com.musicdiscs.network;

import com.musicdiscs.MusicDiscs;
import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class PacketConfig implements IMessage {

    public int maxFileMb;
    public int maxDurationMinutes;
    public boolean onlyOps;
    public int playRadius;

    public PacketConfig() {
    }

    public PacketConfig(int maxFileMb, int maxDurationMinutes, boolean onlyOps, int playRadius) {
        this.maxFileMb = maxFileMb;
        this.maxDurationMinutes = maxDurationMinutes;
        this.onlyOps = onlyOps;
        this.playRadius = playRadius;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        maxFileMb = buf.readInt();
        maxDurationMinutes = buf.readInt();
        onlyOps = buf.readBoolean();
        playRadius = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(maxFileMb);
        buf.writeInt(maxDurationMinutes);
        buf.writeBoolean(onlyOps);
        buf.writeInt(playRadius);
    }

    public static class Handler implements IMessageHandler<PacketConfig, IMessage> {
        @Override
        public IMessage onMessage(PacketConfig message, MessageContext ctx) {
            MusicDiscs.proxy.handleConfig(message.maxFileMb, message.maxDurationMinutes, message.onlyOps, message.playRadius);
            return null;
        }
    }
}
