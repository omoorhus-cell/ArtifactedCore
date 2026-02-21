package org.tekkabyte.artifactedCore.gui;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.tekkabyte.artifactedCore.economy.EconomyService;
import org.tekkabyte.artifactedCore.effects.Effects;

public final class ShopGui {
    private final GuiManager manager;

    private static final int BACK_SLOT = 18;

    public ShopGui(GuiManager manager) {
        this.manager = manager;
    }

    public Inventory build(GuiManager.GuiHolder holder, Player p) {
        Inventory inv = GuiUtil.createGuiInventory(holder, 27, Effects.MAIN + "&#22C55E&lSHOP");

        inv.setItem(11, shopItem(Material.SANDSTONE, 1, 1000));
        inv.setItem(13, shopItem(Material.RED_SANDSTONE, 1, 10000));
        inv.setItem(15, shopItem(Material.GLASS, 1, 750));

        inv.setItem(BACK_SLOT, GuiUtil.backButton(Effects.MAIN, Effects.MAIN));
        return inv;
    }

    public void onClick(Player p, InventoryClickEvent e) {
        int slot = e.getRawSlot();
        if (slot == BACK_SLOT) {
            manager.backToCoreOrClose(p);
            return;
        }

        ItemStack clicked = e.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR) return;
        if (GuiUtil.isFillerPane(clicked)) return;
        if (clicked.getType() == Material.BARRIER) return;

        int amount = clicked.getAmount();
        long cost = readCost(clicked);
        if (cost <= 0L) return;

        if (!manager.economy().subtract(p.getUniqueId(), cost)) {
            manager.effects().error(p, "Not enough money.");
            return;
        }

        ItemStack reward = new ItemStack(clicked.getType(), amount);
        p.getInventory().addItem(reward);
        manager.effects().success(p, "Purchased " + amount + "x " + pretty(clicked.getType()) + " for " + EconomyService.formatMoney(cost) + ".");
    }

    private ItemStack shopItem(Material material, int amount, long cost) {
        ItemStack item = new ItemStack(material, amount);
        var meta = item.getItemMeta();
        meta.lore(java.util.List.of(
                manager.effects().mm(Effects.MAIN + "Amount: " + Effects.OK + amount),
                manager.effects().mm(Effects.MAIN + "Cost: " + Effects.MONEY + EconomyService.formatMoney(cost))
        ));
        meta.getPersistentDataContainer().set(
                new org.bukkit.NamespacedKey(manager.effects().plugin(), "shop_cost"),
                org.bukkit.persistence.PersistentDataType.LONG,
                cost
        );
        item.setItemMeta(meta);
        return item;
    }

    private long readCost(ItemStack it) {
        var meta = it.getItemMeta();
        if (meta == null) return -1L;
        Long value = meta.getPersistentDataContainer().get(
                new org.bukkit.NamespacedKey(manager.effects().plugin(), "shop_cost"),
                org.bukkit.persistence.PersistentDataType.LONG
        );
        return value == null ? -1L : value;
    }

    private String pretty(Material material) {
        String s = material.name().toLowerCase().replace('_', ' ');
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
