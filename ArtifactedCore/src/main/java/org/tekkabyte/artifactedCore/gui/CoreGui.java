package org.tekkabyte.artifactedCore.gui;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.scheduler.BukkitTask;
import org.tekkabyte.artifactedCore.core.IncomeTicker;
import org.tekkabyte.artifactedCore.data.DataService;
import org.tekkabyte.artifactedCore.data.PlayerState;
import org.tekkabyte.artifactedCore.economy.EconomyService;
import org.tekkabyte.artifactedCore.effects.Effects;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class CoreGui {
    private final GuiManager manager;
    private final DataService data;
    private final Effects effects;

    private static final int RELICS_SLOT = 4;
    private static final int UPGRADE_SLOT = 22;
    private static final int SHOP_SLOT = 20;
    private static final int UPGRADES_HUB_SLOT = 24;
    private static final int PICKUP_SLOT = 40;

    private static final int UPGRADE_WARMUP_SECONDS = 8;

    private final Map<UUID, UpgradeTask> activeUpgrades = new HashMap<>();

    public CoreGui(GuiManager manager, DataService data, Effects effects) {
        this.manager = manager;
        this.data = data;
        this.effects = effects;
    }

    public Inventory build(GuiManager.GuiHolder holder, Player p, Location coreLoc) {
        Inventory inv = GuiUtil.createGuiInventory(holder, 45, Effects.MAIN + "&lCORE CONTROL");

        PlayerState st = data.get(p.getUniqueId());
        long cost = IncomeTicker.nextLevelCost(st.coreLevel);
        long income = IncomeTicker.incomePerSecond(st.coreLevel);
        long nextIncome = IncomeTicker.incomePerSecond(st.coreLevel + 1);

        List<String> upgradeLore = List.of(
                "&7",
                "&#FDE68Aℹ &fLevel &7- &a" + st.coreLevel + " &7➜ &a" + (st.coreLevel + 1),
                "&#FDE68Aℹ &fIncome &7- &#ffac11" + EconomyService.formatMoney(income) + " ⛃/s &7➜ &#ffac11" + EconomyService.formatMoney(nextIncome) + " ⛃/s",
                "&#FDE68Aℹ &fCost &7- &#ffd857" + EconomyService.formatMoney(cost) + " &#ffac11⛃",
                "&7",
                "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ"
        );

        List<String> shopLore = List.of(
                "&7",
                "&#22C55Eℹ &fPurchase blocks for building/defense",
                "&7",
                "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ"
        );

        List<String> upgradesLore = List.of(
                "&7",
                "&#3B82F6ℹ &fUpgrade tools and weapons",
                "&7",
                "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ"
        );

        List<String> pickupLore = List.of(
                "&7",
                "&#EF4444ℹ &fPickup your core to relocate",
                "&#EF4444ℹ &f25 second timer",
                "&7",
                "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ"
        );

        List<String> relicsLore = List.of(
                "&7",
                "&#A855F7ℹ &fOpen your relic loadout",
                "&7",
                "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ"
        );

        inv.setItem(RELICS_SLOT, GuiUtil.button(Material.ENDER_CHEST, "&#A855F7&lRELICS", relicsLore));
        inv.setItem(UPGRADE_SLOT, GuiUtil.button(Material.NETHER_STAR, "&#FDE68A&lCORE UPGRADE", upgradeLore));
        inv.setItem(SHOP_SLOT, GuiUtil.button(Material.CHEST, "&#22C55E&lSHOP", shopLore));
        inv.setItem(UPGRADES_HUB_SLOT, GuiUtil.button(Material.SMITHING_TABLE, "&#3B82F6&lUPGRADES", upgradesLore));

        if (st.coreLocation != null) {
            inv.setItem(PICKUP_SLOT, GuiUtil.button(
                    Material.REDSTONE_BLOCK,
                    "&#EF4444&lPICKUP CORE",
                    pickupLore
            ));
        }

        return inv;
    }

    public void onClick(Player p, InventoryClickEvent e, Location coreLoc) {
        var item = e.getCurrentItem();
        if (item == null) return;

        PlayerState st = data.get(p.getUniqueId());
        int slot = e.getRawSlot();

        if (slot == RELICS_SLOT) {
            boolean ok = p.performCommand("relics");
            if (!ok) {
                effects.error(p, "Failed to open relics GUI.");
            }
            return;
        }

        if (slot == UPGRADE_SLOT) {
            if (activeUpgrades.containsKey(p.getUniqueId())) {
                effects.error(p, "Core upgrade already in progress.");
                return;
            }
            long cost = IncomeTicker.nextLevelCost(st.coreLevel);
            if (!manager.economy().subtract(p.getUniqueId(), cost)) {
                effects.error(p, "Not enough money.");
                return;
            }
            UpgradeTask task = new UpgradeTask(p.getUniqueId(), coreLoc, cost);
            activeUpgrades.put(p.getUniqueId(), task);
            task.start();
            effects.success(p, "Core upgrade started.");
            return;
        }

        if (slot == SHOP_SLOT) {
            manager.openShop(p);
            return;
        }

        if (slot == UPGRADES_HUB_SLOT) {
            manager.openUpgradesHub(p);
            return;
        }

        if (slot == PICKUP_SLOT) {
            if (st.coreLocation == null) {
                effects.error(p, "You have no core placed.");
                return;
            }
            boolean handled = manager.pickup().tryStartPickup(p, coreLoc.getBlock());
            if (handled) p.closeInventory();
        }
    }

    private final class UpgradeTask {
        private final UUID playerId;
        private final Location coreLoc;
        private final long paidCost;
        private int remaining = UPGRADE_WARMUP_SECONDS;
        private int burstTick = 0;

        private BukkitTask timerTask;
        private BukkitTask particleTask;

        private UpgradeTask(UUID playerId, Location coreLoc, long paidCost) {
            this.playerId = playerId;
            this.coreLoc = coreLoc.clone();
            this.paidCost = paidCost;
        }

        private void start() {
            particleTask = manager.effects().plugin().getServer().getScheduler().runTaskTimer(
                    manager.effects().plugin(),
                    () -> {
                        if (!isCoreStillValid()) return;
                        Location c = coreLoc.clone().add(0.5, 0.5, 0.5);
                        if (c.getWorld() == null) return;
                        double base = burstTick * 0.24;
                        double ringRadius = 1.5;
                        double yBase = coreLoc.getY() + 0.1;

                        for (int i = 0; i < 20; i++) {
                            double angle = base + (i * (Math.PI * 2.0 / 20.0));
                            double x = c.getX() + Math.cos(angle) * ringRadius;
                            double z = c.getZ() + Math.sin(angle) * ringRadius;
                            c.getWorld().spawnParticle(Particle.FIREWORK, x, yBase, z, 1, 0, 0, 0, 0.0);
                        }
                        c.getWorld().spawnParticle(Particle.ENCHANT, c, 3, 0.12, 0.12, 0.12, 0.0);
                        burstTick++;
                    },
                    0L,
                    2L
            );

            timerTask = manager.effects().plugin().getServer().getScheduler().runTaskTimer(
                    manager.effects().plugin(),
                    () -> {
                        Player p = manager.effects().plugin().getServer().getPlayer(playerId);
                        if (!isCoreStillValid()) {
                            manager.economy().add(playerId, paidCost);
                            if (p != null && p.isOnline()) {
                                effects.error(p, "Core upgrade cancelled.");
                            }
                            stop();
                            return;
                        }

                        if (p != null && p.isOnline()) {
                            effects.actionbarPriority(p, Effects.MAIN + "Leveling core... " + remaining + "s", 1100L);
                            if (remaining % 2 == 0) {
                                p.playSound(p.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, 0.25f, 1.5f);
                            }
                        }

                        remaining--;
                        if (remaining < 0) {
                            PlayerState st = data.get(playerId);
                            st.coreLevel += 1;

                            if (p != null && p.isOnline()) {
                                effects.success(p, "Core upgraded to level " + st.coreLevel + ".");
                                p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.8f, 1.6f);
                                manager.openCore(p, coreLoc.getBlock());
                            }
                            stop();
                        }
                    },
                    0L,
                    20L
            );
        }

        private boolean isCoreStillValid() {
            PlayerState st = data.get(playerId);
            if (st.coreLocation == null || st.coreLocation.getWorld() == null) return false;
            if (!st.coreLocation.getBlock().getLocation().equals(coreLoc.getBlock().getLocation())) return false;
            return manager.cores().isCoreBlock(coreLoc.getBlock());
        }

        private void stop() {
            if (timerTask != null) timerTask.cancel();
            if (particleTask != null) particleTask.cancel();
            timerTask = null;
            particleTask = null;
            activeUpgrades.remove(playerId);
        }
    }
}