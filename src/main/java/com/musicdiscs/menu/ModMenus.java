package com.musicdiscs.menu;

import com.musicdiscs.MusicDiscs;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {

    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, MusicDiscs.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<RecordLatheMenu>> RECORD_LATHE =
            MENUS.register("record_lathe", () -> IMenuTypeExtension.create(
                    (id, inventory, buffer) -> new RecordLatheMenu(id, inventory, buffer.readBlockPos())));

    private ModMenus() {
    }

    public static void register(IEventBus modBus) {
        MENUS.register(modBus);
    }
}
