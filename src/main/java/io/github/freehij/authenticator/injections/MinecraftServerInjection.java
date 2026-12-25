package io.github.freehij.authenticator.injections;

import io.github.freehij.authenticator.Authenticator;
import io.github.freehij.authenticator.util.PlayerAuthData;
import io.github.freehij.authenticator.data.Values;
import io.github.freehij.loader.annotation.*;
import io.github.freehij.loader.annotation.noreflection.NField;
import io.github.freehij.loader.annotation.noreflection.NLocal;
import io.github.freehij.loader.constant.At;
import io.github.freehij.loader.util.InjectionHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;

@SuppressWarnings("deprecation")
@EditClass("net/minecraft/server/MinecraftServer")
public class MinecraftServerInjection {
    @Inject(at = At.RETURN, provideHelper = false)
    public static void mainInjection(@NLocal(index = 0) MinecraftServer server) {
        Authenticator.init(server);
        new Thread(() -> {
            if (Values.saveInterval <= -1) return;
            while (Authenticator.server.isRunning()) {
                if (Authenticator.server.getTickCount() % Values.saveInterval == 0)
                    Authenticator.database.save();
                try {
                    Thread.sleep(50);
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
            }
        }).start();
    }

    @Inject(method = "stopServer", provideHelper = false)
    public static void stopServerInjection(@NField(name = "playerList") PlayerList playerList) {
        for (ServerPlayer player : playerList.getPlayers()) PlayerAuthData.removeSafe(player);
        Authenticator.database.save();
        Authenticator.database.close();
    }
}
