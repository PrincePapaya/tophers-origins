package com.topher.salmon;

import io.github.edwinmindcraft.apoli.api.component.IPowerContainer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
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

	/** True while at least one player had salmon_debug last tick; gates the timing listeners. */
	static volatile boolean debugging = false;
	private static boolean debuggedThisTick = false;
	private static long serverTickStart, serverTickNanos;

	private WaterMeter() {}

	/** Times the whole server tick, for the debug readout. Two clock reads per tick. */
	static void onServerTick(TickEvent.ServerTickEvent event) {
		if (event.phase == TickEvent.Phase.START) {
			serverTickStart = System.nanoTime();
		} else {
			serverTickNanos = System.nanoTime() - serverTickStart;
			debugging = debuggedThisTick;
			debuggedThisTick = false;
		}
	}

	/** Real time in one game tick at the normal 20 ticks per second. */
	private static final double NANOS_PER_TICK = 50_000_000.0D;
	/** Most game ticks of time counted for one update (after a pause or a big lag spike). */
	private static final double MAX_TICKS_PER_UPDATE = 4.0D;
	/** Players with this tag (/tag @s add salmon_debug) see a live Water readout. */
	private static final String DEBUG_TAG = "salmon_debug";

	/**
	 * Server only. Minecraft already sends the air value to the player every tick it changes, so
	 * no extra packet is needed. Powers are only checked when they matter (out of water).
	 *
	 * The rates above are per game tick at 20 ticks per second, but they are applied by real time
	 * passed. A busy server runs fewer ticks per second, while your movement (done by your own
	 * game) stays at full speed; counting ticks made the meter speed up and slow down with server
	 * lag. Counting real time keeps it steady.
	 */
	static void update(Player player, int water, SalmonOrigin.State state, LivingBreatheEvent event,
			IPowerContainer powers, boolean inWater, boolean onGround, boolean airSwimming) {
		long now = System.nanoTime();
		double ticks = state.lastUpdateNanos == 0L ? 1.0D
				: Math.min(MAX_TICKS_PER_UPDATE, (now - state.lastUpdateNanos) / NANOS_PER_TICK);
		state.lastUpdateNanos = now;

		int target;
		boolean refilling = inWater || powers.hasPower(SalmonOrigin.FREE_REFILL.get());
		boolean breathesOnLand = false;
		double rate; // Water per game tick, + gains, - losses
		if (refilling) {
			if (state.waterDrainRemainder < 0.0D)
				state.waterDrainRemainder = 0.0D;
			state.drownTicks = 0.0D;
			rate = REFILL_PER_TICK;
			target = Math.min(CAPACITY, water + takeWhole(state, rate * ticks));
		} else {
			if (state.waterDrainRemainder > 0.0D)
				state.waterDrainRemainder = 0.0D;
			breathesOnLand = powers.hasPower(SalmonOrigin.LAND_BREATHING.get());
			rate = -((breathesOnLand ? BREATH_PER_TICK : 0.0D) + (airSwimming ? AIR_SWIM_PER_TICK : 0.0D));
			target = Math.max(0, Math.min(CAPACITY, water + takeWhole(state, rate * ticks)));

			if (breathesOnLand && target == 0) {
				state.drownTicks += ticks;
				if (state.drownTicks >= DROWN_INTERVAL && player.f_19802_ <= 10) { // invulnerableTime
					target = -20; // Forge deals the drowning hit at -20 and resets to 0
					state.drownTicks = 0.0D;
				}
			} else {
				state.drownTicks = 0.0D;
			}
		}

		int change = target - water;
		event.setCanBreathe(change >= 0);
		event.setCanRefillAir(change > 0);
		if (change > 0)
			event.setRefillAirAmount(change);
		else if (change < 0)
			event.setConsumeAirAmount(-change);

		// Kept for the debug readout, which runs after Salmon's timing is taken.
		state.debugBefore = water;
		state.debugAfter = target;
		state.debugRate = rate;
		state.debugTicks = ticks;
		state.debugBreathing = breathesOnLand;
		state.debugRefilling = refilling;
	}

	/** Adds Water to the remainder and takes out the whole units (rounding toward zero). */
	private static int takeWhole(SalmonOrigin.State state, double amount) {
		state.waterDrainRemainder += amount;
		int whole = (int) state.waterDrainRemainder;
		state.waterDrainRemainder -= whole;
		return whole;
	}

	/**
	 * salmon_debug readout on the action bar. Called after Salmon's own timing is measured, so the
	 * readout's cost isn't counted as Salmon's. Timings: "salmon" = this mod's code for you,
	 * "you" = your whole player tick (every mod), "server" = the whole server tick (50 ms = 20 TPS).
	 * Nothing is written to the log: log writes were causing the spikes they were meant to measure.
	 */
	static void debugIfTagged(Player player, SalmonOrigin.State state, boolean inWater, boolean onGround, boolean airSwimming) {
		if (!player.m_19880_().contains(DEBUG_TAG)) // getTags
			return;
		debuggedThisTick = true;
		StringBuilder line = new StringBuilder(128)
				.append("Water ").append(state.debugBefore).append("->").append(state.debugAfter)
				.append(' ').append(state.debugRate >= 0 ? "+" : "").append(round(state.debugRate, 10)).append("/t | ")
				.append(round(20.0D / Math.max(state.debugTicks, 0.05D), 10)).append(" TPS | salmon ")
				.append(round(state.handlerNanos / 1.0E6D, 1000)).append(" ms, you ")
				.append(round(state.playerTickNanos / 1.0E6D, 10)).append(" ms, server ")
				.append(round(serverTickNanos / 1.0E6D, 10)).append(" ms | ")
				.append(inWater ? "water " : "").append(onGround ? "ground " : "air ")
				.append(airSwimming ? "airswim " : "").append(state.debugBreathing ? "breathing " : "")
				.append(state.debugRefilling ? "refill" : "");
		player.m_5661_(Component.m_237113_(line.toString()), true); // displayClientMessage(literal, action bar)
	}

	private static double round(double value, int scale) {
		return Math.round(value * scale) / (double) scale;
	}
}
