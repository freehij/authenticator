package io.github.freehij.authenticator.injections;

import io.github.freehij.authenticator.util.PlayerAuthData;
import io.github.freehij.loader.annotation.*;
import io.github.freehij.loader.annotation.noreflection.NField;
import io.github.freehij.loader.util.InjectionHelper;
import net.minecraft.server.level.ServerPlayer;

@EditClass("net/minecraft/server/level/ServerPlayerGameMode")
public class ServerPlayerGameModeInjection {
    @Inject(method = "handleBlockBreakAction")
    public static void destroyInjection(InjectionHelper helper, @NField(name = "player") ServerPlayer player) {
        if (PlayerAuthData.exists(player))
            helper.setCancelled(true);
    }
}
