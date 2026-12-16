package net.minecraftforge.network;
import java.util.function.Supplier;
// Keep this field's generic descriptor aligned with Forge's runtime class.
public class PacketDistributor<T> {
  public static final PacketDistributor<net.minecraft.server.level.ServerPlayer> PLAYER = new PacketDistributor<>();
  public static class PacketTarget {}
  public PacketTarget with(Supplier<T> target) { return null; }
}
