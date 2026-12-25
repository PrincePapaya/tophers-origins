package com.topher.mobgriefing;

import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

import org.jetbrains.annotations.Nullable;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.saveddata.SavedData;

/** The per-mob settings, saved with the world in {@code data/mob_griefing.dat}. */
public class GriefingSettings extends SavedData {
    private final Map<ResourceLocation, Boolean> byMob = new TreeMap<>();

    public static GriefingSettings get(MinecraftServer server) {
        return server.overworld().getDataStorage()
                .computeIfAbsent(GriefingSettings::load, GriefingSettings::new, MobGriefing.MOD_ID);
    }

    /** Null means this mob follows the mobGriefing gamerule. */
    @Nullable
    public Boolean get(EntityType<?> mob) {
        return byMob.get(EntityType.getKey(mob));
    }

    public void set(EntityType<?> mob, boolean allowed) {
        byMob.put(EntityType.getKey(mob), allowed);
        setDirty();
    }

    public void clear(EntityType<?> mob) {
        byMob.remove(EntityType.getKey(mob));
        setDirty();
    }

    public Map<ResourceLocation, Boolean> all() {
        return Collections.unmodifiableMap(byMob);
    }

    private static GriefingSettings load(CompoundTag tag) {
        GriefingSettings settings = new GriefingSettings();
        for (String mob : tag.getAllKeys()) {
            ResourceLocation id = ResourceLocation.tryParse(mob);
            if (id != null) {
                settings.byMob.put(id, tag.getBoolean(mob));
            }
        }
        return settings;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        byMob.forEach((mob, allowed) -> tag.putBoolean(mob.toString(), allowed));
        return tag;
    }
}
