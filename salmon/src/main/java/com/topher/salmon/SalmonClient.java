package com.topher.salmon;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RenderBlockScreenEffectEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.extensions.IForgeEntity;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Client-only. Never loaded on a dedicated server.
 *  - Water bar where the air bubbles go (bubbles hidden).
 *  - No underwater fog or underwater screen tint.
 *  - Swim mode (double jump or swimming out of water), and the water swirl while air swimming.
 */
public final class SalmonClient {
	/** Origins' resource bar sheet; row 1 is the blue water-drop bar. */
	private static final ResourceLocation BAR_TEXTURE = new ResourceLocation("origins", "textures/gui/resource_bar.png");
	private static final int BAR_V = 8 + 1 * 10;

	/**
	 * The local player while it is a salmon. Set every tick it is one, cleared when it stops being
	 * one or leaves the world. The HUD and fog checks read this instead of asking Apoli every frame,
	 * and it keeps working while the game is paused.
	 */
	private static LocalPlayer salmon = null;
	/** Jump was released while airborne, so the next press is a double jump. */
	private static boolean jumpArmed = false;
	private static ParticleOptions drop;
	/** Water as displayed on the HUD; the server-synced air value remains authoritative. */
	private static double shownWater = SalmonOrigin.MAX_WATER;
	private static long lastWaterRenderNanos;

	private SalmonClient() {}

	static void init(IEventBus modBus) {
		modBus.addListener(EventPriority.NORMAL, false, RegisterGuiOverlaysEvent.class,
				e -> e.registerAbove(VanillaGuiOverlay.AIR_LEVEL.id(), "salmon_water", SalmonClient::renderWaterBar));
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, RenderGuiOverlayEvent.Pre.class, SalmonClient::onRenderOverlay);
		MinecraftForge.EVENT_BUS.addListener(EventPriority.LOW, false, ViewportEvent.RenderFog.class, SalmonClient::onRenderFog);
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, RenderBlockScreenEffectEvent.class, SalmonClient::onScreenEffect);
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, MovementInputUpdateEvent.class, SalmonClient::onMovementInput);
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ClientPlayerNetworkEvent.LoggingOut.class, e -> {
			salmon = null;
			shownWater = SalmonOrigin.MAX_WATER;
			lastWaterRenderNanos = 0L;
		});
	}

	/**
	 * Once per tick for the local player, before it moves. Swim mode starts when you swim in water
	 * (and carries on into the air) or when you double jump on land: leave the ground, let go of
	 * jump, press it again. It ends when you land, stop swimming in water or run out of Water.
	 */
	static void updateSwimMode(Player player, SalmonOrigin.State state, boolean inWater, boolean onGround, int water) {
		if (!(player instanceof LocalPlayer local))
			return;
		if (salmon != local) {
			shownWater = clampWater(local.m_20146_());
			lastWaterRenderNanos = 0L;
		}
		salmon = local;
		boolean mode = state.swimMode;
		if (inWater) {
			mode = local.m_6069_();          // isSwimming (sprint-swimming)
			jumpArmed = false;
		} else if (onGround || water <= 0) {
			mode = false;
			jumpArmed = false;
		} else if (!mode) {
			if (!local.f_20899_)             // jumping (jump key)
				jumpArmed = true;
			else if (jumpArmed) {
				jumpArmed = false;
				mode = true;
			}
		}
		if (mode != state.swimMode) {
			state.swimMode = mode;
			SalmonOrigin.CHANNEL.sendToServer(mode ? new SalmonOrigin.StartSwim() : new SalmonOrigin.StopSwim());
		}
	}

	/** Called for non-salmon players: stop treating this one as the local salmon. */
	static void forget(Player player) {
		if (player == salmon) {
			salmon = null;
			shownWater = SalmonOrigin.MAX_WATER;
			lastWaterRenderNanos = 0L;
		}
	}

	private static int clampWater(int water) {
		return Math.max(0, Math.min(SalmonOrigin.MAX_WATER, water));
	}

	/**
	 * Two spirals of dripstone water drops around an air-swimming salmon. The drops don't fall:
	 * they drift back along the path you swam, or straight down while you float in place.
	 */
	static void swirl(Player player) {
		if (drop == null)
			drop = (ParticleOptions) ForgeRegistries.PARTICLE_TYPES.getValue(new ResourceLocation("minecraft", "falling_dripstone_water"));
		Vec3 motion = player.m_20184_();                     // getDeltaMovement
		double mx = motion.f_82479_, my = motion.f_82480_, mz = motion.f_82481_;
		double speed = Math.sqrt(mx * mx + my * my + mz * mz);
		// Direction the drops travel (unit vector) and how fast.
		double dx, dy, dz, drift;
		if (speed < 0.05D) {
			dx = 0.0D; dy = -1.0D; dz = 0.0D; drift = 0.1D;   // floating: spiral straight down
		} else {
			dx = -mx / speed; dy = -my / speed; dz = -mz / speed; drift = speed * 0.5D;
		}
		// Two unit vectors across that direction, for the ring the drops start on.
		double ux = -dz, uz = dx, uy = 0.0D;
		double len = Math.sqrt(ux * ux + uz * uz);
		if (len < 1.0E-3D) { ux = 1.0D; uz = 0.0D; len = 1.0D; }
		ux /= len; uz /= len;
		double wx = dy * uz - dz * uy, wy = dz * ux - dx * uz, wz = dx * uy - dy * ux;

		ParticleEngine engine = Minecraft.m_91087_().f_91061_;          // getInstance().particleEngine
		double x = player.m_20185_(), y = player.m_20186_() + 0.15D, z = player.m_20189_(); // getX, getY, getZ
		double angle = player.f_19797_ * 0.6D;                          // tickCount
		for (int arm = 0; arm < 2; arm++) {
			double a = angle + arm * Math.PI;
			double cos = Math.cos(a) * 0.45D, sin = Math.sin(a) * 0.45D;
			Particle particle = engine.m_107395_(drop, x + cos * ux + sin * wx, y + cos * uy + sin * wy,
					z + cos * uz + sin * wz, 0.0D, 0.0D, 0.0D);        // makeParticle
			if (particle == null)
				continue;
			particle.f_107226_ = 0.0F;                                  // gravity
			particle.f_107215_ = dx * drift;                            // xd
			particle.f_107216_ = dy * drift;                            // yd
			particle.f_107217_ = dz * drift;                            // zd
			particle.m_107257_(20);                                     // setLifetime: 1 second
			engine.m_107344_(particle);                                 // add
		}
	}

	/** Crawling on land: holding sprint (or already sprinting) moves at full sprint speed. */
	private static void onMovementInput(MovementInputUpdateEvent event) {
		LocalPlayer player = salmon;
		if (player == null || player.getForcedPose() != Pose.SWIMMING)
			return;
		Input input = event.getInput();
		if (input.f_108573_)                                            // shiftKeyDown: keep sneak speed
			return;
		if (player.m_20142_() || Minecraft.m_91087_().f_91066_.f_92091_.m_90857_()) { // isSprinting, sprint key
			// Undo the crawl slowdown so sprinting can start and keeps full speed.
			input.f_108567_ = Math.signum(input.f_108567_);             // forwardImpulse
			input.f_108566_ = Math.signum(input.f_108566_);             // leftImpulse
		}
	}

	/** Same spot and spacing as vanilla's air bubbles (ForgeGui#renderAir). */
	private static void renderWaterBar(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
		LocalPlayer player = salmon;
		if (player == null)
			return;
		int water = clampWater(player.m_20146_()); // getAirSupply
		long now = System.nanoTime();
		if (lastWaterRenderNanos == 0L) {
			shownWater = water;
		} else {
			double elapsed = Math.min(0.1D, (now - lastWaterRenderNanos) / 1.0E9D);
			shownWater += (water - shownWater) * (1.0D - Math.exp(-elapsed / 0.1D));
		}
		lastWaterRenderNanos = now;
		if (water >= SalmonOrigin.MAX_WATER && shownWater > SalmonOrigin.MAX_WATER - 1) {
			shownWater = SalmonOrigin.MAX_WATER;
			return;
		}
		int barX = width / 2 + 91 - 71;
		int top = height - gui.rightHeight;
		int fill = (int) Math.round(shownWater * 71.0D / SalmonOrigin.MAX_WATER);
		graphics.m_280218_(BAR_TEXTURE, barX, top + 2, 0, 0, 71, 5);       // blit: background
		graphics.m_280218_(BAR_TEXTURE, barX, top, 0, BAR_V, fill, 8);     // fill
		graphics.m_280218_(BAR_TEXTURE, barX - 10, top, 73, BAR_V, 8, 8);  // water drop icon
		gui.rightHeight += 10;
	}

	private static void onRenderOverlay(RenderGuiOverlayEvent.Pre event) {
		if (salmon != null && VanillaGuiOverlay.AIR_LEVEL.id().equals(event.getOverlay().id()))
			event.setCanceled(true);
	}

	private static void onRenderFog(ViewportEvent.RenderFog event) {
		LocalPlayer player = salmon;
		if (player != null && ((IForgeEntity) player).isEyeInFluidType(ForgeMod.WATER_TYPE.get())) {
			event.setNearPlaneDistance(1024.0F);
			event.setFarPlaneDistance(2048.0F);
			event.setCanceled(true); // apply our distances
		}
	}

	private static void onScreenEffect(RenderBlockScreenEffectEvent event) {
		if (salmon != null && event.getOverlayType() == RenderBlockScreenEffectEvent.OverlayType.WATER)
			event.setCanceled(true);
	}
}
