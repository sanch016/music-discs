package com.musicdiscs.client;

import com.musicdiscs.block.ModBlocks;
import com.musicdiscs.item.ModItems;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.item.Item;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class ClientModelEvents {

    @SubscribeEvent
    public void registerModels(ModelRegistryEvent event) {
        ModelLoader.setCustomModelResourceLocation(ModItems.blankDisc, 0,
                new ModelResourceLocation("musicdiscs:blank_disc", "inventory"));
        ModelLoader.setCustomModelResourceLocation(ModItems.customDisc, 0,
                new ModelResourceLocation("musicdiscs:custom_disc", "inventory"));
        ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(ModBlocks.recordLathe), 0,
                new ModelResourceLocation("musicdiscs:record_lathe", "inventory"));
        ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(ModBlocks.recordPlayer), 0,
                new ModelResourceLocation("musicdiscs:record_player", "inventory"));
    }
}
