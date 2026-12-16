package com.topher.salmon;

import io.github.edwinmindcraft.apoli.api.component.IPowerContainer;
import io.github.edwinmindcraft.apoli.api.configuration.NoConfiguration;
import io.github.edwinmindcraft.apoli.api.power.factory.PowerFactory;
import io.github.edwinmindcraft.apoli.api.registry.ApoliRegistries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingBreatheEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/**
 * Salmon origin.
 *
 * A salmon breathes with its Water meter (the salmon:water resource in the data files)
 * instead of vanilla air. This class only switches vanilla air off for anyone with the
 * salmon:breathe_with_water power: their air stays full everywhere, so the bubble bar
 * never shows. Draining Water on land and the damage when it runs out are done in JSON
 * (powers/breathing.json and powers/dry_out.json).
 */
@Mod(SalmonOrigin.MOD_ID)
public class SalmonOrigin {
	public static final String MOD_ID = "salmon";

	public static final DeferredRegister<PowerFactory<?>> POWER_FACTORIES =
			DeferredRegister.create(ApoliRegistries.POWER_FACTORY_KEY, MOD_ID);

	public static final RegistryObject<MarkerPower> BREATHE_WITH_WATER =
			POWER_FACTORIES.register("breathe_with_water", MarkerPower::new);

	public SalmonOrigin() {
		POWER_FACTORIES.register(FMLJavaModLoadingContext.get().getModEventBus());
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, LivingBreatheEvent.class, SalmonOrigin::onBreathe);
	}

	private static void onBreathe(LivingBreatheEvent event) {
		LivingEntity entity = event.getEntity();
		if (IPowerContainer.hasPower(entity, BREATHE_WITH_WATER.get())) {
			event.setCanBreathe(true);
			event.setCanRefillAir(true);
		}
	}

	/** A power type with no settings. Its only job is to mark the player. */
	public static class MarkerPower extends PowerFactory<NoConfiguration> {
		public MarkerPower() {
			super(NoConfiguration.CODEC);
		}
	}
}
