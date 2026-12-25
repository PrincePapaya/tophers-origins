package com.topher.originsitems.paste;

import com.topher.originsitems.ModItems;
import com.topher.originsitems.OriginsItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Removing paste, cleaning up after broken blocks, and keeping players' copies up to date. */
@Mod.EventBusSubscriber(modid = OriginsItems.MOD_ID)
public final class PasteEvents {
    private PasteEvents() {}

    /** Left-clicking a pasted block while holding paste removes the paste instead of breaking the block. */
    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (!event.getItemStack().is(ModItems.PHANTOM_PASTE.get())) {
            return;
        }
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        boolean pasted = level instanceof ServerLevel serverLevel
                ? PhantomPasteData.get(serverLevel).isPasted(pos)
                : ClientPasteData.isPasted(pos);
        if (!pasted) {
            return;
        }

        event.setCanceled(true);
        if (level instanceof ServerLevel serverLevel
                && event.getAction() == PlayerInteractEvent.LeftClickBlock.Action.START
                && PhantomPasteData.get(serverLevel).remove(serverLevel, pos)) {
            level.playSound(null, pos, SoundEvents.HONEY_BLOCK_BREAK, SoundSource.BLOCKS, 1.0F, 1.2F);
        }
    }

    /**
     * Off-hand shortcut: placing a block while holding paste in the off hand pastes the new block.
     * Runs last, so it skips blocks another mod has stopped from being placed.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBlockPlaced(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof Player player)) {
            return;
        }
        ItemStack paste = player.getOffhandItem();
        if (!paste.is(ModItems.PHANTOM_PASTE.get())) {
            return;
        }
        if (PhantomPasteData.get(level).add(level, event.getPos())) {
            level.playSound(null, event.getPos(), SoundEvents.HONEY_BLOCK_PLACE, SoundSource.BLOCKS, 0.6F, 1.2F);
            PhantomPasteItem.useOnce(paste, player, InteractionHand.OFF_HAND, level.random);
        }
    }

    @SubscribeEvent
    public static void onBlockBroken(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel level) {
            PhantomPasteData.get(level).remove(level, event.getPos());
        }
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (event.getLevel() instanceof ServerLevel level) {
            PhantomPasteData data = PhantomPasteData.get(level);
            for (BlockPos pos : event.getAffectedBlocks()) {
                data.remove(level, pos);
            }
        }
    }

    @SubscribeEvent
    public static void onLogIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PasteNetwork.sendAll(player);
        }
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PasteNetwork.sendAll(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PasteNetwork.sendAll(player);
        }
    }
}
