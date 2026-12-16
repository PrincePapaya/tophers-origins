package com.topher.salmon;

import io.github.edwinmindcraft.apoli.api.component.IPowerContainer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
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
 *  - Draws the Water bar where the air bubbles normally go, and hides the bubbles.
 *  - Removes underwater fog and the underwater screen tint so the salmon sees clearly.
 */
public final class SalmonClient {
	/** Origins' resource bar sheet; row 1 is the blue water-drop bar. */
	private static final ResourceLocation BAR_TEXTURE = new ResourceLocation("origins", "textures/gui/resource_bar.png");
	private static final int BAR_INDEX = 1;

	private static final ResourceLocation SPLASH = new ResourceLocation("minecraft", "splash");
	private static final ResourceLocation FALLING_WATER = new ResourceLocation("minecraft", "falling_water");

	/** The local player, once it has been seen as a salmon. Cleared when leaving a world. */
	private static volatile LocalPlayer salmon = null;

	private SalmonClient() {}

	static void init(IEventBus modBus) {
		modBus.addListener(EventPriority.NORMAL, false, RegisterGuiOverlaysEvent.class, SalmonClient::registerOverlays);
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, RenderGuiOverlayEvent.Pre.class, SalmonClient::onRenderOverlay);
		MinecraftForge.EVENT_BUS.addListener(EventPriority.LOW, false, ViewportEvent.RenderFog.class, SalmonClient::onRenderFog);
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, RenderBlockScreenEffectEvent.class, SalmonClient::onScreenEffect);
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ClientPlayerNetworkEvent.LoggingOut.class, e -> salmon = null);
	}

	/** Called every tick for each salmon the client simulates; remembers if it is us. */
	static void seen(LivingEntity entity) {
		if (entity instanceof LocalPlayer player)
			salmon = player;
	}

	/**
	 * The local player if it is a salmon. Checks the power directly instead of relying on ticks,
	 * so it keeps working while the game is paused (escape menu).
	 */
	private static LocalPlayer localSalmon() {
		LocalPlayer player = salmon;
		return player != null && IPowerContainer.hasPower(player, SalmonOrigin.WATER_BREATHER.get()) ? player : null;
	}

	/** Two spirals of water spinning around a salmon that is swimming through the air. */
	static void swirl(LivingEntity entity) {
		ParticleOptions splash = (ParticleOptions) ForgeRegistries.PARTICLE_TYPES.getValue(SPLASH);
		ParticleOptions drip = (ParticleOptions) ForgeRegistries.PARTICLE_TYPES.getValue(FALLING_WATER);
		if (splash == null || drip == null)
			return;
		double x = entity.m_20185_(), y = entity.m_20186_(), z = entity.m_20189_(); // getX, getY, getZ
		double angle = entity.f_19797_ * 0.6D; // tickCount
		double radius = 0.45D;
		for (int arm = 0; arm < 2; arm++) {
			double a = angle + arm * Math.PI;
			double px = x + Math.cos(a) * radius;
			double pz = z + Math.sin(a) * radius;
			double py = y + 0.15D + 0.1D * Math.sin(angle * 0.5D + arm);
			// Move along the circle so the ring looks like it is spinning.
			double vx = -Math.sin(a) * 0.08D;
			double vz = Math.cos(a) * 0.08D;
			entity.m_9236_().m_7106_(splash, px, py, pz, vx, 0.02D, vz); // level().addParticle
		}
		if (entity.f_19797_ % 2 == 0)
			entity.m_9236_().m_7106_(drip, x + Math.cos(angle) * radius, y + 0.2D, z + Math.sin(angle) * radius, 0.0D, 0.0D, 0.0D);
	}

	private static boolean eyesInWater(LocalPlayer player) {
		return ((IForgeEntity) player).isEyeInFluidType(ForgeMod.WATER_TYPE.get());
	}

	private static void registerOverlays(RegisterGuiOverlaysEvent event) {
		event.registerAbove(VanillaGuiOverlay.AIR_LEVEL.id(), "salmon_water", SalmonClient::renderWaterBar);
	}

	/** Same spot and spacing as vanilla's air bubbles (ForgeGui#renderAir). */
	private static void renderWaterBar(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
		LocalPlayer player = localSalmon();
		if (player == null)
			return;
		int water = player.m_20146_(); // getAirSupply
		if (water >= SalmonOrigin.MAX_WATER)
			return;
		int right = width / 2 + 91;
		int top = height - gui.rightHeight;
		int barX = right - 71;
		int fill = Math.max(0, Math.min(71, water * 71 / SalmonOrigin.MAX_WATER));
		int v = 8 + BAR_INDEX * 10;
		graphics.m_280218_(BAR_TEXTURE, barX, top + 2, 0, 0, 71, 5);          // background
		graphics.m_280218_(BAR_TEXTURE, barX, top, 0, v, fill, 8);            // fill
		graphics.m_280218_(BAR_TEXTURE, barX - 10, top, 73, v, 8, 8);         // water drop icon
		gui.rightHeight += 10;
	}

	private static void onRenderOverlay(RenderGuiOverlayEvent.Pre event) {
		if (localSalmon() != null && VanillaGuiOverlay.AIR_LEVEL.id().equals(event.getOverlay().id()))
			event.setCanceled(true);
	}

	private static void onRenderFog(ViewportEvent.RenderFog event) {
		LocalPlayer player = localSalmon();
		if (player != null && eyesInWater(player)) {
			event.setNearPlaneDistance(1024.0F);
			event.setFarPlaneDistance(2048.0F);
			event.setCanceled(true); // apply our distances
		}
	}

	private static void onScreenEffect(RenderBlockScreenEffectEvent event) {
		if (event.getOverlayType() == RenderBlockScreenEffectEvent.OverlayType.WATER && localSalmon() != null)
			event.setCanceled(true);
	}
}
