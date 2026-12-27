package net.minecraft.server.network;

import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.level.ServerPlayer;

public class ServerGamePacketListenerImpl {
    public ServerPlayer player;
    public Connection connection;

    public ServerPlayer getPlayer() {
        throw new UnsupportedOperationException();
    }

    public void resetFlyingTicks() {
        throw new UnsupportedOperationException();
    }

    public void resetPosition() {
        throw new UnsupportedOperationException();
    }

    public void teleport(double x, double y, double z, float yaw, float pitch) {
        throw new UnsupportedOperationException();
    }

    public void send(Packet<?> packet) {
        throw new UnsupportedOperationException();
    }

    public void disconnect(Component reason) {
        throw new UnsupportedOperationException();
    }
}
