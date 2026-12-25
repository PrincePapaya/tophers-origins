package com.topher.mobgriefing;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.EntityMobGriefingEvent;
import net.minecraftforge.eventbus.api.Event.Result;
import net.minecraftforge.fml.common.Mod;

@Mod(MobGriefing.MOD_ID)
public class MobGriefing {
    public static final String MOD_ID = "mob_griefing";

    public MobGriefing() {
        MinecraftForge.EVENT_BUS.addListener(this::onMobGriefing);
        MinecraftForge.EVENT_BUS.addListener(this::onRegisterCommands);
    }

    /** Forge asks this each time a mob is about to grief. Leaving the result alone means "use the gamerule". */
    private void onMobGriefing(EntityMobGriefingEvent event) {
        MinecraftServer server = event.getEntity().getServer();
        if (server == null) {
            return; // client side
        }
        Boolean allowed = GriefingSettings.get(server).get(responsibleMob(event.getEntity()));
        if (allowed != null) {
            event.setResult(allowed ? Result.ALLOW : Result.DENY);
        }
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        MobGriefingCommand.register(event.getDispatcher(), event.getBuildContext());
    }

    /** Explosions name the projectile, not the mob that fired it, so skulls and fireballs are traced back. */
    private static EntityType<?> responsibleMob(Entity entity) {
        if (!(entity instanceof Projectile projectile)) {
            return entity.getType();
        }
        Entity owner = projectile.getOwner();
        if (owner != null) {
            return owner.getType();
        }
        // The shooter is already dead or unloaded, so go by which mob fires this projectile.
        EntityType<?> type = projectile.getType();
        if (type == EntityType.WITHER_SKULL) {
            return EntityType.WITHER;
        }
        if (type == EntityType.FIREBALL) {
            return EntityType.GHAST;
        }
        return type;
    }
}
