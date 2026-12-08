package com.musicdiscs.network;

import com.musicdiscs.MusicDiscs;
import com.musicdiscs.data.DiscInfo;
import io.netty.buffer.ByteBuf;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class PacketPlay implements IMessage {

    public BlockPos pos;
    public String id;
    public String format;
    public long durationMs;
    public long elapsedMs;

    public PacketPlay() {
    }

    public PacketPlay(BlockPos pos, DiscInfo info, long elapsedMs) {
        this.pos = pos;
        this.id = info.id;
        this.format = info.format;
        this.durationMs = info.durationMs;
        this.elapsedMs = elapsedMs;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        pos = BlockPos.fromLong(buf.readLong());
        id = ByteBufUtils.readUTF8String(buf);
        format = ByteBufUtils.readUTF8String(buf);
        durationMs = buf.readLong();
        elapsedMs = buf.readLong();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeLong(pos.toLong());
        ByteBufUtils.writeUTF8String(buf, id);
        ByteBufUtils.writeUTF8String(buf, format);
        buf.writeLong(durationMs);
        buf.writeLong(elapsedMs);
    }

    public static class Handler implements IMessageHandler<PacketPlay, IMessage> {
        @Override
        public IMessage onMessage(PacketPlay message, MessageContext ctx) {
            MusicDiscs.proxy.handlePlay(message);
            return null;
        }
    }
}
