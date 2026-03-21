package org.tekkabyte.artifactedCore.gui;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ItemsCatalogGui {
    private static final int GUI_SIZE = 54;
    private static final int ITEMS_PER_PAGE = 45;
    private static final int PREVIOUS_SLOT = 45;
    private static final int NEXT_SLOT = 53;

    private final GuiManager manager;
    private final ShopGui shopGui;
    private final Map<UUID, Integer> pageByPlayer = new HashMap<>();

    public ItemsCatalogGui(GuiManager manager, ShopGui shopGui) {
        this.manager = manager;
        this.shopGui = shopGui;
    }

    public Inventory build(GuiManager.GuiHolder holder, Player player) {
        int requestedPage = pageByPlayer.getOrDefault(player.getUniqueId(), 0);
        List<ItemStack> entries = displayEntries(player);
        int totalPages = Math.max(1, (entries.size() + ITEMS_PER_PAGE - 1) / ITEMS_PER_PAGE);
        int page = Math.max(0, Math.min(requestedPage, totalPages - 1));
        pageByPlayer.put(player.getUniqueId(), page);

        Inventory inventory = GuiUtil.createGuiInventory(holder, GUI_SIZE,
                "&#F59E0B&lITEMS &8(" + (page + 1) + "/" + totalPages + ")");

        int start = page * ITEMS_PER_PAGE;
        int end = Math.min(start + ITEMS_PER_PAGE, entries.size());
        for (int slot = 0; slot < end - start; slot++) {
            inventory.setItem(slot, entries.get(start + slot));
        }

        if (page > 0) {
            inventory.setItem(PREVIOUS_SLOT, pageArrow(
                    PotionEffectType.INSTANT_HEALTH,
                    "&#F92524&lRETURN",
                    List.of("&7", "&#F92524ℹ&f Click to return to previous page")
            ));
        }
        if (page + 1 < totalPages) {
            inventory.setItem(NEXT_SLOT, pageArrow(
                    PotionEffectType.LUCK,
                    "&a&lNEXT",
                    List.of("&7", "&aℹ&f Click to go to the next page")
            ));
        }
        return inventory;
    }

    public void onClick(Player player, InventoryClickEvent event) {
        int slot = event.getRawSlot();
        if (slot == PREVIOUS_SLOT) {
            changePage(player, event, -1);
            return;
        }
        if (slot == NEXT_SLOT) {
            changePage(player, event, 1);
            return;
        }
        if (slot < 0 || slot >= ITEMS_PER_PAGE || event.getClick() != ClickType.LEFT) {
            return;
        }

        List<ItemStack> entries = rawEntries(player);
        int page = pageByPlayer.getOrDefault(player.getUniqueId(), 0);
        int index = (page * ITEMS_PER_PAGE) + slot;
        if (index < 0 || index >= entries.size()) {
            return;
        }
        ItemStack item = entries.get(index).clone();
        player.getInventory().addItem(item);
    }

    public void clear(UUID playerId) {
        pageByPlayer.remove(playerId);
    }

    private void changePage(Player player, InventoryClickEvent event, int delta) {
        if (!(event.getView().getTopInventory().getHolder() instanceof GuiManager.GuiHolder holder)) {
            return;
        }
        int currentPage = pageByPlayer.getOrDefault(player.getUniqueId(), 0);
        pageByPlayer.put(player.getUniqueId(), Math.max(0, currentPage + delta));
        Inventory refreshed = build(holder, player);
        manager.reopenSessionInventory(player, holder, refreshed);
    }

    private List<ItemStack> rawEntries(Player player) {
        List<ItemStack> entries = new ArrayList<>();
        entries.addAll(manager.upgrades().weaponCatalogItems(player));
        entries.addAll(manager.upgrades().rangedCatalogItems(player));
        entries.addAll(manager.upgrades().toolCatalogItems(player));
        entries.addAll(manager.upgrades().armorCatalogItems(player));
        return entries;
    }

    private List<ItemStack> displayEntries(Player player) {
        List<ItemStack> entries = new ArrayList<>();
        addCategorized(entries, "Weapons", manager.upgrades().weaponCatalogItems(player));
        addCategorized(entries, "Ranged", manager.upgrades().rangedCatalogItems(player));
        addCategorized(entries, "Tools", manager.upgrades().toolCatalogItems(player));
        addCategorized(entries, "Armor", manager.upgrades().armorCatalogItems(player));
        return entries;
    }

    private void addCategorized(List<ItemStack> target, String category, List<ItemStack> items) {
        if (items == null || items.isEmpty()) {
            return;
        }
        for (ItemStack raw : items) {
            if (raw == null || raw.getType() == Material.AIR) {
                continue;
            }
            ItemStack item = raw.clone();
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                List<Component> lore = meta.lore() == null ? new ArrayList<>() : new ArrayList<>(meta.lore());
                if (!lore.isEmpty()) {
                    lore.add(manager.effects().mm(""));
                }
                lore.add(manager.effects().mm("&8Category: &f" + category));
                meta.lore(lore);
                item.setItemMeta(meta);
            }
            target.add(item);
        }
    }

    private ItemStack pageArrow(PotionEffectType effectType, String name, List<String> lore) {
        return ItemBuilder.of(Material.TIPPED_ARROW)
                .displayName(name)
                .lore(lore)
                .editMeta(rawMeta -> {
                    if (rawMeta instanceof PotionMeta meta) {
                        meta.addCustomEffect(new PotionEffect(effectType, 1, 0), true);
                        meta.addItemFlags(org.bukkit.inventory.ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
                    }
                })
                .build();
    }
}
