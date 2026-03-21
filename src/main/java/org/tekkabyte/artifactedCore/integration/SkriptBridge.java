package org.tekkabyte.artifactedCore.integration;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.tekkabyte.artifactedCore.core.GlobalMultiplierService;

import java.lang.reflect.Method;

public final class SkriptBridge {
    private static final TextColor BOOSTER_TITLE_COLOR = TextColor.fromHexString("#53cfff");

    private SkriptBridge() {}

    public static boolean tryUseBooster(Player player, ItemStack booster, String multi, Number minutes) {
        long wholeMinutes = minutes == null ? 0L : minutes.longValue();
        return tryUseBooster(player, booster, multi, wholeMinutes);
    }

    public static boolean tryUseBooster(Player player, ItemStack booster, String multi, Number minutes, String label) {
        return tryUseBooster(player, booster, multi, minutes);
    }

    public static boolean tryUseBooster(Player player, ItemStack booster, String multi, long minutes, String label) {
        return tryUseBooster(player, booster, multi, minutes);
    }

    public static boolean tryUseBooster(Player player, ItemStack booster, String multi, long minutes) {
        if (player == null || booster == null || booster.getType() == Material.AIR) {
            return false;
        }

        GlobalMultiplierService globalMultipliers = service();
        if (globalMultipliers == null) {
            return false;
        }

        EquipmentSlot matchedHand = matchingHand(player, booster);
        if (matchedHand == null) {
            return false;
        }

        ItemStack held = itemInHand(player, matchedHand);

        long durationMs = minutesToMillis(minutes);
        if (durationMs <= 0L) {
            sendError(player, "Booster duration must be greater than 0 minutes.");
            return false;
        }

        double multiplier = parseMultiplier(multi);
        if (!Double.isFinite(multiplier) || multiplier <= 0.0d) {
            sendError(player, "Booster multiplier must be a number greater than 0.");
            return false;
        }

        if (!globalMultipliers.tryActivateIncomeMultiplier(multiplier, durationMs)) {
            String remaining = GlobalMultiplierService.formatDuration(globalMultipliers.remainingIncomeMultiplierMs());
            sendError(player, "A global booster is already active for another " + remaining + ".");
            return false;
        }

        consumeOneFromHand(player, matchedHand, held);

        String durationText = switch ((int) minutes) {
            case 60 -> "1 hour";
            case 120 -> "2 hours";
            default -> minutes + " minutes";
        };
        String activator = player.getName() == null ? "Unknown" : player.getName();
        for (Player online : Bukkit.getOnlinePlayers()) {
            online.showTitle(Title.title(
                    Component.text("BOOSTER", BOOSTER_TITLE_COLOR),
                    Component.text("Activated for " + durationText + " by " + activator + "!", NamedTextColor.WHITE)
            ));
        }
        return true;
    }

    private static GlobalMultiplierService service() {
        Plugin plugin = Bukkit.getPluginManager().getPlugin("ArtifactedCore");
        if (plugin == null) {
            return null;
        }

        try {
            Method getter = plugin.getClass().getMethod("getGlobalMultiplierService");
            Object value = getter.invoke(plugin);
            return value instanceof GlobalMultiplierService service ? service : null;
        } catch (ReflectiveOperationException ex) {
            return null;
        }
    }

    private static long minutesToMillis(long minutes) {
        if (minutes <= 0L) {
            return 0L;
        }
        try {
            return Math.multiplyExact(minutes, 60_000L);
        } catch (ArithmeticException ex) {
            return Long.MAX_VALUE;
        }
    }

    private static double parseMultiplier(String input) {
        if (input == null) {
            return Double.NaN;
        }

        String normalized = input.trim().toLowerCase();
        if (normalized.endsWith("x")) {
            normalized = normalized.substring(0, normalized.length() - 1).trim();
        }

        try {
            return Double.parseDouble(normalized);
        } catch (NumberFormatException ex) {
            return Double.NaN;
        }
    }

    private static void sendError(Player player, String message) {
        player.sendMessage(Component.text(message, NamedTextColor.RED));
        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.8f, 0.6f);
    }

    private static EquipmentSlot matchingHand(Player player, ItemStack booster) {
        if (isMatchingItem(player.getInventory().getItemInMainHand(), booster)) {
            return EquipmentSlot.HAND;
        }
        if (isMatchingItem(player.getInventory().getItemInOffHand(), booster)) {
            return EquipmentSlot.OFF_HAND;
        }
        return null;
    }

    private static ItemStack itemInHand(Player player, EquipmentSlot hand) {
        return hand == EquipmentSlot.OFF_HAND
                ? player.getInventory().getItemInOffHand()
                : player.getInventory().getItemInMainHand();
    }

    private static boolean isMatchingItem(ItemStack held, ItemStack booster) {
        return held != null && held.getType() != Material.AIR && held.isSimilar(booster);
    }

    private static void consumeOneFromHand(Player player, EquipmentSlot hand, ItemStack held) {
        int nextAmount = held.getAmount() - 1;
        if (nextAmount <= 0) {
            setItemInHand(player, hand, new ItemStack(Material.AIR));
            return;
        }

        ItemStack updated = held.clone();
        updated.setAmount(nextAmount);
        setItemInHand(player, hand, updated);
    }

    private static void setItemInHand(Player player, EquipmentSlot hand, ItemStack item) {
        if (hand == EquipmentSlot.OFF_HAND) {
            player.getInventory().setItemInOffHand(item);
            return;
        }
        player.getInventory().setItemInMainHand(item);
    }
}
