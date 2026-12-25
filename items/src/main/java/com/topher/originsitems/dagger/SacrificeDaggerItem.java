package com.topher.originsitems.dagger;

import io.github.edwinmindcraft.origins.api.OriginsAPI;
import io.github.edwinmindcraft.origins.api.capabilities.IOriginContainer;
import io.github.edwinmindcraft.origins.api.origin.Origin;
import io.github.edwinmindcraft.origins.api.origin.OriginLayer;
import io.github.edwinmindcraft.origins.api.registry.OriginsDynamicRegistries;
import io.github.edwinmindcraft.origins.common.registry.OriginRegisters;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Right-click to give up your origin: you become Human and the dagger breaks.
 * It only works if your origin isn't already Human.
 */
public class SacrificeDaggerItem extends Item {
    // Newer Forge builds suggest ResourceLocation.fromNamespaceAndPath, but older 47.x servers don't have it.
    @SuppressWarnings("removal")
    private static final ResourceKey<OriginLayer> ORIGIN_LAYER =
            ResourceKey.create(OriginsDynamicRegistries.LAYERS_REGISTRY, new ResourceLocation("origins", "origin"));
    @SuppressWarnings("removal")
    private static final ResourceKey<Origin> HUMAN =
            ResourceKey.create(OriginsDynamicRegistries.ORIGINS_REGISTRY, new ResourceLocation("origins", "human"));

    public SacrificeDaggerItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        // Origins sends each player their own origins, so both sides can check this.
        IOriginContainer origins = IOriginContainer.get(player).resolve().orElse(null);
        if (origins == null || !canSacrifice(origins)) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.origins_items.sacrifice_dagger.already_human"), true);
            }
            return InteractionResultHolder.fail(stack);
        }

        if (!level.isClientSide) {
            if (!OriginsAPI.getOriginsRegistry().containsKey(HUMAN)) {
                // A datapack has removed the Human origin.
                player.displayClientMessage(Component.translatable("message.origins_items.sacrifice_dagger.no_human"), true);
                return InteractionResultHolder.fail(stack);
            }
            // The same steps as Origins' /origin set command.
            origins.setOrigin(ORIGIN_LAYER, HUMAN);
            origins.synchronize();
            origins.onChosen(HUMAN, origins.hadAllOrigins());
            player.displayClientMessage(Component.translatable("message.origins_items.sacrifice_dagger.sacrificed"), true);

            if (!player.getAbilities().instabuild) {
                player.broadcastBreakEvent(hand); // the tool-breaking sound and pieces
                stack.shrink(1);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** Whether the player has an origin, on the main origin layer, that isn't Human. */
    private static boolean canSacrifice(IOriginContainer origins) {
        ResourceKey<Origin> current = origins.getOrigin(ORIGIN_LAYER);
        return current != null && !current.equals(HUMAN) && !current.equals(OriginRegisters.EMPTY.getKey());
    }

    /** Always has the enchantment glint, to tell it apart from a vanilla ghast tear. */
    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.origins_items.sacrifice_dagger.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
