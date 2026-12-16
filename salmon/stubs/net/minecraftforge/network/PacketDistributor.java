package net.minecraftforge.network;
import java.util.function.Supplier;
public class PacketDistributor {
  public static final PlayerDistributor PLAYER = new PlayerDistributor();
  public static class PacketTarget {}
  public static class PlayerDistributor {
    public PacketTarget with(Supplier<net.minecraft.server.level.ServerPlayer> player) { return null; }
  }
}
