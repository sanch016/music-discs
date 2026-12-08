package com.musicdiscs.network;

import com.musicdiscs.MusicDiscs;
import net.minecraftforge.fml.relauncher.Side;

public final class Network {

    private static int nextId;

    private Network() {
    }

    public static void register() {
        MusicDiscs.NETWORK.registerMessage(PacketUploadStart.Handler.class, PacketUploadStart.class, nextId++, Side.SERVER);
        MusicDiscs.NETWORK.registerMessage(PacketUploadChunk.Handler.class, PacketUploadChunk.class, nextId++, Side.SERVER);
        MusicDiscs.NETWORK.registerMessage(PacketUploadAbort.Handler.class, PacketUploadAbort.class, nextId++, Side.SERVER);
        MusicDiscs.NETWORK.registerMessage(PacketRequestDisc.Handler.class, PacketRequestDisc.class, nextId++, Side.SERVER);
        MusicDiscs.NETWORK.registerMessage(PacketUploadAck.Handler.class, PacketUploadAck.class, nextId++, Side.CLIENT);
        MusicDiscs.NETWORK.registerMessage(PacketUploadResult.Handler.class, PacketUploadResult.class, nextId++, Side.CLIENT);
        MusicDiscs.NETWORK.registerMessage(PacketDiscChunk.Handler.class, PacketDiscChunk.class, nextId++, Side.CLIENT);
        MusicDiscs.NETWORK.registerMessage(PacketPlay.Handler.class, PacketPlay.class, nextId++, Side.CLIENT);
        MusicDiscs.NETWORK.registerMessage(PacketStop.Handler.class, PacketStop.class, nextId++, Side.CLIENT);
        MusicDiscs.NETWORK.registerMessage(PacketConfig.Handler.class, PacketConfig.class, nextId++, Side.CLIENT);
    }
}
