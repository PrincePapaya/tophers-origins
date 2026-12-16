package net.minecraftforge.event;
public class TickEvent extends net.minecraftforge.eventbus.api.Event {
  public enum Phase { START, END }
  /** Not final in the stub so javac never inlines it. */
  public Phase phase;
  public static class ServerTickEvent extends TickEvent {}
  public static class PlayerTickEvent extends TickEvent {
    public net.minecraft.world.entity.player.Player player;
  }
}
