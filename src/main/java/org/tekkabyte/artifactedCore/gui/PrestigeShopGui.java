package org.tekkabyte.artifactedCore.gui;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.tekkabyte.artifactedCore.economy.EconomyService;
import org.tekkabyte.artifactedCore.core.PrestigeService;
import org.tekkabyte.artifactedCore.data.PlayerState;
import org.tekkabyte.artifactedCore.effects.Effects;

import java.util.List;

public final class PrestigeShopGui {
    private static final int INFO_SLOT = 4;
    private static final int BACK_SLOT = 45;
    private static final int RESET_SLOT = 53;
    private static final int SHOP_POINT_COST = 1;
    private static final int INCOME_PER_PRESTIGE_SLOT = 49;
    private static final int DEATH_LOSS_GUARD_SLOT = 12;
    private static final int STARTING_BOOST_SLOT = 31;
    private static final int ORB_FINDER_SLOT = 14;
    private static final int NO_FALL_DAMAGE_SLOT = 22;
    private static final int HEAL_POOL_SLOT = 15;
    private static final int FLAG_LOSS_GUARD_SLOT = 11;
    private static final int WARMUP_REDUCTION_SLOT = 40;
    private static final int RELIC_SLOT = 13;
    private static final Material INCOME_PER_PRESTIGE_ITEM = Material.GOLD_INGOT;
    private static final Material DEATH_LOSS_GUARD_ITEM = Material.TOTEM_OF_UNDYING;
    private static final Material STARTING_BOOST_ITEM = Material.FIREWORK_ROCKET;
    private static final Material ORB_FINDER_ITEM = Material.HEART_OF_THE_SEA;
    private static final Material NO_FALL_DAMAGE_ITEM = Material.FEATHER;
    private static final Material HEAL_POOL_ITEM = Material.BEACON;
    private static final Material FLAG_LOSS_GUARD_ITEM = Material.SHIELD;
    private static final Material WARMUP_REDUCTION_ITEM = Material.CLOCK;
    private static final Material RELIC_SLOT_ITEM = Material.AMETHYST_SHARD;
    private static final Material RESET_ITEM = Material.REDSTONE_BLOCK;

    private final GuiManager manager;

    public PrestigeShopGui(GuiManager manager) {
        this.manager = manager;
    }

    public Inventory build(GuiManager.GuiHolder holder, Player p) {
        Inventory inv = GuiUtil.createGuiInventory(holder, 54, "&#D946EF&lPRESTIGE TREE");
        PlayerState st = manager.data().get(p.getUniqueId());

        inv.setItem(INCOME_PER_PRESTIGE_SLOT, GuiUtil.button(
                INCOME_PER_PRESTIGE_ITEM,
                "&#D946EF&lINCOME PER PRESTIGE",
                withDevPdcLore(p, INCOME_PER_PRESTIGE_ITEM, "INCOME PER PRESTIGE", incomeUpgradeLore(st))
        ));
        inv.setItem(DEATH_LOSS_GUARD_SLOT, GuiUtil.button(
                DEATH_LOSS_GUARD_ITEM,
                "&#D946EF&lDEATH LOSS GUARD",
                withDevPdcLore(p, DEATH_LOSS_GUARD_ITEM, "DEATH LOSS GUARD", deathLossGuardLore(st))
        ));
        inv.setItem(STARTING_BOOST_SLOT, GuiUtil.button(
                STARTING_BOOST_ITEM,
                "&#D946EF&lSTARTING BOOST",
                withDevPdcLore(p, STARTING_BOOST_ITEM, "STARTING BOOST", startingBoostLore(st))
        ));
        inv.setItem(ORB_FINDER_SLOT, GuiUtil.button(
                ORB_FINDER_ITEM,
                "&#D946EF&lORB FINDER",
                withDevPdcLore(p, ORB_FINDER_ITEM, "ORB FINDER", orbFinderLore(st))
        ));
        inv.setItem(NO_FALL_DAMAGE_SLOT, GuiUtil.button(
                NO_FALL_DAMAGE_ITEM,
                "&#D946EF&lNO FALL DAMAGE",
                withDevPdcLore(p, NO_FALL_DAMAGE_ITEM, "NO FALL DAMAGE", noFallDamageLore(st))
        ));
        inv.setItem(HEAL_POOL_SLOT, GuiUtil.button(
                HEAL_POOL_ITEM,
                "&#D946EF&lHEAL POOL",
                withDevPdcLore(p, HEAL_POOL_ITEM, "HEAL POOL", healPoolLore(st))
        ));
        inv.setItem(FLAG_LOSS_GUARD_SLOT, GuiUtil.button(
                FLAG_LOSS_GUARD_ITEM,
                "&#D946EF&lFLAG LOSS GUARD",
                withDevPdcLore(p, FLAG_LOSS_GUARD_ITEM, "FLAG LOSS GUARD", flagLossGuardLore(st))
        ));
        inv.setItem(WARMUP_REDUCTION_SLOT, GuiUtil.button(
                WARMUP_REDUCTION_ITEM,
                "&#D946EF&lUPGRADE WARMUP REDUCTION",
                withDevPdcLore(p, WARMUP_REDUCTION_ITEM, "UPGRADE WARMUP REDUCTION", warmupReductionLore(st))
        ));
        inv.setItem(RELIC_SLOT, GuiUtil.button(
                RELIC_SLOT_ITEM,
                "&#D946EF&lRELIC SLOTS",
                withDevPdcLore(p, RELIC_SLOT_ITEM, "RELIC SLOTS", relicSlotLore(st))
        ));

        inv.setItem(INFO_SLOT, GuiUtil.button(
                Material.NETHER_STAR,
                "&#D946EF&lPRESTIGE POINTS",
                List.of(
                        "&7",
                        "&#D946EFℹ &fAvailable &7- &d" + st.prestigePoints,
                        "&#D946EFℹ &fPrestige Level &7- &d" + st.prestigeLevel,
                        "&7"
                )
        ));

        int refund = PrestigeService.prestigeShopRefundPoints(st);
        inv.setItem(RESET_SLOT, GuiUtil.button(
                RESET_ITEM,
                "&#FF0000&lRESET PRESTIGE SHOP",
                List.of(
                        "&7",
                        "&#FF0000ℹ&f Requires dialogue confirmation",
                        "&7",
                        refund > 0 ? "&#FF0000✖&f Click to request reset" : "&7No upgrades to reset"
                )
        ));
        inv.setItem(BACK_SLOT, GuiUtil.backButton(Effects.MAIN, Effects.MAIN));
        return inv;
    }

    public void onClick(Player p, InventoryClickEvent e) {
        int raw = e.getRawSlot();
        if (raw == BACK_SLOT) {
            manager.backToCoreOrClose(p);
            return;
        }
        if (raw == RESET_SLOT) {
            manager.requestPrestigeShopReset(p);
            return;
        }

        PlayerState st = manager.data().get(p.getUniqueId());
        int requestedPurchases = GuiUtil.purchaseCountForClick(e);
        int bought = buyRequestedUpgrades(st, raw, requestedPurchases);
        if (bought <= 0) return;

        manager.effects().success(p, bought == 1 ? "Prestige upgrade purchased." : "Purchased " + bought + " prestige upgrades.");
        if (e.getView().getTopInventory().getHolder() instanceof GuiManager.GuiHolder holder) {
            Inventory refreshed = build(holder, p);
            manager.reopenSessionInventory(p, holder, refreshed);
        }
    }

    private int buyRequestedUpgrades(PlayerState st, int slot, int requestedPurchases) {
        int purchases = 0;
        int remaining = Math.max(1, requestedPurchases);
        while (remaining-- > 0) {
            boolean bought = switch (slot) {
                case INCOME_PER_PRESTIGE_SLOT -> buyIncomePerPrestigeUpgrade(st);
                case DEATH_LOSS_GUARD_SLOT -> buyDeathLossGuardUpgrade(st);
                case STARTING_BOOST_SLOT -> buyStartingBoostUpgrade(st);
                case ORB_FINDER_SLOT -> buyOrbFinderUpgrade(st);
                case NO_FALL_DAMAGE_SLOT -> buyNoFallDamageUpgrade(st);
                case HEAL_POOL_SLOT -> buyHealPoolUpgrade(st);
                case FLAG_LOSS_GUARD_SLOT -> buyFlagLossGuardUpgrade(st);
                case WARMUP_REDUCTION_SLOT -> buyWarmupReductionUpgrade(st);
                case RELIC_SLOT -> buyRelicSlotUpgrade(st);
                default -> false;
            };
            if (!bought) {
                break;
            }
            purchases++;
        }
        return purchases;
    }

    private boolean buyIncomePerPrestigeUpgrade(PlayerState st) {
        if (st.prestigeIncomePerPrestigeUpgradeLevel >= PrestigeService.MAX_INCOME_BONUS_PER_PRESTIGE_UPGRADES) return false;
        if (!meetsPrerequisites(st, PrestigeNode.INCOME_PER_PRESTIGE)) return false;
        int cost = PrestigeService.prestigeShopCostIncomeBonusUpgrade(st.prestigeIncomePerPrestigeUpgradeLevel);
        if (st.prestigePoints < cost) return false;
        st.prestigePoints -= cost;
        st.prestigeIncomePerPrestigeUpgradeLevel += 1;
        return true;
    }

    private boolean buyStartingBoostUpgrade(PlayerState st) {
        int level = PrestigeService.startingBoostUpgradeLevel(st);
        if (level >= PrestigeService.MAX_STARTING_BOOST_UPGRADES) return false;
        if (!meetsPrerequisites(st, PrestigeNode.STARTING_BOOST)) return false;
        int cost = PrestigeService.prestigeShopCostStartingBoostUpgrade(level);
        if (st.prestigePoints < cost) return false;
        st.prestigePoints -= cost;
        st.prestigeGlobalCostReductionUpgradeLevel = level + 1;
        return true;
    }

    private boolean buyDeathLossGuardUpgrade(PlayerState st) {
        if (PrestigeService.deathLossGuardUpgradeLevel(st) >= PrestigeService.MAX_DEATH_LOSS_GUARD_UPGRADES) return false;
        if (!meetsPrerequisites(st, PrestigeNode.DEATH_LOSS_GUARD)) return false;
        int cost = PrestigeService.prestigeShopCostDeathLossGuardUpgrade(PrestigeService.deathLossGuardUpgradeLevel(st));
        if (st.prestigePoints < cost) return false;
        st.prestigePoints -= cost;
        st.prestigeDeathLossGuardUpgradeLevel = PrestigeService.deathLossGuardUpgradeLevel(st) + 1;
        return true;
    }

    private boolean buyWarmupReductionUpgrade(PlayerState st) {
        if (st.prestigeWarmupReductionUpgradeLevel >= PrestigeService.MAX_WARMUP_REDUCTION_UPGRADES) return false;
        if (!meetsPrerequisites(st, PrestigeNode.WARMUP_REDUCTION)) return false;
        int cost = PrestigeService.prestigeShopCostWarmupReductionUpgrade(st.prestigeWarmupReductionUpgradeLevel);
        if (st.prestigePoints < cost) return false;
        st.prestigePoints -= cost;
        st.prestigeWarmupReductionUpgradeLevel += 1;
        return true;
    }

    private boolean buyOrbFinderUpgrade(PlayerState st) {
        if (PrestigeService.orbFinderUpgradeLevel(st) >= PrestigeService.MAX_ORB_FINDER_UPGRADES) return false;
        if (!meetsPrerequisites(st, PrestigeNode.ORB_FINDER)) return false;
        int cost = PrestigeService.prestigeShopCostOrbFinderUpgrade(PrestigeService.orbFinderUpgradeLevel(st));
        if (st.prestigePoints < cost) return false;
        st.prestigePoints -= cost;
        st.prestigeOrbFinderUpgradeLevel = PrestigeService.orbFinderUpgradeLevel(st) + 1;
        return true;
    }

    private boolean buyFlagLossGuardUpgrade(PlayerState st) {
        if (PrestigeService.flagLossGuardUpgradeLevel(st) >= PrestigeService.MAX_FLAG_LOSS_GUARD_UPGRADES) return false;
        if (!meetsPrerequisites(st, PrestigeNode.FLAG_LOSS_GUARD)) return false;
        int cost = PrestigeService.prestigeShopCostFlagLossGuardUpgrade(PrestigeService.flagLossGuardUpgradeLevel(st));
        if (st.prestigePoints < cost) return false;
        st.prestigePoints -= cost;
        st.prestigeFlagLossGuardUpgradeLevel = PrestigeService.flagLossGuardUpgradeLevel(st) + 1;
        return true;
    }

    private boolean buyNoFallDamageUpgrade(PlayerState st) {
        if (PrestigeService.noFallDamageUpgradeLevel(st) >= PrestigeService.MAX_NO_FALL_DAMAGE_UPGRADES) return false;
        if (!meetsPrerequisites(st, PrestigeNode.NO_FALL_DAMAGE)) return false;
        int cost = PrestigeService.prestigeShopCostNoFallDamageUpgrade(PrestigeService.noFallDamageUpgradeLevel(st));
        if (st.prestigePoints < cost) return false;
        st.prestigePoints -= cost;
        st.prestigeNoFallDamageUpgradeLevel = PrestigeService.noFallDamageUpgradeLevel(st) + 1;
        return true;
    }

    private boolean buyHealPoolUpgrade(PlayerState st) {
        if (PrestigeService.healPoolUpgradeLevel(st) >= PrestigeService.MAX_HEAL_POOL_UPGRADES) return false;
        if (!meetsPrerequisites(st, PrestigeNode.HEAL_POOL)) return false;
        int cost = PrestigeService.prestigeShopCostHealPoolUpgrade(PrestigeService.healPoolUpgradeLevel(st));
        if (st.prestigePoints < cost) return false;
        st.prestigePoints -= cost;
        st.prestigeHealPoolUpgradeLevel = PrestigeService.healPoolUpgradeLevel(st) + 1;
        return true;
    }

    private boolean buyRelicSlotUpgrade(PlayerState st) {
        int level = PrestigeService.relicSlotUpgradeLevel(st);
        if (level >= PrestigeService.MAX_EXTRA_RELIC_LOADOUT_SLOTS) return false;
        if (!meetsPrerequisites(st, PrestigeNode.RELIC_SLOTS)) return false;
        int cost = PrestigeService.prestigeShopCostRelicSlotUpgrade(level);
        if (st.prestigePoints < cost) return false;
        if (!PrestigeService.upgradeRelicSlot(st)) return false;
        st.prestigePoints -= cost;
        return true;
    }

    private List<String> incomeUpgradeLore(PlayerState st) {
        int level = st.prestigeIncomePerPrestigeUpgradeLevel;
        int max = PrestigeService.MAX_INCOME_BONUS_PER_PRESTIGE_UPGRADES;
        double current = PrestigeService.incomeBonusPerPrestige(st) * 100.0d;
        long currentIncome = PrestigeService.incomePerSecond(st.coreLevel, st);

        if (!meetsPrerequisites(st, PrestigeNode.INCOME_PER_PRESTIGE)) {
            return lockedLore(level, max, PrestigeNode.INCOME_PER_PRESTIGE);
        }

        if (level >= max) {
            return List.of(
                    "&7",
                    "&#D946EFℹ &fLevel &7- &a" + level + "&7/&a" + max,
                    infoValueLine("Bonus", "&a+" + fmtPct(current) + " &fper prestige"),
                    infoValueLine("Income", "&#ffac11" + EconomyService.formatMoney(currentIncome) + " ⛃/s"),
                    "&7",
                    "&aComplete"
            );
        }

        PlayerState preview = previewState(st);
        preview.prestigeIncomePerPrestigeUpgradeLevel = level + 1;
        double next = PrestigeService.incomeBonusPerPrestige(preview) * 100.0d;
        long nextIncome = PrestigeService.incomePerSecond(st.coreLevel, preview);

        return List.of(
                "&7",
                "&#D946EFℹ &fLevel &7- &a" + level + "&7/&a" + max,
                infoTransitionLine("Bonus", "&a+" + fmtPct(current) + " &fper prestige", "&a+" + fmtPct(next) + " &fper prestige"),
                infoTransitionLine("Income", "&#ffac11" + EconomyService.formatMoney(currentIncome) + " ⛃/s", "&#ffac11" + EconomyService.formatMoney(nextIncome) + " ⛃/s"),
                "&#D946EFℹ &fCost &7- &d" + SHOP_POINT_COST + " Prestige Point(s)",
                "&7",
                "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ"
        );
    }

    private List<String> startingBoostLore(PlayerState st) {
        int level = PrestigeService.startingBoostUpgradeLevel(st);
        int max = PrestigeService.MAX_STARTING_BOOST_UPGRADES;
        int currentBonusLevels = level * PrestigeService.STARTING_BOOST_LEVELS_PER_UPGRADE;
        int currentStartLevel = PrestigeService.startingCoreLevel(st);
        long currentStartIncome = PrestigeService.incomePerSecond(currentStartLevel, st);

        if (!meetsPrerequisites(st, PrestigeNode.STARTING_BOOST)) {
            return lockedLore(level, max, PrestigeNode.STARTING_BOOST);
        }

        if (level >= max) {
            return List.of(
                    "&7",
                    "&#D946EFℹ &fLevel &7- &a" + level + "&7/&a" + max,
                    infoValueLine("Start Bonus", "&a+" + currentBonusLevels + " &flevels"),
                    infoValueLine("Start Level", "&a" + currentStartLevel),
                    infoValueLine("Start Income", "&#ffac11" + EconomyService.formatMoney(currentStartIncome) + " ⛃/s"),
                    "&7",
                    "&aComplete"
            );
        }

        int nextBonusLevels = (level + 1) * PrestigeService.STARTING_BOOST_LEVELS_PER_UPGRADE;
        PlayerState preview = previewState(st);
        preview.prestigeGlobalCostReductionUpgradeLevel = level + 1;
        int nextStartLevel = PrestigeService.startingCoreLevel(preview);
        long nextStartIncome = PrestigeService.incomePerSecond(nextStartLevel, preview);

        return List.of(
                "&7",
                "&#D946EFℹ &fLevel &7- &a" + level + "&7/&a" + max,
                infoTransitionLine("Start Bonus", "&a+" + currentBonusLevels + " &flevels", "&a+" + nextBonusLevels + " &flevels"),
                infoTransitionLine("Start Level", "&a" + currentStartLevel, "&a" + nextStartLevel),
                infoTransitionLine("Start Income", "&#ffac11" + EconomyService.formatMoney(currentStartIncome) + " ⛃/s", "&#ffac11" + EconomyService.formatMoney(nextStartIncome) + " ⛃/s"),
                "&#D946EFℹ &fCost &7- &d" + SHOP_POINT_COST + " Prestige Point(s)",
                "&7",
                "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ"
        );
    }

    private List<String> deathLossGuardLore(PlayerState st) {
        int level = PrestigeService.deathLossGuardUpgradeLevel(st);
        int max = PrestigeService.MAX_DEATH_LOSS_GUARD_UPGRADES;
        double current = PrestigeService.deathLossReductionPercent(st) * 100.0d;

        if (!meetsPrerequisites(st, PrestigeNode.DEATH_LOSS_GUARD)) {
            return lockedLore(level, max, PrestigeNode.DEATH_LOSS_GUARD);
        }

        if (level >= max) {
            return List.of(
                    "&7",
                    "&#D946EFℹ &fLevel &7- &a" + level + "&7/&a" + max,
                    infoValueLine("Death Loss", "&a-" + fmtPct(current)),
                    "&7",
                    "&aComplete"
            );
        }

        PlayerState preview = previewState(st);
        preview.prestigeDeathLossGuardUpgradeLevel = level + 1;
        double next = PrestigeService.deathLossReductionPercent(preview) * 100.0d;

        return List.of(
                "&7",
                "&#D946EFℹ &fLevel &7- &a" + level + "&7/&a" + max,
                infoTransitionLine("Death Loss", "&a-" + fmtPct(current), "&a-" + fmtPct(next)),
                "&#D946EFℹ &fCost &7- &d" + SHOP_POINT_COST + " Prestige Point(s)",
                "&7",
                "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ"
        );
    }

    private List<String> warmupReductionLore(PlayerState st) {
        int level = st.prestigeWarmupReductionUpgradeLevel;
        int max = PrestigeService.MAX_WARMUP_REDUCTION_UPGRADES;

        if (!meetsPrerequisites(st, PrestigeNode.WARMUP_REDUCTION)) {
            return lockedLore(level, max, PrestigeNode.WARMUP_REDUCTION);
        }

        if (level >= max) {
            return List.of(
                    "&7",
                    "&#D946EFℹ &fLevel &7- &a" + level + "&7/&a" + max,
                    infoValueLine("Warmup", "&aInstant"),
                    "&7",
                    "&aComplete"
            );
        }

        return List.of(
                "&7",
                "&#D946EFℹ &fLevel &7- &a" + level + "&7/&a" + max,
                infoTransitionLine("Warmup", "&cEnabled", "&aInstant"),
                "&#D946EFℹ &fCost &7- &d" + SHOP_POINT_COST + " Prestige Point(s)",
                "&7",
                "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ"
        );
    }

    private List<String> orbFinderLore(PlayerState st) {
        int level = PrestigeService.orbFinderUpgradeLevel(st);
        int max = PrestigeService.MAX_ORB_FINDER_UPGRADES;
        double currentChance = PrestigeService.orbFinderChancePercentPerIncomeTick(st);
        double currentHourly = PrestigeService.orbFinderExpectedOrbsPerHour(st);

        if (!meetsPrerequisites(st, PrestigeNode.ORB_FINDER)) {
            return lockedLore(level, max, PrestigeNode.ORB_FINDER);
        }

        if (level >= max) {
            return List.of(
                    "&7",
                    "&#D946EFℹ &fLevel &7- &a" + level + "&7/&a" + max,
                    infoValueLine("Proc Chance", "&b" + fmtChancePct(currentChance)),
                    infoValueLine("Orb Rate", "&b" + fmtRate(currentHourly) + " &forbs/hour"),
                    "&7",
                    "&aComplete"
            );
        }

        PlayerState preview = previewState(st);
        preview.prestigeOrbFinderUpgradeLevel = level + 1;
        double nextChance = PrestigeService.orbFinderChancePercentPerIncomeTick(preview);
        double nextHourly = PrestigeService.orbFinderExpectedOrbsPerHour(preview);

        return List.of(
                "&7",
                "&#D946EFℹ &fLevel &7- &a" + level + "&7/&a" + max,
                infoTransitionLine("Proc Chance", "&b" + fmtChancePct(currentChance), "&b" + fmtChancePct(nextChance)),
                infoTransitionLine("Orb Rate", "&b" + fmtRate(currentHourly) + " &forbs/hour", "&b" + fmtRate(nextHourly) + " &forbs/hour"),
                "&#D946EFℹ &fCost &7- &d" + SHOP_POINT_COST + " Prestige Point(s)",
                "&7",
                "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ"
        );
    }

    private List<String> flagLossGuardLore(PlayerState st) {
        int level = PrestigeService.flagLossGuardUpgradeLevel(st);
        int max = PrestigeService.MAX_FLAG_LOSS_GUARD_UPGRADES;
        double current = PrestigeService.flagLossReductionPercent(st) * 100.0d;

        if (!meetsPrerequisites(st, PrestigeNode.FLAG_LOSS_GUARD)) {
            return lockedLore(level, max, PrestigeNode.FLAG_LOSS_GUARD);
        }

        if (level >= max) {
            return List.of(
                    "&7",
                    "&#D946EFℹ &fLevel &7- &a" + level + "&7/&a" + max,
                    infoValueLine("Flag Loss", "&a-" + fmtPct(current)),
                    "&7",
                    "&aComplete"
            );
        }

        PlayerState preview = previewState(st);
        preview.prestigeFlagLossGuardUpgradeLevel = level + 1;
        double next = PrestigeService.flagLossReductionPercent(preview) * 100.0d;

        return List.of(
                "&7",
                "&#D946EFℹ &fLevel &7- &a" + level + "&7/&a" + max,
                infoTransitionLine("Flag Loss", "&a-" + fmtPct(current), "&a-" + fmtPct(next)),
                "&#D946EFℹ &fCost &7- &d" + SHOP_POINT_COST + " Prestige Point(s)",
                "&7",
                "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ"
        );
    }

    private List<String> noFallDamageLore(PlayerState st) {
        int level = PrestigeService.noFallDamageUpgradeLevel(st);
        int max = PrestigeService.MAX_NO_FALL_DAMAGE_UPGRADES;

        if (!meetsPrerequisites(st, PrestigeNode.NO_FALL_DAMAGE)) {
            return lockedLore(level, max, PrestigeNode.NO_FALL_DAMAGE);
        }

        if (level >= max) {
            return List.of(
                    "&7",
                    "&#D946EFℹ &fLevel &7- &a" + level + "&7/&a" + max,
                    infoValueLine("Fall Damage", "&aRemoved"),
                    "&7",
                    "&aComplete"
            );
        }

        return List.of(
                "&7",
                "&#D946EFℹ &fLevel &7- &a" + level + "&7/&a" + max,
                infoTransitionLine("Fall Damage", "&cEnabled", "&aRemoved"),
                "&#D946EFℹ &fCost &7- &d" + SHOP_POINT_COST + " Prestige Point(s)",
                "&7",
                "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ"
        );
    }

    private List<String> healPoolLore(PlayerState st) {
        int level = PrestigeService.healPoolUpgradeLevel(st);
        int max = PrestigeService.MAX_HEAL_POOL_UPGRADES;

        if (!meetsPrerequisites(st, PrestigeNode.HEAL_POOL)) {
            return lockedLore(level, max, PrestigeNode.HEAL_POOL);
        }

        if (level >= max) {
            return List.of(
                    "&7",
                    "&#D946EFℹ &fLevel &7- &a" + level + "&7/&a" + max,
                    infoValueLine("Core Aura", "&aRegeneration in 6 blocks"),
                    "&7",
                    "&aComplete"
            );
        }

        return List.of(
                "&7",
                "&#D946EFℹ &fLevel &7- &a" + level + "&7/&a" + max,
                infoTransitionLine("Core Aura", "&cNo regen", "&aRegen in 6 blocks"),
                "&#D946EFℹ &fCost &7- &d" + SHOP_POINT_COST + " Prestige Point(s)",
                "&7",
                "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ"
        );
    }

    private List<String> relicSlotLore(PlayerState st) {
        int level = PrestigeService.relicSlotUpgradeLevel(st);
        int max = PrestigeService.MAX_EXTRA_RELIC_LOADOUT_SLOTS;
        int unlocked = PrestigeService.unlockedRelicLoadoutSlots(st);

        if (!meetsPrerequisites(st, PrestigeNode.RELIC_SLOTS)) {
            return lockedLore(level, max, PrestigeNode.RELIC_SLOTS);
        }

        if (level >= max) {
            return List.of(
                    "&7",
                    "&#D946EFℹ &fLevel &7- &a" + level + "&7/&a" + max,
                    infoValueLine("Relic Slots", "&a" + unlocked),
                    "&7",
                    "&aComplete"
            );
        }

        return List.of(
                "&7",
                "&#D946EFℹ &fLevel &7- &a" + level + "&7/&a" + max,
                infoTransitionLine("Relic Slots", "&a" + unlocked, "&a" + (unlocked + 1)),
                "&#D946EFℹ &fUnlocks one additional relic slot in /relics",
                "&#D946EFℹ &fCost &7- &d" + SHOP_POINT_COST + " Prestige Point(s)",
                "&7",
                "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ"
        );
    }

    private boolean meetsPrerequisites(PlayerState st, PrestigeNode node) {
        return st != null && node != null;
    }

    private List<String> lockedLore(int level, int max, PrestigeNode node) {
        return List.of(
                "&7",
                "&#D946EFi &fLevel &7- &a" + level + "&7/&a" + max,
                "&#EF4444i &cLocked",
                "&#EF4444i &fRequirement &7- &c" + lockRequirement(node),
                "&#D946EFi &fCost &7- &d" + SHOP_POINT_COST + " Prestige Point(s)",
                "&7"
        );
    }

    private String lockRequirement(PrestigeNode node) {
        return switch (node) {
            case INCOME_PER_PRESTIGE, DEATH_LOSS_GUARD, STARTING_BOOST, ORB_FINDER, NO_FALL_DAMAGE, HEAL_POOL, FLAG_LOSS_GUARD, WARMUP_REDUCTION, RELIC_SLOTS -> "Not configured yet";
        };
    }

    private static String fmtPct(double pct) {
        if (Math.abs(pct - Math.rint(pct)) < 1.0e-9d) return String.format("%.0f%%", pct);
        return String.format("%.1f%%", pct);
    }

    private static String fmtRate(double rate) {
        if (Math.abs(rate - Math.rint(rate)) < 1.0e-9d) return String.format("%.0f", rate);
        return String.format("%.1f", rate);
    }

    private static String fmtChancePct(double pct) {
        if (pct >= 1.0d) return String.format("%.1f%%", pct);
        if (pct >= 0.1d) return String.format("%.2f%%", pct);
        return String.format("%.3f%%", pct);
    }

    private static String infoValueLine(String label, String value) {
        return "&#D946EFℹ &f" + label + " &7- " + value;
    }

    private static String infoTransitionLine(String label, String current, String next) {
        return "&#D946EFℹ &f" + label + " &7- " + current + " &7➜ " + next;
    }

    private static PlayerState previewState(PlayerState source) {
        PlayerState preview = new PlayerState(source.uuid);
        preview.balance = source.balance;
        preview.currentIncomePerSecond = source.currentIncomePerSecond;
        preview.coreLevel = source.coreLevel;
        preview.prestigeLevel = source.prestigeLevel;
        preview.prestigePoints = source.prestigePoints;
        preview.prestigeIncomePerPrestigeUpgradeLevel = source.prestigeIncomePerPrestigeUpgradeLevel;
        preview.prestigeGlobalCostReductionUpgradeLevel = source.prestigeGlobalCostReductionUpgradeLevel;
        preview.prestigeWarmupReductionUpgradeLevel = source.prestigeWarmupReductionUpgradeLevel;
        preview.prestigeRelicSlotUpgradeLevel = source.prestigeRelicSlotUpgradeLevel;
        preview.prestigeOrbFinderUpgradeLevel = source.prestigeOrbFinderUpgradeLevel;
        preview.prestigeDeathLossGuardUpgradeLevel = source.prestigeDeathLossGuardUpgradeLevel;
        preview.prestigeFlagLossGuardUpgradeLevel = source.prestigeFlagLossGuardUpgradeLevel;
        preview.prestigeNoFallDamageUpgradeLevel = source.prestigeNoFallDamageUpgradeLevel;
        preview.prestigeHealPoolUpgradeLevel = source.prestigeHealPoolUpgradeLevel;
        preview.skillPoints = source.skillPoints;
        preview.skillEarlyStartingIncomePoints = source.skillEarlyStartingIncomePoints;
        preview.skillEarlyFirstNLevelsCostReductionPoints = source.skillEarlyFirstNLevelsCostReductionPoints;
        preview.skillEarlyIncomeBoostPoints = source.skillEarlyIncomeBoostPoints;
        preview.skillScalingReduceCostExponentPoints = source.skillScalingReduceCostExponentPoints;
        preview.skillScalingIncomeMultiplierPoints = source.skillScalingIncomeMultiplierPoints;
        preview.skillPrestigeReduceCostPoints = source.skillPrestigeReduceCostPoints;
        preview.skillPrestigeBonusIncomeAfterPrestigePoints = source.skillPrestigeBonusIncomeAfterPrestigePoints;
        return preview;
    }

    private List<String> withDevPdcLore(Player player, Material material, String plainDisplayName, List<String> lore) {
        if (!manager.upgrades().canSeePdc(player)) {
            return lore;
        }
        List<String> out = new java.util.ArrayList<>(lore);
        out.add("&8PDC: &c" + manager.upgrades().previewUpgradeItemId(material, plainDisplayName));
        return out;
    }

    private enum PrestigeNode {
        INCOME_PER_PRESTIGE,
        DEATH_LOSS_GUARD,
        STARTING_BOOST,
        ORB_FINDER,
        NO_FALL_DAMAGE,
        HEAL_POOL,
        FLAG_LOSS_GUARD,
        WARMUP_REDUCTION,
        RELIC_SLOTS
    }
}
