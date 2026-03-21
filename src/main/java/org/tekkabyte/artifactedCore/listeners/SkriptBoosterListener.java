package org.tekkabyte.artifactedCore.listeners;

import ch.njol.skript.variables.Variables;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.tekkabyte.artifactedCore.core.GlobalMultiplierService;
import org.tekkabyte.artifactedCore.effects.Effects;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class SkriptBoosterListener implements Listener {
    private static final TextColor BOOSTER_TITLE_COLOR = TextColor.fromHexString("#53cfff");
    private static final List<BoosterDefinition> BOOSTERS = List.of(
            new BoosterDefinition("item::1.5x30", 1.5d, 30L),
            new BoosterDefinition("item::1.5x60", 1.5d, 60L),
            new BoosterDefinition("item::1.5x120", 1.5d, 120L),
            new BoosterDefinition("item::2x30", 2.0d, 30L),
            new BoosterDefinition("item::2x60", 2.0d, 60L),
            new BoosterDefinition("item::2x120", 2.0d, 120L),
            new BoosterDefinition("item::3x30", 3.0d, 30L),
            new BoosterDefinition("item::3x60", 3.0d, 60L),
            new BoosterDefinition("item::3x120", 3.0d, 120L)
    );

    private final GlobalMultiplierService globalMultipliers;
    private final Effects effects;
    private final Map<UseKey, Integer> lastUseTickByHand = new HashMap<>();

    public SkriptBoosterListener(GlobalMultiplierService globalMultipliers, Effects effects) {
        this.globalMultipliers = globalMultipliers;
        this.effects = effects;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteract(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        if (tryActivateFrom(player(event), event.getHand(), event.getItem())) {
            event.setCancelled(true);
            event.setUseItemInHand(Event.Result.DENY);
            event.setUseInteractedBlock(Event.Result.DENY);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        if (tryActivateFrom(event.getPlayer(), event.getHand(), itemInHand(event.getPlayer(), event.getHand()))) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteractAtEntity(PlayerInteractAtEntityEvent event) {
        if (tryActivateFrom(event.getPlayer(), event.getHand(), itemInHand(event.getPlayer(), event.getHand()))) {
            event.setCancelled(true);
        }
    }

    private BoosterDefinition matchingBooster(ItemStack usedItem) {
        for (BoosterDefinition booster : BOOSTERS) {
            Object raw = Variables.getVariable(booster.variableName(), null, false);
            if (!(raw instanceof ItemStack configuredItem)) {
                continue;
            }
            if (configuredItem.getType() == Material.AIR) {
                continue;
            }
            if (usedItem.isSimilar(configuredItem)) {
                return booster;
            }
        }
        return null;
    }

    private boolean tryActivateFrom(Player player, EquipmentSlot hand, ItemStack usedItem) {
        if (player == null || hand == null || player.getGameMode() == GameMode.SPECTATOR) {
            return false;
        }
        if (usedItem == null || usedItem.getType() == Material.AIR) {
            return false;
        }
        if (alreadyHandledThisTick(player.getUniqueId(), hand, player.getTicksLived())) {
            return false;
        }

        BoosterDefinition booster = matchingBooster(usedItem);
        if (booster == null) {
            return false;
        }

        ItemStack held = itemInHand(player, hand);
        if (held == null || held.getType() == Material.AIR) {
            return false;
        }

        long durationMs = booster.durationMinutes() * 60_000L;
        if (!globalMultipliers.tryActivateIncomeMultiplier(booster.multiplier(), durationMs)) {
            String remaining = GlobalMultiplierService.formatDuration(globalMultipliers.remainingIncomeMultiplierMs());
            effects.error(player, "A global booster is already active for another " + remaining + ".");
            rememberHandled(player.getUniqueId(), hand, player.getTicksLived());
            return true;
        }

        consumeOne(player, hand, held);
        broadcastActivation(player, booster.durationMinutes());
        rememberHandled(player.getUniqueId(), hand, player.getTicksLived());
        return true;
    }

    private boolean alreadyHandledThisTick(UUID playerId, EquipmentSlot hand, int tick) {
        Integer lastTick = lastUseTickByHand.get(new UseKey(playerId, hand));
        return lastTick != null && lastTick == tick;
    }

    private void rememberHandled(UUID playerId, EquipmentSlot hand, int tick) {
        lastUseTickByHand.put(new UseKey(playerId, hand), tick);
    }

    private void broadcastActivation(Player activator, long minutes) {
        String durationText = switch ((int) minutes) {
            case 60 -> "1 hour";
            case 120 -> "2 hours";
            default -> minutes + " minutes";
        };
        String activatorName = activator.getName() == null ? "Unknown" : activator.getName();
        for (Player online : Bukkit.getOnlinePlayers()) {
            online.showTitle(Title.title(
                    Component.text("BOOSTER", BOOSTER_TITLE_COLOR),
                    Component.text("Activated for " + durationText + " by " + activatorName + "!", NamedTextColor.WHITE)
            ));
        }
    }

    private ItemStack itemInHand(Player player, EquipmentSlot hand) {
        return hand == EquipmentSlot.OFF_HAND
                ? player.getInventory().getItemInOffHand()
                : player.getInventory().getItemInMainHand();
    }

    private void consumeOne(Player player, EquipmentSlot hand, ItemStack held) {
        int nextAmount = held.getAmount() - 1;
        ItemStack updated = nextAmount <= 0 ? new ItemStack(Material.AIR) : held.clone();
        if (nextAmount > 0) {
            updated.setAmount(nextAmount);
        }

        if (hand == EquipmentSlot.OFF_HAND) {
            player.getInventory().setItemInOffHand(updated);
            return;
        }
        player.getInventory().setItemInMainHand(updated);
    }

    private record BoosterDefinition(String variableName, double multiplier, long durationMinutes) {}

    private record UseKey(UUID playerId, EquipmentSlot hand) {}

    private static Player player(PlayerInteractEvent event) {
        return event.getPlayer();
    }
}
