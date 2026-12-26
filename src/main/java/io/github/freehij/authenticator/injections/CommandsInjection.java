package io.github.freehij.authenticator.injections;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import io.github.freehij.authenticator.Authenticator;
import io.github.freehij.authenticator.command.AuthenticatorCommands;
import io.github.freehij.authenticator.util.CommandCompat;
import io.github.freehij.authenticator.util.PlayerAuthData;
import io.github.freehij.authenticator.data.Messages;
import io.github.freehij.loader.annotation.*;
import io.github.freehij.loader.annotation.noreflection.NField;
import io.github.freehij.loader.annotation.noreflection.NLocal;
import io.github.freehij.loader.constant.ArgMode;
import io.github.freehij.loader.constant.At;
import io.github.freehij.loader.constant.FailStrategy;
import io.github.freehij.loader.util.InjectionHelper;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Set;

@SuppressWarnings({"unchecked", "deprecation"})
@EditClass("net/minecraft/commands/Commands")
public class CommandsInjection {
    static final boolean UPSTREAM = hasUpstream();
    static final Set<String> LOGIN_COMMANDS = Set.of("reg", "register", "l", "login");
    static CommandDispatcher<CommandSourceStack> dispatcher;

    //26.4
    @Inject(method = "registerVanillaCommands",
            descriptor = "(Lcom/mojang/brigadier/CommandDispatcher;Lnet/minecraft/commands/Commands$CommandSelection;Lnet/minecraft/commands/CommandBuildContext;)V",
            at = At.RETURN, failStrategy = FailStrategy.SOFT, provideHelper = false)
    public static void registerVanillaCommandsInjections(
            @NLocal(index = 0, typeString = "Lcom/mojang/brigadier/CommandDispatcher;")
            CommandDispatcher<CommandSourceStack> dispatcher) {
        if (UPSTREAM || !Authenticator.SERIALIZABLE_COMMANDS) return;
        register(dispatcher);
    }

    //26.3
    @Inject(at = At.RETURN, provideHelper = false)
    public static void initInjection(
            @NField(name = "upstreamDispatcher", failStrategy = FailStrategy.SOFT)
            CommandDispatcher<CommandSourceStack> upstream,
            @NField(name = "dispatcher", failStrategy = FailStrategy.SOFT)
            CommandDispatcher<CommandSourceStack> vanilla) {
        CommandDispatcher<CommandSourceStack> target = upstream != null ? upstream : vanilla;
        if (target != null) register(target);
    }

    //any
    @Inject(method = "performCommand", argMode = ArgMode.FETCH)
    public static void performCommandInjection(InjectionHelper helper) {
        CommandSourceStack source;
        String commandString;
        if (Authenticator.SERIALIZABLE_COMMANDS) {
            source = (CommandSourceStack) helper.getArgs()[0];
            commandString = helper.getArgs()[2].toString();
        } else {
            ParseResults<CommandSourceStack> results =
                    (ParseResults<CommandSourceStack>) helper.getArgs()[0];
            source = results.getContext().getSource();
            commandString = results.getReader().getString();
        }
        ServerPlayer player = source.getPlayer();
        if (PlayerAuthData.exists(player) && !isAllowed(commandString)) {
            source.sendFailure(Component.literal(Messages.notLoggedIn));
            helper.setCancelled(true);
        }
    }

    //any
    @Inject(method = "sendCommands", argMode = ArgMode.FETCH)
    public static void sendCommandsInjection(InjectionHelper helper) {
        ServerPlayer player = (ServerPlayer) helper.getArgs()[0];
        if (!PlayerAuthData.exists(player)) return;
        player.connection.send(CommandCompat.loginCommands(dispatcher, LOGIN_COMMANDS, player));
        helper.setCancelled(true);
    }

    static void register(CommandDispatcher<CommandSourceStack> target) {
        if (target == dispatcher) return;
        dispatcher = target;
        AuthenticatorCommands.register(target);
    }

    static boolean hasUpstream() {
        try {
            Commands.class.getField("upstreamDispatcher");
            return true;
        } catch (NoSuchFieldException e) {
            return false;
        }
    }

    static boolean isAllowed(String commandLine) {
        return commandLine.startsWith("reg ") || commandLine.startsWith("l ") || commandLine.startsWith("login ") ||
                commandLine.startsWith("register ");
    }
}
