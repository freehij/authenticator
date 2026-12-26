package io.github.freehij.authenticator.injections;

import io.github.freehij.authenticator.util.PlayerAuthData;
import io.github.freehij.authenticator.data.Messages;
import io.github.freehij.loader.annotation.*;
import io.github.freehij.loader.annotation.noreflection.NLocal;
import io.github.freehij.loader.constant.ArgMode;
import io.github.freehij.loader.constant.At;
import io.github.freehij.loader.constant.Shift;
import io.github.freehij.loader.util.InjectionHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

@SuppressWarnings("deprecation")
@EditClass("net/minecraft/server/network/ServerGamePacketListenerImpl")
public class ServerGamePacketListenerImplInjection {
    @Inject(method = "handleChat")
    public static void handleChatInjection(InjectionHelper helper) {
        ServerPlayer player = ((ServerGamePacketListenerImpl) helper.getSelf()).player;
        if (PlayerAuthData.exists(player)) {
            player.sendSystemMessage(Component.literal(Messages.notLoggedIn));
            helper.setCancelled(true);
        }
    }

    @Inject(method = "tickPlayer", provideHelper = false)
    public static void tickPlayerInjection(@NLocal(index = 0) ServerGamePacketListenerImpl packetListener) {
        if (PlayerAuthData.exists(packetListener.player)) packetListener.resetFlyingTicks();
    }

    @Inject(method = "handleMovePlayer", at = At.NONE,
            advancedAt = @AdvancedAt(at = AdvancedAt.At.INVOKE,
                    optional = "net/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread",
                    shift = Shift.AFTER))
    public static void handleMovePlayerInjection(InjectionHelper helper) {
        ServerPlayer player = ((ServerGamePacketListenerImpl) helper.getSelf()).player;
        if (PlayerAuthData.exists(player)) helper.setCancelled(true);
    }

    @Inject(method = {
            "handleSetCreativeModeSlot",
            "handleContainerButtonClick",
            "handleContainerClose",
            "handleRenameItem",
            "handleSetBeaconPacket",
            "handleBundleItemSelectedPacket",
            "handleEditBook",
            "handlePickItemFromBlock",
            "handlePickItemFromEntity",
            "handleUseItemOn",
            "handleUseItem",
            "handleInteract",
            "handleAttack",
            "handlePunch",
            "handleAnimate",
            "handleSetCarriedItem",
            "handlePlayerCommand",
            "handlePlayerAbilities",
            "handleChangeGameMode"
    }, argMode = ArgMode.NONE)
    public static void handleGameplayInjection(InjectionHelper helper) {
        ServerPlayer player = ((ServerGamePacketListenerImpl) helper.getSelf()).player;
        if (PlayerAuthData.exists(player)) helper.setCancelled(true);
    }

    @Inject(method = "handlePlayerAction", argMode = ArgMode.NONE)
    public static void handlePlayerActionInjection(InjectionHelper helper,
                                                   @NLocal(index = 1) ServerboundPlayerActionPacket packet) {
        ServerPlayer player = ((ServerGamePacketListenerImpl) helper.getSelf()).player;
        if (!PlayerAuthData.exists(player)) return;
        ServerboundPlayerActionPacket.Action action = packet.getAction();
        if (action == ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK ||
                action == ServerboundPlayerActionPacket.Action.STOP_DESTROY_BLOCK ||
                action == ServerboundPlayerActionPacket.Action.ABORT_DESTROY_BLOCK ||
                action.name().equals("CHANGE_DESTROY_DIRECTION")) return;
        helper.setCancelled(true);
    }
}
