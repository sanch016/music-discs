package com.musicdiscs.client;

import com.musicdiscs.client.audio.AudioEngine;
import com.musicdiscs.client.render.DiscTextureCache;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class ClientEvents {

    private static boolean clearDiscTextures;

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (clearDiscTextures) {
            clearDiscTextures = false;
            DiscTextureCache.clear();
        }
        UploadClient.tick();
        DownloadManager.tick();
        AudioEngine.tick();
    }

    @SubscribeEvent
    public void onTextureStitch(TextureStitchEvent.Post event) {
        // Stitching runs while the texture manager iterates its texture map;
        // deleting dynamic textures from inside that loop would corrupt it.
        clearDiscTextures = true;
    }

    @SubscribeEvent
    public void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        AudioEngine.stopAll();
        DownloadManager.reset();
        UploadClient.reset();
    }

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        if (event.getWorld() != null && event.getWorld().isRemote) {
            AudioEngine.stopAll();
            DownloadManager.reset();
        }
    }
}
