package com.topher.salmon;

import com.mojang.serialization.Codec;
import io.github.apace100.apoli.util.HudRender;
import io.github.edwinmindcraft.apoli.api.IDynamicFeatureConfiguration;
import io.github.edwinmindcraft.apoli.api.component.IPowerContainer;
import io.github.edwinmindcraft.apoli.api.configuration.NoConfiguration;
import io.github.edwinmindcraft.apoli.api.power.IHudRenderedPower;
import io.github.edwinmindcraft.apoli.api.power.configuration.ConfiguredPower;
import io.github.edwinmindcraft.apoli.api.power.factory.PowerFactory;
import io.github.edwinmindcraft.apoli.api.registry.ApoliRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.extensions.IForgeEntity;
import net.minecraftforge.event.entity.living.LivingBreatheEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/**
 * Salmon origin.
 *
 * The salmon's Water is stored in the vanilla air value (0-300). Only the server changes it; Minecraft
 * sends it to the player every 2 ticks, so the Water meter moves smoothly and never fights itself.
 * The vanilla bubble bar is hidden (see SalmonClient) and the Water meter is drawn by Apoli
 * through the salmon:water_meter power.
 *
 * NOTE: there is no ForgeGradle build here. Minecraft members are called by their SRG (runtime)
 * names, e.g. m_20146_ = getAirSupply. The names are listed in stubs/.../Entity.java.
 */
@Mod(SalmonOrigin.MOD_ID)
public class SalmonOrigin {
	public static final String MOD_ID = "salmon";

	// ---- Tuning (air units: 300 = full meter, 20 ticks = 1 second) ----
	public static final int MAX_WATER = 300;
	/** Water gained per tick while touching water. 15 = full in 1 second. */
	public static final int REFILL_PER_TICK = 15;
	/** Water lost per 2 ticks to breathing on land. 3 = 1.5 per tick = full meter lasts 10 seconds. */
	public static final int BREATH_PER_2_TICKS = 3;
	/** Extra water lost per tick while swimming through the air (off the ground). Total with breathing: ~3.3 seconds. */
	public static final int AIR_SWIM_PER_TICK = 3;
	/** Ticks between drowning hits when out of water (2 damage = 1 heart each). 10 = 2 hearts per second. */
	public static final int DROWN_INTERVAL = 10;

	public static final DeferredRegister<PowerFactory<?>> POWER_FACTORIES =
			DeferredRegister.create(ApoliRegistries.POWER_FACTORY_KEY, MOD_ID);

	/** Marks the player as a salmon: air becomes Water. */
	public static final RegistryObject<MarkerPower> WATER_BREATHER =
			POWER_FACTORIES.register("water_breather", MarkerPower::new);
	/** While active (use a JSON condition), Water drains on land. */
	public static final RegistryObject<MarkerPower> LAND_BREATHING =
			POWER_FACTORIES.register("land_breathing", MarkerPower::new);
	/** While active, the salmon moves through air the way it moves through water. */
	public static final RegistryObject<MarkerPower> AIR_SWIM =
			POWER_FACTORIES.register("air_swim", MarkerPower::new);
	/** Draws the Water meter on the HUD. */
	public static final RegistryObject<WaterMeterPower> WATER_METER =
			POWER_FACTORIES.register("water_meter", WaterMeterPower::new);

	public SalmonOrigin() {
		POWER_FACTORIES.register(FMLJavaModLoadingContext.get().getModEventBus());
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, LivingBreatheEvent.class, SalmonOrigin::onBreathe);
		if (FMLEnvironment.dist == Dist.CLIENT)
			SalmonClient.init(FMLJavaModLoadingContext.get().getModEventBus());
	}

	/**
	 * Fired once per tick for every living entity on both client and server, after vanilla has
	 * updated its water and swimming state and before the entity moves.
	 */
	private static void onBreathe(LivingBreatheEvent event) {
		LivingEntity entity = event.getEntity();
		if (!IPowerContainer.hasPower(entity, WATER_BREATHER.get()))
			return;

		int water = entity.m_20146_(); // getAirSupply
		boolean inWater = ((IForgeEntity) entity).isInFluidType(ForgeMod.WATER_TYPE.get());
		boolean airSwim = !inWater && water > 0 && IPowerContainer.hasPower(entity, AIR_SWIM.get());
		if (!inWater && entity instanceof Player) {
			entity.m_20282_(true); // setSwimming: a fish out of water always crawls
			if (airSwim)
				swimInAir(entity);
		}

		if (!(entity instanceof ServerPlayer)) {
			// Client: never change the Water value here. The server is the only writer and sends it
			// every 2 ticks, so the client and server can't disagree and make the meter stutter.
			if (FMLEnvironment.dist == Dist.CLIENT) {
				SalmonClient.seen(entity);
				if (airSwim && !entity.m_20096_()) // onGround
					SalmonClient.swirl(entity);
			}
			event.setCanBreathe(true);
			event.setCanRefillAir(false);
			return;
		}

		int tick = entity.f_19797_; // tickCount
		int change = 0;
		boolean drown = false;
		if (inWater) {
			change = REFILL_PER_TICK;
		} else {
			if (airSwim && !entity.m_20096_()) // onGround: only costs Water while actually off the ground
				change -= AIR_SWIM_PER_TICK;
			if (IPowerContainer.hasPower(entity, LAND_BREATHING.get())) {
				change -= (tick % 2 == 0) ? BREATH_PER_2_TICKS - BREATH_PER_2_TICKS / 2 : BREATH_PER_2_TICKS / 2;
				drown = water + change <= 0 && tick % DROWN_INTERVAL == 0;
			}
		}

		// Server: we own the air value. Forge only accepts positive amounts, so a gain goes through
		// the refill path and a loss through the consume path.
		int target = drown ? -20 : Math.max(0, Math.min(MAX_WATER, water + change)); // -20 = Forge drowning hit
		if (target > water) {
			event.setCanBreathe(true);
			event.setCanRefillAir(true);
			event.setRefillAirAmount(target - water);
		} else if (target < water) {
			event.setCanBreathe(false);
			event.setConsumeAirAmount(water - target);
		} else {
			event.setCanBreathe(true);
			event.setCanRefillAir(false);
		}
	}

	/**
	 * Out of water (with Water left), the game treats the salmon as being in water for this tick, so all the
	 * normal water movement applies: sprint to swim, sink slowly, hold jump to rise.
	 */
	private static void swimInAir(LivingEntity entity) {
		entity.f_19798_ = true;  // wasTouchingWater
		entity.f_19800_ = true;  // wasEyeInWater, lets the client start and keep sprint-swimming
		entity.f_19789_ = 0.0F;  // fallDistance
		Vec3 motion = entity.m_20184_(); // getDeltaMovement
		double lift = 0.0D;
		// Vanilla only swims upward while there is water above you. Do the same lift in air.
		double lookY = -Math.sin(Math.toRadians(entity.m_146909_())); // getXRot
		if (entity.m_20142_() && lookY > 0.0D) // isSprinting
			lift += (lookY - motion.f_82480_) * 0.06D;
		// Vanilla "jump in water" (swim up) only works with real water. Same push here.
		if (entity.f_20899_) // jumping
			lift += 0.04D;
		if (lift != 0.0D)
			entity.m_20256_(motion.m_82520_(0.0D, lift, 0.0D)); // setDeltaMovement(add)
	}

	/** A power type with no settings. Its only job is to mark the player. */
	public static class MarkerPower extends PowerFactory<NoConfiguration> {
		public MarkerPower() {
			super(NoConfiguration.CODEC);
		}
	}

	public record WaterMeterConfiguration(HudRender hudRender) implements IDynamicFeatureConfiguration {
		public static final Codec<WaterMeterConfiguration> CODEC =
				HudRender.CODEC.fieldOf("hud_render").xmap(WaterMeterConfiguration::new, WaterMeterConfiguration::hudRender).codec();
	}

	/** Shows the Water (vanilla air) as an Apoli resource-style bar while it is not full. */
	public static class WaterMeterPower extends PowerFactory<WaterMeterConfiguration> implements IHudRenderedPower<WaterMeterConfiguration> {
		public WaterMeterPower() {
			super(WaterMeterConfiguration.CODEC);
		}

		@Override
		public HudRender getRenderSettings(ConfiguredPower<WaterMeterConfiguration, ?> configuration, Entity player) {
			return configuration.getConfiguration().hudRender();
		}

		@Override
		public float getFill(ConfiguredPower<WaterMeterConfiguration, ?> configuration, Entity player) {
			return Math.max(0, Math.min(MAX_WATER, player.m_20146_())) / (float) MAX_WATER;
		}

		@Override
		public boolean shouldRender(ConfiguredPower<WaterMeterConfiguration, ?> configuration, Entity player) {
			return false; // SalmonClient draws the bar in the air bubbles' spot instead.
		}
	}
}
