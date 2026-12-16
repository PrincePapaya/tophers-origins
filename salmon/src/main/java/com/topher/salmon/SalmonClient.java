package com.topher.salmon;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;

/** Client-only: hides the vanilla air bubbles for salmon players. Never loaded on a dedicated server. */
public final class SalmonClient {
	private static volatile long lastSalmonTick = 0L;

	private SalmonClient() {}

	static void init() {
		MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, RenderGuiOverlayEvent.Pre.class, SalmonClient::onRenderOverlay);
	}

	/** Called every tick for each salmon the client simulates; remembers if it is us. */
	static void seen(LivingEntity entity) {
		if (entity instanceof LocalPlayer)
			lastSalmonTick = System.currentTimeMillis();
	}

	private static void onRenderOverlay(RenderGuiOverlayEvent.Pre event) {
		if (System.currentTimeMillis() - lastSalmonTick < 500L
				&& VanillaGuiOverlay.AIR_LEVEL.id().equals(event.getOverlay().id()))
			event.setCanceled(true);
	}
}
