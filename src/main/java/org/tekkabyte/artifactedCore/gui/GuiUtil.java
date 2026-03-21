package org.tekkabyte.artifactedCore.gui;

import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.tekkabyte.artifactedCore.util.TextStyles;

import java.util.List;

public final class GuiUtil {
    public static final Material SHOCK_STONE_MATERIAL = Material.YELLOW_GLAZED_TERRACOTTA;
    public static final int SHOCK_STONE_MAX_IN_PLAYER_INVENTORY = 4;
    public static final String PREVIOUS_BUTTON_NAME = "&#F92524&lRETURN";
    public static final List<String> PREVIOUS_BUTTON_LORE = List.of(" ", "&#F92524ℹ&f Click to return to previous page");

    private GuiUtil() {}

    public static ItemStack button(Material mat, String mmName, String mmLore) {
        return button(mat, mmName, List.of(mmLore));
    }

    public static ItemStack button(Material mat, String displayName, List<String> loreLines) {
        return ItemBuilder.of(mat)
                .displayName(displayName)
                .lore(loreLines)
                .flags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS)
                .build();
    }

    public static ItemStack backButton(String titleColor, String loreColor) {
        return ItemBuilder.of(Material.TIPPED_ARROW)
                .displayName(PREVIOUS_BUTTON_NAME)
                .lore(PREVIOUS_BUTTON_LORE)
                .editMeta(rawMeta -> {
                    if (rawMeta instanceof PotionMeta meta) {
                        meta.addCustomEffect(new PotionEffect(PotionEffectType.INSTANT_HEALTH, 1, 0), true);
                        meta.addItemFlags(ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
                    }
                })
                .build();
    }

    public static Inventory createGuiInventory(InventoryHolder holder, int size, String mmTitle) {
        Inventory inv = Bukkit.createInventory(holder, size, noItalic(mmTitle));
        fillAllWithGrayPanes(inv);
        return inv;
    }

    public static ItemStack grayPane() {
        return pane(Material.GRAY_STAINED_GLASS_PANE);
    }

    public static ItemStack limePane() {
        return pane(Material.LIME_STAINED_GLASS_PANE);
    }

    public static ItemStack yellowPane() {
        return pane(Material.YELLOW_STAINED_GLASS_PANE);
    }

    public static ItemStack pane(Material material) {
        return ItemBuilder.of(material)
                .hideTooltip()
                .build();
    }

    public static void fillAllWithGrayPanes(Inventory inv) {
        ItemStack pane = grayPane();
        for (int i = 0; i < inv.getSize(); i++) {
            inv.setItem(i, pane);
        }
    }

    public static boolean isFillerPane(ItemStack item) {
        if (item == null) return false;
        return item.getType() == Material.GRAY_STAINED_GLASS_PANE
                || item.getType() == Material.RED_STAINED_GLASS_PANE
                || item.getType() == Material.ORANGE_STAINED_GLASS_PANE
                || item.getType() == Material.LIME_STAINED_GLASS_PANE
                || item.getType() == Material.YELLOW_STAINED_GLASS_PANE;
    }

    public static ItemStack hideAdditionalTooltip(ItemStack item) {
        if (item == null) return null;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;
        try {
            meta.addItemFlags(ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
            item.setItemMeta(meta);
        } catch (IllegalArgumentException ignored) {
        }
        return item;
    }

    public static int purchaseCountForClick(InventoryClickEvent e) {
        if (e == null) return 1;

        ClickType click = e.getClick();
        if (click == ClickType.NUMBER_KEY) {
            int hotbar = e.getHotbarButton();
            return hotbar >= 0 ? hotbar + 1 : 1;
        }
        if (click == ClickType.SHIFT_LEFT) {
            return 64;
        }
        if (click == ClickType.RIGHT) {
            return 16;
        }
        return 1;
    }

    public static boolean isShockStone(ItemStack item) {
        return item != null && item.getType() == SHOCK_STONE_MATERIAL;
    }

    public static int countShockStoneInPlayerInventory(Player player) {
        if (player == null) return 0;
        int count = 0;
        for (ItemStack item : player.getInventory().getStorageContents()) {
            if (isShockStone(item)) {
                count += Math.max(0, item.getAmount());
            }
        }
        return count;
    }

    public static String shockStoneCapMessage() {
        return "Stop it. Max " + SHOCK_STONE_MAX_IN_PLAYER_INVENTORY + " Shock Stone in your inventory.";
    }

    private static net.kyori.adventure.text.Component noItalic(String input) {
        return TextStyles.component(input).decoration(TextDecoration.ITALIC, false);
    }
}
