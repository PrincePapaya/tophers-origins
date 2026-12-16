package io.github.edwinmindcraft.apoli.api.component;
public interface IPowerContainer {
  static <T extends io.github.edwinmindcraft.apoli.api.IDynamicFeatureConfiguration, F extends io.github.edwinmindcraft.apoli.api.power.factory.PowerFactory<T>> boolean hasPower(net.minecraft.world.entity.Entity entity, F factory) { return false; }
  static net.minecraftforge.common.util.LazyOptional<IPowerContainer> get(net.minecraft.world.entity.Entity entity) { return null; }
  boolean hasPower(io.github.edwinmindcraft.apoli.api.power.factory.PowerFactory<?> factory);
}
