package io.github.edwinmindcraft.apoli.api.power;
import io.github.edwinmindcraft.apoli.api.power.configuration.ConfiguredPower;
public interface IHudRenderedPower<T extends io.github.edwinmindcraft.apoli.api.IDynamicFeatureConfiguration> {
  io.github.apace100.apoli.util.HudRender getRenderSettings(ConfiguredPower<T, ?> configuration, net.minecraft.world.entity.Entity player);
  float getFill(ConfiguredPower<T, ?> configuration, net.minecraft.world.entity.Entity player);
  boolean shouldRender(ConfiguredPower<T, ?> configuration, net.minecraft.world.entity.Entity player);
}
