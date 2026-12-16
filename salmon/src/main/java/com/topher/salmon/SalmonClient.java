package com.topher.salmon;

import io.github.edwinmindcraft.apoli.api.component.IPowerContainer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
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
 *  - Water bar where the air bubbles go (bubbles hidden).
 *  - No underwater fog or underwater screen tint.
 *  - Double jump detection for Air Swim, and the water swirl while air swimming.
 */
public final class SalmonClient {
	/** Origins' resource bar sheet; row 1 is the blue water-drop bar. */
	private static final ResourceLocation BAR_TEXTURE = new ResourceLocation("origins", "textures/gui/resource_bar.png");
	private static final int BAR_V = 8 + 1 * 10;

	/** The local player, once seen as a salmon. Cleared when leaving a world. */
	private static LocalPlayer salmon = null;
	/** Jump was released while airborne, so the next press is a double jump. */
	private static boolean jumpArmed = false;
	private static ParticleOptions splash, drip;

	private SalmonClient() {}

	static void init(IEventBus modBus) {
		modBus.addListener(EventPriority.NORMAL, false, RegisterGuiOverlaysEvent.class,
				e -> e.registerAbove(VanillaGuiOverlay.AIR_LEVEL.id(), "salmon_water", SalmonClient::renderWaterBar));
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, RenderGuiOverlayEvent.Pre.class, SalmonClient::onRenderOverlay);
		MinecraftForge.EVENT_BUS.addListener(EventPriority.LOW, false, ViewportEvent.RenderFog.class, SalmonClient::onRenderFog);
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, RenderBlockScreenEffectEvent.class, SalmonClient::onScreenEffect);
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ClientPlayerNetworkEvent.LoggingOut.class, e -> salmon = null);
	}

	/** Once per tick for every salmon player the client simulates. */
	static void tick(Player player, boolean inWater, boolean onGround, int water, boolean airSwimming) {
		if (airSwimming)
			swirl(player);
		if (!(player instanceof LocalPlayer local))
			return;
		salmon = local;
		// Double jump: leave the ground, let go of jump, press it again.
		boolean jumping = local.f_20899_; // jumping (jump key)
		if (onGround || inWater || airSwimming) {
			jumpArmed = false;
		} else if (!jumping) {
			jumpArmed = true;
		} else if (jumpArmed && water > 0) {
			jumpArmed = false;
			SalmonOrigin.AIR_SWIMMERS.add(local);
			SalmonOrigin.CHANNEL.sendToServer(new SalmonOrigin.StartAirSwim());
		}
	}

	/** The local player if it is a salmon. Works while paused (no ticks needed). */
	private static LocalPlayer localSalmon() {
		LocalPlayer player = salmon;
		return player != null && IPowerContainer.hasPower(player, SalmonOrigin.WATER_BREATHER.get()) ? player : null;
	}

	/** Two spirals of water spinning around an air-swimming salmon. */
	private static void swirl(Player player) {
		if (splash == null) {
			splash = (ParticleOptions) ForgeRegistries.PARTICLE_TYPES.getValue(new ResourceLocation("minecraft", "splash"));
			drip = (ParticleOptions) ForgeRegistries.PARTICLE_TYPES.getValue(new ResourceLocation("minecraft", "falling_water"));
		}
		Level level = player.m_9236_();                                          // level
		double x = player.m_20185_(), y = player.m_20186_(), z = player.m_20189_(); // getX, getY, getZ
		int tick = player.f_19797_;                                              // tickCount
		double angle = tick * 0.6D;
		for (int arm = 0; arm < 2; arm++) {
			double a = angle + arm * Math.PI;
			double cos = Math.cos(a), sin = Math.sin(a);
			level.m_7106_(splash, x + cos * 0.45D, y + 0.15D + 0.1D * Math.sin(angle * 0.5D + arm), z + sin * 0.45D,
					-sin * 0.08D, 0.02D, cos * 0.08D);                           // addParticle
		}
		if ((tick & 1) == 0)
			level.m_7106_(drip, x + Math.cos(angle) * 0.45D, y + 0.2D, z + Math.sin(angle) * 0.45D, 0.0D, 0.0D, 0.0D);
	}

	/** Same spot and spacing as vanilla's air bubbles (ForgeGui#renderAir). */
	private static void renderWaterBar(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
		LocalPlayer player = localSalmon();
		if (player == null)
			return;
		int water = player.m_20146_(); // getAirSupply
		if (water >= SalmonOrigin.MAX_WATER)
			return;
		int barX = width / 2 + 91 - 71;
		int top = height - gui.rightHeight;
		int fill = Math.max(0, water) * 71 / SalmonOrigin.MAX_WATER;
		graphics.m_280218_(BAR_TEXTURE, barX, top + 2, 0, 0, 71, 5);       // blit: background
		graphics.m_280218_(BAR_TEXTURE, barX, top, 0, BAR_V, fill, 8);     // fill
		graphics.m_280218_(BAR_TEXTURE, barX - 10, top, 73, BAR_V, 8, 8);  // water drop icon
		gui.rightHeight += 10;
	}

	private static void onRenderOverlay(RenderGuiOverlayEvent.Pre event) {
		if (VanillaGuiOverlay.AIR_LEVEL.id().equals(event.getOverlay().id()) && localSalmon() != null)
			event.setCanceled(true);
	}

	private static void onRenderFog(ViewportEvent.RenderFog event) {
		LocalPlayer player = localSalmon();
		if (player != null && ((IForgeEntity) player).isEyeInFluidType(ForgeMod.WATER_TYPE.get())) {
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
