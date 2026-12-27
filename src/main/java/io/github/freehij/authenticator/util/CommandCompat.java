package io.github.freehij.authenticator.util;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.RootCommandNode;
import io.github.freehij.authenticator.Authenticator;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SuggestionBox;
import net.minecraft.commands.arguments.BoolArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.network.protocol.game.ClientboundCommandsPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;

import java.util.Collection;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.function.Predicate;

@SuppressWarnings("unchecked")
public final class CommandCompat {
    public static ArgumentType<String> string() {
        return Authenticator.SERIALIZABLE_COMMANDS ?
                StringArgument.string() : StringArgumentType.string();
    }

    public static ArgumentType<String> greedyString() {
        return Authenticator.SERIALIZABLE_COMMANDS ?
                StringArgument.greedyString() : StringArgumentType.greedyString();
    }

    public static ArgumentType<Boolean> bool() {
        if (!Authenticator.SERIALIZABLE_COMMANDS) return BoolArgumentType.bool();
        try {
            return BoolArgument.bool();
        } catch (NoClassDefFoundError ignored) {
            return (ArgumentType<Boolean>) (ArgumentType<?>) StringArgument.string();
        }
    }

    public static String getString(CommandContext<CommandSourceStack> context, String name) {
        return context.getArgument(name, String.class);
    }

    public static boolean getBool(CommandContext<CommandSourceStack> context, String name) {
        Object value = context.getArgument(name, Object.class);
        return value instanceof Boolean b ? b : Boolean.parseBoolean(String.valueOf(value));
    }

    public static Predicate<CommandSourceStack> requiresAdmin() {
        PermissionCheck level = Authenticator.SERIALIZABLE_COMMANDS ?
                CommandPermissionLevels.LEVEL_ADMINS : Commands.LEVEL_ADMINS;
        return Commands.hasPermission(level);
    }

    public static SuggestionProvider<CommandSourceStack> serverSuggestions(
            Function<MinecraftServer, ? extends Collection<String>> values) {
        if (!Authenticator.SERIALIZABLE_COMMANDS)
            return (context, builder) -> fill(builder, values.apply(context.getSource().getServer()));
        return SuggestionProviders.serverOnly((server, context, builder) ->
                fill(builder, values.apply(server)));
    }

    static CompletableFuture<Suggestions> fill(SuggestionsBuilder builder, Collection<String> values) {
        values.stream()
                .filter(v -> v.toLowerCase(Locale.ROOT).startsWith(builder.getRemainingLowerCase()))
                .forEach(builder::suggest);
        return builder.buildFuture();
    }

    public static ClientboundCommandsPacket loginCommands(
            CommandDispatcher<CommandSourceStack> dispatcher, Collection<String> names, ServerPlayer player) {
        RootCommandNode<CommandSourceStack> root = new RootCommandNode<>();
        for (CommandNode<CommandSourceStack> node : dispatcher.getRoot().getChildren()) {
            if (names.contains(node.getName())) root.addChild(node);
        }
        if (Authenticator.SERIALIZABLE_COMMANDS) {
            return SuggestionBox.fromFullTree(new CommandDispatcher<>(root)).toPacket(player);
        }
        return new ClientboundCommandsPacket(root, Commands.COMMAND_NODE_INSPECTOR);
    }
}
