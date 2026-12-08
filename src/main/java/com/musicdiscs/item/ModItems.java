package com.musicdiscs.item;

import com.musicdiscs.MusicDiscs;
import net.minecraft.item.Item;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

public final class ModItems {

    public static Item blankDisc;
    public static Item customDisc;

    private ModItems() {
    }

    public static void register() {
        blankDisc = new ItemBlankDisc();
        register(blankDisc, "blank_disc");

        customDisc = new ItemCustomDisc();
        register(customDisc, "custom_disc");
    }

    private static void register(Item item, String name) {
        item.setRegistryName(MusicDiscs.MODID, name);
        item.setUnlocalizedName(MusicDiscs.MODID + "." + name);
        item.setCreativeTab(MusicDiscs.TAB);
        ForgeRegistries.ITEMS.register(item);
    }
}
