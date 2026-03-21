package org.tekkabyte.artifactedCore.gui;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.Statistic;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.tekkabyte.artifactedCore.core.IncomeTicker;
import org.tekkabyte.artifactedCore.core.PrestigeService;
import org.tekkabyte.artifactedCore.customize.PlayerCustomizationService;
import org.tekkabyte.artifactedCore.data.DataService;
import org.tekkabyte.artifactedCore.data.PlayerState;
import org.tekkabyte.artifactedCore.economy.EconomyService;
import org.tekkabyte.artifactedCore.effects.Effects;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class CoreGui {
    private final GuiManager manager;
    private final DataService data;
    private final Effects effects;

    private static final int RELICS_SLOT = 4;
    private static final int PLAYER_STATS_SLOT = 40;
    private static final int ENDER_CHEST_SLOT = 0;
    private static final int UPGRADE_SLOT = 22;
    private static final int SHOP_SLOT = 20;
    private static final int UPGRADES_HUB_SLOT = 24;
    private static final int FLAG_CUSTOMIZER_SLOT = 18;
    private static final int PLAYER_CUSTOMIZER_SLOT = 26;
    private static final int PRESTIGE_SHOP_SLOT = 8;
    private static final int PICKUP_SLOT = 44;
    private static final int TEAMS_SLOT = 36;

    private static final int CORE_LEVEL_CAP_BASE = 50;
    private static final int CORE_LEVEL_CAP_PER_PRESTIGE = 10;
    private static final int CORE_LEVEL_CAP_HARD_MAX = 500;
    private static final double UPGRADE_WARMUP_MIN_SECONDS = 3.0d;
    private static final double UPGRADE_WARMUP_MAX_SECONDS = 8.0d;
    private static final int UPGRADE_WARMUP_RAMP_END_LEVEL = 25;
    private final Map<UUID, UpgradeTask> activeUpgrades = new HashMap<>();

    public CoreGui(GuiManager manager, DataService data, Effects effects) {
        this.manager = manager;
        this.data = data;
        this.effects = effects;
    }

    public Inventory build(GuiManager.GuiHolder holder, Player p, Location coreLoc) {
        Inventory inv = GuiUtil.createGuiInventory(holder, 45, Effects.MAIN + "&lCORE CONTROL");

        PlayerState st = data.get(p.getUniqueId());
        boolean canAccessFlagCustomization = p.hasPermission(PlayerCustomizationService.FLAG_CUSTOMIZER_PERMISSION);
        boolean canAccessPlayerCustomization = p.hasPermission(PlayerCustomizationService.PLAYER_CUSTOMIZER_PERMISSION);
        int coreLevelCap = coreLevelCap(st);
        boolean atCoreCap = st.coreLevel >= coreLevelCap;

        long income = IncomeTicker.incomePerSecond(st.coreLevel, st);
        long nextIncome = IncomeTicker.incomePerSecond(Math.min(coreLevelCap, st.coreLevel + 1), st);

        long rawUpgradeCost = IncomeTicker.nextLevelCost(st.coreLevel, st);
        long upgradeCost = PrestigeService.applyGlobalCostDiscount(rawUpgradeCost, st);

        long prestigeCost = PrestigeService.prestigeCost(st);

        List<String> upgradeLore = atCoreCap
                ? List.of(
                "&7",
                "&#FDE68Aℹ &fLevel cap reached at &a" + coreLevelCap,
                "&#FDE68Aℹ &fPrestige &7- &a" + st.prestigeLevel + " &7➜ &a" + (st.prestigeLevel + 1),
                "&#FDE68Aℹ &fReward &7- &d+1 Prestige Point",
                "&#FDE68Aℹ &fIncome bonus &7- &a+" + percentLabel(PrestigeService.incomeBonusPerPrestige(st)) + " &fper prestige",
                "&#FDE68Aℹ &fCost &7- &#ffd857" + EconomyService.formatMoney(prestigeCost) + " &#ffac11⛃",
                "&7",
                "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ"
        )
                : List.of(
                "&7",
                "&#FDE68Aℹ &fLevel &7- &a" + st.coreLevel + " &7➜ &a" + Math.min(coreLevelCap, st.coreLevel + 1),
                "&#FDE68Aℹ &fIncome &7- &#ffac11" + EconomyService.formatMoney(income) + " ⛃/s &7➜ &#ffac11" + EconomyService.formatMoney(nextIncome) + " ⛃/s",
                "&#FDE68Aℹ &fCost &7- &#ffd857" + EconomyService.formatMoney(upgradeCost) + " &#ffac11⛃",
                "&7",
                "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ"
        );

        List<String> shopLore = List.of(
                "&7",
                "&#22C55Eℹ &fPurchase blocks for building and defense",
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

        List<String> cancelPickupLore = List.of(
                "&7",
                "&#EF4444ℹ &fCore pickup is in progress",
                "&#EF4444ℹ &fClick to cancel the pickup",
                "&7",
                "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ"
        );

        List<String> relicsLore = List.of(
                "&7",
                "&#A855F7ℹ &fActivate special relics",
                "&7",
                "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ"
        );

        List<String> enderChestOpenLore = List.of(
                "&7",
                "&#60A5FAℹ &fAccess your ender chest",
                "&7",
                "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ"
        );

        List<String> teamsLore = manager.teams().isAvailable()
                ? List.of(
                "&7",
                "&aℹ &fView team info and basic actions",
                "&7",
                "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ"
        )
                : List.of(
                "&7",
                "&#F87171ℹ &fTeams plugin is not available",
                "&#F87171ℹ &fEnable it to use this menu"
        );

        inv.setItem(RELICS_SLOT, GuiUtil.button(Material.HEAVY_CORE, "&#A855F7&lRELICS", relicsLore));
        inv.setItem(PLAYER_STATS_SLOT, ownerStatsHeadClean(p));
        inv.setItem(ENDER_CHEST_SLOT, GuiUtil.button(Material.ENDER_CHEST, "&#60A5FA&lENDER CHEST", enderChestOpenLore));
        if (canAccessFlagCustomization) {
            inv.setItem(
                    FLAG_CUSTOMIZER_SLOT,
                    GuiUtil.button(
                            Material.GLOBE_BANNER_PATTERN,
                            "&#53CFFF&lFLAG CUSTOMIZER",
                            List.of(
                                    "&7",
                                    "&#53CFFFℹ &fCustomize your flag appearance",
                                    "&7",
                                    "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ"
                            )
                    )
            );
        } else {
            inv.setItem(FLAG_CUSTOMIZER_SLOT, GuiUtil.grayPane());
        }

        if (canAccessPlayerCustomization) {
            inv.setItem(
                    PLAYER_CUSTOMIZER_SLOT,
                    GuiUtil.button(
                            Material.ARMOR_STAND,
                            "&#F8FAFC&lPLAYER CUSTOMIZER",
                            List.of(
                                    "&7",
                                    "&#F8FAFCℹ &fCustomize your interactions",
                                    "&7",
                                    "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ"
                            )
                    )
            );
        } else {
            inv.setItem(PLAYER_CUSTOMIZER_SLOT, GuiUtil.grayPane());
        }
        inv.setItem(
                UPGRADE_SLOT,
                GuiUtil.button(Material.NETHER_STAR, atCoreCap ? "&#F59E0B&lPRESTIGE" : "&#FDE68A&lCORE UPGRADE", upgradeLore)
        );
        inv.setItem(SHOP_SLOT, GuiUtil.button(Material.CHEST, "&#22C55E&lSHOP", shopLore));
        inv.setItem(UPGRADES_HUB_SLOT, GuiUtil.button(Material.SMITHING_TABLE, "&#3B82F6&lUPGRADES", upgradesLore));
        inv.setItem(TEAMS_SLOT, GuiUtil.button(Material.SHIELD, "&a&lTEAMS", teamsLore));

        if (st.prestigeLevel >= 1) {
            inv.setItem(PRESTIGE_SHOP_SLOT, GuiUtil.button(
                    Material.RESPAWN_ANCHOR,
                    "&#D946EF&lPRESTIGE SHOP",
                    List.of(
                            "&7",
                            "&#D946EFℹ &fSpend Prestige Points",
                            "&#D946EFℹ &fPoints &7- &d" + st.prestigePoints,
                            "&7",
                            "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ"
                    )
            ));
        }

        if (st.coreLocation != null) {
            boolean pickupActive = manager.pickup().isPickupActiveAt(coreLoc.getBlock().getLocation());
            inv.setItem(PICKUP_SLOT, GuiUtil.button(
                    pickupActive ? Material.REDSTONE : Material.REDSTONE_BLOCK,
                    pickupActive ? "&#EF4444&lCANCEL PICKUP" : "&#EF4444&lPICKUP CORE",
                    pickupActive ? cancelPickupLore : pickupLore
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
            boolean ok = openRelicsGui(p);
            if (!ok) effects.error(p, "Failed to open relics GUI.");
            return;
        }

        if (slot == PLAYER_STATS_SLOT) {
            return;
        }

        if (slot == ENDER_CHEST_SLOT) {
            p.playSound(p.getLocation(), Sound.BLOCK_ENDER_CHEST_OPEN, 0.8f, 1.0f);
            manager.openEnderChest(p);
            return;
        }

        if (slot == FLAG_CUSTOMIZER_SLOT) {
            manager.openFlagCustomizer(p);
            return;
        }

        if (slot == PLAYER_CUSTOMIZER_SLOT) {
            manager.openPlayerCustomizer(p);
            return;
        }

        if (slot == UPGRADE_SLOT) {
            if (st.coreLevel >= coreLevelCap(st)) {
                if (PrestigeService.canPrestige(st)) {
                    handlePrestigeClick(p, st, coreLoc);
                } else {
                    effects.error(p, "Level cap reached. Prestige to continue.");
                }
                return;
            }

            if (activeUpgrades.containsKey(p.getUniqueId())) {
                effects.error(p, "Core upgrade already in progress.");
                return;
            }

            int requestedCount = (e.getClick() == ClickType.NUMBER_KEY || e.isShiftClick())
                    ? requestedBulkUpgradeCount(e)
                    : 1;
            handleCoreUpgradeClick(p, st, coreLoc, requestedCount);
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

        if (slot == PRESTIGE_SHOP_SLOT) {
            if (st.prestigeLevel < 1) {
                effects.error(p, "Unlock Prestige 1 first.");
                return;
            }
            manager.openPrestigeShop(p);
            return;
        }

        if (slot == PICKUP_SLOT) {
            if (st.coreLocation == null) {
                effects.error(p, "You have no core placed.");
                return;
            }
            if (manager.pickup().isPickupActiveAt(coreLoc.getBlock().getLocation())) {
                manager.pickup().cancelPickupAt(coreLoc.getBlock().getLocation());
                effects.success(p, "Core pickup cancelled.");
                manager.openCore(p, coreLoc.getBlock());
                return;
            }
            boolean handled = manager.pickup().tryStartPickup(p, coreLoc.getBlock());
            if (handled) p.closeInventory();
            return;
        }

        if (slot == TEAMS_SLOT) {
            if (!manager.teams().isAvailable()) {
                effects.error(p, "Teams plugin is not available.");
                return;
            }
            manager.openTeams(p);
        }
    }

    private void handlePrestigeClick(Player p, PlayerState st, Location coreLoc) {
        if (activeUpgrades.containsKey(p.getUniqueId())) {
            effects.error(p, "Core upgrade already in progress.");
            return;
        }

        long cost = PrestigeService.prestigeCost(st);
        if (!manager.economy().subtract(p.getUniqueId(), cost)) {
            effects.error(p, "Not enough money.");
            return;
        }
        PrestigeService.applyPrestige(st);
        st.prestigePoints = Math.max(0, st.prestigePoints) + Math.max(0, PrestigeService.balanceConfig().skillPointsPerPrestige);
        effects.success(p, "Prestiged to " + st.prestigeLevel + ".");
        manager.openCore(p, coreLoc.getBlock());
    }

    private static double upgradeWarmupSecondsForLevel(int level) {
        int lv = Math.max(1, level);
        if (lv >= UPGRADE_WARMUP_RAMP_END_LEVEL) {
            return UPGRADE_WARMUP_MAX_SECONDS;
        }

        double t = (lv - 1.0d) / Math.max(1.0d, (UPGRADE_WARMUP_RAMP_END_LEVEL - 1.0d));
        double eased = t * t;
        return UPGRADE_WARMUP_MIN_SECONDS + ((UPGRADE_WARMUP_MAX_SECONDS - UPGRADE_WARMUP_MIN_SECONDS) * eased);
    }

    private static double effectiveUpgradeWarmupSeconds(PlayerState st, int level) {
        return PrestigeService.applyWarmupReduction(upgradeWarmupSecondsForLevel(level), st);
    }

    public static int coreLevelCap(PlayerState st) {
        int prestigeLevel = st == null ? 0 : Math.max(0, st.prestigeLevel);
        int dynamicCap = CORE_LEVEL_CAP_BASE + (prestigeLevel * CORE_LEVEL_CAP_PER_PRESTIGE);
        return Math.min(CORE_LEVEL_CAP_HARD_MAX, dynamicCap);
    }

    private static String percentLabel(double ratio) {
        double pct = Math.max(0.0d, ratio) * 100.0d;
        if (Math.abs(pct - Math.rint(pct)) < 1.0e-9d) {
            return String.format("%.0f%%", pct);
        }
        return String.format("%.1f%%", pct);
    }

    private ItemStack ownerStatsHeadClean(Player p) {
        int kills = Math.max(0, p.getStatistic(Statistic.PLAYER_KILLS));
        int deaths = Math.max(0, p.getStatistic(Statistic.DEATHS));

        ItemStack head = GuiUtil.button(
                Material.PLAYER_HEAD,
                "&#F8FAFC&l" + p.getName(),
                List.of(
                        "&7",
                        "&aℹ &fKills &7- &a" + kills,
                        "&cℹ &fDeaths &7- &c" + deaths,
                        "&4ℹ &fK/D &7- &4" + formatKd(kills, deaths)
                )
        );

        if (head.getItemMeta() instanceof SkullMeta meta) {
            meta.setOwningPlayer(p);
            head.setItemMeta(meta);
        }
        return head;
    }

    private String formatKd(int kills, int deaths) {
        if (deaths <= 0) {
            return String.format("%.2f", (double) kills);
        }
        return String.format("%.2f", kills / (double) deaths);
    }

    private boolean openRelicsGui(Player player) {
        Plugin relics = effects.plugin().getServer().getPluginManager().getPlugin("Relics");
        if (relics == null || !relics.isEnabled()) {
            return false;
        }

        try {
            relics.getClass().getMethod("openLoadoutGui", Player.class, boolean.class).invoke(relics, player, true);
            return true;
        } catch (NoSuchMethodException ignored) {
        } catch (Exception ignored) {
            return false;
        }

        try {
            relics.getClass().getMethod("openLoadoutGui", Player.class).invoke(relics, player);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private int requestedBulkUpgradeCount(InventoryClickEvent e) {
        ClickType click = e.getClick();
        if (click == ClickType.NUMBER_KEY) {
            int hotbar = e.getHotbarButton();
            if (hotbar >= 0) return hotbar + 1;
        }
        if (e.isShiftClick()) {
            return Integer.MAX_VALUE;
        }
        return 1;
    }

    private void handleCoreUpgradeClick(Player p, PlayerState st, Location coreLoc, int requestedCount) {
        List<Long> queuedCosts = reserveRequestedUpgradeCosts(p, st, requestedCount);
        if (queuedCosts.isEmpty()) {
            effects.error(p, "Not enough money.");
            return;
        }

        UpgradeTask task = new UpgradeTask(p.getUniqueId(), coreLoc, queuedCosts);
        activeUpgrades.put(p.getUniqueId(), task);
        task.start();

        if (activeUpgrades.containsKey(p.getUniqueId())) {
            if (queuedCosts.size() == 1) {
                effects.success(p, "Core upgrade started.");
            } else {
                effects.success(p, "Queued " + queuedCosts.size() + " core upgrades.");
            }
        }
    }

    private List<Long> reserveRequestedUpgradeCosts(Player p, PlayerState st, int requestedCount) {
        List<Long> queuedCosts = new ArrayList<>();
        int simulatedLevel = st.coreLevel;
        int cap = coreLevelCap(st);
        int attemptsRemaining = requestedCount <= 0 ? 0 : requestedCount;

        while (attemptsRemaining > 0 && simulatedLevel < cap) {
            long cost = PrestigeService.applyGlobalCostDiscount(IncomeTicker.nextLevelCost(simulatedLevel, st), st);
            if (!manager.economy().subtract(p.getUniqueId(), cost)) {
                break;
            }
            queuedCosts.add(cost);
            simulatedLevel = Math.min(cap, simulatedLevel + 1);
            if (attemptsRemaining != Integer.MAX_VALUE) {
                attemptsRemaining--;
            }
        }

        return queuedCosts;
    }

    private final class UpgradeTask {
        private final UUID playerId;
        private final Location coreLoc;
        private final List<Long> queuedCosts;
        private final int totalUpgrades;
        private final int startingLevel;
        private long refundableCost;
        private int remaining;
        private int burstTick = 0;

        private BukkitTask timerTask;
        private BukkitTask particleTask;

        private UpgradeTask(UUID playerId, Location coreLoc, List<Long> queuedCosts) {
            this.playerId = playerId;
            this.coreLoc = coreLoc.clone();
            this.queuedCosts = new ArrayList<>(queuedCosts);
            this.totalUpgrades = this.queuedCosts.size();
            this.startingLevel = data.get(playerId).coreLevel;
            this.refundableCost = this.queuedCosts.stream().mapToLong(Long::longValue).sum();
            this.remaining = 0;
        }

        private void start() {
            if (!isCoreStillValid()) {
                if (refundableCost > 0L) {
                    manager.economy().add(playerId, refundableCost);
                }
                Player p = manager.effects().plugin().getServer().getPlayer(playerId);
                if (p != null && p.isOnline()) {
                    effects.error(p, "Core upgrade cancelled.");
                }
                stop();
                return;
            }

            if (!prepareWarmup()) {
                return;
            }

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
                            if (refundableCost > 0L) {
                                manager.economy().add(playerId, refundableCost);
                            }
                            if (p != null && p.isOnline()) effects.error(p, "Core upgrade cancelled.");
                            stop();
                            return;
                        }

                        if (p != null && p.isOnline()) {
                            effects.actionbarPriority(p, Effects.MAIN + "Leveling core... " + remaining + "s " + progressLabel(), 1100L);
                            if (remaining % 2 == 0) {
                                p.playSound(p.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, 0.25f, 1.5f);
                            }
                        }

                        remaining--;
                        if (remaining < 0) {
                            PlayerState st = data.get(playerId);
                            completeAllQueuedUpgrades(st);
                            finishSuccessfully(st);
                        }
                    },
                    0L,
                    20L
            );
        }

        private boolean prepareWarmup() {
            PlayerState st = data.get(playerId);
            double warmupSeconds = effectiveUpgradeWarmupSeconds(st, startingLevel);
            if (warmupSeconds > 0.0d) {
                remaining = Math.max(1, (int) Math.floor(warmupSeconds));
                burstTick = 0;
                return true;
            }

            completeAllQueuedUpgrades(st);
            finishSuccessfully(st);
            return false;
        }

        private void completeAllQueuedUpgrades(PlayerState st) {
            if (totalUpgrades <= 0) return;
            st.coreLevel = Math.min(coreLevelCap(st), st.coreLevel + totalUpgrades);
            refundableCost = 0L;
        }

        private void finishSuccessfully(PlayerState st) {
            Player p = manager.effects().plugin().getServer().getPlayer(playerId);
            if (p != null && p.isOnline()) {
                if (totalUpgrades == 1) {
                    effects.success(p, "Core upgraded to level " + st.coreLevel + ".");
                } else {
                    effects.success(p, "Core upgraded +" + totalUpgrades + " to level " + st.coreLevel + ".");
                }
                p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.8f, 1.6f);
                if (shouldRefreshCoreGui(p)) {
                    manager.openCore(p, coreLoc.getBlock());
                }
            }
            stop();
        }

        private boolean shouldRefreshCoreGui(Player p) {
            InventoryView view = p.getOpenInventory();
            if (view == null) {
                return false;
            }

            Inventory top = view.getTopInventory();
            if (!(top.getHolder() instanceof GuiManager.GuiHolder holder)) {
                return false;
            }

            if (holder.type != GuiManager.GuiType.CORE || holder.coreLoc == null) {
                return false;
            }

            return holder.coreLoc.getBlock().getLocation().equals(coreLoc.getBlock().getLocation());
        }

        private String progressLabel() {
            if (totalUpgrades <= 1) {
                return "";
            }
            return "(+" + totalUpgrades + ")";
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
