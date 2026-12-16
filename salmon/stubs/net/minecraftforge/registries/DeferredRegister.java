package net.minecraftforge.registries;
public class DeferredRegister<T> {
  public static <B> DeferredRegister<B> create(net.minecraft.resources.ResourceKey<? extends net.minecraft.core.Registry<B>> key, String modid) { return null; }
  public <I extends T> RegistryObject<I> register(final String name, final java.util.function.Supplier<? extends I> sup) { return null; }
  public void register(net.minecraftforge.eventbus.api.IEventBus bus) {}
}
