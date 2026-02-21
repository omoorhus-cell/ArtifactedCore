package org.tekkabyte.artifactedCore.listeners;

import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.Material;
import org.bukkit.GameMode;
import org.tekkabyte.artifactedCore.core.CoreService;
import org.tekkabyte.artifactedCore.core.DevModeService;
import org.tekkabyte.artifactedCore.core.PlacedBlockService;
import org.tekkabyte.artifactedCore.core.PickupService;
import org.tekkabyte.artifactedCore.core.RaidService;
import org.tekkabyte.artifactedCore.effects.Effects;
import org.tekkabyte.artifactedCore.flag.FlagItemService;

import java.util.UUID;

public final class BlockListener implements Listener {
    private final CoreService cores;
    private final RaidService raids;
    private final PickupService pickup;
    private final PlacedBlockService placedBlocks;
    private final FlagItemService flags;
    private final Effects effects;
    private final DevModeService devMode;

    public BlockListener(CoreService cores, RaidService raids, PickupService pickup, PlacedBlockService placedBlocks, FlagItemService flags, Effects effects, DevModeService devMode) {
        this.cores = cores;
        this.raids = raids;
        this.pickup = pickup;
        this.placedBlocks = placedBlocks;
        this.flags = flags;
        this.effects = effects;
        this.devMode = devMode;
    }

    @EventHandler
    public void onPlace(BlockPlaceEvent e) {
        Player p = e.getPlayer();
        if (devMode.isEnabled(p)) return;
        ItemStack inHand = e.getItemInHand();
        Block b = e.getBlockPlaced();


        if (!flags.isFlag(inHand)) return;


        if (!cores.isStandingBanner(b.getType())) {
            e.setCancelled(true);
            effects.error(p, "Core cannot be placed on a wall.");
            return;
        }


        Block below = b.getRelative(0, -1, 0);
        if (below.getType() == Material.LIGHT) {
            e.setCancelled(true);
            return;
        }

        if (cores.isWaterlogged(below)) {
            e.setCancelled(true);
            effects.error(p, "Core cannot be placed on a waterlogged block.");
            return;
        }


        if (!cores.canSupportCore(below)) {
            effects.error(p, "Core cannot be placed on a wall.");
            e.setCancelled(true);
            return;
        }

        if (placedBlocks.isPlayerPlaced(below)) {
            e.setCancelled(true);
            effects.error(p, "Core cannot be placed on player-placed blocks.");
            return;
        }


        Material above = b.getRelative(0, 1, 0).getType();
        boolean aboveIsAir = above == Material.AIR
                || above == Material.CAVE_AIR
                || above == Material.VOID_AIR
                || above == Material.LIGHT;
        if (!aboveIsAir) {
            e.setCancelled(true);
            effects.error(p, "Core cannot be placed under a block.");
            return;
        }


        if (b.isLiquid() || b.getRelative(0, 1, 0).isLiquid()) {
            e.setCancelled(true);
            effects.error(p, "Core cannot replace a block.");
            return;
        }


        if (!cores.placeCore(p, b)) {
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlaceTrack(BlockPlaceEvent e) {
        Player p = e.getPlayer();
        if (devMode.isEnabled(p)) return;
        if (p.getGameMode() != GameMode.SURVIVAL) return;
        if (flags.isFlag(e.getItemInHand())) return;
        placedBlocks.recordPlaced(e.getBlockPlaced(), cores);
    }

    @EventHandler
    public void onBreak(BlockBreakEvent e) {
        Player breaker = e.getPlayer();
        if (devMode.isEnabled(breaker)) return;
        if (breaker.getGameMode() == GameMode.CREATIVE) return;

        Block b = e.getBlock();
        if (!cores.isCoreBlock(b)) {
            if (placedBlocks.isPlayerPlaced(b)) {
                placedBlocks.untrack(b, cores);
                return;
            }
            e.setCancelled(true);
            effects.error(breaker, "You can only break player-placed blocks.");
            return;
        }

        UUID owner = cores.getOwner(b);
        if (owner == null) return;


        e.setDropItems(false);
        e.setExpToDrop(0);


        if (owner.equals(breaker.getUniqueId())) {
            boolean canForce = breaker.isOp() || breaker.hasPermission("artifactedcore.admin");
            if (canForce && breaker.isSneaking()) {
                e.setCancelled(true);
                cores.removeCoreAndRestore(owner);
                flags.ensureFlagPinned(breaker);
                return;
            }

            e.setCancelled(true);
            effects.error(breaker, "You cannot break your own core.");
            return;
        }


        if (!raids.canBreak(breaker.getUniqueId(), owner)) {
            e.setCancelled(true);
            long ms = raids.cooldownRemainingMs(breaker.getUniqueId(), owner);
            long sec = ms / 1000L;
            long m = sec / 60L;
            long s = sec % 60L;

            effects.error(breaker, "You must wait " + m + "m " + s + "s to raid this player again.");
            return;
        }


        e.setCancelled(true);
        pickup.cancelPickupAt(b.getLocation());
        raids.handleCoreBroken(breaker, b, owner);
    }
}
