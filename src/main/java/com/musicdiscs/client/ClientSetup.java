package com.musicdiscs.client;

import com.musicdiscs.MusicDiscs;
import com.musicdiscs.blockentity.ModBlockEntities;
import com.musicdiscs.client.gui.RecordLatheScreen;
import com.musicdiscs.client.render.RecordPlayerRenderer;
import com.musicdiscs.data.DiscInfo;
import com.musicdiscs.item.ModItems;
import com.musicdiscs.menu.ModMenus;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = MusicDiscs.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {

    private ClientSetup() {
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.RECORD_LATHE.get(), RecordLatheScreen::new);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.RECORD_PLAYER.get(),
                context -> new RecordPlayerRenderer());
    }

    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> {
            if (tintIndex <= 0) {
                return -1;
            }
            DiscInfo info = DiscInfo.read(stack);
            if (info == null) {
                return 0xFFE8D3A2;
            }
            if (info.palette != null && info.palette.length >= 16) {
                return 0xFF000000 | CoverPalette.colorAt(info.palette, ((tintIndex - 1) + 0.5D) / 8.0D);
            }
            return 0xFF000000 | (info.color & 0xFFFFFF);
        }, ModItems.CUSTOM_DISC.get());
    }
}
