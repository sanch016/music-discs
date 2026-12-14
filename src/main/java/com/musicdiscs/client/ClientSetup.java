package com.musicdiscs.client;

import com.musicdiscs.MusicDiscs;
import com.musicdiscs.blockentity.ModBlockEntities;
import com.musicdiscs.client.gui.RecordLatheScreen;
import com.musicdiscs.client.gui.PortablePlayerScreen;
import com.musicdiscs.client.render.DiscItemRenderer;
import com.musicdiscs.client.render.RecordPlayerRenderer;
import com.musicdiscs.item.ModItems;
import com.musicdiscs.menu.ModMenus;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid = MusicDiscs.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {

    private static final DiscItemRenderer DISC_RENDERER = new DiscItemRenderer();

    private ClientSetup() {
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.RECORD_LATHE.get(), RecordLatheScreen::new);
        event.register(ModMenus.PORTABLE_RECORD_PLAYER.get(), PortablePlayerScreen::new);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.RECORD_PLAYER.get(),
                context -> new RecordPlayerRenderer());
    }

    @SubscribeEvent
    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return DISC_RENDERER;
            }
        }, ModItems.CUSTOM_DISC.get());
    }
}
