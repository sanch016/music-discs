package com.musicdiscs.blockentity;

import com.musicdiscs.MusicDiscs;
import com.musicdiscs.block.ModBlocks;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MusicDiscs.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RecordLatheBlockEntity>> RECORD_LATHE =
            BLOCK_ENTITIES.register("record_lathe",
                    () -> BlockEntityType.Builder.of(RecordLatheBlockEntity::new,
                            ModBlocks.RECORD_LATHE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RecordPlayerBlockEntity>> RECORD_PLAYER =
            BLOCK_ENTITIES.register("record_player",
                    () -> BlockEntityType.Builder.of(RecordPlayerBlockEntity::new,
                            ModBlocks.RECORD_PLAYER.get()).build(null));

    private ModBlockEntities() {
    }

    public static void register(IEventBus modBus) {
        BLOCK_ENTITIES.register(modBus);
    }
}
