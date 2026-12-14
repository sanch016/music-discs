package com.musicdiscs.item;

import com.musicdiscs.MusicDiscs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MusicDiscs.MODID);

    public static final DeferredItem<Item> BLANK_DISC = ITEMS.register("blank_disc",
            () -> new ItemBlankDisc(new Item.Properties()));
    public static final DeferredItem<ItemCustomDisc> CUSTOM_DISC = ITEMS.register("custom_disc",
            () -> new ItemCustomDisc(new Item.Properties()));
    public static final DeferredItem<ItemPortableRecordPlayer> PORTABLE_RECORD_PLAYER =
            ITEMS.register("portable_record_player",
                    () -> new ItemPortableRecordPlayer(new Item.Properties()));

    private ModItems() {
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
    }
}
