package com.topher.originsitems;

import com.topher.originsitems.dagger.SacrificeDaggerItem;
import com.topher.originsitems.paste.PhantomPasteItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Every item this mod adds. */
public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, OriginsItems.MOD_ID);

    public static final RegistryObject<Item> PHANTOM_PASTE =
            ITEMS.register("phantom_paste", () -> new PhantomPasteItem(new Item.Properties().durability(64)));

    public static final RegistryObject<Item> SACRIFICE_DAGGER =
            ITEMS.register("sacrifice_dagger", () -> new SacrificeDaggerItem(new Item.Properties().stacksTo(1)));
}
