package net.minecraftforge.network.simple;
import java.util.function.*;
public class SimpleChannel {
  public <MSG> IndexedMessageCodec.MessageHandler<MSG> registerMessage(int index, Class<MSG> type, BiConsumer<MSG, net.minecraft.network.FriendlyByteBuf> encoder, Function<net.minecraft.network.FriendlyByteBuf, MSG> decoder, BiConsumer<MSG, Supplier<net.minecraftforge.network.NetworkEvent.Context>> handler) { return null; }
  public <MSG> void sendToServer(MSG message) {}
}
