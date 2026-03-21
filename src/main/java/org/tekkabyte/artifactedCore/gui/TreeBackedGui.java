package org.tekkabyte.artifactedCore.gui;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.tekkabyte.artifactedCore.core.PrestigeService;
import org.tekkabyte.artifactedCore.data.DataService;
import org.tekkabyte.artifactedCore.economy.EconomyService;
import org.tekkabyte.artifactedCore.effects.Effects;
import org.tekkabyte.artifactedCore.upgrades.ItemFactory;
import org.tekkabyte.artifactedCore.upgrades.UpgradeOption;
import org.tekkabyte.artifactedCore.upgrades.UpgradeTree;

import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class TreeBackedGui {
    private final GuiManager manager;
    private final DataService data;
    private final Effects effects;
    private final UpgradeTree tree;
    private final String titleMm;
    private final int size;
    private final int[] optionSlots;

    private final Map<UUID, Map<Integer, String>> clickMap = new HashMap<>();

    public TreeBackedGui(GuiManager manager,
                         DataService data,
                         Effects effects,
                         UpgradeTree tree,
                         String titleMm,
                         int size,
                         int... optionSlots) {
        this.manager = manager;
        this.data = data;
        this.effects = effects;
        this.tree = tree;
        this.titleMm = titleMm;
        this.size = size;
        this.optionSlots = optionSlots;
    }

    public Inventory build(GuiManager.GuiHolder holder, Player p) {
        Inventory inv = GuiUtil.createGuiInventory(holder, size, titleMm);

        var st = data.get(p.getUniqueId());
        List<UpgradeOption> opts = tree.nextOptions(st);

        Map<Integer, String> map = new HashMap<>();
        clickMap.put(p.getUniqueId(), map);

        for (int slot : tree.yellowPaneSlots()) {
            inv.setItem(slot, GuiUtil.yellowPane());
        }
        for (int slot : tree.redPaneSlots(st)) {
            inv.setItem(slot, GuiUtil.pane(Material.RED_STAINED_GLASS_PANE));
        }
        for (int slot : tree.orangePaneSlots(st)) {
            inv.setItem(slot, GuiUtil.pane(Material.ORANGE_STAINED_GLASS_PANE));
        }
        for (int slot : tree.limePaneSlots(st)) {
            inv.setItem(slot, GuiUtil.pane(Material.LIME_STAINED_GLASS_PANE));
        }

        int autoIndex = 0;
        int[] layoutSlots = optionSlots;
        if (size <= 27) {
            int autoCount = 0;
            for (UpgradeOption opt : opts) {
                if (opt.slot < 0) autoCount++;
            }
            layoutSlots = switch (autoCount) {
                case 1 -> new int[]{13};
                case 2 -> new int[]{11, 15};
                case 3 -> new int[]{10, 13, 16};
                default -> optionSlots;
            };
        }
        for (UpgradeOption opt : opts) {
            int slot = opt.slot >= 0 ? opt.slot : -1;
            if (slot < 0) {
                if (autoIndex >= layoutSlots.length) continue;
                slot = layoutSlots[autoIndex++];
            }
            if (slot < 0 || slot >= inv.getSize()) continue;

            inv.setItem(slot, render(p, opt));
            map.put(slot, opt.id);
        }

        if (opts.isEmpty()) {
            UpgradeOption completed = tree.completedOption(st);
            if (completed != null) {
                int slot = completed.slot >= 0 ? completed.slot : (size <= 27 ? 13 : 22);
                if (slot >= 0 && slot < inv.getSize()) {
                    inv.setItem(slot, render(p, completed));
                }
            }
        }

        inv.setItem(backSlot(), GuiUtil.backButton(Effects.MAIN, Effects.MAIN));
        inv.setItem(resetSlot(), GuiUtil.button(
                Material.REDSTONE_BLOCK,
                "&#FF0000&lRESET UPGRADE TREE",
                java.util.List.of("", "&#FF0000✖&f Click to request tree reset", "", "&#FF0000ℹ&f Requires dialogue confirmation", "")
        ));
        return inv;
    }

    public void onClick(Player p, InventoryClickEvent e) {
        int slot = e.getRawSlot();
        if (slot == backSlot()) {
            manager.openUpgradesHub(p);
            return;
        }
        if (slot == resetSlot()) {
            if (e.getView().getTopInventory().getHolder() instanceof GuiManager.GuiHolder h) {
                manager.requestTreeReset(p, h.type);
            }
            return;
        }

        Map<Integer, String> map = clickMap.get(p.getUniqueId());
        if (map == null) return;

        String id = map.get(slot);
        if (id == null) return;

        var st = data.get(p.getUniqueId());
        tree.purchase(p, st, id);

        if (e.getView().getTopInventory().getHolder() instanceof GuiManager.GuiHolder h
                && h.type == GuiManager.GuiType.TOOLS
                && tree instanceof org.tekkabyte.artifactedCore.upgrades.ToolTree toolTree
                && toolTree.shouldOpenWeaponsGui(data.get(p.getUniqueId()))) {
            manager.openWeapons(p);
            return;
        }

        if (e.getView().getTopInventory().getHolder() instanceof GuiManager.GuiHolder h) {
            Inventory refreshed = build(h, p);
            manager.reopenSessionInventory(p, h, refreshed);
        }
    }

    public void clear(UUID uuid) {
        clickMap.remove(uuid);
    }

    private ItemStack render(Player p, UpgradeOption opt) {
        String name = opt.styledDisplayName != null ? opt.styledDisplayName : Effects.MAIN + opt.namePlain;
        List<String> lore = new ArrayList<>(opt.styledLoreLines);
        appendDevPdcLore(p, opt, lore);

        ItemStack item;
        if (opt.complete) {
            lore.add(Effects.OK + "&#54F48C\u2714 &aComplete");
            item = GuiUtil.button(opt.icon, name, lore);
            return ensureDevPdcLoreVisible(p, applyPreviewEnchants(item, opt));
        }
        if (!opt.available) {
            lore.add(Effects.ERR + "&c❌– &cUnavailable");
            item = GuiUtil.button(opt.icon, name, lore);
            return ensureDevPdcLoreVisible(p, applyPreviewEnchants(item, opt));
        }
        lore.add("&#ffd857" + EconomyService.formatMoney(PrestigeService.applyGlobalCostDiscount(opt.cost, data.get(p.getUniqueId()))) + " &#ffac11⛃");
        item = GuiUtil.button(opt.icon, name, lore);
        return ensureDevPdcLoreVisible(p, applyPreviewEnchants(item, opt));
    }

    private ItemStack applyPreviewEnchants(ItemStack item, UpgradeOption opt) {
        var meta = item.getItemMeta();
        if (meta == null) return item;
        if (opt.icon == Material.WHITE_BUNDLE || opt.icon == Material.GRAY_BUNDLE || opt.icon == Material.LIME_BUNDLE) {
            meta.addItemFlags(ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
        }
        if (opt.previewEnchants.isEmpty()) {
            item.setItemMeta(meta);
            return item;
        }
        for (var entry : opt.previewEnchants.entrySet()) {
            meta.addEnchant(entry.getKey(), entry.getValue(), true);
        }
        ItemFactory.hideEnchantVisuals(meta);
        meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        item.setItemMeta(meta);
        return item;
    }

    private void appendDevPdcLore(Player p, UpgradeOption opt, List<String> lore) {
        if (!manager.upgrades().canSeePdc(p)) return;
        String id = manager.upgrades().previewUpgradeItemId(opt.icon, opt.namePlain);
        lore.add("&8PDC: &c" + id);
    }

    private ItemStack ensureDevPdcLoreVisible(Player p, ItemStack item) {
        if (!manager.upgrades().canSeePdc(p) || item == null) return item;
        var meta = item.getItemMeta();
        if (meta == null) return item;
        meta.removeItemFlags(ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
        item.setItemMeta(meta);
        return item;
    }

    private int backSlot() {
        return size <= 27 ? 18 : 45;
    }

    private int resetSlot() {
        return size <= 27 ? 26 : 53;
    }
}
