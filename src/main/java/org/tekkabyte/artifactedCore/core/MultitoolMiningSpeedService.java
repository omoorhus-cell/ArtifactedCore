package org.tekkabyte.artifactedCore.core;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.tekkabyte.artifactedCore.data.PlayerState;

import java.util.EnumSet;
import java.util.Set;

public final class MultitoolMiningSpeedService {
    private static final double BASE_BREAK_SPEED = 1.0D;
    private static final int TARGET_BLOCK_RANGE = 6;
    private static final Set<Material> STONE_SPEED_BLOCKS = EnumSet.of(
            Material.CHISELED_DEEPSLATE,
            Material.DEEPSLATE_TILES,
            Material.CRACKED_DEEPSLATE_TILES,
            Material.DEEPSLATE
    );
    private static final double STONE_SPEED_MULTIPLIER = 2.0D;

    private final Plugin plugin;
    private BukkitTask tickTask;

    public MultitoolMiningSpeedService(Plugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        stop();
        tickTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) {
                applyFor(p);
            }
        }, 1L, 1L);
    }

    public void stop() {
        if (tickTask != null) tickTask.cancel();
        tickTask = null;
        for (Player p : Bukkit.getOnlinePlayers()) {
            setBreakSpeed(p, BASE_BREAK_SPEED);
        }
    }

    private void applyFor(Player p) {
        ItemStack held = p.getInventory().getItemInMainHand();
        sanitizeLegacyEfficiency(held);

        Double miningSpeed = loreMiningSpeed(held);
        if (miningSpeed == null || miningSpeed <= 0.0D) {
            setBreakSpeed(p, BASE_BREAK_SPEED);
            return;
        }

        Block target = p.getTargetBlockExact(TARGET_BLOCK_RANGE, FluidCollisionMode.NEVER);
        if (target == null) {
            setBreakSpeed(p, BASE_BREAK_SPEED);
            return;
        }

        if (!isEfficientTarget(held, target.getType())) {
            setBreakSpeed(p, BASE_BREAK_SPEED);
            return;
        }

        double multiplier = miningSpeed;
        if (usesStoneMiningSpeed(target.getType())) {
            multiplier *= STONE_SPEED_MULTIPLIER;
        }
        setBreakSpeed(p, Math.max(0.1D, multiplier));
    }

    private boolean isMultitool(ItemStack it) {
        if (it == null) return false;
        if (multitoolTier(it.getType()) == PlayerState.ShovelTier.NONE) return false;
        ItemMeta meta = it.getItemMeta();
        if (meta == null || meta.displayName() == null) return false;
        String plain = PlainTextComponentSerializer.plainText().serialize(meta.displayName());
        String normalized = plain.toLowerCase().replaceAll("[^a-z0-9]+", "");
        return normalized.contains("multitool");
    }

    private boolean isEfficientTarget(ItemStack held, Material block) {
        if (held == null || block == null) {
            return false;
        }
        Material toolType = held.getType();
        if (isMultitool(held)) {
            return usesStoneMiningSpeed(block)
                    || Tag.MINEABLE_SHOVEL.isTagged(block)
                    || Tag.MINEABLE_AXE.isTagged(block)
                    || Tag.MINEABLE_PICKAXE.isTagged(block)
                    || Tag.MINEABLE_HOE.isTagged(block);
        }
        if (toolType.name().endsWith("_PICKAXE")) {
            return usesStoneMiningSpeed(block) || Tag.MINEABLE_PICKAXE.isTagged(block);
        }
        if (toolType.name().endsWith("_AXE")) {
            return Tag.MINEABLE_AXE.isTagged(block);
        }
        if (toolType.name().endsWith("_SHOVEL")) {
            return Tag.MINEABLE_SHOVEL.isTagged(block);
        }
        if (toolType.name().endsWith("_HOE")) {
            return Tag.MINEABLE_HOE.isTagged(block);
        }
        return false;
    }

    private boolean usesStoneMiningSpeed(Material block) {
        return block != null && STONE_SPEED_BLOCKS.contains(block);
    }

    private PlayerState.ShovelTier multitoolTier(Material mat) {
        return switch (mat) {
            case WOODEN_SHOVEL -> PlayerState.ShovelTier.WOOD;
            case STONE_SHOVEL -> PlayerState.ShovelTier.STONE;
            case IRON_SHOVEL -> PlayerState.ShovelTier.IRON;
            case DIAMOND_SHOVEL -> PlayerState.ShovelTier.DIAMOND;
            case GOLDEN_SHOVEL -> PlayerState.ShovelTier.GOLD;
            default -> PlayerState.ShovelTier.NONE;
        };
    }

    private void setBreakSpeed(Player p, double value) {
        AttributeInstance attr = p.getAttribute(Attribute.BLOCK_BREAK_SPEED);
        if (attr == null) return;
        if (Math.abs(attr.getBaseValue() - value) < 0.0001D) return;
        attr.setBaseValue(value);
    }

    private void sanitizeLegacyEfficiency(ItemStack held) {
        if (held == null) return;
        ItemMeta meta = held.getItemMeta();
        if (meta == null) return;
        if (!meta.hasEnchant(Enchantment.EFFICIENCY)) return;
        meta.removeEnchant(Enchantment.EFFICIENCY);
        held.setItemMeta(meta);
    }

    private Double loreMiningSpeed(ItemStack held) {
        if (held == null || held.getType() == Material.AIR) {
            return null;
        }
        ItemMeta meta = held.getItemMeta();
        if (meta == null) {
            return null;
        }
        var lore = meta.lore();
        if (lore == null) {
            return null;
        }
        for (var line : lore) {
            String plain = line == null ? "" : PlainTextComponentSerializer.plainText().serialize(line);
            if (!plain.contains("Mining Speed")) {
                continue;
            }
            return firstNumberInText(plain);
        }
        return null;
    }

    private Double firstNumberInText(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        StringBuilder current = new StringBuilder();
        boolean seenDigit = false;
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (Character.isDigit(ch)) {
                current.append(ch);
                seenDigit = true;
                continue;
            }
            if (ch == '.' && seenDigit && current.indexOf(".") < 0) {
                current.append(ch);
                continue;
            }
            if (seenDigit) {
                break;
            }
        }
        if (!seenDigit) {
            return null;
        }
        try {
            return Double.parseDouble(current.toString());
        } catch (NumberFormatException ignored) {
            return null;
        }
    }
}
