package com.mojang.serialization;
public abstract class MapCodec<A> {
  public <S> MapCodec<S> xmap(java.util.function.Function<? super A, ? extends S> to, java.util.function.Function<? super S, ? extends A> from) { return null; }
  public Codec<A> codec() { return null; }
}
