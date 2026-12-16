package com.topher.salmon;

import java.util.Collections;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingBreatheEvent;

/** Server-owned Water rules; the vanilla air value stores 0 through 100. */
final class WaterMeter {
	static final int CAPACITY = 100;
	// Entity.DATA_AIR_SUPPLY_ID in Minecraft 1.20.1.
	private static final int AIR_DATA_ID = 1;
	/** 15 Water units per game tick. */
	private static final int REFILL_PER_TICK = 15;
	/** Land drain: 4.5 Water units per game tick. */
	private static final double BREATH_PER_TICK = 4.5D;
	/** Additional air-swim drain: 9 Water units per game tick. */
	private static final double AIR_SWIM_PER_TICK = 9.0D;
	/** Drowning damage interval in game ticks. */
	private static final int DROWN_INTERVAL = 10;

	private WaterMeter() {}

	static void update(Player player, int water, SalmonOrigin.State state, LivingBreatheEvent event,
			boolean inWater, boolean freeRefill, boolean breathesOnLand, boolean airSwimming) {
		if (!(player instanceof ServerPlayer serverPlayer)) {
			event.setCanBreathe(true);
			event.setCanRefillAir(false);
			return;
		}

		int target;

		if (inWater || freeRefill) {
			state.waterDrainRemainder = 0.0D;
			state.drownTicks = 0;
			target = Math.min(CAPACITY, water + REFILL_PER_TICK);
		} else {
			double drain = (breathesOnLand ? BREATH_PER_TICK : 0.0D)
					+ (airSwimming ? AIR_SWIM_PER_TICK : 0.0D);
			state.waterDrainRemainder += drain;
			int wholeDrain = (int) state.waterDrainRemainder;
			state.waterDrainRemainder -= wholeDrain;
			target = Math.max(0, Math.min(CAPACITY, water - wholeDrain));

			if (breathesOnLand && target == 0) {
				state.drownTicks++;
				if (state.drownTicks >= DROWN_INTERVAL && serverPlayer.f_19802_ <= 10) {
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

	static void syncAfterTick(TickEvent.PlayerTickEvent event, SalmonOrigin.State state) {
		if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player))
			return;

		int water = player.m_20146_();
		if (water == state.lastSentWater)
			return;
		state.lastSentWater = water;
		player.f_8906_.m_9829_(new ClientboundSetEntityDataPacket(player.m_19879_(),
				Collections.singletonList(new SynchedEntityData.DataValue<>(AIR_DATA_ID,
						EntityDataSerializers.f_135028_, water))));
	}
}
