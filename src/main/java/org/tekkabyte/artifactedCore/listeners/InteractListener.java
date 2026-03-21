package org.tekkabyte.artifactedCore.listeners;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.type.Door;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.tekkabyte.artifactedCore.core.CoreService;
import org.tekkabyte.artifactedCore.core.DevModeService;
import org.tekkabyte.artifactedCore.core.PlacedBlockService;
import org.tekkabyte.artifactedCore.core.PickupService;
import org.tekkabyte.artifactedCore.flag.FlagItemService;
import org.tekkabyte.artifactedCore.gui.GuiManager;
import org.tekkabyte.artifactedCore.effects.Effects;
import java.util.UUID;

public final class InteractListener implements Listener {
    private final FlagItemService flags;
    private final CoreService cores;
    private final PickupService pickup;
    private final PlacedBlockService placedBlocks;
    private final GuiManager gui;
    private final Effects effects;
    private final DevModeService devMode;

    public InteractListener(FlagItemService flags,
                            CoreService cores,
                            PickupService pickup,
                            PlacedBlockService placedBlocks,
                            GuiManager gui,
                            Effects effects,
                            DevModeService devMode) {
        this.flags = flags;
        this.cores = cores;
        this.pickup = pickup;
        this.placedBlocks = placedBlocks;
        this.gui = gui;
        this.effects = effects;
        this.devMode = devMode;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        Player p = e.getPlayer();

        if (e.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Block b = e.getClickedBlock();
        if (b == null) return;

        if (!devMode.isEnabled(p) && handleTeamCopperDoorInteract(p, b, e)) {
            return;
        }

        if (!devMode.isEnabled(p) && isBlockedInteractionBlock(b)) {
            e.setCancelled(true);
            return;
        }

        if (!cores.isCoreBlock(b)) return;
        UUID owner = cores.getOwner(b);
        if (owner == null) return;

        if (!owner.equals(p.getUniqueId())) {
            effects.error(p, "This banner belongs to " + ownerName(owner) + ".");
            e.setCancelled(true);
            return;
        }


        if (flags.isFlag(p.getInventory().getItemInMainHand())) {
            boolean handled = pickup.tryStartPickup(p, b);
            if (handled) e.setCancelled(true);
            return;
        }

        gui.openCore(p, b);
        e.setCancelled(true);
    }

    private boolean handleTeamCopperDoorInteract(Player player, Block block, PlayerInteractEvent event) {
        if (!isTeamCopperDoor(block.getType())) {
            return false;
        }

        UUID owner = placedBlocks.ownerOf(block);
        if (owner == null) {
            owner = placedBlocks.ownerOf(otherDoorHalf(block));
        }
        if (owner == null) {
            return false;
        }

        if (owner.equals(player.getUniqueId()) || gui.teams().sameTeam(owner, player.getUniqueId())) {
            return false;
        }

        event.setCancelled(true);
        effects.error(player, "You cannot open that door.");
        return true;
    }

    private boolean isBlockedInteractionBlock(Block block) {
        Material type = block.getType();
        if (type.name().endsWith("_CANDLE")) {
            return true;
        }
        if (isStorageInteractionBlock(block)) {
            return true;
        }
        return type.name().endsWith("_TRAPDOOR") && !placedBlocks.isPlayerPlaced(block);
    }

    private boolean isStorageInteractionBlock(Block block) {
        if (block == null) {
            return false;
        }

        Material type = block.getType();
        if (type == Material.ENDER_CHEST
                || type == Material.CHISELED_BOOKSHELF
                || type == Material.LECTERN
                || type == Material.DECORATED_POT) {
            return true;
        }

        return block.getState() instanceof InventoryHolder;
    }

    private boolean isTeamCopperDoor(Material type) {
        return type == Material.COPPER_DOOR
                || type == Material.EXPOSED_COPPER_DOOR
                || type == Material.WEATHERED_COPPER_DOOR
                || type == Material.OXIDIZED_COPPER_DOOR;
    }

    private Block otherDoorHalf(Block block) {
        if (block == null || !(block.getBlockData() instanceof Door door)) {
            return null;
        }
        return door.getHalf() == Bisected.Half.TOP
                ? block.getRelative(0, -1, 0)
                : block.getRelative(0, 1, 0);
    }

    private String ownerName(UUID owner) {
        String name = Bukkit.getOfflinePlayer(owner).getName();
        return name != null && !name.isBlank() ? name : owner.toString();
    }
}
