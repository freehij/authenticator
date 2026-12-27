package net.minecraft.world.entity.player;

import net.minecraft.core.NonNullList;
import net.minecraft.network.protocol.game.ClientboundSetPlayerInventoryPacket;
import net.minecraft.world.entity.EntityEquipment;
import net.minecraft.world.item.ItemStack;

public class Inventory {
    public NonNullList<ItemStack> items;
    public EntityEquipment equipment;

    public void clearContent() {
        throw new UnsupportedOperationException();
    }

    public ClientboundSetPlayerInventoryPacket createInventoryUpdatePacket(int slot) {
        throw new UnsupportedOperationException();
    }
}
