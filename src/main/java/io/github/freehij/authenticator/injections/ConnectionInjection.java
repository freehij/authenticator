package io.github.freehij.authenticator.injections;

import io.github.freehij.authenticator.util.PlayerAuthData;
import io.github.freehij.loader.annotation.*;
import io.github.freehij.loader.annotation.noreflection.NLocal;
import io.github.freehij.loader.util.*;
import net.minecraft.network.Connection;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

@EditClass("net/minecraft/network/Connection")
public class ConnectionInjection {
    @Inject(method = "disconnect", descriptor = "(Lnet/minecraft/network/DisconnectionDetails;)V",
            provideHelper = false)
    public static void disconnect(@NLocal(index = 0) Connection connection) {
        if (connection.getPacketListener() instanceof ServerGamePacketListenerImpl packetListener)
            PlayerAuthData.removeSafe(packetListener.getPlayer());
    }
}
