package io.github.edwinmindcraft.apoli.api.power.factory;
public class PowerFactory<T extends io.github.edwinmindcraft.apoli.api.IDynamicFeatureConfiguration> {
  protected PowerFactory(com.mojang.serialization.Codec<T> codec) {}
  public boolean isActive(io.github.edwinmindcraft.apoli.api.power.configuration.ConfiguredPower<T, ?> configuration, net.minecraft.world.entity.Entity entity) { return false; }
}
