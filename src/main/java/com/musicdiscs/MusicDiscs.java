package com.musicdiscs;

import com.musicdiscs.block.ModBlocks;
import com.musicdiscs.blockentity.ModBlockEntities;
import com.musicdiscs.item.ModItems;
import com.musicdiscs.menu.ModMenus;
import com.musicdiscs.network.ModNetwork;
import com.musicdiscs.server.ServerEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig.Type;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(MusicDiscs.MODID)
public class MusicDiscs {

    public static final String MODID = "musicdiscs";
    public static final Logger LOGGER = LoggerFactory.getLogger("MusicDiscs");

    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = CREATIVE_TABS.register("music_discs",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.musicdiscs"))
                    .icon(() -> ModItems.CUSTOM_DISC.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.BLANK_DISC.get());
                        output.accept(ModItems.CUSTOM_DISC.get());
                        output.accept(ModItems.PORTABLE_RECORD_PLAYER.get());
                        output.accept(ModBlocks.RECORD_LATHE_ITEM.get());
                        output.accept(ModBlocks.RECORD_PLAYER_ITEM.get());
                    })
                    .build());

    public MusicDiscs(IEventBus modBus, ModContainer modContainer) {
        ModItems.register(modBus);
        ModBlocks.register(modBus);
        ModBlockEntities.register(modBus);
        ModMenus.register(modBus);
        CREATIVE_TABS.register(modBus);

        modBus.addListener(ModNetwork::register);
        modContainer.registerConfig(Type.COMMON, com.musicdiscs.ModConfig.SPEC);

        NeoForge.EVENT_BUS.register(new ServerEvents());
        LOGGER.info("Music Discs 1.21.1 NeoForge initialized");
    }

    public static net.minecraft.resources.ResourceLocation id(String path) {
        return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
