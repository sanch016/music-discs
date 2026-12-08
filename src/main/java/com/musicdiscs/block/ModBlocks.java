package com.musicdiscs.block;

import com.musicdiscs.MusicDiscs;
import net.minecraft.block.Block;
import net.minecraft.item.ItemBlock;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

public final class ModBlocks {

    public static Block recordLathe;
    public static Block recordPlayer;

    private ModBlocks() {
    }

    public static void register() {
        recordLathe = new BlockRecordLathe();
        register(recordLathe, "record_lathe");

        recordPlayer = new BlockRecordPlayer();
        register(recordPlayer, "record_player");
    }

    private static void register(Block block, String name) {
        block.setRegistryName(MusicDiscs.MODID, name);
        block.setUnlocalizedName(MusicDiscs.MODID + "." + name);
        block.setCreativeTab(MusicDiscs.TAB);
        ForgeRegistries.BLOCKS.register(block);

        ItemBlock item = new ItemBlock(block);
        item.setRegistryName(block.getRegistryName());
        item.setUnlocalizedName(block.getUnlocalizedName());
        item.setCreativeTab(MusicDiscs.TAB);
        ForgeRegistries.ITEMS.register(item);
    }
}
