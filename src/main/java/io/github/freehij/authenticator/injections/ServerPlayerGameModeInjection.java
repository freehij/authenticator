package io.github.freehij.authenticator.injections;

import io.github.freehij.authenticator.util.PlayerAuthData;
import io.github.freehij.loader.annotation.*;
import io.github.freehij.loader.annotation.noreflection.NField;
import io.github.freehij.loader.annotation.noreflection.NLocal;
import io.github.freehij.loader.constant.ArgMode;
import io.github.freehij.loader.util.InjectionHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.level.ServerPlayer;

@EditClass("net/minecraft/server/level/ServerPlayerGameMode")
public class ServerPlayerGameModeInjection {
    @Inject(method = "handleBlockBreakAction", argMode = ArgMode.NONE)
    public static void destroyInjection(InjectionHelper helper, @NField(name = "player") ServerPlayer player,
                                        @NLocal(index = 1) BlockPos pos) {
        if (PlayerAuthData.exists(player)) {
            player.connection.send(new ClientboundBlockUpdatePacket(pos, player.level().getBlockState(pos)));
            helper.setCancelled(true);
        }
    }

    @Inject(method = "destroyBlock", argMode = ArgMode.NONE)
    public static void destroyBlockInjection(InjectionHelper helper, @NField(name = "player") ServerPlayer player) {
        if (PlayerAuthData.exists(player)) {
            helper.setReturnValue(false);
            helper.setCancelled(true);
        }
    }
}
