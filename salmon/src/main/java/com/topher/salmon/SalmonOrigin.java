package com.topher.salmon;

import io.github.edwinmindcraft.apoli.api.component.IPowerContainer;
import io.github.edwinmindcraft.apoli.api.configuration.NoConfiguration;
import io.github.edwinmindcraft.apoli.api.power.configuration.ConfiguredPower;
import io.github.edwinmindcraft.apoli.api.power.factory.PowerFactory;
import io.github.edwinmindcraft.apoli.api.registry.ApoliRegistries;
import java.util.Collections;
import java.util.Map;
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
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingBreatheEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/**
 * Salmon origin.
 *
 * Water: stored in the vanilla air value (0-100). Only the server changes it; the client HUD reads
 * the synchronized value. The bubble bar is replaced by a Water bar.
 *
 * Swim mode: on while sprint-swimming in water, and stays on when you leave the water, so you keep
 * swimming through the air. On land you can also start it with a double jump. It ends when you
 * land, run out of Water or stop swimming in water. While air swimming the game treats you as
 * being in water, so normal swimming movement applies.
 *
 * LivingBreatheEvent runs once per tick per living entity, after water and swimming state update
 * and before movement. It handles swim behavior and server Water changes (WaterMeter); Minecraft
 * syncs the air value to the player by itself. Non-players return immediately.
 *
 * NOTE: there is no ForgeGradle build, so the small helpers at the bottom translate readable
 * Minecraft names to their SRG (runtime) names.
 */
@Mod(SalmonOrigin.MOD_ID)
public class SalmonOrigin {
	public static final String MOD_ID = "salmon";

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
		/** Fractional Water change not yet representable by the integer air value. */
		double waterDrainRemainder;
		/** Game ticks' worth of real time spent at zero Water since the last drowning hit. */
		double drownTicks;
		/** When the server last updated this player's Water (System.nanoTime), 0 = never. */
		long lastUpdateNanos;
		/** salmon_debug timings (server): Salmon's own code, and this player's whole tick, last tick. */
		long handlerNanos, playerTickStart, playerTickNanos;
		/** Values from the last server update, for the salmon_debug readout. */
		int debugBefore, debugAfter;
		double debugRate, debugTicks;
		boolean debugBreathing, debugRefilling;
	}
	private static final Map<Entity, State> STATES = Collections.synchronizedMap(new WeakHashMap<>());

	static State state(Entity player) {
		return STATES.computeIfAbsent(player, p -> new State());
	}

	static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
			new ResourceLocation(MOD_ID, "main"), () -> "2", "2"::equals, "2"::equals);

	public SalmonOrigin() {
		IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
		POWER_FACTORIES.register(modBus);
		CHANNEL.registerMessage(0, StartSwim.class, (msg, buf) -> {}, buf -> new StartSwim(), (msg, ctx) -> handleSwimPacket(ctx, true));
		CHANNEL.registerMessage(1, StopSwim.class, (msg, buf) -> {}, buf -> new StopSwim(), (msg, ctx) -> handleSwimPacket(ctx, false));
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, LivingBreatheEvent.class, SalmonOrigin::onBreathe);
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, TickEvent.ServerTickEvent.class, WaterMeter::onServerTick);
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, TickEvent.PlayerTickEvent.class, SalmonOrigin::onPlayerTick);
		if (FMLEnvironment.dist == Dist.CLIENT)
			SalmonClient.init(modBus);
	}

	static boolean inWater(Entity entity) {
		return ((IForgeEntity) entity).isInFluidType(ForgeMod.WATER_TYPE.get());
	}

	/** Only does work while someone has salmon_debug on: times each debugged player's tick. */
	private static void onPlayerTick(TickEvent.PlayerTickEvent event) {
		if (!WaterMeter.debugging || !(event.player instanceof ServerPlayer))
			return;
		State state = STATES.get(event.player);
		if (state == null)
			return;
		if (event.phase == TickEvent.Phase.START)
			state.playerTickStart = System.nanoTime();
		else
			state.playerTickNanos = System.nanoTime() - state.playerTickStart;
	}

	private static void onBreathe(LivingBreatheEvent event) {
		if (!(event.getEntity() instanceof Player player))
			return;
		long startNanos = System.nanoTime();
		boolean server = player instanceof ServerPlayer;
		// One power-container lookup per tick, reused for every power check below.
		IPowerContainer powers = IPowerContainer.get(player).orElse(null);
		if (powers == null || !powers.hasPower(WATER_BREATHER.get())) {
			// Not a salmon (or no longer one): undo the forced crawl once, forget the HUD player.
			if (player.getForcedPose() == Pose.SWIMMING && STATES.remove(player) != null)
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
			SalmonClient.updateSwimMode(player, state, inWater, onGround, water);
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
		WaterMeter.update(player, water, state, event, powers, inWater, onGround, airSwimming);
		state.handlerNanos = System.nanoTime() - startNanos;
		WaterMeter.debugIfTagged(player, state, inWater, onGround, airSwimming);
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
