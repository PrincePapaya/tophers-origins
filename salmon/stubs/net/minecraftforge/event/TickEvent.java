package net.minecraftforge.event;
public class TickEvent extends net.minecraftforge.eventbus.api.Event {
  public enum Phase { START, END }
  public static class PlayerTickEvent extends TickEvent {
    public final Phase phase = Phase.END;
    public final net.minecraft.world.entity.player.Player player = null;
  }
}
