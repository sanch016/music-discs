package com.musicdiscs.client;

import com.musicdiscs.MusicDiscs;
import com.musicdiscs.client.audio.AudioEngine;
import com.musicdiscs.client.render.RenderCustomDisc;
import com.musicdiscs.client.render.RenderRecordPlayer;
import com.musicdiscs.common.CommonProxy;
import com.musicdiscs.item.ModItems;
import com.musicdiscs.network.PacketDiscChunk;
import com.musicdiscs.network.PacketPlay;
import com.musicdiscs.tile.TileEntityRecordPlayer;
import net.minecraft.client.Minecraft;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class ClientProxy extends CommonProxy {

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        ModItems.customDisc.setTileEntityItemStackRenderer(new RenderCustomDisc());
        MinecraftForge.EVENT_BUS.register(new ClientModelEvents());
        MinecraftForge.EVENT_BUS.register(new ClientEvents());
    }

    @Override
    public void init(FMLInitializationEvent event) {
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityRecordPlayer.class, new RenderRecordPlayer());
        DiscCache.cleanup(512L * 1024L * 1024L);
    }

    @Override
    public void handlePlay(PacketPlay message) {
        Minecraft.getMinecraft().addScheduledTask(() ->
                AudioEngine.play(message.pos, message.id, message.format, message.durationMs, message.elapsedMs));
    }

    @Override
    public void handleStop(final BlockPos pos) {
        Minecraft.getMinecraft().addScheduledTask(() -> AudioEngine.stop(pos));
    }

    @Override
    public void handleDiscChunk(final PacketDiscChunk message) {
        Minecraft.getMinecraft().addScheduledTask(() -> DownloadManager.onChunk(message));
    }

    @Override
    public void handleUploadAck(final long received, final long total) {
        Minecraft.getMinecraft().addScheduledTask(() -> UploadClient.onAck(received, total));
    }

    @Override
    public void handleUploadResult(final boolean success, final String message) {
        Minecraft.getMinecraft().addScheduledTask(() -> UploadClient.onResult(success, message));
    }

    @Override
    public void handleConfig(final int maxFileMb, final int maxDurationMinutes, final boolean onlyOps, final int playRadius) {
        Minecraft.getMinecraft().addScheduledTask(() -> {
            ClientConfig.maxFileMb = maxFileMb;
            ClientConfig.maxDurationMinutes = maxDurationMinutes;
            ClientConfig.onlyOps = onlyOps;
            ClientConfig.playRadius = playRadius;
        });
    }

    @Override
    public void handleDisconnect() {
        Minecraft.getMinecraft().addScheduledTask(() -> {
            AudioEngine.stopAll();
            DownloadManager.reset();
            UploadClient.reset();
        });
    }
}
