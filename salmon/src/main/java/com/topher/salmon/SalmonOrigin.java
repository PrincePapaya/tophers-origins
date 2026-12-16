package com.topher.salmon;

import io.github.edwinmindcraft.apoli.api.component.IPowerContainer;
import io.github.edwinmindcraft.apoli.api.configuration.NoConfiguration;
import io.github.edwinmindcraft.apoli.api.power.configuration.ConfiguredPower;
import io.github.edwinmindcraft.apoli.api.power.factory.PowerFactory;
import io.github.edwinmindcraft.apoli.api.registry.ApoliRegistries;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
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
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/**
 * Salmon origin.
 *
 * Water: stored in the vanilla air value (0-300). Only the server changes it; Minecraft sends it
 * to the player every 2 ticks. The bubble bar is replaced by a Water bar (see SalmonClient).
 *
 * Air Swim: double jump while airborne out of water. Until you land, touch water or run out of
 * Water, the game treats you as being in water, so normal swimming movement applies.
 *
 * All the work happens in one event (LivingBreatheEvent), which Minecraft fires once per tick per
 * living entity on each side, right after it has updated water and swimming state and before the
 * entity moves. Non-players return on the first line.
 *
 * NOTE: there is no ForgeGradle build. Minecraft members are called by their SRG (runtime) names,
 * e.g. m_20146_ = getAirSupply. See the comments next to each call and stubs/.../Entity.java.
 */
@Mod(SalmonOrigin.MOD_ID)
public class SalmonOrigin {
	public static final String MOD_ID = "salmon";

	// ---- Tuning (air units: 300 = full meter, 20 ticks = 1 second) ----
	public static final int MAX_WATER = 300;
	/** Water gained per tick in water (or in creative). 15 = full in 1 second. */
	public static final int REFILL_PER_TICK = 15;
	/** Water lost per 2 ticks to breathing on land. 3 = full meter lasts 10 seconds. */
	public static final int BREATH_PER_2_TICKS = 3;
	/** Extra Water lost per tick while air swimming. Total with breathing: ~3.3 seconds. */
	public static final int AIR_SWIM_PER_TICK = 3;
	/** Ticks between drowning hits at 0 Water (2 damage each). 10 = 2 hearts per second. */
	public static final int DROWN_INTERVAL = 10;

	public static final DeferredRegister<PowerFactory<?>> POWER_FACTORIES =
			DeferredRegister.create(ApoliRegistries.POWER_FACTORY_KEY, MOD_ID);
	/** Marks a salmon: air becomes Water. */
	public static final RegistryObject<MarkerPower> WATER_BREATHER = POWER_FACTORIES.register("water_breather", MarkerPower::new);
	/** While active (JSON condition), Water drains on land. */
	public static final RegistryObject<MarkerPower> LAND_BREATHING = POWER_FACTORIES.register("land_breathing", MarkerPower::new);
	/** While active (JSON condition), Water refills even out of water (creative). */
	public static final RegistryObject<MarkerPower> FREE_REFILL = POWER_FACTORIES.register("free_refill", MarkerPower::new);
	/** Active only while the player is air swimming, so JSON (e.g. the vignette) can react to it. */
	public static final RegistryObject<AirSwimPower> AIR_SWIM = POWER_FACTORIES.register("air_swim", AirSwimPower::new);

	/** Players currently air swimming. Each side keeps its own entries. */
	static final Set<Entity> AIR_SWIMMERS = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

	static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
			new ResourceLocation(MOD_ID, "main"), () -> "1", "1"::equals, "1"::equals);

	public SalmonOrigin() {
		IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
		POWER_FACTORIES.register(modBus);
		CHANNEL.registerMessage(0, StartAirSwim.class, (msg, buf) -> {}, buf -> new StartAirSwim(), SalmonOrigin::handleStartAirSwim);
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, LivingBreatheEvent.class, SalmonOrigin::onBreathe);
		if (FMLEnvironment.dist == Dist.CLIENT)
			SalmonClient.init(modBus);
	}

	private static void onBreathe(LivingBreatheEvent event) {
		if (!(event.getEntity() instanceof Player player) || !IPowerContainer.hasPower(player, WATER_BREATHER.get()))
			return;

		int water = player.m_20146_();          // getAirSupply
		boolean onGround = player.m_20096_();   // onGround
		boolean inWater = ((IForgeEntity) player).isInFluidType(ForgeMod.WATER_TYPE.get());

		if (inWater || onGround || water <= 0)
			AIR_SWIMMERS.remove(player);
		boolean airSwimming = AIR_SWIMMERS.contains(player);
		if (!inWater) {
			player.m_20282_(true);              // setSwimming: a fish out of water always crawls
			if (airSwimming)
				swimInAir(player);
		}

		if (!(player instanceof ServerPlayer)) {
			// Client: show and steer, but never change Water. The server is the only writer,
			// so the two sides can't disagree and make the meter stutter.
			if (FMLEnvironment.dist == Dist.CLIENT)
				SalmonClient.tick(player, inWater, onGround, water, airSwimming);
			event.setCanBreathe(true);
			event.setCanRefillAir(false);
			return;
		}

		int change;
		boolean drown = false;
		if (inWater || IPowerContainer.hasPower(player, FREE_REFILL.get())) {
			change = REFILL_PER_TICK;
		} else {
			change = airSwimming ? -AIR_SWIM_PER_TICK : 0;
			if (IPowerContainer.hasPower(player, LAND_BREATHING.get())) {
				int tick = player.f_19797_;     // tickCount
				change -= (tick & 1) == 0 ? BREATH_PER_2_TICKS - BREATH_PER_2_TICKS / 2 : BREATH_PER_2_TICKS / 2;
				drown = water + change <= 0 && tick % DROWN_INTERVAL == 0;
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
	}

	/** Treat the player as in water for this tick: sprint to swim, sink slowly, hold jump to rise. */
	private static void swimInAir(Player player) {
		player.f_19798_ = true;  // wasTouchingWater
		player.f_19800_ = true;  // wasEyeInWater, lets the client start and keep sprint-swimming
		player.f_19789_ = 0.0F;  // fallDistance
		Vec3 motion = player.m_20184_();                              // getDeltaMovement
		double lift = player.f_20899_ ? 0.04D : 0.0D;                 // jumping: vanilla "swim up"
		double lookY = -Math.sin(Math.toRadians(player.m_146909_())); // getXRot
		if (lookY > 0.0D && player.m_20142_())                         // isSprinting: swim toward where you look
			lift += (lookY - motion.f_82480_) * 0.06D;
		if (lift != 0.0D)
			player.m_20256_(motion.m_82520_(0.0D, lift, 0.0D));       // setDeltaMovement(add)
	}

	/** Sent by the client when the player double jumps. */
	public static final class StartAirSwim {}

	private static void handleStartAirSwim(StartAirSwim msg, Supplier<NetworkEvent.Context> ctx) {
		NetworkEvent.Context context = ctx.get();
		ServerPlayer player = context.getSender();
		context.enqueueWork(() -> {
			if (player != null && player.m_20146_() > 0 && !player.m_20096_()
					&& !((IForgeEntity) player).isInFluidType(ForgeMod.WATER_TYPE.get())
					&& IPowerContainer.hasPower(player, WATER_BREATHER.get()))
				AIR_SWIMMERS.add(player);
		});
		context.setPacketHandled(true);
	}

	/** A power type with no settings. Its only job is to mark the player. */
	public static class MarkerPower extends PowerFactory<NoConfiguration> {
		public MarkerPower() {
			super(NoConfiguration.CODEC);
		}
	}

	/** Active only while air swimming. */
	public static class AirSwimPower extends MarkerPower {
		@Override
		public boolean isActive(ConfiguredPower<NoConfiguration, ?> configuration, Entity entity) {
			return AIR_SWIMMERS.contains(entity) && super.isActive(configuration, entity);
		}
	}
}
