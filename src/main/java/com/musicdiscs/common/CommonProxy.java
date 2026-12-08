package com.musicdiscs.common;

import com.musicdiscs.network.PacketDiscChunk;
import com.musicdiscs.network.PacketPlay;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

/**
 * Server side counterpart of the client proxy. Keeping the packet handlers
 * on the proxy means no client-only classes are touched on a dedicated server.
 */
public class CommonProxy {

    public void preInit(FMLPreInitializationEvent event) {
    }

    public void init(FMLInitializationEvent event) {
    }

    public void postInit(FMLPostInitializationEvent event) {
    }

    public void handlePlay(PacketPlay message) {
    }

    public void handleStop(BlockPos pos) {
    }

    public void handleDiscChunk(PacketDiscChunk message) {
    }

    public void handleUploadAck(long received, long total) {
    }

    public void handleUploadResult(boolean success, String message) {
    }

    public void handleConfig(int maxFileMb, int maxDurationMinutes, boolean onlyOps, int playRadius) {
    }

    public void handleDisconnect() {
    }
}
