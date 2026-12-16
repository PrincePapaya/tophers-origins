package net.minecraftforge.network;
public class NetworkEvent extends net.minecraftforge.eventbus.api.Event {
  public static class Context {
    public void setPacketHandled(boolean handled) {}
    public java.util.concurrent.CompletableFuture<Void> enqueueWork(Runnable r) { return null; }
    public net.minecraft.server.level.ServerPlayer getSender() { return null; }
  }
}
