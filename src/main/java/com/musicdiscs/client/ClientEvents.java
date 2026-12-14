package com.musicdiscs.client;

import com.musicdiscs.MusicDiscs;
import com.musicdiscs.client.audio.AudioEngine;
import com.musicdiscs.client.audio.PortablePlayerAudio;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

@EventBusSubscriber(modid = MusicDiscs.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public final class ClientEvents {

    private ClientEvents() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        UploadClient.tick();
        DownloadManager.tick();
        AudioEngine.tick();
        PortablePlayerAudio.tick();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        AudioEngine.stopAll();
        DownloadManager.reset();
        UploadClient.reset();
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            AudioEngine.stopAll();
            DownloadManager.reset();
        }
    }
}
