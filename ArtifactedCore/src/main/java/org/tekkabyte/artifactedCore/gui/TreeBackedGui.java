package org.tekkabyte.artifactedCore.gui;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.tekkabyte.artifactedCore.data.DataService;
import org.tekkabyte.artifactedCore.economy.EconomyService;
import org.tekkabyte.artifactedCore.effects.Effects;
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

    private static final int BACK_SLOT = 45;
    private static final int RESET_SLOT = 53;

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
        for (UpgradeOption opt : opts) {
            int slot = opt.slot >= 0 ? opt.slot : -1;
            if (slot < 0) {
                if (autoIndex >= optionSlots.length) continue;
                slot = optionSlots[autoIndex++];
            }
            if (slot < 0 || slot >= inv.getSize()) continue;

            inv.setItem(slot, render(opt));
            map.put(slot, opt.id);
        }

        inv.setItem(BACK_SLOT, GuiUtil.backButton(Effects.MAIN, Effects.MAIN));
        inv.setItem(RESET_SLOT, GuiUtil.button(
                Material.BARRIER,
                Effects.ERR + "Reset Tree",
                List.of(Effects.ERR + "Click to request reset", Effects.MAIN + "Requires chat confirmation")
        ));
        return inv;
    }

    public void onClick(Player p, InventoryClickEvent e) {
        int slot = e.getRawSlot();
        if (slot == BACK_SLOT) {
            manager.openUpgradesHub(p);
            return;
        }
        if (slot == RESET_SLOT) {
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

        if (e.getView().getTopInventory().getHolder() instanceof GuiManager.GuiHolder h) {
            Inventory refreshed = build(h, p);
            h.attach(refreshed);
            p.openInventory(refreshed);
        }
    }

    public void clear(UUID uuid) {
        clickMap.remove(uuid);
    }

    private ItemStack render(UpgradeOption opt) {
        String name = opt.styledDisplayName != null ? opt.styledDisplayName : Effects.MAIN + opt.namePlain;
        List<String> lore = new ArrayList<>(opt.styledLoreLines);

        ItemStack item;
        if (opt.complete) {
            lore.add(Effects.OK + "Complete");
            item = GuiUtil.button(opt.icon, name, lore);
            return applyPreviewEnchants(item, opt);
        }
        if (!opt.available) {
            lore.add(Effects.ERR + "Unavailable");
            item = GuiUtil.button(opt.icon, name, lore);
            return applyPreviewEnchants(item, opt);
        }
        lore.add(Effects.MAIN + "Cost: " + Effects.OK + EconomyService.formatMoney(opt.cost));
        item = GuiUtil.button(opt.icon, name, lore);
        return applyPreviewEnchants(item, opt);
    }

    private ItemStack applyPreviewEnchants(ItemStack item, UpgradeOption opt) {
        if (opt.previewEnchants.isEmpty()) return item;
        var meta = item.getItemMeta();
        for (var entry : opt.previewEnchants.entrySet()) {
            meta.addEnchant(entry.getKey(), entry.getValue(), true);
        }
        item.setItemMeta(meta);
        return item;
    }
}
