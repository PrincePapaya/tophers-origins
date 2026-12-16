package com.mojang.serialization;
public interface Codec<A> { default MapCodec<A> fieldOf(String name) { return null; } }
