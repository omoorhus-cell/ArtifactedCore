package org.tekkabyte.artifactedCore.gui;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.tekkabyte.artifactedCore.data.PlayerState;
import org.tekkabyte.artifactedCore.effects.Effects;

public final class EnderChestGui {
    private static final String EXTRA_ROW_PERMISSION = "enderchest.extra";
    private static final int BASE_STORAGE_SIZE = 27;
    private static final int EXTRA_STORAGE_SIZE = 9;

    private final GuiManager manager;

    public EnderChestGui(GuiManager manager) {
        this.manager = manager;
    }

    public Inventory build(GuiManager.GuiHolder holder, Player player) {
        int storageSize = storageSize(player);
        boolean includeBackButton = holder == null || !holder.standalone;
        Inventory inv = GuiUtil.createGuiInventory(holder, includeBackButton ? storageSize + 9 : storageSize, "&#60A5FA&lENDER CHEST");

        Inventory source = player.getEnderChest();
        sanitizeStoredUpgradeItems(player, source, true, BASE_STORAGE_SIZE);
        for (int slot = 0; slot < BASE_STORAGE_SIZE; slot++) {
            inv.setItem(slot, cloneOrNull(source.getItem(slot)));
        }

        if (storageSize > BASE_STORAGE_SIZE) {
            PlayerState state = manager.data().get(player.getUniqueId());
            sanitizeExtraStoredUpgradeItems(player, state, true);
            for (int slot = 0; slot < EXTRA_STORAGE_SIZE; slot++) {
                inv.setItem(BASE_STORAGE_SIZE + slot, cloneOrNull(state.extraEnderChestItems[slot]));
            }
        }

        if (includeBackButton) {
            inv.setItem(backSlot(storageSize), GuiUtil.backButton(Effects.MAIN, Effects.MAIN));
        }
        return inv;
    }

    public void onClick(Player player, InventoryClickEvent event) {
        int raw = event.getRawSlot();
        int topSize = event.getView().getTopInventory().getSize();
        boolean includeBackButton = !(event.getView().getTopInventory().getHolder() instanceof GuiManager.GuiHolder holder) || !holder.standalone;
        int storageSize = storageSize(topSize, includeBackButton);

        if (raw < 0) {
            event.setCancelled(false);
            return;
        }

        if (raw >= topSize) {
            if (wouldExceedShockStoneInventoryCap(player, event, storageSize, topSize)) {
                event.setCancelled(true);
                manager.effects().error(player, GuiUtil.shockStoneCapMessage());
                return;
            }
            if (event.isShiftClick() && manager.upgrades().isUpgradeItem(event.getCurrentItem())) {
                event.setCancelled(true);
                manager.effects().error(player, "Upgrade-tree items cannot be stored in your ender chest.");
                return;
            }
            event.setCancelled(false);
            return;
        }

        if (raw < storageSize) {
            if (wouldExceedShockStoneInventoryCap(player, event, storageSize, topSize)) {
                event.setCancelled(true);
                manager.effects().error(player, GuiUtil.shockStoneCapMessage());
                return;
            }
            if (wouldStoreUpgradeItem(event)) {
                event.setCancelled(true);
                manager.effects().error(player, "Upgrade-tree items cannot be stored in your ender chest.");
                return;
            }
            event.setCancelled(false);
            return;
        }

        event.setCancelled(true);
        if (includeBackButton && raw == backSlot(storageSize)) {
            syncToPlayerChest(player, event.getView().getTopInventory());
            manager.backToCoreOrClose(player);
        }
    }

    public boolean shouldCancelDrag(InventoryDragEventLike drag) {
        int storageSize = storageSize(drag.rawSlots());
        boolean touchesStorage = false;
        for (int raw : drag.rawSlots()) {
            if (raw >= storageSize) {
                return true;
            }
            touchesStorage = true;
        }

        if (!touchesStorage) {
            return false;
        }

        if (manager.upgrades().isUpgradeItem(drag.oldCursor())) {
            return true;
        }

        if (drag.newItems() != null) {
            for (var entry : drag.newItems().entrySet()) {
                if (entry.getKey() >= 0 && entry.getKey() < storageSize && manager.upgrades().isUpgradeItem(entry.getValue())) {
                    return true;
                }
            }
        }
        return false;
    }

    public void syncToPlayerChest(Player player, Inventory top) {
        if (player == null || top == null) return;
        boolean includeBackButton = !(top.getHolder() instanceof GuiManager.GuiHolder holder) || !holder.standalone;
        int storageSize = storageSize(top.getSize(), includeBackButton);
        sanitizeStoredUpgradeItems(player, top, false, storageSize);

        Inventory target = player.getEnderChest();
        for (int slot = 0; slot < BASE_STORAGE_SIZE; slot++) {
            target.setItem(slot, cloneOrNull(top.getItem(slot)));
        }

        PlayerState state = manager.data().get(player.getUniqueId());
        if (storageSize > BASE_STORAGE_SIZE) {
            ItemStack[] extra = new ItemStack[EXTRA_STORAGE_SIZE];
            for (int slot = 0; slot < EXTRA_STORAGE_SIZE; slot++) {
                extra[slot] = cloneOrNull(top.getItem(BASE_STORAGE_SIZE + slot));
            }
            state.extraEnderChestItems = extra;
            sanitizeExtraStoredUpgradeItems(player, state, false);
            return;
        }

        if (state.extraEnderChestItems == null || state.extraEnderChestItems.length != EXTRA_STORAGE_SIZE) {
            state.extraEnderChestItems = new ItemStack[EXTRA_STORAGE_SIZE];
        }
    }

    private boolean wouldStoreUpgradeItem(InventoryClickEvent event) {
        if (manager.upgrades().isUpgradeItem(event.getCursor())) {
            return true;
        }
        if (event.getClick() == org.bukkit.event.inventory.ClickType.NUMBER_KEY) {
            int hotbar = event.getHotbarButton();
            if (hotbar >= 0) {
                ItemStack hotbarItem = event.getWhoClicked().getInventory().getItem(hotbar);
                if (manager.upgrades().isUpgradeItem(hotbarItem)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean wouldExceedShockStoneInventoryCap(Player player, InventoryClickEvent event, int storageSize, int topSize) {
        int delta = shockStoneDeltaToPlayerInventory(player, event, storageSize, topSize);
        if (delta <= 0) {
            return false;
        }
        return GuiUtil.countShockStoneInPlayerInventory(player) + delta > GuiUtil.SHOCK_STONE_MAX_IN_PLAYER_INVENTORY;
    }

    private int shockStoneDeltaToPlayerInventory(Player player, InventoryClickEvent event, int storageSize, int topSize) {
        if (player == null || event == null) {
            return 0;
        }

        int raw = event.getRawSlot();
        ItemStack current = event.getCurrentItem();
        ItemStack cursor = event.getCursor();
        InventoryAction action = event.getAction();

        if (raw < storageSize) {
            if (action == InventoryAction.MOVE_TO_OTHER_INVENTORY && GuiUtil.isShockStone(current)) {
                return Math.max(0, current.getAmount());
            }
            if (event.getClick() == ClickType.NUMBER_KEY && GuiUtil.isShockStone(current)) {
                int hotbar = event.getHotbarButton();
                ItemStack hotbarItem = hotbar >= 0 ? player.getInventory().getItem(hotbar) : null;
                int removed = GuiUtil.isShockStone(hotbarItem) ? Math.max(0, hotbarItem.getAmount()) : 0;
                return Math.max(0, current.getAmount() - removed);
            }
            return 0;
        }

        if (raw >= topSize && GuiUtil.isShockStone(cursor)) {
            int currentShockStoneAmount = GuiUtil.isShockStone(current) ? Math.max(0, current.getAmount()) : 0;
            return switch (action) {
                case PLACE_ONE -> 1;
                case PLACE_ALL -> Math.max(0, cursor.getAmount());
                case PLACE_SOME -> Math.max(0, Math.min(cursor.getAmount(), maxAcceptedAmount(event) - currentItemAmount(current)));
                case SWAP_WITH_CURSOR -> Math.max(0, cursor.getAmount() - currentShockStoneAmount);
                default -> 0;
            };
        }

        return 0;
    }

    private int currentItemAmount(ItemStack item) {
        return item == null ? 0 : Math.max(0, item.getAmount());
    }

    private int maxAcceptedAmount(InventoryClickEvent event) {
        ItemStack current = event.getCurrentItem();
        if (current == null || current.getType() == Material.AIR) {
            ItemStack cursor = event.getCursor();
            return cursor == null ? 0 : cursor.getMaxStackSize();
        }
        return current.getMaxStackSize();
    }

    private void sanitizeStoredUpgradeItems(Player player, Inventory inventory, boolean notify, int storageSize) {
        int removed = 0;
        for (int slot = 0; slot < storageSize; slot++) {
            if (slot == backSlot(storageSize)) {
                continue;
            }
            ItemStack item = inventory.getItem(slot);
            if (!manager.upgrades().isUpgradeItem(item)) {
                continue;
            }
            inventory.setItem(slot, null);
            returnToPlayer(player, item);
            removed++;
        }

        if (notify && removed > 0) {
            manager.effects().warn(player, "Removed " + removed + " upgrade-tree item" + (removed == 1 ? "" : "s") + " from your ender chest.");
        }
    }

    private void sanitizeExtraStoredUpgradeItems(Player player, PlayerState state, boolean notify) {
        if (state.extraEnderChestItems == null || state.extraEnderChestItems.length != EXTRA_STORAGE_SIZE) {
            state.extraEnderChestItems = new ItemStack[EXTRA_STORAGE_SIZE];
            return;
        }

        int removed = 0;
        for (int slot = 0; slot < EXTRA_STORAGE_SIZE; slot++) {
            ItemStack item = state.extraEnderChestItems[slot];
            if (!manager.upgrades().isUpgradeItem(item)) {
                continue;
            }
            state.extraEnderChestItems[slot] = null;
            returnToPlayer(player, item);
            removed++;
        }

        if (notify && removed > 0) {
            manager.effects().warn(player, "Removed " + removed + " upgrade-tree item" + (removed == 1 ? "" : "s") + " from your extra ender chest row.");
        }
    }

    private int storageSize(Player player) {
        return hasExtraRow(player) ? BASE_STORAGE_SIZE + EXTRA_STORAGE_SIZE : BASE_STORAGE_SIZE;
    }

    private int storageSize(int inventorySize, boolean includeBackButton) {
        return includeBackButton
                ? Math.max(BASE_STORAGE_SIZE, inventorySize - 9)
                : Math.max(BASE_STORAGE_SIZE, inventorySize);
    }

    private int storageSize(Iterable<Integer> rawSlots) {
        int max = -1;
        for (int raw : rawSlots) {
            if (raw > max) {
                max = raw;
            }
        }
        return max >= BASE_STORAGE_SIZE + EXTRA_STORAGE_SIZE ? BASE_STORAGE_SIZE + EXTRA_STORAGE_SIZE : BASE_STORAGE_SIZE;
    }

    private int backSlot(int storageSize) {
        return storageSize;
    }

    private boolean hasExtraRow(Player player) {
        return player != null && player.hasPermission(EXTRA_ROW_PERMISSION);
    }

    private void returnToPlayer(Player player, ItemStack item) {
        if (player == null || item == null || item.getType() == Material.AIR) return;
        var leftovers = player.getInventory().addItem(item.clone());
        for (ItemStack leftover : leftovers.values()) {
            if (leftover != null && leftover.getType() != Material.AIR) {
                player.getWorld().dropItemNaturally(player.getLocation(), leftover);
            }
        }
    }

    private ItemStack cloneOrNull(ItemStack item) {
        return item == null ? null : item.clone();
    }

    public interface InventoryDragEventLike {
        Iterable<Integer> rawSlots();
        ItemStack oldCursor();
        java.util.Map<Integer, ItemStack> newItems();
    }
}
