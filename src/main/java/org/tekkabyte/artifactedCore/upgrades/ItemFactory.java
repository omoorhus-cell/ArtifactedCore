package org.tekkabyte.artifactedCore.upgrades;

import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.tekkabyte.artifactedCore.effects.Effects;
import org.tekkabyte.artifactedCore.util.TextStyles;

import java.util.List;
import java.util.Map;

public final class ItemFactory {
    public static ItemStack unbreakableNamed(Material mat, String mmName) {
        return unbreakableNamedWithLore(mat, mmName, List.of());
    }

    public static ItemStack unbreakableNamedWithLore(Material mat, String styledName, List<String> styledLore) {
        ItemStack it = new ItemStack(mat, 1);
        ItemMeta meta = it.getItemMeta();
        meta.displayName(TextStyles.component(styledName).decoration(TextDecoration.ITALIC, false));
        if (!styledLore.isEmpty()) {
            meta.lore(styledLore.stream()
                    .map(line -> TextStyles.component(line).decoration(TextDecoration.ITALIC, false))
                    .toList());
        }
        meta.setUnbreakable(true);
        meta.addItemFlags(
                ItemFlag.HIDE_UNBREAKABLE,
                ItemFlag.HIDE_ENCHANTS,
                ItemFlag.HIDE_ATTRIBUTES
        );
        hideTrimAndDyeInfo(meta);
        hideEnchantVisuals(meta);
        it.setItemMeta(meta);
        return it;
    }

    public static ItemStack unbreakableNamedEnchantedHidden(Material mat, String mmName, Map<Enchantment, Integer> enchants) {
        ItemStack it = unbreakableNamed(mat, mmName);
        ItemMeta meta = it.getItemMeta();
        for (var e : enchants.entrySet()) {
            meta.addEnchant(e.getKey(), e.getValue(), true);
        }
        hideEnchantVisuals(meta);
        it.setItemMeta(meta);
        return it;
    }

    public static void hideEnchantVisuals(ItemMeta meta) {
        if (meta == null) return;
        meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        try {
            ItemMeta.class.getMethod("setEnchantmentGlintOverride", Boolean.class).invoke(meta, Boolean.FALSE);
        } catch (ReflectiveOperationException ignored) {
        }
    }

    public static void hideTrimAndDyeInfo(ItemMeta meta) {
        if (meta == null) return;
        tryAddFlag(meta, "HIDE_ADDITIONAL_TOOLTIP");
        tryAddFlag(meta, "HIDE_ARMOR_TRIM");
        tryAddFlag(meta, "HIDE_DYE");
        tryAddFlag(meta, "HIDE_DYED_COLOR");
    }

    private static void tryAddFlag(ItemMeta meta, String flagName) {
        try {
            meta.addItemFlags(ItemFlag.valueOf(flagName));
        } catch (IllegalArgumentException ignored) {
        }
    }

    public static String okName(String plain) {
        return Effects.OK + plain;
    }
}
