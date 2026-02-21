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

public final class MultitoolMiningSpeedService {
    private static final double BASE_BREAK_SPEED = 1.0D;
    private static final int TARGET_BLOCK_RANGE = 6;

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
        if (!isMultitool(held)) {
            setBreakSpeed(p, BASE_BREAK_SPEED);
            return;
        }
        sanitizeLegacyEfficiency(held);

        PlayerState.ShovelTier actualTier = multitoolTier(held.getType());
        if (actualTier == PlayerState.ShovelTier.NONE) {
            setBreakSpeed(p, BASE_BREAK_SPEED);
            return;
        }

        Block target = p.getTargetBlockExact(TARGET_BLOCK_RANGE, FluidCollisionMode.NEVER);
        if (target == null) {
            setBreakSpeed(p, BASE_BREAK_SPEED);
            return;
        }

        if (!isToolMineableBlock(target.getType())) {
            setBreakSpeed(p, BASE_BREAK_SPEED);
            return;
        }

        PlayerState.ShovelTier effectiveTier = downgradeTier(actualTier);
        double desiredSpeed = tierSpeed(effectiveTier);
        double currentSpeed = Tag.MINEABLE_SHOVEL.isTagged(target.getType()) ? tierSpeed(actualTier) : 1.0D;
        double multiplier = desiredSpeed / Math.max(0.0001D, currentSpeed);
        setBreakSpeed(p, Math.max(0.1D, multiplier));
    }

    private boolean isMultitool(ItemStack it) {
        if (it == null) return false;
        if (multitoolTier(it.getType()) == PlayerState.ShovelTier.NONE) return false;
        ItemMeta meta = it.getItemMeta();
        if (meta == null || meta.displayName() == null) return false;
        String plain = PlainTextComponentSerializer.plainText().serialize(meta.displayName());
        return plain.toLowerCase().contains("multitool");
    }

    private boolean isToolMineableBlock(Material block) {
        return Tag.MINEABLE_SHOVEL.isTagged(block)
                || Tag.MINEABLE_AXE.isTagged(block)
                || Tag.MINEABLE_PICKAXE.isTagged(block)
                || Tag.MINEABLE_HOE.isTagged(block);
    }

    private PlayerState.ShovelTier downgradeTier(PlayerState.ShovelTier tier) {
        return switch (tier) {
            case WOOD -> PlayerState.ShovelTier.WOOD;
            case STONE -> PlayerState.ShovelTier.WOOD;
            case IRON -> PlayerState.ShovelTier.STONE;
            case DIAMOND -> PlayerState.ShovelTier.IRON;
            case GOLD -> PlayerState.ShovelTier.DIAMOND;
            case NONE -> PlayerState.ShovelTier.NONE;
        };
    }

    private double tierSpeed(PlayerState.ShovelTier tier) {
        return switch (tier) {
            case WOOD -> 2.0D;
            case STONE -> 4.0D;
            case IRON -> 6.0D;
            case DIAMOND -> 8.0D;
            case GOLD -> 12.0D;
            case NONE -> 1.0D;
        };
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
        ItemMeta meta = held.getItemMeta();
        if (meta == null) return;
        if (!meta.hasEnchant(Enchantment.EFFICIENCY)) return;
        meta.removeEnchant(Enchantment.EFFICIENCY);
        held.setItemMeta(meta);
    }
}
