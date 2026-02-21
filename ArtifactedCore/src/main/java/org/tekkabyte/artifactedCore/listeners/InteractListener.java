package org.tekkabyte.artifactedCore.listeners;

import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.tekkabyte.artifactedCore.core.CoreService;
import org.tekkabyte.artifactedCore.core.DevModeService;
import org.tekkabyte.artifactedCore.core.PickupService;
import org.tekkabyte.artifactedCore.flag.FlagItemService;
import org.tekkabyte.artifactedCore.gui.GuiManager;
import org.tekkabyte.artifactedCore.effects.Effects;
import java.util.UUID;

public final class InteractListener implements Listener {
    private final FlagItemService flags;
    private final CoreService cores;
    private final PickupService pickup;
    private final GuiManager gui;
    private final Effects effects;
    private final DevModeService devMode;

    public InteractListener(FlagItemService flags,
                            CoreService cores,
                            PickupService pickup,
                            GuiManager gui,
                            Effects effects,
                            DevModeService devMode) {
        this.flags = flags;
        this.cores = cores;
        this.pickup = pickup;
        this.gui = gui;
        this.effects = effects;
        this.devMode = devMode;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        if (devMode.isEnabled(e.getPlayer())) return;
        if (e.getHand() != EquipmentSlot.HAND) return;
        Player p = e.getPlayer();

        if (e.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Block b = e.getClickedBlock();
        if (b == null) return;
        if (!cores.isCoreBlock(b)) return;
        UUID owner = cores.getOwner(b);
        if (owner == null) return;

        if (!owner.equals(p.getUniqueId())) {
            effects.error(p, "This is not your banner.");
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
}
