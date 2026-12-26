package io.github.freehij.authenticator.injections;

import io.github.freehij.authenticator.util.PlayerAuthData;
import io.github.freehij.loader.annotation.*;
import io.github.freehij.loader.annotation.noreflection.NLocal;
import io.github.freehij.loader.constant.ArgMode;
import io.github.freehij.loader.util.InjectionHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

@EditClass("net/minecraft/world/inventory/AbstractContainerMenu")
public class AbstractContainerMenuInjection {
    @Inject(method = "clicked", argMode = ArgMode.NONE)
    public static void clickedInjection(InjectionHelper helper, @NLocal(index = 4) Player player) {
        if (player instanceof ServerPlayer serverPlayer && PlayerAuthData.exists(serverPlayer))
            helper.setCancelled(true);
    }
}
