package net.minecraftforge.eventbus.api;
public interface IEventBus { <T extends Event> void addListener(EventPriority priority, boolean receiveCancelled, Class<T> eventType, java.util.function.Consumer<T> consumer); }
