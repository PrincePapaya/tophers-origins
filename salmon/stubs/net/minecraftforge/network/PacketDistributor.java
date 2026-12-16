package net.minecraftforge.network;
public class PacketDistributor {
  public static final PlayerDistributor PLAYER = new PlayerDistributor();
  public static class PacketTarget {}
  public static class PlayerDistributor {
    public PacketTarget with(net.minecraft.server.level.ServerPlayer player) { return null; }
  }
}
