package com.musicdiscs.common;

import com.musicdiscs.ModConfig;
import com.musicdiscs.MusicDiscs;
import com.musicdiscs.network.PacketConfig;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public class ServerEvents {

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        UploadManager.tick();
        ServerDownloadManager.tick();
    }

    @SubscribeEvent
    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            MusicDiscs.NETWORK.sendTo(new PacketConfig(ModConfig.maxFileMb, ModConfig.maxDurationMinutes,
                    ModConfig.onlyOps, ModConfig.playRadius), (EntityPlayerMP) event.player);
        }
    }

    @SubscribeEvent
    public void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            UploadManager.abortPlayer((EntityPlayerMP) event.player);
            ServerDownloadManager.cancel((EntityPlayerMP) event.player);
        }
    }
}
