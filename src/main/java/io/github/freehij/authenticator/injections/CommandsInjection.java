package io.github.freehij.authenticator.injections;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import io.github.freehij.authenticator.Authenticator;
import io.github.freehij.authenticator.command.AuthenticatorCommands;
import io.github.freehij.authenticator.util.CommandCompat;
import io.github.freehij.authenticator.util.PlayerAuthData;
import io.github.freehij.authenticator.data.Messages;
import io.github.freehij.loader.annotation.*;
import io.github.freehij.loader.constant.At;
import io.github.freehij.loader.constant.FailStrategy;
import io.github.freehij.loader.constant.Shift;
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

    @Inject(at = At.RETURN)
    public static void initInjectionVanilla(InjectionHelper helper) {
        if (Authenticator.SERIALIZABLE_COMMANDS) return;
        register((CommandDispatcher<CommandSourceStack>) helper.getReflector().getField("dispatcher").get());
    }

    @Inject(method = "registerVanillaCommands",
            descriptor = "(Lcom/mojang/brigadier/CommandDispatcher;Lnet/minecraft/commands/Commands$CommandSelection;Lnet/minecraft/commands/CommandBuildContext;)V",
            at = At.RETURN, failStrategy = FailStrategy.SOFT)
    public static void registerVanillaCommandsInjections(InjectionHelper helper) {
        if (UPSTREAM || !Authenticator.SERIALIZABLE_COMMANDS) return;
        register((CommandDispatcher<CommandSourceStack>) helper.getArgs()[0]);
    }

    static void register(CommandDispatcher<CommandSourceStack> target) {
        if (target == dispatcher) return;
        dispatcher = target;
        AuthenticatorCommands.register(target);
    }

    @Inject(at = At.RETURN)
    public static void initInjectionPaper1(InjectionHelper helper) {
        String field = UPSTREAM ? "upstreamDispatcher" : Authenticator.SERIALIZABLE_COMMANDS ? null : "dispatcher";
        if (field == null) return;
        register((CommandDispatcher<CommandSourceStack>) helper.getReflector().getField(field).get());
    }

    @Inject(at = At.NONE, advancedAt = @AdvancedAt(at = AdvancedAt.At.INVOKE,
            optional = "java/util/function/Consumer;accept", shift = Shift.AFTER, ordinal = 0),
            locals = @Local(index = 2, type = "Lcom/mojang/brigadier/CommandDispatcher;")
    )
    public static void initInjectionPaper2(InjectionHelper helper) {
        if (UPSTREAM || !Authenticator.SERIALIZABLE_COMMANDS) return;
        register((CommandDispatcher<CommandSourceStack>) helper.getLocals()[0]);
    }

    @Inject(method = "performCommand")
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

    @Inject(method = "sendCommands")
    public static void sendCommandsInjection(InjectionHelper helper) {
        ServerPlayer player = (ServerPlayer) helper.getArgs()[0];
        if (!PlayerAuthData.exists(player)) return;
        player.connection.send(CommandCompat.loginCommands(dispatcher, LOGIN_COMMANDS, player));
        helper.setCancelled(true);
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
