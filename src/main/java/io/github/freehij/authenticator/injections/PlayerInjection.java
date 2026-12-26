package io.github.freehij.authenticator.injections;

import io.github.freehij.authenticator.util.PlayerAuthData;
import io.github.freehij.loader.annotation.*;
import io.github.freehij.loader.constant.ArgMode;
import io.github.freehij.loader.util.InjectionHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

@EditClass("net/minecraft/world/entity/player/Player")
public class PlayerInjection {
    @Inject(method = "attack", argMode = ArgMode.NONE)
    public static void attackInjection(InjectionHelper helper) {
        Player player = (Player) helper.getSelf();
        if (player.isLocalPlayer()) return;
        if (PlayerAuthData.exists((ServerPlayer) player)) {
            helper.setCancelled(true);
        }
    }
}
