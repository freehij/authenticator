package io.github.freehij.authenticator.injections;

import io.github.freehij.authenticator.util.PlayerAuthData;
import io.github.freehij.loader.annotation.*;
import io.github.freehij.loader.annotation.noreflection.NLocal;
import io.github.freehij.loader.constant.ArgMode;
import io.github.freehij.loader.util.InjectionHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;

@EditClass("net/minecraft/world/item/BlockItem")
public class BlockItemInjection {
    @Inject(method = "canPlace", argMode = ArgMode.NONE)
    public static void canPlaceInjection(InjectionHelper helper, @NLocal(index = 1) BlockPlaceContext context) {
        Player player = context.getPlayer();
        if (player.isLocalPlayer()) return;
        if (PlayerAuthData.exists(((ServerPlayer) player))) {
            helper.setReturnValue(false);
            helper.setCancelled(true);
        }
    }
}
