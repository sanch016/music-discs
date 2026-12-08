package com.musicdiscs.network;

import com.musicdiscs.MusicDiscs;
import io.netty.buffer.ByteBuf;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class PacketStop implements IMessage {

    public BlockPos pos;

    public PacketStop() {
    }

    public PacketStop(BlockPos pos) {
        this.pos = pos;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        pos = BlockPos.fromLong(buf.readLong());
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeLong(pos.toLong());
    }

    public static class Handler implements IMessageHandler<PacketStop, IMessage> {
        @Override
        public IMessage onMessage(PacketStop message, MessageContext ctx) {
            MusicDiscs.proxy.handleStop(message.pos);
            return null;
        }
    }
}
