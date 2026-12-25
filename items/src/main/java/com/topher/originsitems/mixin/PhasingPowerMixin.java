package com.topher.originsitems.mixin;

import com.topher.originsitems.paste.PhantomPasteData;
import io.github.edwinmindcraft.apoli.common.power.PhasingPower;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelReader;
import net.minecraftforge.common.util.NonNullSupplier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Pasted blocks can't be phased through, like obsidian.
 *
 * Apoli's phasing power (the Phantom's, and any other mod's) asks PhasingPower.shouldPhaseThrough whether an entity
 * may pass through a block, for walking, sinking through floors and being pushed out of blocks. This changes its
 * answer to "no" for pasted blocks. It only runs after the answer was "yes", so entities that can't phase cost nothing.
 *
 * remap = false: the target is Apoli's own method, whose name is the same in development and in a real game.
 */
@Mixin(value = PhasingPower.class, remap = false)
public abstract class PhasingPowerMixin {
    @Inject(
            method = "shouldPhaseThrough(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/level/LevelReader;"
                    + "Lnet/minecraft/core/BlockPos;Lnet/minecraftforge/common/util/NonNullSupplier;Z)Z",
            at = @At("RETURN"),
            cancellable = true)
    private static void origins_items$blockPastedBlocks(Entity entity, LevelReader level, BlockPos pos,
                                                        NonNullSupplier<?> state, boolean isAbove,
                                                        CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && PhantomPasteData.isPasted(entity.level(), pos)) {
            cir.setReturnValue(false);
        }
    }
}
