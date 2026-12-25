package com.topher.originsitems;

import com.topher.originsitems.paste.PasteNetwork;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/** The mod's starting point. Forge creates this once while the game loads. */
@Mod(OriginsItems.MOD_ID)
public class OriginsItems {
    /** Must match mod_id in gradle.properties. */
    public static final String MOD_ID = "origins_items";

    // Newer Forge builds suggest a different way to get the event bus, but this one also works on older 47.x servers.
    @SuppressWarnings("removal")
    public OriginsItems() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.ITEMS.register(modBus);
        PasteNetwork.register();
        modBus.addListener(this::addToCreativeTabs);
    }

    private void addToCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(ModItems.PHANTOM_PASTE);
        } else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ModItems.SACRIFICE_DAGGER);
        }
    }
}
