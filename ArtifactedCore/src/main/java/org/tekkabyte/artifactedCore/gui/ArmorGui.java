package org.tekkabyte.artifactedCore.gui;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.tekkabyte.artifactedCore.data.DataService;
import org.tekkabyte.artifactedCore.data.PlayerState;
import org.tekkabyte.artifactedCore.economy.EconomyService;
import org.tekkabyte.artifactedCore.effects.Effects;
import org.tekkabyte.artifactedCore.upgrades.UpgradeService;
import org.tekkabyte.artifactedCore.upgrades.UpgradeService.ArmorPiece;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class ArmorGui {
    private static final int HUB_BACK_SLOT = 18;
    private static final int PIECE_SLOT_BOOTS = 10;
    private static final int PIECE_SLOT_LEGGINGS = 12;
    private static final int PIECE_SLOT_CHESTPLATE = 14;
    private static final int PIECE_SLOT_HELMET = 16;

    private static final int TREE_SLOT_LEATHER = 11;
    private static final int TREE_SLOT_CHAIN = 20;
    private static final int TREE_SLOT_IRON = 29;
    private static final int TREE_SLOT_DIAMOND = 38;
    private static final int TREE_BACK_SLOT = 45;
    private static final int TREE_RESET_SLOT = 53;

    private final GuiManager manager;
    private final DataService data;
    private final UpgradeService upgrades;

    private final Map<UUID, ViewState> viewStates = new HashMap<>();

    public ArmorGui(GuiManager manager, DataService data, UpgradeService upgrades) {
        this.manager = manager;
        this.data = data;
        this.upgrades = upgrades;
    }

    public Inventory buildHub(GuiManager.GuiHolder holder, Player p) {
        Inventory inv = GuiUtil.createGuiInventory(holder, 27, Effects.MAIN + "Armor Upgrades");

        PlayerState st = data.get(p.getUniqueId());
        inv.setItem(PIECE_SLOT_BOOTS, hubPieceItem(st, ArmorPiece.BOOTS));
        inv.setItem(PIECE_SLOT_LEGGINGS, hubPieceItem(st, ArmorPiece.LEGGINGS));
        inv.setItem(PIECE_SLOT_CHESTPLATE, hubPieceItem(st, ArmorPiece.CHESTPLATE));
        inv.setItem(PIECE_SLOT_HELMET, hubPieceItem(st, ArmorPiece.HELMET));
        inv.setItem(HUB_BACK_SLOT, GuiUtil.backButton(Effects.MAIN, Effects.MAIN));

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
    }

    private void onHubClick(Player p, int slot, InventoryClickEvent e) {
        if (slot == HUB_BACK_SLOT) {
            manager.openUpgradesHub(p);
            return;
        }

        ArmorPiece piece = hubPieceForSlot(slot);
        if (piece == null) return;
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
        PlayerState st = data.get(p.getUniqueId());
        PlayerState.ArmorTier current = upgrades.armorTier(st, piece);
        PlayerState.ArmorTier next = upgrades.nextArmorTier(current);
        if (next == null) return;
        int requiredSlot = switch (next) {
            case LEATHER -> TREE_SLOT_LEATHER;
            case CHAIN -> TREE_SLOT_CHAIN;
            case IRON -> TREE_SLOT_IRON;
            case DIAMOND -> TREE_SLOT_DIAMOND;
            case NONE -> -1;
        };
        if (slot != requiredSlot) return;
        upgrades.buyArmorNext(p, piece);
        openTree(p, piece, e);
    }

    private void refreshHub(Player p, InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof GuiManager.GuiHolder holder)) return;
        Inventory refreshed = buildHub(holder, p);
        holder.attach(refreshed);
        p.openInventory(refreshed);
    }

    private void openTree(Player p, ArmorPiece piece, InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof GuiManager.GuiHolder holder)) return;
        Inventory refreshed = buildTree(holder, p, piece);
        holder.attach(refreshed);
        p.openInventory(refreshed);
    }

    private Inventory buildTree(GuiManager.GuiHolder holder, Player p, ArmorPiece piece) {
        Inventory inv = GuiUtil.createGuiInventory(holder, 54, Effects.MAIN + pieceName(piece) + " Upgrades");

        PlayerState st = data.get(p.getUniqueId());
        PlayerState.ArmorTier current = upgrades.armorTier(st, piece);
        inv.setItem(TREE_SLOT_LEATHER, renderTier(piece, current, PlayerState.ArmorTier.LEATHER));
        inv.setItem(TREE_SLOT_CHAIN, renderTier(piece, current, PlayerState.ArmorTier.CHAIN));
        inv.setItem(TREE_SLOT_IRON, renderTier(piece, current, PlayerState.ArmorTier.IRON));
        inv.setItem(TREE_SLOT_DIAMOND, renderTier(piece, current, PlayerState.ArmorTier.DIAMOND));

        inv.setItem(TREE_BACK_SLOT, GuiUtil.backButton(Effects.MAIN, Effects.MAIN));
        inv.setItem(TREE_RESET_SLOT, GuiUtil.button(
                org.bukkit.Material.BARRIER,
                Effects.ERR + "Reset Tree",
                java.util.List.of(Effects.ERR + "Click to request reset", Effects.MAIN + "Requires chat confirmation")
        ));
        viewStates.put(p.getUniqueId(), new ViewState(Screen.PIECE_TREE, piece));
        return inv;
    }

    private ItemStack renderTier(ArmorPiece piece, PlayerState.ArmorTier current, PlayerState.ArmorTier tier) {
        long cost = upgrades.armorCost(tier);
        boolean complete = current.ordinal() >= tier.ordinal();
        boolean available = !complete && upgrades.nextArmorTier(current) == tier;
        if (complete) {
            return GuiUtil.button(
                    upgrades.armorMaterial(piece, tier),
                    Effects.MAIN + upgrades.armorItemName(piece, tier),
                    Effects.OK + "Complete"
            );
        }
        if (!available) {
            return GuiUtil.button(
                    upgrades.armorMaterial(piece, tier),
                    Effects.MAIN + upgrades.armorItemName(piece, tier),
                    Effects.ERR + "Unavailable"
            );
        }
        return GuiUtil.button(
                upgrades.armorMaterial(piece, tier),
                Effects.MAIN + upgrades.armorItemName(piece, tier),
                Effects.MAIN + "Cost: " + Effects.OK + EconomyService.formatMoney(cost)
        );
    }

    private ItemStack hubPieceItem(PlayerState st, ArmorPiece piece) {
        PlayerState.ArmorTier current = upgrades.armorTier(st, piece);
        if (current == PlayerState.ArmorTier.NONE) {
            long cost = upgrades.costLeather();
            return GuiUtil.button(
                    upgrades.armorMaterial(piece, PlayerState.ArmorTier.LEATHER),
                    Effects.MAIN + "Buy Leather " + pieceName(piece),
                    Effects.MAIN + "Cost: " + Effects.OK + EconomyService.formatMoney(cost)
            );
        }

        PlayerState.ArmorTier next = upgrades.nextArmorTier(current);
        String lore;
        if (next == null) {
            lore = Effects.OK + "Complete";
        } else {
            lore = Effects.MAIN + "Open upgrade tree.";
        }
        return GuiUtil.button(
                upgrades.armorMaterial(piece, current),
                Effects.MAIN + pieceName(piece),
                lore
        );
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
