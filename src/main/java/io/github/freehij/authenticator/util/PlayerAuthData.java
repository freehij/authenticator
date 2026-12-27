package io.github.freehij.authenticator.util;

import com.google.common.collect.Maps;
import io.github.freehij.authenticator.Authenticator;
import io.github.freehij.authenticator.data.Values;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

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
        final int airSupply, remainingFireTicks, ticksFrozen;
        final float absorptionAmount, saturationLevel, exhaustionLevel;
        final int foodLevel, foodTickTimer;
        final GameType gameMode;
        final Abilities.Packed abilities;
        final List<AttributeInstance.Packed> attributes;
        final boolean fallFlying;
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
            airSupply = player.getAirSupply();
            fallDistance = player.fallDistance;
            remainingFireTicks = player.getRemainingFireTicks();
            ticksFrozen = player.getTicksFrozen();
            absorptionAmount = player.getAbsorptionAmount();
            FoodData foodData = player.getFoodData();
            foodLevel = foodData.getFoodLevel();
            saturationLevel = foodData.getSaturationLevel();
            exhaustionLevel = foodData.exhaustionLevel;
            foodTickTimer = foodData.tickTimer;
            gameMode = player.gameMode.getGameModeForPlayer();
            abilities = player.getAbilities().pack();
            attributes = player.getAttributes().pack();
            fallFlying = player.isFallFlying();
            Inventory inventory = player.getInventory();
            mainInvItems = inventory.items.toArray(new ItemStack[0]);
            equipmentInvItems.putAll(inventory.equipment.items);
            effects = Maps.newHashMap(player.getActiveEffectsMap());
        }

        public void restore() {
            player.connection.teleport(x, y, z, pitch, yaw);
            player.connection.resetPosition();
            if (player.connection != null) player.setGameMode(gameMode);
            player.getAbilities().apply(abilities);
            player.onUpdateAbilities();
            player.getActiveEffectsMap().clear();
            for (MobEffectInstance effect : effects.values())
                player.forceAddEffect(effect, null);
            player.getAttributes().apply(attributes);
            player.setHealth(health);
            player.setAirSupply(airSupply);
            player.fallDistance = fallDistance;
            player.setRemainingFireTicks(remainingFireTicks);
            player.setTicksFrozen(ticksFrozen);
            player.setAbsorptionAmount(absorptionAmount);
            FoodData foodData = player.getFoodData();
            foodData.setFoodLevel(foodLevel);
            foodData.setSaturation(saturationLevel);
            foodData.exhaustionLevel = exhaustionLevel;
            foodData.tickTimer = foodTickTimer;
            Inventory inventory = player.getInventory();
            for (int i = 0; i < 36; i++) {
                inventory.items.set(i, mainInvItems[i]);
                player.connection.send(inventory.createInventoryUpdatePacket(i));
            }
            inventory.equipment.items.putAll(equipmentInvItems);
            if (fallFlying) player.startFallFlying();
            player.tickCount = 0;
            refreshPermissions(player);
            Authenticator.server.getCommands().sendCommands(player);
        }
    }

    static void refreshPermissions(ServerPlayer player) {
        try {
            Object bukkitPlayer = player.getClass().getMethod("getBukkitEntity").invoke(player);
            if (bukkitPlayer != null)
                bukkitPlayer.getClass().getMethod("recalculatePermissions").invoke(bukkitPlayer);
        } catch (ReflectiveOperationException ignored) {
        }
    }

    public static boolean exists(ServerPlayer player) {
        return map.containsKey(player);
    }

    public static boolean exists(UUID uuid) {
        for (ServerPlayer player : map.keySet())
            if (player.getUUID().equals(uuid)) return true;
        return false;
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
        player.stopFallFlying();
        if (player.connection != null) player.setGameMode(GameType.SURVIVAL);
        for (Holder<MobEffect> effect : new ArrayList<>(player.getActiveEffectsMap().keySet()))
            effect.value().removeAttributeModifiers(player.getAttributes());
        player.getActiveEffectsMap().clear();
        player.setHealth(20);
        player.setAirSupply(player.getMaxAirSupply());
        player.setRemainingFireTicks(0);
        player.setTicksFrozen(0);
        player.setAbsorptionAmount(0);
        FoodData foodData = player.getFoodData();
        foodData.setFoodLevel(20);
        foodData.setSaturation(20f);
        foodData.exhaustionLevel = 0f;
        foodData.tickTimer = 0;
        player.setPos(0, 65, 0);
        player.setYRot(0);
        player.setXRot(0);
        player.getInventory().clearContent();
        player.tickCount = 0;
        player.fallDistance = 0;
        refreshPermissions(player);
    }

    public static void removeSafe(ServerPlayer player) {
        if (!exists(player)) return;
        PlayerData data = getPlayerData(player);
        map.remove(player);
        data.restore();
    }
}
