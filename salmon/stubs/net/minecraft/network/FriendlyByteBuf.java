package net.minecraft.network;
public class FriendlyByteBuf {
  public FriendlyByteBuf writeVarInt(int value) { return this; }
  public int readVarInt() { return 0; }
}
