package org.tekkabyte.artifactedCore.gui;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.tekkabyte.artifactedCore.core.PrestigeService;
import org.tekkabyte.artifactedCore.data.DataService;
import org.tekkabyte.artifactedCore.data.PlayerState;
import org.tekkabyte.artifactedCore.economy.EconomyService;
import org.tekkabyte.artifactedCore.effects.Effects;
import org.tekkabyte.artifactedCore.upgrades.UpgradeService;
import org.tekkabyte.artifactedCore.upgrades.UpgradeService.ArmorPiece;
import org.tekkabyte.artifactedCore.util.TextStyles;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ArmorGui {
    private static final int HUB_BACK_SLOT = 18;
    private static final int PIECE_SLOT_HELMET = 10;
    private static final int PIECE_SLOT_CHESTPLATE = 12;
    private static final int PIECE_SLOT_LEGGINGS = 14;
    private static final int PIECE_SLOT_BOOTS = 16;
    private static final int HUB_RESET_SLOT = 26;

    private static final int TREE_BACK_SLOT = 18;
    private static final int TREE_RESET_SLOT = 26;

    private final GuiManager manager;
    private final DataService data;
    private final UpgradeService upgrades;

    private final Map<UUID, ViewState> viewStates = new HashMap<>();
    private final Map<UUID, Map<Integer, PlayerState.ArmorTier>> treeClickMap = new HashMap<>();
    private UUID renderContextPlayerId;

    public ArmorGui(GuiManager manager, DataService data, UpgradeService upgrades) {
        this.manager = manager;
        this.data = data;
        this.upgrades = upgrades;
    }

    public Inventory buildHub(GuiManager.GuiHolder holder, Player p) {
        Inventory inv = GuiUtil.createGuiInventory(holder, 27, Effects.MAIN + "&#3B82F6&lARMOR UPGRADES");
        renderContextPlayerId = p == null ? null : p.getUniqueId();

        PlayerState st = data.get(p.getUniqueId());
        inv.setItem(PIECE_SLOT_BOOTS, hubPieceItem(p, st, ArmorPiece.BOOTS));
        inv.setItem(PIECE_SLOT_LEGGINGS, hubPieceItem(p, st, ArmorPiece.LEGGINGS));
        inv.setItem(PIECE_SLOT_CHESTPLATE, hubPieceItem(p, st, ArmorPiece.CHESTPLATE));
        inv.setItem(PIECE_SLOT_HELMET, hubPieceItem(p, st, ArmorPiece.HELMET));
        inv.setItem(HUB_BACK_SLOT, GuiUtil.backButton(Effects.MAIN, Effects.MAIN));
        inv.setItem(HUB_RESET_SLOT, GuiUtil.button(
                Material.REDSTONE_BLOCK,
                "&#FF0000&lRESET UPGRADE TREE",
                java.util.List.of("", "&#FF0000✖&f Click to request tree reset", "", "&#FF0000ℹ&f Requires dialogue confirmation", "")
        ));
        viewStates.put(p.getUniqueId(), new ViewState(Screen.HUB, null));
        return inv;
    }

    public void onClick(Player p, InventoryClickEvent e) {
        int slot = e.getRawSlot();
        ViewState view = viewStates.getOrDefault(p.getUniqueId(), new ViewState(Screen.HUB, null));

        if (view.screen == Screen.HUB) {
            onHubClick(p, slot, e);
            return;
        }
        onTreeClick(p, slot, view.piece, e);
    }

    public void clear(UUID uuid) {
        viewStates.remove(uuid);
        treeClickMap.remove(uuid);
    }

    private void onHubClick(Player p, int slot, InventoryClickEvent e) {
        if (slot == HUB_BACK_SLOT) {
            manager.openUpgradesHub(p);
            return;
        }
        if (slot == HUB_RESET_SLOT) {
            manager.requestArmorResetAll(p);
            return;
        }

        ArmorPiece piece = hubPieceForSlot(slot);
        if (piece == null) return;

        PlayerState st = data.get(p.getUniqueId());
        List<PlayerState.ArmorTier> next = upgrades.armorPurchaseOptions(piece, upgrades.armorTier(st, piece));
        if (next.isEmpty()) return;

        if (next.size() == 1) {
            upgrades.buyArmorTier(p, piece, next.getFirst());
            refreshHub(p, e);
            return;
        }

        openTree(p, piece, e);
    }

    private void onTreeClick(Player p, int slot, ArmorPiece piece, InventoryClickEvent e) {
        if (piece == null) {
            refreshHub(p, e);
            return;
        }
        if (slot == TREE_BACK_SLOT) {
            refreshHub(p, e);
            return;
        }
        if (slot == TREE_RESET_SLOT) {
            manager.requestArmorPieceReset(p, piece);
            return;
        }
        Map<Integer, PlayerState.ArmorTier> clickMap = treeClickMap.get(p.getUniqueId());
        PlayerState.ArmorTier clickedTier = clickMap == null ? null : clickMap.get(slot);
        if (clickedTier == null) return;

        boolean bought = upgrades.buyArmorTier(p, piece, clickedTier);
        if (!bought) {
            openTree(p, piece, e);
            return;
        }

        refreshHub(p, e);
    }

    private void refreshHub(Player p, InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof GuiManager.GuiHolder holder)) return;
        Inventory refreshed = buildHub(holder, p);
        manager.reopenSessionInventory(p, holder, refreshed);
    }

    private void openTree(Player p, ArmorPiece piece, InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof GuiManager.GuiHolder holder)) return;
        Inventory refreshed = buildTree(holder, p, piece);
        manager.reopenSessionInventory(p, holder, refreshed);
    }

    private Inventory buildTree(GuiManager.GuiHolder holder, Player p, ArmorPiece piece) {
        Inventory inv = GuiUtil.createGuiInventory(holder, 27, "&#3B82F6&l" + pieceName(piece).toUpperCase() + " UPGRADES");
        renderContextPlayerId = p == null ? null : p.getUniqueId();

        PlayerState st = data.get(p.getUniqueId());
        PlayerState.ArmorTier current = upgrades.armorTier(st, piece);
        List<PlayerState.ArmorTier> options = upgrades.armorPurchaseOptions(piece, current);
        Map<Integer, PlayerState.ArmorTier> clickMap = new HashMap<>();
        treeClickMap.put(p.getUniqueId(), clickMap);
        int[] slots = switch (options.size()) {
            case 1 -> new int[]{13};
            case 2 -> new int[]{11, 15};
            case 3 -> new int[]{10, 13, 16};
            default -> new int[0];
        };
        for (int i = 0; i < options.size() && i < slots.length; i++) {
            int slot = slots[i];
            PlayerState.ArmorTier tier = options.get(i);
            inv.setItem(slot, renderNextOption(p, piece, tier));
            clickMap.put(slot, tier);
        }

        if (options.isEmpty()) {
            inv.setItem(13, armorGuiItem(piece, current, List.of(Effects.OK + "&#54F48Câœ” &aComplete")));
        }

        inv.setItem(TREE_BACK_SLOT, GuiUtil.backButton(Effects.MAIN, Effects.MAIN));
        inv.setItem(HUB_RESET_SLOT, GuiUtil.button(
                Material.REDSTONE_BLOCK,
                "&#FF0000&lRESET UPGRADE TREE",
                java.util.List.of("", "&#FF0000✖&f Click to request tree reset", "", "&#FF0000ℹ&f Requires dialogue confirmation", "")
        ));
        viewStates.put(p.getUniqueId(), new ViewState(Screen.PIECE_TREE, piece));
        return inv;
    }

    private ItemStack renderNextOption(Player p, ArmorPiece piece, PlayerState.ArmorTier tier) {
        long cost = upgrades.armorCost(tier);
        String pdcLine = devPdcLoreLineForArmor(p, piece, tier);
        List<String> lore = new java.util.ArrayList<>();
        lore.add("&#ffd857" + EconomyService.formatMoney(PrestigeService.applyGlobalCostDiscount(cost, data.get(p.getUniqueId()))) + " &#ffac11⛃");
        if (pdcLine != null) lore.add(pdcLine);
        return armorGuiItem(p, piece, tier, lore);
    }

    private String devPdcLoreLineForArmor(Player p, ArmorPiece piece, PlayerState.ArmorTier tier) {
        if (tier == PlayerState.ArmorTier.NONE) return null;
        return upgrades.canSeePdc(p) ? "&8PDC: &c" + upgrades.previewUpgradeItemId(
                upgrades.armorMaterial(piece, tier),
                upgrades.armorItemName(piece, tier)
        ) : null;
    }

    private ItemStack hubPieceItem(Player p, PlayerState st, ArmorPiece piece) {
        PlayerState.ArmorTier current = upgrades.armorTier(st, piece);
        List<PlayerState.ArmorTier> next = upgrades.armorPurchaseOptions(piece, current);

        if (next.isEmpty()) {
            if (current == PlayerState.ArmorTier.NONE) {
                return GuiUtil.button(
                        org.bukkit.Material.BARRIER,
                        Effects.ERR + pieceName(piece),
                        Effects.ERR + "No upgrade available"
                );
            }
            return armorGuiItem(piece, current, List.of(Effects.OK + "&#54F48C\u2714 &aComplete"));
        }

        if (next.size() > 1) {
            return GuiUtil.button(
                    org.bukkit.Material.BARRIER,
                    "&#3B82F6Upgrade Options",
                    List.of(
                            "",
                            "&#3B82F6ℹ &fMultiple upgrades available",
                            "",
                            "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ"
                    )
            );
        }

        PlayerState.ArmorTier nextTier = next.getFirst();
        return armorGuiItem(p, piece, nextTier, List.of(
                "&#ffd857" + EconomyService.formatMoney(PrestigeService.applyGlobalCostDiscount(upgrades.armorCost(nextTier), st)) + " &#ffac11⛃"
        ));
    }

    private ItemStack armorGuiItem(Player p, ArmorPiece piece, PlayerState.ArmorTier tier, List<String> extraLoreLines) {
        ItemStack item = upgrades.armorPreviewItem(piece, tier);
        List<String> loreLines = new java.util.ArrayList<>(extraLoreLines);
        String pdcLine = devPdcLoreLineForArmor(p, piece, tier);
        if (pdcLine != null) {
            loreLines.add(pdcLine);
        }
        if (item == null || item.getType().isAir()) {
            return GuiUtil.button(
                    upgrades.armorMaterial(piece, tier),
                    Effects.MAIN + upgrades.armorItemName(piece, tier),
                    loreLines
            );
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;

        List<Component> lore = meta.lore() == null ? new java.util.ArrayList<>() : new java.util.ArrayList<>(meta.lore());
        for (String line : loreLines) {
            lore.add(TextStyles.component(line));
        }
        meta.lore(lore.isEmpty() ? null : lore);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack armorGuiItem(ArmorPiece piece, PlayerState.ArmorTier tier, List<String> extraLoreLines) {
        Player player = renderContextPlayerId == null ? null : org.bukkit.Bukkit.getPlayer(renderContextPlayerId);
        return armorGuiItem(player, piece, tier, extraLoreLines);
    }

    private ArmorPiece hubPieceForSlot(int slot) {
        return switch (slot) {
            case PIECE_SLOT_BOOTS -> ArmorPiece.BOOTS;
            case PIECE_SLOT_LEGGINGS -> ArmorPiece.LEGGINGS;
            case PIECE_SLOT_CHESTPLATE -> ArmorPiece.CHESTPLATE;
            case PIECE_SLOT_HELMET -> ArmorPiece.HELMET;
            default -> null;
        };
    }

    private String pieceName(ArmorPiece piece) {
        return switch (piece) {
            case HELMET -> "Helmet";
            case CHESTPLATE -> "Chestplate";
            case LEGGINGS -> "Leggings";
            case BOOTS -> "Boots";
        };
    }

    private enum Screen {
        HUB,
        PIECE_TREE
    }

    private static final class ViewState {
        private final Screen screen;
        private final ArmorPiece piece;

        private ViewState(Screen screen, ArmorPiece piece) {
            this.screen = screen;
            this.piece = piece;
        }
    }
}
