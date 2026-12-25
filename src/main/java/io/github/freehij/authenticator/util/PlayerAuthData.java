package io.github.freehij.authenticator.util;

import com.google.common.collect.Maps;
import io.github.freehij.authenticator.Authenticator;
import io.github.freehij.authenticator.data.Values;
import io.github.freehij.loader.util.Reflector;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.*;

@SuppressWarnings("unchecked")
public class PlayerAuthData {
    static final Map<ServerPlayer, AuthDataEntry> map = new HashMap<>();

    static class AuthDataEntry {
        int attempts;
        final PlayerData playerData;

        AuthDataEntry(int attempts, PlayerData playerData) {
            this.attempts = attempts;
            this.playerData = playerData;
        }
    }

    public static class PlayerData {
        final ServerPlayer player;
        final double x, y, z, fallDistance;
        final float pitch, yaw, health;
        final ItemStack[] mainInvItems;
        final EnumMap<EquipmentSlot, ItemStack> equipmentInvItems = new EnumMap<>(EquipmentSlot.class);
        final Map<Holder<MobEffect>, MobEffectInstance> effects;

        PlayerData(ServerPlayer player) {
            this.player = player;
            x = player.getX();
            y = player.getY();
            z = player.getZ();
            pitch = player.getYRot();
            yaw = player.getXRot();
            health = player.getHealth();
            fallDistance = player.fallDistance;
            Reflector invReflector = new Reflector(Inventory.class, player.getInventory());
            mainInvItems = ((List<ItemStack>) invReflector.getField("items").get()).toArray(new ItemStack[0]);
            equipmentInvItems.putAll(((EnumMap<EquipmentSlot, ItemStack>) invReflector.getField("equipment")
                    .getField("items").get()));
            effects = Maps.newHashMap(player.getActiveEffectsMap());
        }

        public void restore() {
            player.connection.teleport(x, y, z, pitch, yaw);
            player.connection.resetPosition();
            player.setHealth(health);
            player.fallDistance = fallDistance;
            Reflector invReflector = new Reflector(Inventory.class, player.getInventory());
            List<ItemStack> mainInv = (List<ItemStack>) invReflector.getField("items").get();
            for (int i = 0; i < 36; i++) {
                mainInv.set(i, mainInvItems[i]);
                player.connection.send(player.getInventory().createInventoryUpdatePacket(i));
            }
            EnumMap<EquipmentSlot, ItemStack> equipmentInv =
                    (EnumMap<EquipmentSlot, ItemStack>)
                            invReflector
                                    .getField("equipment")
                                    .getField("items")
                                    .get();
            equipmentInv.putAll(equipmentInvItems);
            player.tickCount = 0;
            player.getActiveEffectsMap().putAll(effects);
            Reflector playerReflector = new Reflector(LivingEntity.class, player);
            for (MobEffectInstance effect : effects.values())
                playerReflector.invokeRaw(
                        "onEffectAdded",
                        new Class[] { MobEffectInstance.class, Entity.class },
                        effect, null
                );
            Authenticator.server.getCommands().sendCommands(player);
        }
    }

    public static boolean exists(ServerPlayer player) {
        return map.containsKey(player);
    }

    public static boolean increaseAttempts(ServerPlayer player) {
        map.get(player).attempts++;
        return map.get(player).attempts >= Values.maxLoginAttempts;
    }

    public static PlayerData getPlayerData(ServerPlayer player) {
        return map.get(player).playerData;
    }

    public static void createNew(ServerPlayer player) {
        map.put(player, new AuthDataEntry(0, new PlayerData(player)));
        player.setHealth(20);
        player.setPos(0, 65, 0);
        player.setYRot(0);
        player.setXRot(0);
        player.getInventory().clearContent();
        player.tickCount = 0;
        player.getActiveEffectsMap().clear();
        player.fallDistance = 0;
    }

    public static void removeSafe(ServerPlayer player) {
        if (!exists(player)) return;
        PlayerData data = getPlayerData(player);
        map.remove(player);
        data.restore();
    }
}
