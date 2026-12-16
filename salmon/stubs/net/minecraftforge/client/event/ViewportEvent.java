package net.minecraftforge.client.event;
public abstract class ViewportEvent extends net.minecraftforge.eventbus.api.Event {
  public static class RenderFog extends ViewportEvent {
    public void setFarPlaneDistance(float distance) {}
    public void setNearPlaneDistance(float distance) {}
  }
}
