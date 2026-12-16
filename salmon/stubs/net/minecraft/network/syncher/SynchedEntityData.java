package net.minecraft.network.syncher;
public class SynchedEntityData {
  public static class DataValue<T> {
    public DataValue(int id, EntityDataSerializer<T> serializer, T value) {}
  }
}
