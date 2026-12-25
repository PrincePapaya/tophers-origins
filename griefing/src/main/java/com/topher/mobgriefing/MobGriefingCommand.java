package com.topher.mobgriefing;

import java.util.Map;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;

import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.registries.ForgeRegistries;

/** /mobgriefing [mob] [true|false|default] */
public final class MobGriefingCommand {
    private static final DynamicCommandExceptionType NOT_A_MOB = new DynamicCommandExceptionType(
            id -> Component.literal(id + " is not a mob"));

    private MobGriefingCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext context) {
        dispatcher.register(Commands.literal("mobgriefing")
                .requires(source -> source.hasPermission(2)) // same as /gamerule
                .executes(MobGriefingCommand::list)
                .then(Commands.argument("mob", ResourceArgument.resource(context, Registries.ENTITY_TYPE))
                        .suggests((c, builder) -> SharedSuggestionProvider.suggestResource(
                                ForgeRegistries.ENTITY_TYPES.getValues().stream()
                                        .filter(MobGriefingCommand::isMob)
                                        .map(EntityType::getKey),
                                builder))
                        .executes(MobGriefingCommand::query)
                        .then(Commands.argument("allowed", BoolArgumentType.bool())
                                .executes(MobGriefingCommand::set))
                        .then(Commands.literal("default")
                                .executes(MobGriefingCommand::clear))));
    }

    private static int list(CommandContext<CommandSourceStack> context) {
        Map<ResourceLocation, Boolean> settings = settings(context).all();
        StringBuilder text = new StringBuilder("mobGriefing gamerule: ").append(gamerule(context));
        if (settings.isEmpty()) {
            text.append("\nEvery mob follows the gamerule.");
        } else {
            settings.forEach((mob, allowed) -> text.append('\n').append(mob).append(": ").append(allowed));
        }
        reply(context, text.toString(), false);
        return settings.size();
    }

    private static int query(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        EntityType<?> mob = mob(context);
        Boolean allowed = settings(context).get(mob);
        boolean effective = allowed != null ? allowed : gamerule(context);
        reply(context, "Griefing for " + EntityType.getKey(mob) + " is " + effective
                + (allowed == null ? " (from the mobGriefing gamerule)" : ""), false);
        return effective ? 1 : 0;
    }

    private static int set(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        EntityType<?> mob = mob(context);
        boolean allowed = BoolArgumentType.getBool(context, "allowed");
        settings(context).set(mob, allowed);
        reply(context, "Griefing for " + EntityType.getKey(mob) + " is now " + allowed, true);
        return 1;
    }

    private static int clear(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        EntityType<?> mob = mob(context);
        settings(context).clear(mob);
        reply(context, EntityType.getKey(mob) + " now follows the mobGriefing gamerule (" + gamerule(context) + ")", true);
        return 1;
    }

    private static EntityType<?> mob(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        EntityType<?> type = ResourceArgument.getEntityType(context, "mob").value();
        if (!isMob(type)) {
            throw NOT_A_MOB.create(EntityType.getKey(type));
        }
        return type;
    }

    /** Only living things have attributes, which rules out arrows, boats, TNT and so on. */
    private static boolean isMob(EntityType<?> type) {
        return type != EntityType.PLAYER && type != EntityType.ARMOR_STAND && DefaultAttributes.hasSupplier(type);
    }

    private static GriefingSettings settings(CommandContext<CommandSourceStack> context) {
        return GriefingSettings.get(context.getSource().getServer());
    }

    private static boolean gamerule(CommandContext<CommandSourceStack> context) {
        return context.getSource().getServer().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
    }

    private static void reply(CommandContext<CommandSourceStack> context, String text, boolean tellOps) {
        context.getSource().sendSuccess(() -> Component.literal(text), tellOps);
    }
}
