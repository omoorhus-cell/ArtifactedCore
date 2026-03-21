package org.tekkabyte.artifactedCore.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.tekkabyte.artifactedCore.util.TextStyles;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public final class ItemBuilder {
    private final ItemStack item;
    private final ItemMeta meta;

    private ItemBuilder(Material material) {
        this.item = new ItemStack(material);
        this.meta = item.getItemMeta();
        hideTrimAndDyeInfo();
    }

    public static ItemBuilder of(Material material) {
        return new ItemBuilder(material);
    }

    public ItemBuilder displayName(String mmName) {
        meta.displayName(noItalic(mmName));
        return this;
    }

    public ItemBuilder itemName(Component name) {
        meta.itemName(name.decoration(TextDecoration.ITALIC, false));
        return this;
    }

    public ItemBuilder lore(String mmLoreLine) {
        return lore(List.of(mmLoreLine));
    }

    public ItemBuilder lore(List<String> mmLoreLines) {
        List<Component> lore = new ArrayList<>(mmLoreLines.size());
        for (String line : mmLoreLines) {
            lore.add(noItalic(line));
        }
        meta.lore(lore);
        return this;
    }

    public ItemBuilder hideTooltip() {
        meta.setHideTooltip(true);
        return this;
    }

    public ItemBuilder flags(ItemFlag... flags) {
        meta.addItemFlags(flags);
        return this;
    }

    public ItemBuilder editMeta(Consumer<ItemMeta> editor) {
        editor.accept(meta);
        return this;
    }

    public ItemStack build() {
        item.setItemMeta(meta);
        return item;
    }

    private void hideTrimAndDyeInfo() {
        tryAddFlag("HIDE_ADDITIONAL_TOOLTIP");
        tryAddFlag("HIDE_ARMOR_TRIM");
        tryAddFlag("HIDE_DYE");
        tryAddFlag("HIDE_DYED_COLOR");
    }

    private void tryAddFlag(String flagName) {
        try {
            meta.addItemFlags(ItemFlag.valueOf(flagName));
        } catch (IllegalArgumentException ignored) {
        }
    }

    private static Component noItalic(String input) {
        return TextStyles.component(input).decoration(TextDecoration.ITALIC, false);
    }
}
