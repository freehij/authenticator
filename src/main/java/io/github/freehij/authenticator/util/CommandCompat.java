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
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.protocol.game.ClientboundCommandsPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.lang.reflect.*;
import java.util.Collection;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.function.Predicate;

public final class CommandCompat {
    static final String ARGS = "net.minecraft.commands.arguments.";

    public static ArgumentType<String> string() {
        return Authenticator.SERIALIZABLE_COMMANDS ?
                call(cls(ARGS + "StringArgument"), "string") : StringArgumentType.string();
    }

    public static ArgumentType<String> greedyString() {
        return Authenticator.SERIALIZABLE_COMMANDS ?
                call(cls(ARGS + "StringArgument"), "greedyString") : StringArgumentType.greedyString();
    }

    public static ArgumentType<Boolean> bool() {
        if (!Authenticator.SERIALIZABLE_COMMANDS) return BoolArgumentType.bool();
        Class<?> type = cls(ARGS + "BoolArgument");
        return type != null ? call(type, "bool") : call(cls(ARGS + "StringArgument"), "string");
    }

    public static String getString(CommandContext<CommandSourceStack> context, String name) {
        return context.getArgument(name, String.class);
    }

    public static boolean getBool(CommandContext<CommandSourceStack> context, String name) {
        Object value = context.getArgument(name, Object.class);
        return value instanceof Boolean b ? b : Boolean.parseBoolean(String.valueOf(value));
    }

    public static Predicate<CommandSourceStack> requiresAdmin() {
        Class<?> holder = Authenticator.SERIALIZABLE_COMMANDS ?
                cls("net.minecraft.commands.CommandPermissionLevels") : Commands.class;
        Object level = run(() -> holder.getField("LEVEL_ADMINS").get(null));
        return call(Commands.class, "hasPermission", level);
    }

    public static SuggestionProvider<CommandSourceStack> serverSuggestions(
            Function<MinecraftServer, ? extends Collection<String>> values) {
        if (!Authenticator.SERIALIZABLE_COMMANDS)
            return (context, builder) -> fill(builder, values.apply(context.getSource().getServer()));
        Method serverOnly = find(cls(
                "net.minecraft.commands.synchronization.SuggestionProviders",
                "net.minecraft.commands.SuggestionProviders",
                "net.minecraft.commands.suggestions.SuggestionProviders"), "serverOnly", 1);
        Class<?> callback = serverOnly.getParameterTypes()[0];
        Object handler = Proxy.newProxyInstance(callback.getClassLoader(), new Class<?>[]{callback},
                (proxy, method, args) -> {
                    if (method.getDeclaringClass() == Object.class) return method.invoke(values, args);
                    if (method.isDefault()) return InvocationHandler.invokeDefault(proxy, method, args);
                    return fill((SuggestionsBuilder) args[args.length - 1], values.apply((MinecraftServer) args[0]));
                });
        return run(() -> serverOnly.invoke(null, handler));
    }

    static CompletableFuture<Suggestions> fill(SuggestionsBuilder builder, Collection<String> values) {
        values.stream()
                .filter(v -> v.toLowerCase(Locale.ROOT).startsWith(builder.getRemainingLowerCase()))
                .forEach(builder::suggest);
        return builder.buildFuture();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static ClientboundCommandsPacket loginCommands(
            CommandDispatcher<CommandSourceStack> dispatcher, Collection<String> names, ServerPlayer player) {
        RootCommandNode root = new RootCommandNode();
        for (CommandNode<CommandSourceStack> node : dispatcher.getRoot().getChildren()) {
            if (names.contains(node.getName())) root.addChild(node);
        }
        if (Authenticator.SERIALIZABLE_COMMANDS) {
            Class<?> box = cls("net.minecraft.commands.SuggestionBox");
            Object tree = call(box, "fromFullTree", new CommandDispatcher<CommandSourceStack>(root));
            return run(() -> box.getMethod("toPacket", ServerPlayer.class).invoke(tree, player));
        }
        Object inspector = run(() -> {
            Field field = Commands.class.getDeclaredField("COMMAND_NODE_INSPECTOR");
            field.setAccessible(true);
            return field.get(null);
        });
        return run(() -> {
            for (Constructor<?> constructor : ClientboundCommandsPacket.class.getConstructors()) {
                if (constructor.getParameterCount() == 2) return constructor.newInstance(root, inspector);
            }
            throw new IllegalStateException("Missing command API: ClientboundCommandsPacket");
        });
    }

    static Class<?> cls(String... names) {
        for (String name : names) {
            try {
                return Class.forName(name, false, CommandSourceStack.class.getClassLoader());
            } catch (ClassNotFoundException ignored) {
            }
        }
        return null;
    }

    static Method find(Class<?> type, String name, int params) {
        if (type != null) {
            for (Method method : type.getMethods()) {
                if (method.getName().equals(name) &&
                        method.getParameterCount() == params &&
                        Modifier.isStatic(method.getModifiers())) {
                    return method;
                }
            }
        }
        throw new IllegalStateException("Missing command API: " + name);
    }

    static <T> T call(Class<?> type, String name, Object... args) {
        return run(() -> find(type, name, args.length).invoke(null, args));
    }

    @SuppressWarnings("unchecked")
    static <T> T run(Callable<Object> action) {
        try {
            return (T) action.call();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
