package com.topher.salmon;

import io.github.edwinmindcraft.apoli.api.component.IPowerContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingBreatheEvent;

/** Server-owned Water rules; the vanilla air value stores 0 through 100. */
final class WaterMeter {
	static final int CAPACITY = 100;
	/** 15 Water units per game tick. */
	private static final int REFILL_PER_TICK = 15;
	/** Land drain: 4.5 Water units per game tick. */
	private static final double BREATH_PER_TICK = 4.5D;
	/** Additional air-swim drain: 9 Water units per game tick. */
	private static final double AIR_SWIM_PER_TICK = 9.0D;
	/** Drowning damage interval in game ticks. */
	private static final int DROWN_INTERVAL = 10;

	private WaterMeter() {}

	/**
	 * Server only. Minecraft already sends the air value to the player every tick it changes, so
	 * no extra packet is needed. Powers are only checked when they matter (out of water).
	 */
	static void update(Player player, int water, SalmonOrigin.State state, LivingBreatheEvent event,
			IPowerContainer powers, boolean inWater, boolean airSwimming) {
		int target;
		if (inWater || powers.hasPower(SalmonOrigin.FREE_REFILL.get())) {
			state.waterDrainRemainder = 0.0D;
			state.drownTicks = 0;
			target = Math.min(CAPACITY, water + REFILL_PER_TICK);
		} else {
			boolean breathesOnLand = powers.hasPower(SalmonOrigin.LAND_BREATHING.get());
			double drain = (breathesOnLand ? BREATH_PER_TICK : 0.0D)
					+ (airSwimming ? AIR_SWIM_PER_TICK : 0.0D);
			state.waterDrainRemainder += drain;
			int wholeDrain = (int) state.waterDrainRemainder;
			state.waterDrainRemainder -= wholeDrain;
			target = Math.max(0, Math.min(CAPACITY, water - wholeDrain));

			if (breathesOnLand && target == 0) {
				state.drownTicks++;
				if (state.drownTicks >= DROWN_INTERVAL && player.f_19802_ <= 10) {
					target = -20;
					state.drownTicks = 0;
				}
			} else {
				state.drownTicks = 0;
			}
		}

		int change = target - water;
		event.setCanBreathe(change >= 0);
		event.setCanRefillAir(change > 0);
		if (change > 0)
			event.setRefillAirAmount(change);
		else if (change < 0)
			event.setConsumeAirAmount(-change);
	}
}
