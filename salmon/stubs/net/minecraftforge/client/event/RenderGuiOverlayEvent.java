package net.minecraftforge.client.event;
public abstract class RenderGuiOverlayEvent extends net.minecraftforge.eventbus.api.Event {
  public net.minecraftforge.client.gui.overlay.NamedGuiOverlay getOverlay() { return null; }
  public static class Pre extends RenderGuiOverlayEvent {}
}
