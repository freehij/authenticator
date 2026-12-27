package net.minecraft.commands;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import net.minecraft.network.protocol.game.ClientboundCommandsPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionProviderCheck;
import net.minecraft.server.permissions.PermissionSetSupplier;

public final class Commands {
    public static final ClientboundCommandsPacket.NodeInspector<CommandSourceStack> COMMAND_NODE_INSPECTOR = null;
    public static final PermissionCheck LEVEL_ADMINS = null;

    public static LiteralArgumentBuilder<CommandSourceStack> literal(String literal) {
        throw new UnsupportedOperationException();
    }

    public static <T> RequiredArgumentBuilder<CommandSourceStack, T> argument(String name, ArgumentType<T> type) {
        throw new UnsupportedOperationException();
    }

    public void sendCommands(ServerPlayer player) {
        throw new UnsupportedOperationException();
    }

    public static <T extends PermissionSetSupplier> PermissionProviderCheck<T> hasPermission(
            PermissionCheck permission) {
        throw new UnsupportedOperationException();
    }
}
