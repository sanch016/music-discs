package com.musicdiscs.block;

import com.musicdiscs.MusicDiscs;
import com.musicdiscs.blockentity.RecordLatheBlockEntity;
import com.musicdiscs.blockentity.RecordPlayerBlockEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MusicDiscs.MODID);

    public static final DeferredBlock<BlockRecordLathe> RECORD_LATHE = BLOCKS.register("record_lathe",
            () -> new BlockRecordLathe(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.5F, 6.0F)
                    .sound(SoundType.WOOD)));

    public static final DeferredBlock<BlockRecordPlayer> RECORD_PLAYER = BLOCKS.register("record_player",
            () -> new BlockRecordPlayer(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.5F, 6.0F)
                    .sound(SoundType.WOOD)));

    public static final DeferredItem<BlockItem> RECORD_LATHE_ITEM =
            com.musicdiscs.item.ModItems.ITEMS.registerSimpleBlockItem("record_lathe", RECORD_LATHE);
    public static final DeferredItem<BlockItem> RECORD_PLAYER_ITEM =
            com.musicdiscs.item.ModItems.ITEMS.registerSimpleBlockItem("record_player", RECORD_PLAYER);

    private ModBlocks() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
    }
}
