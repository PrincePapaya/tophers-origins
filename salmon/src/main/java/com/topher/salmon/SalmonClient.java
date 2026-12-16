package com.topher.salmon;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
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

/**
 * Client-only. Never loaded on a dedicated server.
 *  - Draws the Water bar where the air bubbles normally go, and hides the bubbles.
 *  - Removes underwater fog and the underwater screen tint so the salmon sees clearly.
 */
public final class SalmonClient {
	/** Origins' resource bar sheet; row 1 is the blue water-drop bar. */
	private static final ResourceLocation BAR_TEXTURE = new ResourceLocation("origins", "textures/gui/resource_bar.png");
	private static final int BAR_INDEX = 1;

	private static volatile LocalPlayer salmon = null;
	private static volatile long lastSeen = 0L;

	private SalmonClient() {}

	static void init(IEventBus modBus) {
		modBus.addListener(EventPriority.NORMAL, false, RegisterGuiOverlaysEvent.class, SalmonClient::registerOverlays);
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, RenderGuiOverlayEvent.Pre.class, SalmonClient::onRenderOverlay);
		MinecraftForge.EVENT_BUS.addListener(EventPriority.LOW, false, ViewportEvent.RenderFog.class, SalmonClient::onRenderFog);
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, RenderBlockScreenEffectEvent.class, SalmonClient::onScreenEffect);
	}

	/** Called every tick for each salmon the client simulates; remembers if it is us. */
	static void seen(LivingEntity entity) {
		if (entity instanceof LocalPlayer player) {
			salmon = player;
			lastSeen = System.currentTimeMillis();
		}
	}

	private static LocalPlayer localSalmon() {
		return System.currentTimeMillis() - lastSeen < 500L ? salmon : null;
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
