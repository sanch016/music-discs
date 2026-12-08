package com.musicdiscs;

import com.musicdiscs.block.ModBlocks;
import com.musicdiscs.common.CommonProxy;
import com.musicdiscs.common.DiscStorage;
import com.musicdiscs.common.GuiHandler;
import com.musicdiscs.common.ServerEvents;
import com.musicdiscs.common.CommandMusicDiscs;
import com.musicdiscs.item.ModItems;
import com.musicdiscs.network.Network;
import com.musicdiscs.tile.TileEntityRecordLathe;
import com.musicdiscs.tile.TileEntityRecordPlayer;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartedEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.event.FMLServerStoppingEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.common.registry.GameRegistry;

@Mod(modid = MusicDiscs.MODID, name = MusicDiscs.NAME, version = MusicDiscs.VERSION,
        acceptedMinecraftVersions = "[1.12,1.13)")
public class MusicDiscs {

    public static final String MODID = "musicdiscs";
    public static final String NAME = "Music Discs";
    public static final String VERSION = "1.0.0";

    @Mod.Instance(MODID)
    public static MusicDiscs instance;

    @SidedProxy(clientSide = "com.musicdiscs.client.ClientProxy", serverSide = "com.musicdiscs.common.CommonProxy")
    public static CommonProxy proxy;

    public static SimpleNetworkWrapper NETWORK;

    public static CreativeTabs TAB;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        ModConfig.load(event.getSuggestedConfigurationFile());

        TAB = new CreativeTabs(MODID) {
            @Override
            public ItemStack getTabIconItem() {
                return new ItemStack(ModItems.customDisc);
            }
        };

        ModItems.register();
        ModBlocks.register();
        NETWORK = NetworkRegistry.INSTANCE.newSimpleChannel(MODID);
        Network.register();
        proxy.preInit(event);
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        NetworkRegistry.INSTANCE.registerGuiHandler(this, new GuiHandler());
        GameRegistry.registerTileEntity(TileEntityRecordLathe.class, new ResourceLocation(MODID, "record_lathe"));
        GameRegistry.registerTileEntity(TileEntityRecordPlayer.class, new ResourceLocation(MODID, "record_player"));
        MinecraftForge.EVENT_BUS.register(new ServerEvents());
        proxy.init(event);
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        proxy.postInit(event);
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new CommandMusicDiscs());
    }

    @Mod.EventHandler
    public void serverStarted(FMLServerStartedEvent event) {
        DiscStorage.serverStarted(FMLCommonHandler.instance().getMinecraftServerInstance());
    }

    @Mod.EventHandler
    public void serverStopping(FMLServerStoppingEvent event) {
        DiscStorage.serverStopping();
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MODID, path);
    }
}
