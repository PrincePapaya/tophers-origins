package net.minecraftforge.network.simple;
import java.util.function.*;
public class SimpleChannel {
  public <MSG> IndexedMessageCodec.MessageHandler<MSG> registerMessage(int index, Class<MSG> type, BiConsumer<MSG, net.minecraft.network.FriendlyByteBuf> encoder, Function<net.minecraft.network.FriendlyByteBuf, MSG> decoder, BiConsumer<MSG, Supplier<net.minecraftforge.network.NetworkEvent.Context>> handler) { return null; }
  public <MSG> IndexedMessageCodec.MessageHandler<MSG> registerMessage(int index, Class<MSG> type, BiConsumer<MSG, net.minecraft.network.FriendlyByteBuf> encoder, Function<net.minecraft.network.FriendlyByteBuf, MSG> decoder, BiConsumer<MSG, Supplier<net.minecraftforge.network.NetworkEvent.Context>> handler, java.util.Optional<net.minecraftforge.network.NetworkDirection> direction) { return null; }
  public <MSG> void sendToServer(MSG message) {}
  public <MSG> void send(net.minecraftforge.network.PacketDistributor.PacketTarget target, MSG message) {}
}
