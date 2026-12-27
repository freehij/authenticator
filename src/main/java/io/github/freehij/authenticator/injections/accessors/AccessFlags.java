package io.github.freehij.authenticator.injections.accessors;

import io.github.freehij.loader.annotation.FieldFlags;
import io.github.freehij.loader.constant.AccessMode;
import io.github.freehij.loader.constant.FailStrategy;
import io.github.freehij.loader.constant.FinalMode;

@FieldFlags({
        @FieldFlags.Field(
                owner = "net.minecraft.commands.Commands",
                names = "COMMAND_NODE_INSPECTOR",
                access = AccessMode.PUBLIC,
                finalMode = FinalMode.NON_FINAL,
                failStrategy = FailStrategy.SOFT
        ),
        @FieldFlags.Field(
                owner = "net.minecraft.server.network.ServerCommonPacketListenerImpl",
                names = "connection",
                access = AccessMode.PUBLIC,
                failStrategy = FailStrategy.SOFT
        ),
        @FieldFlags.Field(
                owner = "net.minecraft.server.network.ServerGamePacketListenerImpl",
                names = "connection",
                access = AccessMode.PUBLIC,
                failStrategy = FailStrategy.SOFT
        ),
        @FieldFlags.Field(
                owner = "net.minecraft.world.food.FoodData",
                names = {"exhaustionLevel", "tickTimer"},
                access = AccessMode.PUBLIC
        ),
        @FieldFlags.Field(
                owner = "net.minecraft.world.entity.player.Inventory",
                names = {"items", "equipment"},
                access = AccessMode.PUBLIC
        ),
        @FieldFlags.Field(
                owner = "net.minecraft.world.entity.EntityEquipment",
                names = "items",
                access = AccessMode.PUBLIC
        )
})
public final class AccessFlags {
}
