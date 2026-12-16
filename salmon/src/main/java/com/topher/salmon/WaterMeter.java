package com.topher.salmon;

import io.github.edwinmindcraft.apoli.api.component.IPowerContainer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/**
 * The Water meter, run on the server once per game tick per salmon.
 *
 * How it works:
 *  1. The real amount of Water is a decimal number kept by this mod (State.water, 0 to CAPACITY).
 *  2. Each tick exactly one rate is added: +REFILL_PER_TICK in water (or creative), otherwise
 *     -BREATH_PER_TICK (if land breathing is on) and -AIR_SWIM_PER_TICK (if air swimming).
 *  3. The result, rounded up, is written into the vanilla air value. Minecraft sends that to the
 *     player, and the Water bar on screen draws it. Nothing else changes it.
 *  4. At 0 Water, every DROWN_INTERVAL ticks the air value is set to -20 for one tick, which is
 *     how Forge deals a 2-damage drowning hit (it then puts air back to 0).
 *
 * If something else changes the air value (respawning, a command), the meter takes that value.
 * Same rates every tick, no timers or clocks: if the server lags, the meter slows with it, just
 * like vanilla drowning.
 */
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

	/** Players with this tag (/tag @s add salmon_debug) see their Water on the action bar. */
	private static final String DEBUG_TAG = "salmon_debug";

	private WaterMeter() {}

	static void tick(Player player, SalmonOrigin.State state, IPowerContainer powers, boolean inWater, boolean airSwimming) {
		int air = player.m_20146_(); // getAirSupply
		if (air != state.lastAir)    // changed by something else: take it
			state.water = clamp(air);

		boolean refilling = inWater || powers.hasPower(SalmonOrigin.FREE_REFILL.get());
		boolean breathing = !refilling && powers.hasPower(SalmonOrigin.LAND_BREATHING.get());
		double rate = refilling ? REFILL_PER_TICK
				: -(breathing ? BREATH_PER_TICK : 0.0D) - (airSwimming ? AIR_SWIM_PER_TICK : 0.0D);
		state.water = clamp(state.water + rate);

		int newAir = (int) Math.ceil(state.water);
		if (breathing && newAir == 0 && ++state.drownTicks >= DROWN_INTERVAL) {
			state.drownTicks = 0;
			player.m_20301_(-20);    // setAirSupply: Forge deals the hit and resets air to 0
		} else {
			if (newAir > 0 || !breathing)
				state.drownTicks = 0;
			player.m_20301_(newAir); // setAirSupply
		}
		state.lastAir = newAir;

		if (player.m_19880_().contains(DEBUG_TAG)) // getTags
			player.m_5661_(Component.m_237113_("Water " + Math.round(state.water * 10.0D) / 10.0D + " / " + CAPACITY
					+ " (" + (rate >= 0 ? "+" : "") + rate + " per tick)"), true); // displayClientMessage on the action bar
	}

	private static double clamp(double water) {
		return Math.max(0.0D, Math.min(CAPACITY, water));
	}
}
