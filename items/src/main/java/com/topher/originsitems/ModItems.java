package com.topher.originsitems;

import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Every item this mod adds. */
public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, OriginsItems.MOD_ID);

    public static final RegistryObject<Item> PHANTOM_PASTE =
            ITEMS.register("phantom_paste", () -> new Item(new Item.Properties()));
}
