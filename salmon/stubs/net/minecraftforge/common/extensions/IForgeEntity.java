package net.minecraftforge.common.extensions;
public interface IForgeEntity {
  default boolean isEyeInFluidType(net.minecraftforge.fluids.FluidType type) { return false; }
  default boolean isInFluidType(net.minecraftforge.fluids.FluidType type) { return false; }
}
