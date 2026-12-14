package com.musicdiscs.server;

import com.musicdiscs.ModConfig;
import com.musicdiscs.network.ConfigPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

public class ServerEvents {

    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Post event) {
        UploadManager.tick();
        ServerDownloadManager.tick();
        PortableAudioBroadcaster.tick(event.getServer());
    }

    @SubscribeEvent
    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, new ConfigPayload(ModConfig.maxFileMb(),
                    ModConfig.maxDurationMinutes(), ModConfig.onlyOps(), ModConfig.playRadius()));
        }
    }

    @SubscribeEvent
    public void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            UploadManager.abortPlayer(player);
            ServerDownloadManager.cancel(player);
            PortableAudioBroadcaster.stop(player);
        }
    }

    @SubscribeEvent
    public void onServerStarted(ServerStartedEvent event) {
        DiscStorage.serverStarted(event.getServer());
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent event) {
        DiscStorage.serverStopping();
        PortableAudioBroadcaster.stopAll();
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        CommandMusicDiscs.register(event.getDispatcher());
    }
}
