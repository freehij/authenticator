package io.github.freehij.authenticator.injections;

import io.github.freehij.authenticator.util.PlayerAuthData;
import io.github.freehij.loader.annotation.EditClass;
import io.github.freehij.loader.annotation.Inject;
import io.github.freehij.loader.util.InjectionHelper;
import net.minecraft.server.players.NameAndId;

@EditClass("net/minecraft/server/players/PlayerList")
public class PlayerListInjection {
    @Inject(method = "isOp")
    public static void isOpInjection(InjectionHelper helper) {
        NameAndId nameAndId = (NameAndId) helper.getArgs()[0];
        if (nameAndId != null && PlayerAuthData.exists(nameAndId.id())) {
            helper.setReturnValue(false);
            helper.setCancelled(true);
        }
    }
}
