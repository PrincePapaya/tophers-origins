package com.topher.salmon;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

import io.github.edwinmindcraft.apoli.api.component.IPowerContainer;
import io.github.edwinmindcraft.apoli.api.configuration.NoConfiguration;
import io.github.edwinmindcraft.apoli.api.power.factory.PowerFactory;
import io.github.edwinmindcraft.apoli.api.registry.ApoliRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.extensions.IForgeEntity;
import net.minecraftforge.event.entity.living.LivingBreatheEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/**
 * Salmon origin.
 *
 * Breathing is handled through Forge's LivingBreatheEvent, the same hook that vanilla air uses.
 * We only flip "can breathe" for the player, so Minecraft runs its normal air logic on both
 * client and server. The server owns the air value and the client only displays it, so the
 * bubbles pop at normal speed. On land one bubble drains every 2 seconds, and drowning damage
 * works the vanilla way once air runs out.
 *
 * Two power types are added so the origin JSON stays in control:
 *  - salmon:breathe_underwater   breathe and refill air while the eyes are in water
 *  - salmon:suffocate_in_air     lose air while the eyes are in air (use a power "condition"
 *                                for exceptions, such as Water Breathing or creative mode)
 */
@Mod(SalmonOrigin.MOD_ID)
public class SalmonOrigin {
	public static final String MOD_ID = "salmon";

	public static final DeferredRegister<PowerFactory<?>> POWER_FACTORIES =
			DeferredRegister.create(ApoliRegistries.POWER_FACTORY_KEY, MOD_ID);

	public static final RegistryObject<MarkerPower> BREATHE_UNDERWATER =
			POWER_FACTORIES.register("breathe_underwater", MarkerPower::new);
	public static final RegistryObject<MarkerPower> SUFFOCATE_IN_AIR =
			POWER_FACTORIES.register("suffocate_in_air", MarkerPower::new);

	public SalmonOrigin() {
		POWER_FACTORIES.register(FMLJavaModLoadingContext.get().getModEventBus());
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, LivingBreatheEvent.class, SalmonOrigin::onBreathe);
	}

	/** Air in one bubble of the HUD (vanilla: 300 air = 10 bubbles). */
	private static final int AIR_PER_BUBBLE = 30;
	/** How long one bubble lasts on land, in ticks (40 ticks = 2 seconds). */
	private static final int TICKS_PER_BUBBLE = 40;

	private static final Map<LivingEntity, int[]> DRAIN_CLOCK = Collections.synchronizedMap(new WeakHashMap<>());

	private static void onBreathe(LivingBreatheEvent event) {
		LivingEntity entity = event.getEntity();
		if (!IPowerContainer.hasPower(entity, BREATHE_UNDERWATER.get()))
			return;

		// The server decides the air supply and sends it to the client every tick.
		// The client must not change air on its own, or the bubbles jitter and pop slowly.
		if (!(entity instanceof ServerPlayer)) {
			event.setCanBreathe(true);
			event.setCanRefillAir(false);
			return;
		}

		if (((IForgeEntity) entity).isEyeInFluidType(ForgeMod.WATER_TYPE.get())) {
			// In water a salmon breathes and refills air like a human on land.
			event.setCanBreathe(true);
			event.setCanRefillAir(true);
			DRAIN_CLOCK.remove(entity);
			return;
		}

		// canRefillAir is only true when the eyes are in air (or a bubble column).
		if (!event.canRefillAir() || !IPowerContainer.hasPower(entity, SUFFOCATE_IN_AIR.get())) {
			DRAIN_CLOCK.remove(entity);
			return;
		}

		// On land: lose AIR_PER_BUBBLE air every TICKS_PER_BUBBLE ticks, spread evenly.
		int[] clock = DRAIN_CLOCK.computeIfAbsent(entity, k -> new int[1]);
		int before = clock[0] * AIR_PER_BUBBLE / TICKS_PER_BUBBLE;
		int after = (clock[0] + 1) * AIR_PER_BUBBLE / TICKS_PER_BUBBLE;
		clock[0] = (clock[0] + 1) % TICKS_PER_BUBBLE;
		event.setCanBreathe(false);
		event.setCanRefillAir(false);
		event.setConsumeAirAmount(after - before);
	}

	/** A power type with no settings. Its only job is to mark the player. */
	public static class MarkerPower extends PowerFactory<NoConfiguration> {
		public MarkerPower() {
			super(NoConfiguration.CODEC);
		}
	}
}
