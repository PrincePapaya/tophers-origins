package com.topher.salmon;

import io.github.edwinmindcraft.apoli.api.component.IPowerContainer;
import io.github.edwinmindcraft.apoli.api.configuration.NoConfiguration;
import io.github.edwinmindcraft.apoli.api.power.configuration.ConfiguredPower;
import io.github.edwinmindcraft.apoli.api.power.factory.PowerFactory;
import io.github.edwinmindcraft.apoli.api.registry.ApoliRegistries;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.extensions.IForgeEntity;
import net.minecraftforge.event.entity.living.LivingBreatheEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/**
 * Salmon origin.
 *
 * Water: stored in the vanilla air value (0-300). The server sends authoritative changes to the
 * HUD, avoiding client-side prediction against Minecraft's synchronized air value.
 *
 * Swim mode: on while sprint-swimming in water, and stays on when you leave the water, so you keep
 * swimming through the air. On land you can also start it with a double jump. It ends when you
 * land, run out of Water or stop swimming in water. While air swimming the game treats you as
 * being in water, so normal swimming movement applies.
 *
 * All the work happens in one event (LivingBreatheEvent), which Minecraft fires once per tick per
 * living entity on each side, right after it has updated water and swimming state and before the
 * entity moves. Non-players return on the first line.
 *
 * NOTE: there is no ForgeGradle build, so the small helpers at the bottom translate readable
 * Minecraft names to their SRG (runtime) names.
 */
@Mod(SalmonOrigin.MOD_ID)
public class SalmonOrigin {
	public static final String MOD_ID = "salmon";

	// ---- Tuning (air units: 300 = full meter, 20 ticks = 1 second) ----
	public static final int MAX_WATER = 300;
	/** Water gained per tick in water (or in creative). 15 = full in 1 second. */
	public static final int REFILL_PER_TICK = 15;
	/** Water lost per tick to breathing out of water. 1.5 = full meter lasts 10 seconds. */
	public static final double BREATH_PER_TICK = 1.5D;
	/** Extra Water lost per tick while air swimming. With breathing, a full meter lasts ~3.3 seconds. */
	public static final double AIR_SWIM_PER_TICK = 3.0D;
	/** Ticks between drowning hits at 0 Water (2 damage each). 10 = 2 hearts per second. */
	public static final int DROWN_INTERVAL = 10;

	public static final DeferredRegister<PowerFactory<?>> POWER_FACTORIES =
			DeferredRegister.create(ApoliRegistries.POWER_FACTORY_KEY, MOD_ID);
	/** Marks a salmon: air becomes Water. */
	public static final RegistryObject<MarkerPower> WATER_BREATHER = POWER_FACTORIES.register("water_breather", MarkerPower::new);
	/** While active (JSON condition), Water drains out of water. */
	public static final RegistryObject<MarkerPower> LAND_BREATHING = POWER_FACTORIES.register("land_breathing", MarkerPower::new);
	/** While active (JSON condition), Water refills even out of water (creative). */
	public static final RegistryObject<MarkerPower> FREE_REFILL = POWER_FACTORIES.register("free_refill", MarkerPower::new);
	/** Active only while the player is out of water, so JSON (the vignette) can react to it. */
	public static final RegistryObject<OutOfWaterPower> OUT_OF_WATER = POWER_FACTORIES.register("out_of_water", OutOfWaterPower::new);

	/** Per-player state. Each side has its own player objects, so the sides never share an entry. */
	static final class State {
		/** Swimming, in water or in the air. */
		boolean swimMode;
		/** Fraction of a Water unit owed on the server, so the drain matches the set rate. */
		double drainOwed;
		/** Ticks spent at 0 Water since the last drowning hit (server). */
		int drownTicks;
		/** Last Water value sent to this player; -1 ensures the initial value is synchronized. */
		int lastSyncedWater = -1;
	}
	private static final Map<Entity, State> STATES = Collections.synchronizedMap(new WeakHashMap<>());

	static State state(Entity player) {
		return STATES.computeIfAbsent(player, p -> new State());
	}

	static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
			new ResourceLocation(MOD_ID, "main"), () -> "3", "3"::equals, "3"::equals);

	public SalmonOrigin() {
		IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
		POWER_FACTORIES.register(modBus);
		CHANNEL.registerMessage(0, StartSwim.class, (msg, buf) -> {}, buf -> new StartSwim(), (msg, ctx) -> handleSwimPacket(ctx, true));
		CHANNEL.registerMessage(1, StopSwim.class, (msg, buf) -> {}, buf -> new StopSwim(), (msg, ctx) -> handleSwimPacket(ctx, false));
		CHANNEL.registerMessage(2, WaterSync.class, (msg, buf) -> buf.writeVarInt(msg.water),
				buf -> new WaterSync(buf.readVarInt()), SalmonOrigin::handleWaterSync,
				Optional.of(NetworkDirection.PLAY_TO_CLIENT));
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, LivingBreatheEvent.class, SalmonOrigin::onBreathe);
		if (FMLEnvironment.dist == Dist.CLIENT)
			SalmonClient.init(modBus);
	}

	static boolean inWater(Entity entity) {
		return ((IForgeEntity) entity).isInFluidType(ForgeMod.WATER_TYPE.get());
	}

	private static void onBreathe(LivingBreatheEvent event) {
		if (!(event.getEntity() instanceof Player player))
			return;
		boolean server = player instanceof ServerPlayer;
		// One power-container lookup per tick, reused for every power check below.
		IPowerContainer powers = IPowerContainer.get(player).orElse(null);
		if (powers == null || !powers.hasPower(WATER_BREATHER.get())) {
			// Not a salmon (or no longer one): undo the forced crawl once, forget the HUD player.
			STATES.remove(player);
			if (player.getForcedPose() == Pose.SWIMMING)
				player.setForcedPose(null);
			if (!server && FMLEnvironment.dist == Dist.CLIENT)
				SalmonClient.forget(player);
			return;
		}

		int water = getAirSupply(player);
		boolean onGround = isOnGround(player);
		boolean inWater = inWater(player);
		State state = state(player);

		// Swim mode: the client decides (it owns movement) and tells the server; the server
		// still ends it on landing or at 0 Water, in case a packet was missed.
		if (server) {
			if (!inWater && (onGround || water <= 0))
				state.swimMode = false;
		} else if (FMLEnvironment.dist == Dist.CLIENT) {
			SalmonClient.updateSwimMode(player, state, inWater, onGround);
		}
		boolean airSwimming = state.swimMode && !inWater;

		// A fish out of water always crawls. Forcing the pose (instead of marking the player as
		// swimming) keeps land movement normal: you can sprint, and jumps are full height.
		Pose pose = !inWater && !airSwimming ? Pose.SWIMMING : null;
		if (player.getForcedPose() != pose)
			player.setForcedPose(pose);
		if (airSwimming) {
			setSwimming(player, true);
			swimInAir(player);
		}

		if (!server) {
			// The server owns Water; this side only handles movement and presentation.
			if (inWater || airSwimming)
				hover(player);
			if (airSwimming) {
				// Swim speed, not crawl speed. Vanilla turns it off without forward movement.
				setSprinting(player, true);
				if (FMLEnvironment.dist == Dist.CLIENT)
					SalmonClient.swirl(player);
			}
			event.setCanBreathe(true);
			event.setCanRefillAir(false);
			return;
		}

		int change = 0;
		boolean drown = false;
		if (inWater || powers.hasPower(FREE_REFILL.get())) {
			change = REFILL_PER_TICK;
			state.drainOwed = 0.0D;
			state.drownTicks = 0;
		} else {
			boolean breathing = powers.hasPower(LAND_BREATHING.get());
			state.drainOwed += (breathing ? BREATH_PER_TICK : 0.0D) + (airSwimming ? AIR_SWIM_PER_TICK : 0.0D);
			int whole = (int) state.drainOwed;
			state.drainOwed -= whole;
			change = -whole;
			// Drowning: a hit every DROWN_INTERVAL ticks at 0 Water, counted per player from the
			// moment Water runs out. If another hit made the player briefly invulnerable, wait
			// for that to end instead of losing the hit.
			if (breathing && water + change <= 0) {
				if (++state.drownTicks >= DROWN_INTERVAL && invulnerabilityTicks(player) <= 10) {
					drown = true;
					state.drownTicks = 0;
				}
			} else {
				state.drownTicks = 0;
			}
		}

		// Forge only accepts positive amounts: gains go through refill, losses through consume.
		int target = drown ? -20 : Math.max(0, Math.min(MAX_WATER, water + change)); // -20 = Forge drowning hit
		event.setCanBreathe(target >= water);
		event.setCanRefillAir(target > water);
		if (target > water)
			event.setRefillAirAmount(target - water);
		else if (target < water)
			event.setConsumeAirAmount(water - target);
		int syncedWater = Math.max(0, Math.min(MAX_WATER, target));
		if (syncedWater != state.lastSyncedWater) {
			state.lastSyncedWater = syncedWater;
			if (player instanceof ServerPlayer serverPlayer)
				CHANNEL.send(PacketDistributor.PLAYER.with(() -> serverPlayer), new WaterSync(syncedWater));
		}
	}

	/** Treat the player as in water for this tick: sprint to swim, hold jump to rise. */
	private static void swimInAir(Player player) {
		setWasTouchingWater(player, true);
		setWasEyeInWater(player, true);
		clearFallDistance(player);
		Vec3 motion = getDeltaMovement(player);
		double lift = isJumping(player) ? 0.04D : 0.0D;
		double lookY = -Math.sin(Math.toRadians(getViewPitch(player)));
		if (lookY > 0.0D && isSprinting(player))
			lift += (lookY - getVerticalComponent(motion)) * 0.06D;
		if (lift != 0.0D)
			setDeltaMovement(player, addMovement(motion, 0.0D, lift, 0.0D));
	}

	/**
	 * Don't sink while idle in water or in the air. Swimming (sprint), jumping and sneaking still
	 * move you up and down as normal. A fast fall into water is slowed over a few ticks.
	 */
	private static void hover(Player player) {
		if (isSprinting(player) || isJumping(player) || isShiftKeyDown(player))
			return;
		Vec3 motion = getDeltaMovement(player);
		double y = getVerticalComponent(motion);
		if (y < 0.0D)
			setDeltaMovement(player, new Vec3(getXComponent(motion), y < -0.1D ? y * 0.5D : 0.0D, getZComponent(motion)));
	}

	/** Sent by the client when swim mode starts (double jump, or swimming in water). */
	public static final class StartSwim {}
	/** Sent by the client when swim mode ends. */
	public static final class StopSwim {}
	/** Server-authoritative Water value for the local player's HUD. */
	public static final class WaterSync {
		final int water;

		WaterSync(int water) {
			this.water = water;
		}
	}

	private static void handleWaterSync(WaterSync message, Supplier<NetworkEvent.Context> ctx) {
		NetworkEvent.Context context = ctx.get();
		context.enqueueWork(() -> {
			if (FMLEnvironment.dist == Dist.CLIENT)
				SalmonClient.setWater(message.water);
		});
		context.setPacketHandled(true);
	}

	private static void handleSwimPacket(Supplier<NetworkEvent.Context> ctx, boolean start) {
		NetworkEvent.Context context = ctx.get();
		ServerPlayer player = context.getSender();
		context.enqueueWork(() -> {
			if (player != null && IPowerContainer.hasPower(player, WATER_BREATHER.get()))
				state(player).swimMode = start && getAirSupply(player) > 0;
		});
		context.setPacketHandled(true);
	}

	/** A power type with no settings. Its only job is to mark the player. */
	public static class MarkerPower extends PowerFactory<NoConfiguration> {
		public MarkerPower() {
			super(NoConfiguration.CODEC);
		}
	}

	/** Active only while out of water. */
	public static class OutOfWaterPower extends MarkerPower {
		@Override
		public boolean isActive(ConfiguredPower<NoConfiguration, ?> configuration, Entity entity) {
			return !inWater(entity) && super.isActive(configuration, entity);
		}
	}

	private static int getAirSupply(Player player) {
		return player.m_20146_();
	}

	private static boolean isOnGround(Player player) {
		return player.m_20096_();
	}

	private static void setSwimming(Player player, boolean swimming) {
		player.m_20282_(swimming);
	}

	private static void setSprinting(Player player, boolean sprinting) {
		player.m_6858_(sprinting);
	}

	private static int invulnerabilityTicks(Player player) {
		return player.f_19802_;
	}

	private static void setWasTouchingWater(Player player, boolean touchingWater) {
		player.f_19798_ = touchingWater;
	}

	private static void setWasEyeInWater(Player player, boolean eyeInWater) {
		player.f_19800_ = eyeInWater;
	}

	private static void clearFallDistance(Player player) {
		player.f_19789_ = 0.0F;
	}

	private static Vec3 getDeltaMovement(Player player) {
		return player.m_20184_();
	}

	private static void setDeltaMovement(Player player, Vec3 movement) {
		player.m_20256_(movement);
	}

	private static boolean isJumping(Player player) {
		return player.f_20899_;
	}

	private static float getViewPitch(Player player) {
		return player.m_146909_();
	}

	private static boolean isSprinting(Player player) {
		return player.m_20142_();
	}

	private static boolean isShiftKeyDown(Player player) {
		return player.m_6144_();
	}

	private static double getXComponent(Vec3 vector) {
		return vector.f_82479_;
	}

	private static double getVerticalComponent(Vec3 vector) {
		return vector.f_82480_;
	}

	private static double getZComponent(Vec3 vector) {
		return vector.f_82481_;
	}

	private static Vec3 addMovement(Vec3 vector, double x, double y, double z) {
		return vector.m_82520_(x, y, z);
	}
}
