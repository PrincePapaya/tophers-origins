package com.topher.originsitems.paste;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

/**
 * Right-click a block to paste it, using up one Phantom Paste.
 * Left-clicking a pasted block while holding paste removes it (see {@link PasteEvents}).
 * Each pasted block uses 1 durability, and the item breaks when it runs out.
 */
public class PhantomPasteItem extends Item {
    public PhantomPasteItem(Properties properties) {
        super(properties);
    }

    /** Runs before the clicked block's own use, so pasting a chest or door doesn't open it. */
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();

        if (player != null && !player.mayUseItemAt(pos, context.getClickedFace(), stack)) {
            return InteractionResult.FAIL;
        }

        if (level.isClientSide) {
            // The server makes the real decision; this only decides whether the arm swings.
            return ClientPasteData.isPasted(pos) ? InteractionResult.FAIL : InteractionResult.SUCCESS;
        }

        if (!PhantomPasteData.get((ServerLevel) level).add((ServerLevel) level, pos)) {
            if (player != null) {
                player.displayClientMessage(Component.translatable("message.origins_items.phantom_paste.already_pasted"), true);
            }
            return InteractionResult.FAIL;
        }

        level.playSound(null, pos, SoundEvents.HONEY_BLOCK_PLACE, SoundSource.BLOCKS, 1.0F, 1.2F);
        useOnce(stack, player, context.getHand(), level.random);
        return InteractionResult.SUCCESS;
    }

    /**
     * Uses 1 durability, breaking the item when it runs out. Creative players use none.
     * Unbreaking works on it as on tools, if someone adds it with an anvil.
     */
    public static void useOnce(ItemStack stack, @Nullable Player player, InteractionHand hand, RandomSource random) {
        if (player != null) {
            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
        } else if (stack.hurt(1, random, null)) {
            stack.shrink(1);
        }
    }

    /**
     * Blocks can't be broken while holding paste in the main hand, like Create's super glue,
     * so removing paste never breaks the block by accident.
     */
    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return false;
    }

    /** Always has the enchantment glint, to tell it apart from vanilla glow ink sacs. */
    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.origins_items.phantom_paste.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
