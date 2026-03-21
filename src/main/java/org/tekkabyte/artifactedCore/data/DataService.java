package org.tekkabyte.artifactedCore.data;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.tekkabyte.artifactedCore.data.PlayerState.*;

import java.io.File;
import java.sql.*;
import java.util.*;
import java.util.Base64;

public final class DataService {
    private final Plugin plugin;
    private final File dbFile;
    private final String jdbcUrl;

    private final Map<UUID, PlayerState> states = new HashMap<>();
    private final Object lock = new Object();
    private BukkitTask autosaveTask;

    public DataService(Plugin plugin) {
        this.plugin = plugin;
        this.dbFile = new File(plugin.getDataFolder(), "players.db");
        this.jdbcUrl = "jdbc:sqlite:" + dbFile.getAbsolutePath();
    }

    public PlayerState get(UUID uuid) {
        synchronized (lock) {
            return states.computeIfAbsent(uuid, PlayerState::new);
        }
    }

    public Collection<PlayerState> all() {
        synchronized (lock) {
            return List.copyOf(states.values());
        }
    }

    public void loadAll() {
        if (!plugin.getDataFolder().exists()) plugin.getDataFolder().mkdirs();
        ensureSchema();

        Map<UUID, PlayerState> loaded = new HashMap<>();
        try (Connection con = openConnection()) {
            try (PreparedStatement ps = con.prepareStatement("SELECT * FROM player_states");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    UUID uuid = UUID.fromString(rs.getString("uuid"));
                    PlayerState st = new PlayerState(uuid);

                    st.balance = rs.getLong("balance");
                    st.coreLevel = Math.max(1, rs.getInt("core_level"));
                    st.prestigeLevel = Math.max(0, rs.getInt("prestige_level"));
                    st.prestigePoints = Math.max(0, rs.getInt("prestige_points"));
                    st.prestigeIncomePerPrestigeUpgradeLevel = Math.max(0, rs.getInt("prestige_income_per_prestige_upgrade_level"));
                    st.prestigeGlobalCostReductionUpgradeLevel = Math.max(0, rs.getInt("prestige_global_cost_reduction_upgrade_level"));
                    st.prestigeWarmupReductionUpgradeLevel = Math.max(0, rs.getInt("prestige_warmup_reduction_upgrade_level"));
                    st.prestigeRelicSlotUpgradeLevel = Math.max(0, rs.getInt("prestige_relic_slot_upgrade_level"));
                    st.prestigeOrbFinderUpgradeLevel = Math.max(0, rs.getInt("prestige_orb_finder_upgrade_level"));
                    st.prestigeDeathLossGuardUpgradeLevel = Math.max(0, rs.getInt("prestige_death_loss_guard_upgrade_level"));
                    st.prestigeFlagLossGuardUpgradeLevel = Math.max(0, rs.getInt("prestige_flag_loss_guard_upgrade_level"));
                    st.prestigeNoFallDamageUpgradeLevel = Math.max(0, rs.getInt("prestige_no_fall_damage_upgrade_level"));
                    st.prestigeHealPoolUpgradeLevel = Math.max(0, rs.getInt("prestige_heal_pool_upgrade_level"));
                    st.skillPoints = Math.max(0, rs.getInt("skill_points"));
                    st.skillEarlyStartingIncomePoints = Math.max(0, rs.getInt("skill_early_starting_income_points"));
                    st.skillEarlyFirstNLevelsCostReductionPoints = Math.max(0, rs.getInt("skill_early_first_n_levels_cost_reduction_points"));
                    st.skillEarlyIncomeBoostPoints = Math.max(0, rs.getInt("skill_early_income_boost_points"));
                    st.skillScalingReduceCostExponentPoints = Math.max(0, rs.getInt("skill_scaling_reduce_cost_exponent_points"));
                    st.skillScalingIncomeMultiplierPoints = Math.max(0, rs.getInt("skill_scaling_income_multiplier_points"));
                    st.skillPrestigeReduceCostPoints = Math.max(0, rs.getInt("skill_prestige_reduce_cost_points"));
                    st.skillPrestigeBonusIncomeAfterPrestigePoints = Math.max(0, rs.getInt("skill_prestige_bonus_income_after_prestige_points"));
                    st.bannerColor = Optional.ofNullable(rs.getString("banner_color")).orElse("WHITE");
                    st.bannerPatterns = Optional.ofNullable(rs.getString("banner_patterns")).orElse("");
                    st.selectedKillEffect = Optional.ofNullable(rs.getString("selected_kill_effect")).orElse("NONE");
                    st.selectedDeathEffect = Optional.ofNullable(rs.getString("selected_death_effect")).orElse("NONE");
                    st.selectedArmorTrim = Optional.ofNullable(rs.getString("selected_armor_trim")).orElse("NONE");
                    st.selectedArmorTrimPattern = Optional.ofNullable(rs.getString("selected_armor_trim_pattern")).orElse("NONE");
                    st.selectedArmorTrimMaterial = Optional.ofNullable(rs.getString("selected_armor_trim_material")).orElse("IRON");
                    st.selectedCoreAuraStyle = Optional.ofNullable(rs.getString("selected_core_aura_style")).orElse("HELIX");
                    st.selectedCoreAuraColor = Optional.ofNullable(rs.getString("selected_core_aura_color")).orElse("WHITE");
                    st.extraEnderChestItems = decodeItemArray(rs.getString("ender_chest_extra"), 9);
                    migrateLegacyTrimSelection(st);

                    String coreWorld = rs.getString("core_world");
                    if (coreWorld != null && !coreWorld.isBlank()) {
                        World w = Bukkit.getWorld(coreWorld);
                        if (w != null) {
                            st.coreLocation = new Location(
                                    w,
                                    rs.getInt("core_x"),
                                    rs.getInt("core_y"),
                                    rs.getInt("core_z")
                            );
                        }
                    }
                    st.coreSupportWorld = rs.getString("core_support_world");
                    st.coreSupportX = rs.getInt("core_support_x");
                    st.coreSupportY = rs.getInt("core_support_y");
                    st.coreSupportZ = rs.getInt("core_support_z");
                    st.coreSupportBlockData = rs.getString("core_support_data");

                    st.swordTier = parseEnum(SwordTier.class, rs.getString("sword_tier"), SwordTier.WOOD);
                    st.axeTier = parseEnum(AxeTier.class, rs.getString("axe_tier"), AxeTier.NONE);
                    st.spearTier = parseEnum(SpearTier.class, rs.getString("spear_tier"), SpearTier.NONE);
                    st.tridentChoice = parseEnum(TridentChoice.class, rs.getString("trident_choice"), TridentChoice.NONE);
                    st.upgradedStoneAxeUnlocked = rs.getInt("upgraded_stone_axe_unlocked") != 0;
                    st.maceUnlocked = rs.getInt("mace_unlocked") != 0;
                    st.quickCrossbowTier = parseEnum(QuickCrossbowTier.class, rs.getString("quick_crossbow_tier"), QuickCrossbowTier.NONE);
                    st.bowPunchTier = parseEnum(BowPunchTier.class, rs.getString("bow_punch_tier"), BowPunchTier.NONE);
                    st.powerCrossbowTier = parseEnum(PowerCrossbowTier.class, rs.getString("power_crossbow_tier"), PowerCrossbowTier.NONE);
                    st.rangedSpecialTier = parseEnum(RangedSpecialTier.class, rs.getString("ranged_special_tier"), RangedSpecialTier.NONE);
                    st.baseCrossbowUnlocked = rs.getInt("base_crossbow_unlocked") != 0
                            || st.quickCrossbowTier != QuickCrossbowTier.NONE
                            || st.bowPunchTier != BowPunchTier.NONE
                            || st.powerCrossbowTier != PowerCrossbowTier.NONE;
                    st.pickTier = parseEnum(PickTier.class, rs.getString("pick_tier"), PickTier.NONE);
                    st.shovelTier = parseEnum(ShovelTier.class, rs.getString("shovel_tier"), ShovelTier.NONE);
                    st.upgradedDiamondPickUnlocked = rs.getInt("upgraded_diamond_pick_unlocked") != 0;
                    st.dynamiteUnlocked = rs.getInt("dynamite_unlocked") != 0;
                    st.toolAxeBranchActive = rs.getInt("tool_axe_branch_active") != 0;
                    st.toolAxeTier = parseEnum(AxeTier.class, rs.getString("tool_axe_tier"), AxeTier.NONE);
                    st.toolUpgradedStoneAxeUnlocked = rs.getInt("tool_upgraded_stone_axe_unlocked") != 0;
                    st.toolMaceUnlocked = rs.getInt("tool_mace_unlocked") != 0;
                    if (st.toolAxeBranchActive
                            && st.toolAxeTier == AxeTier.NONE
                            && !st.toolUpgradedStoneAxeUnlocked
                            && !st.toolMaceUnlocked
                            && st.axeTier != AxeTier.NONE) {
                        st.toolAxeTier = st.axeTier;
                        st.toolUpgradedStoneAxeUnlocked = st.upgradedStoneAxeUnlocked;
                        st.toolMaceUnlocked = st.maceUnlocked;
                        st.axeTier = AxeTier.NONE;
                        st.upgradedStoneAxeUnlocked = false;
                        st.maceUnlocked = false;
                    }
                    st.helmetTier = parseEnum(ArmorTier.class, rs.getString("helmet_tier"), ArmorTier.NONE);
                    st.chestTier = parseEnum(ArmorTier.class, rs.getString("chest_tier"), ArmorTier.NONE);
                    st.legsTier = parseEnum(ArmorTier.class, rs.getString("legs_tier"), ArmorTier.NONE);
                    st.bootsTier = parseEnum(ArmorTier.class, rs.getString("boots_tier"), ArmorTier.NONE);

                    loaded.put(uuid, st);
                }
            }

            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT attacker_uuid, victim_uuid, until_ms FROM raid_cooldowns");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    UUID attacker;
                    UUID victim;
                    try {
                        attacker = UUID.fromString(rs.getString("attacker_uuid"));
                        victim = UUID.fromString(rs.getString("victim_uuid"));
                    } catch (Exception ignored) {
                        continue;
                    }
                    long until = rs.getLong("until_ms");
                    PlayerState st = loaded.computeIfAbsent(attacker, PlayerState::new);
                    if (until > 0L) st.raidCooldownUntil.put(victim, until);
                }
            }
        } catch (Exception e) {
            plugin.getLogger().severe("Failed to load player data from SQL: " + e.getMessage());
        }

        synchronized (lock) {
            states.clear();
            states.putAll(loaded);
        }
        plugin.getLogger().info("Loaded " + loaded.size() + " player states from SQL.");
    }

    public void saveAll() {
        List<PlayerState> snapshot;
        synchronized (lock) {
            snapshot = new ArrayList<>(states.values());
        }

        try (Connection con = openConnection()) {
            con.setAutoCommit(false);
            for (PlayerState st : snapshot) {
                savePlayer(con, st);
                saveCooldowns(con, st);
            }
            con.commit();
        } catch (Exception e) {
            plugin.getLogger().severe("Failed to save player data to SQL: " + e.getMessage());
        }
    }

    public void save(UUID uuid) {
        PlayerState st;
        synchronized (lock) {
            st = states.get(uuid);
        }
        if (st == null) return;

        try (Connection con = openConnection()) {
            con.setAutoCommit(false);
            savePlayer(con, st);
            saveCooldowns(con, st);
            con.commit();
        } catch (Exception e) {
            plugin.getLogger().severe("Failed to save player " + uuid + " to SQL: " + e.getMessage());
        }
    }

    public void resetPlayerCompletely(UUID uuid) {
        if (uuid == null) return;

        synchronized (lock) {
            states.put(uuid, new PlayerState(uuid));
            for (PlayerState st : states.values()) {
                st.raidCooldownUntil.remove(uuid);
            }
        }

        try (Connection con = openConnection()) {
            con.setAutoCommit(false);

            try (PreparedStatement delCooldowns = con.prepareStatement(
                    "DELETE FROM raid_cooldowns WHERE attacker_uuid = ? OR victim_uuid = ?")) {
                String id = uuid.toString();
                delCooldowns.setString(1, id);
                delCooldowns.setString(2, id);
                delCooldowns.executeUpdate();
            }

            try (PreparedStatement delState = con.prepareStatement(
                    "DELETE FROM player_states WHERE uuid = ?")) {
                delState.setString(1, uuid.toString());
                delState.executeUpdate();
            }

            con.commit();
        } catch (Exception e) {
            plugin.getLogger().severe("Failed to reset player " + uuid + " in SQL: " + e.getMessage());
        }
    }

    public void startAutosave() {
        stopAutosave();
        autosaveTask = Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, () -> {
            try {
                saveAll();
            } catch (Exception ignored) {}
        }, 20L * 60L, 20L * 60L);
    }

    public void stopAutosave() {
        if (autosaveTask != null) autosaveTask.cancel();
        autosaveTask = null;
    }

    private Connection openConnection() throws SQLException {
        Connection con = DriverManager.getConnection(jdbcUrl);
        try (Statement st = con.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
        }
        return con;
    }

    private void ensureSchema() {
        try (Connection con = openConnection(); Statement st = con.createStatement()) {
            st.execute("""
                CREATE TABLE IF NOT EXISTS player_states (
                    uuid TEXT PRIMARY KEY,
                    balance INTEGER NOT NULL DEFAULT 0,
                    core_level INTEGER NOT NULL DEFAULT 1,
                    prestige_level INTEGER NOT NULL DEFAULT 0,
                    prestige_points INTEGER NOT NULL DEFAULT 0,
                    prestige_income_per_prestige_upgrade_level INTEGER NOT NULL DEFAULT 0,
                    prestige_global_cost_reduction_upgrade_level INTEGER NOT NULL DEFAULT 0,
                    prestige_warmup_reduction_upgrade_level INTEGER NOT NULL DEFAULT 0,
                    prestige_relic_slot_upgrade_level INTEGER NOT NULL DEFAULT 0,
                    prestige_orb_finder_upgrade_level INTEGER NOT NULL DEFAULT 0,
                    prestige_death_loss_guard_upgrade_level INTEGER NOT NULL DEFAULT 0,
                    prestige_flag_loss_guard_upgrade_level INTEGER NOT NULL DEFAULT 0,
                    prestige_no_fall_damage_upgrade_level INTEGER NOT NULL DEFAULT 0,
                    prestige_heal_pool_upgrade_level INTEGER NOT NULL DEFAULT 0,
                    skill_points INTEGER NOT NULL DEFAULT 0,
                    skill_early_starting_income_points INTEGER NOT NULL DEFAULT 0,
                    skill_early_first_n_levels_cost_reduction_points INTEGER NOT NULL DEFAULT 0,
                    skill_early_income_boost_points INTEGER NOT NULL DEFAULT 0,
                    skill_scaling_reduce_cost_exponent_points INTEGER NOT NULL DEFAULT 0,
                    skill_scaling_income_multiplier_points INTEGER NOT NULL DEFAULT 0,
                    skill_prestige_reduce_cost_points INTEGER NOT NULL DEFAULT 0,
                    skill_prestige_bonus_income_after_prestige_points INTEGER NOT NULL DEFAULT 0,
                    banner_color TEXT NOT NULL DEFAULT 'WHITE',
                    banner_patterns TEXT NOT NULL DEFAULT '',
                    selected_kill_effect TEXT NOT NULL DEFAULT 'NONE',
                    selected_death_effect TEXT NOT NULL DEFAULT 'NONE',
                    selected_armor_trim TEXT NOT NULL DEFAULT 'NONE',
                    selected_armor_trim_pattern TEXT NOT NULL DEFAULT 'NONE',
                    selected_armor_trim_material TEXT NOT NULL DEFAULT 'IRON',
                    selected_core_aura_style TEXT NOT NULL DEFAULT 'HELIX',
                    selected_core_aura_color TEXT NOT NULL DEFAULT 'WHITE',
                    ender_chest_extra TEXT NOT NULL DEFAULT '',
                    core_world TEXT,
                    core_x INTEGER,
                    core_y INTEGER,
                    core_z INTEGER,
                    core_support_world TEXT,
                    core_support_x INTEGER,
                    core_support_y INTEGER,
                    core_support_z INTEGER,
                    core_support_data TEXT,
                    sword_tier TEXT NOT NULL DEFAULT 'WOOD',
                    axe_tier TEXT NOT NULL DEFAULT 'NONE',
                    spear_tier TEXT NOT NULL DEFAULT 'NONE',
                    trident_choice TEXT NOT NULL DEFAULT 'NONE',
                    upgraded_stone_axe_unlocked INTEGER NOT NULL DEFAULT 0,
                    mace_unlocked INTEGER NOT NULL DEFAULT 0,
                    quick_crossbow_tier TEXT NOT NULL DEFAULT 'NONE',
                    bow_punch_tier TEXT NOT NULL DEFAULT 'NONE',
                    power_crossbow_tier TEXT NOT NULL DEFAULT 'NONE',
                    ranged_special_tier TEXT NOT NULL DEFAULT 'NONE',
                    base_crossbow_unlocked INTEGER NOT NULL DEFAULT 0,
                    pick_tier TEXT NOT NULL DEFAULT 'NONE',
                    shovel_tier TEXT NOT NULL DEFAULT 'NONE',
                    upgraded_diamond_pick_unlocked INTEGER NOT NULL DEFAULT 0,
                    dynamite_unlocked INTEGER NOT NULL DEFAULT 0,
                    tool_axe_branch_active INTEGER NOT NULL DEFAULT 0,
                    tool_axe_tier TEXT NOT NULL DEFAULT 'NONE',
                    tool_upgraded_stone_axe_unlocked INTEGER NOT NULL DEFAULT 0,
                    tool_mace_unlocked INTEGER NOT NULL DEFAULT 0,
                    helmet_tier TEXT NOT NULL DEFAULT 'NONE',
                    chest_tier TEXT NOT NULL DEFAULT 'NONE',
                    legs_tier TEXT NOT NULL DEFAULT 'NONE',
                    boots_tier TEXT NOT NULL DEFAULT 'NONE'
                )
                """);
            ensureColumn(st, "player_states", "trident_choice", "TEXT NOT NULL DEFAULT 'NONE'");
            ensureColumn(st, "player_states", "spear_tier", "TEXT NOT NULL DEFAULT 'NONE'");
            ensureColumn(st, "player_states", "prestige_level", "INTEGER NOT NULL DEFAULT 0");
            ensureColumn(st, "player_states", "prestige_points", "INTEGER NOT NULL DEFAULT 0");
            ensureColumn(st, "player_states", "prestige_income_per_prestige_upgrade_level", "INTEGER NOT NULL DEFAULT 0");
            ensureColumn(st, "player_states", "prestige_global_cost_reduction_upgrade_level", "INTEGER NOT NULL DEFAULT 0");
            ensureColumn(st, "player_states", "prestige_warmup_reduction_upgrade_level", "INTEGER NOT NULL DEFAULT 0");
            ensureColumn(st, "player_states", "prestige_relic_slot_upgrade_level", "INTEGER NOT NULL DEFAULT 0");
            ensureColumn(st, "player_states", "prestige_orb_finder_upgrade_level", "INTEGER NOT NULL DEFAULT 0");
            ensureColumn(st, "player_states", "prestige_death_loss_guard_upgrade_level", "INTEGER NOT NULL DEFAULT 0");
            ensureColumn(st, "player_states", "prestige_flag_loss_guard_upgrade_level", "INTEGER NOT NULL DEFAULT 0");
            ensureColumn(st, "player_states", "prestige_no_fall_damage_upgrade_level", "INTEGER NOT NULL DEFAULT 0");
            ensureColumn(st, "player_states", "prestige_heal_pool_upgrade_level", "INTEGER NOT NULL DEFAULT 0");
            ensureColumn(st, "player_states", "skill_points", "INTEGER NOT NULL DEFAULT 0");
            ensureColumn(st, "player_states", "skill_early_starting_income_points", "INTEGER NOT NULL DEFAULT 0");
            ensureColumn(st, "player_states", "skill_early_first_n_levels_cost_reduction_points", "INTEGER NOT NULL DEFAULT 0");
            ensureColumn(st, "player_states", "skill_early_income_boost_points", "INTEGER NOT NULL DEFAULT 0");
            ensureColumn(st, "player_states", "skill_scaling_reduce_cost_exponent_points", "INTEGER NOT NULL DEFAULT 0");
            ensureColumn(st, "player_states", "skill_scaling_income_multiplier_points", "INTEGER NOT NULL DEFAULT 0");
            ensureColumn(st, "player_states", "skill_prestige_reduce_cost_points", "INTEGER NOT NULL DEFAULT 0");
            ensureColumn(st, "player_states", "skill_prestige_bonus_income_after_prestige_points", "INTEGER NOT NULL DEFAULT 0");
            ensureColumn(st, "player_states", "banner_color", "TEXT NOT NULL DEFAULT 'WHITE'");
            ensureColumn(st, "player_states", "banner_patterns", "TEXT NOT NULL DEFAULT ''");
            ensureColumn(st, "player_states", "selected_kill_effect", "TEXT NOT NULL DEFAULT 'NONE'");
            ensureColumn(st, "player_states", "selected_death_effect", "TEXT NOT NULL DEFAULT 'NONE'");
            ensureColumn(st, "player_states", "selected_armor_trim", "TEXT NOT NULL DEFAULT 'NONE'");
            ensureColumn(st, "player_states", "selected_armor_trim_pattern", "TEXT NOT NULL DEFAULT 'NONE'");
            ensureColumn(st, "player_states", "selected_armor_trim_material", "TEXT NOT NULL DEFAULT 'IRON'");
            ensureColumn(st, "player_states", "selected_core_aura_style", "TEXT NOT NULL DEFAULT 'HELIX'");
            ensureColumn(st, "player_states", "selected_core_aura_color", "TEXT NOT NULL DEFAULT 'WHITE'");
            ensureColumn(st, "player_states", "ender_chest_extra", "TEXT NOT NULL DEFAULT ''");
            ensureColumn(st, "player_states", "upgraded_stone_axe_unlocked", "INTEGER NOT NULL DEFAULT 0");
            ensureColumn(st, "player_states", "mace_unlocked", "INTEGER NOT NULL DEFAULT 0");
            ensureColumn(st, "player_states", "ranged_special_tier", "TEXT NOT NULL DEFAULT 'NONE'");
            ensureColumn(st, "player_states", "upgraded_diamond_pick_unlocked", "INTEGER NOT NULL DEFAULT 0");
            ensureColumn(st, "player_states", "dynamite_unlocked", "INTEGER NOT NULL DEFAULT 0");
            ensureColumn(st, "player_states", "tool_axe_branch_active", "INTEGER NOT NULL DEFAULT 0");
            ensureColumn(st, "player_states", "tool_axe_tier", "TEXT NOT NULL DEFAULT 'NONE'");
            ensureColumn(st, "player_states", "tool_upgraded_stone_axe_unlocked", "INTEGER NOT NULL DEFAULT 0");
            ensureColumn(st, "player_states", "tool_mace_unlocked", "INTEGER NOT NULL DEFAULT 0");
            ensureColumn(st, "player_states", "core_support_world", "TEXT");
            ensureColumn(st, "player_states", "core_support_x", "INTEGER");
            ensureColumn(st, "player_states", "core_support_y", "INTEGER");
            ensureColumn(st, "player_states", "core_support_z", "INTEGER");
            ensureColumn(st, "player_states", "core_support_data", "TEXT");
            st.execute("""
                CREATE TABLE IF NOT EXISTS raid_cooldowns (
                    attacker_uuid TEXT NOT NULL,
                    victim_uuid TEXT NOT NULL,
                    until_ms INTEGER NOT NULL,
                    PRIMARY KEY (attacker_uuid, victim_uuid),
                    FOREIGN KEY (attacker_uuid) REFERENCES player_states(uuid) ON DELETE CASCADE
                )
                """);
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to initialize SQL schema: " + e.getMessage());
        }
    }

    private void savePlayer(Connection con, PlayerState st) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("""
            INSERT INTO player_states (
                uuid, balance, core_level, prestige_level, prestige_points,
                prestige_income_per_prestige_upgrade_level, prestige_global_cost_reduction_upgrade_level,
                prestige_warmup_reduction_upgrade_level, prestige_relic_slot_upgrade_level, prestige_orb_finder_upgrade_level,
                prestige_death_loss_guard_upgrade_level, prestige_flag_loss_guard_upgrade_level, prestige_no_fall_damage_upgrade_level, prestige_heal_pool_upgrade_level,
                skill_points, skill_early_starting_income_points, skill_early_first_n_levels_cost_reduction_points, skill_early_income_boost_points,
                skill_scaling_reduce_cost_exponent_points, skill_scaling_income_multiplier_points,
                skill_prestige_reduce_cost_points, skill_prestige_bonus_income_after_prestige_points,
                banner_color, banner_patterns, selected_kill_effect, selected_death_effect, selected_armor_trim,
                selected_armor_trim_pattern, selected_armor_trim_material, selected_core_aura_style, selected_core_aura_color, ender_chest_extra,
                core_world, core_x, core_y, core_z,
                core_support_world, core_support_x, core_support_y, core_support_z, core_support_data,
                sword_tier, axe_tier, spear_tier, trident_choice, upgraded_stone_axe_unlocked, mace_unlocked,
                quick_crossbow_tier, bow_punch_tier, power_crossbow_tier, ranged_special_tier,
                base_crossbow_unlocked, pick_tier, shovel_tier, upgraded_diamond_pick_unlocked, dynamite_unlocked, tool_axe_branch_active,
                tool_axe_tier, tool_upgraded_stone_axe_unlocked, tool_mace_unlocked,
                helmet_tier, chest_tier, legs_tier, boots_tier
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT(uuid) DO UPDATE SET
                balance=excluded.balance,
                core_level=excluded.core_level,
                prestige_level=excluded.prestige_level,
                prestige_points=excluded.prestige_points,
                prestige_income_per_prestige_upgrade_level=excluded.prestige_income_per_prestige_upgrade_level,
                prestige_global_cost_reduction_upgrade_level=excluded.prestige_global_cost_reduction_upgrade_level,
                prestige_warmup_reduction_upgrade_level=excluded.prestige_warmup_reduction_upgrade_level,
                prestige_relic_slot_upgrade_level=excluded.prestige_relic_slot_upgrade_level,
                prestige_orb_finder_upgrade_level=excluded.prestige_orb_finder_upgrade_level,
                prestige_death_loss_guard_upgrade_level=excluded.prestige_death_loss_guard_upgrade_level,
                prestige_flag_loss_guard_upgrade_level=excluded.prestige_flag_loss_guard_upgrade_level,
                prestige_no_fall_damage_upgrade_level=excluded.prestige_no_fall_damage_upgrade_level,
                prestige_heal_pool_upgrade_level=excluded.prestige_heal_pool_upgrade_level,
                skill_points=excluded.skill_points,
                skill_early_starting_income_points=excluded.skill_early_starting_income_points,
                skill_early_first_n_levels_cost_reduction_points=excluded.skill_early_first_n_levels_cost_reduction_points,
                skill_early_income_boost_points=excluded.skill_early_income_boost_points,
                skill_scaling_reduce_cost_exponent_points=excluded.skill_scaling_reduce_cost_exponent_points,
                skill_scaling_income_multiplier_points=excluded.skill_scaling_income_multiplier_points,
                skill_prestige_reduce_cost_points=excluded.skill_prestige_reduce_cost_points,
                skill_prestige_bonus_income_after_prestige_points=excluded.skill_prestige_bonus_income_after_prestige_points,
                banner_color=excluded.banner_color,
                banner_patterns=excluded.banner_patterns,
                selected_kill_effect=excluded.selected_kill_effect,
                selected_death_effect=excluded.selected_death_effect,
                selected_armor_trim=excluded.selected_armor_trim,
                selected_armor_trim_pattern=excluded.selected_armor_trim_pattern,
                selected_armor_trim_material=excluded.selected_armor_trim_material,
                selected_core_aura_style=excluded.selected_core_aura_style,
                selected_core_aura_color=excluded.selected_core_aura_color,
                ender_chest_extra=excluded.ender_chest_extra,
                core_world=excluded.core_world,
                core_x=excluded.core_x,
                core_y=excluded.core_y,
                core_z=excluded.core_z,
                core_support_world=excluded.core_support_world,
                core_support_x=excluded.core_support_x,
                core_support_y=excluded.core_support_y,
                core_support_z=excluded.core_support_z,
                core_support_data=excluded.core_support_data,
                sword_tier=excluded.sword_tier,
                axe_tier=excluded.axe_tier,
                spear_tier=excluded.spear_tier,
                trident_choice=excluded.trident_choice,
                upgraded_stone_axe_unlocked=excluded.upgraded_stone_axe_unlocked,
                mace_unlocked=excluded.mace_unlocked,
                quick_crossbow_tier=excluded.quick_crossbow_tier,
                bow_punch_tier=excluded.bow_punch_tier,
                power_crossbow_tier=excluded.power_crossbow_tier,
                ranged_special_tier=excluded.ranged_special_tier,
                base_crossbow_unlocked=excluded.base_crossbow_unlocked,
                pick_tier=excluded.pick_tier,
                shovel_tier=excluded.shovel_tier,
                upgraded_diamond_pick_unlocked=excluded.upgraded_diamond_pick_unlocked,
                dynamite_unlocked=excluded.dynamite_unlocked,
                tool_axe_branch_active=excluded.tool_axe_branch_active,
                tool_axe_tier=excluded.tool_axe_tier,
                tool_upgraded_stone_axe_unlocked=excluded.tool_upgraded_stone_axe_unlocked,
                tool_mace_unlocked=excluded.tool_mace_unlocked,
                helmet_tier=excluded.helmet_tier,
                chest_tier=excluded.chest_tier,
                legs_tier=excluded.legs_tier,
                boots_tier=excluded.boots_tier
            """)) {
            int i = 1;
            ps.setString(i++, st.uuid.toString());
            ps.setLong(i++, st.balance);
            ps.setInt(i++, Math.max(1, st.coreLevel));
            ps.setInt(i++, Math.max(0, st.prestigeLevel));
            ps.setInt(i++, Math.max(0, st.prestigePoints));
            ps.setInt(i++, Math.max(0, st.prestigeIncomePerPrestigeUpgradeLevel));
            ps.setInt(i++, Math.max(0, st.prestigeGlobalCostReductionUpgradeLevel));
            ps.setInt(i++, Math.max(0, st.prestigeWarmupReductionUpgradeLevel));
            ps.setInt(i++, Math.max(0, st.prestigeRelicSlotUpgradeLevel));
            ps.setInt(i++, Math.max(0, st.prestigeOrbFinderUpgradeLevel));
            ps.setInt(i++, Math.max(0, st.prestigeDeathLossGuardUpgradeLevel));
            ps.setInt(i++, Math.max(0, st.prestigeFlagLossGuardUpgradeLevel));
            ps.setInt(i++, Math.max(0, st.prestigeNoFallDamageUpgradeLevel));
            ps.setInt(i++, Math.max(0, st.prestigeHealPoolUpgradeLevel));
            ps.setInt(i++, Math.max(0, st.skillPoints));
            ps.setInt(i++, Math.max(0, st.skillEarlyStartingIncomePoints));
            ps.setInt(i++, Math.max(0, st.skillEarlyFirstNLevelsCostReductionPoints));
            ps.setInt(i++, Math.max(0, st.skillEarlyIncomeBoostPoints));
            ps.setInt(i++, Math.max(0, st.skillScalingReduceCostExponentPoints));
            ps.setInt(i++, Math.max(0, st.skillScalingIncomeMultiplierPoints));
            ps.setInt(i++, Math.max(0, st.skillPrestigeReduceCostPoints));
            ps.setInt(i++, Math.max(0, st.skillPrestigeBonusIncomeAfterPrestigePoints));
            ps.setString(i++, st.bannerColor == null ? "WHITE" : st.bannerColor);
            ps.setString(i++, st.bannerPatterns == null ? "" : st.bannerPatterns);
            ps.setString(i++, st.selectedKillEffect == null ? "NONE" : st.selectedKillEffect);
            ps.setString(i++, st.selectedDeathEffect == null ? "NONE" : st.selectedDeathEffect);
            ps.setString(i++, st.selectedArmorTrim == null ? "NONE" : st.selectedArmorTrim);
            ps.setString(i++, st.selectedArmorTrimPattern == null ? "NONE" : st.selectedArmorTrimPattern);
            ps.setString(i++, st.selectedArmorTrimMaterial == null ? "IRON" : st.selectedArmorTrimMaterial);
            ps.setString(i++, st.selectedCoreAuraStyle == null ? "HELIX" : st.selectedCoreAuraStyle);
            ps.setString(i++, st.selectedCoreAuraColor == null ? "WHITE" : st.selectedCoreAuraColor);
            ps.setString(i++, encodeItemArray(st.extraEnderChestItems, 9));
            if (st.coreLocation != null && st.coreLocation.getWorld() != null) {
                ps.setString(i++, st.coreLocation.getWorld().getName());
                ps.setInt(i++, st.coreLocation.getBlockX());
                ps.setInt(i++, st.coreLocation.getBlockY());
                ps.setInt(i++, st.coreLocation.getBlockZ());
            } else {
                ps.setNull(i++, Types.VARCHAR);
                ps.setNull(i++, Types.INTEGER);
                ps.setNull(i++, Types.INTEGER);
                ps.setNull(i++, Types.INTEGER);
            }
            if (st.coreSupportWorld != null && !st.coreSupportWorld.isBlank() && st.coreSupportBlockData != null && !st.coreSupportBlockData.isBlank()) {
                ps.setString(i++, st.coreSupportWorld);
                ps.setInt(i++, st.coreSupportX);
                ps.setInt(i++, st.coreSupportY);
                ps.setInt(i++, st.coreSupportZ);
                ps.setString(i++, st.coreSupportBlockData);
            } else {
                ps.setNull(i++, Types.VARCHAR);
                ps.setNull(i++, Types.INTEGER);
                ps.setNull(i++, Types.INTEGER);
                ps.setNull(i++, Types.INTEGER);
                ps.setNull(i++, Types.VARCHAR);
            }
            ps.setString(i++, st.swordTier.name());
            ps.setString(i++, st.axeTier.name());
            ps.setString(i++, st.spearTier.name());
            ps.setString(i++, st.tridentChoice.name());
            ps.setInt(i++, st.upgradedStoneAxeUnlocked ? 1 : 0);
            ps.setInt(i++, st.maceUnlocked ? 1 : 0);
            ps.setString(i++, st.quickCrossbowTier.name());
            ps.setString(i++, st.bowPunchTier.name());
            ps.setString(i++, st.powerCrossbowTier.name());
            ps.setString(i++, st.rangedSpecialTier.name());
            ps.setInt(i++, st.baseCrossbowUnlocked ? 1 : 0);
            ps.setString(i++, st.pickTier.name());
            ps.setString(i++, st.shovelTier.name());
            ps.setInt(i++, st.upgradedDiamondPickUnlocked ? 1 : 0);
            ps.setInt(i++, st.dynamiteUnlocked ? 1 : 0);
            ps.setInt(i++, 0);
            ps.setString(i++, st.toolAxeTier.name());
            ps.setInt(i++, st.toolUpgradedStoneAxeUnlocked ? 1 : 0);
            ps.setInt(i++, st.toolMaceUnlocked ? 1 : 0);
            ps.setString(i++, st.helmetTier.name());
            ps.setString(i++, st.chestTier.name());
            ps.setString(i++, st.legsTier.name());
            ps.setString(i++, st.bootsTier.name());
            if (i != 65) {
                throw new SQLException("savePlayer parameter mismatch: expected 64 values, wrote " + (i - 1));
            }
            ps.executeUpdate();
        }
    }

    private void migrateLegacyTrimSelection(PlayerState st) {
        if (st == null) return;
        if (!"NONE".equalsIgnoreCase(st.selectedArmorTrimPattern) || !"IRON".equalsIgnoreCase(st.selectedArmorTrimMaterial)) {
            return;
        }

        String legacy = st.selectedArmorTrim == null ? "NONE" : st.selectedArmorTrim.trim().toUpperCase(Locale.ROOT);
        switch (legacy) {
            case "SENTRY_IRON" -> {
                st.selectedArmorTrimPattern = "SENTRY";
                st.selectedArmorTrimMaterial = "IRON";
            }
            case "DUNE_GOLD" -> {
                st.selectedArmorTrimPattern = "DUNE";
                st.selectedArmorTrimMaterial = "GOLD";
            }
            case "TIDE_DIAMOND" -> {
                st.selectedArmorTrimPattern = "TIDE";
                st.selectedArmorTrimMaterial = "DIAMOND";
            }
            case "VEX_AMETHYST" -> {
                st.selectedArmorTrimPattern = "VEX";
                st.selectedArmorTrimMaterial = "AMETHYST";
            }
            default -> {
                st.selectedArmorTrimPattern = "NONE";
                st.selectedArmorTrimMaterial = "IRON";
            }
        }
    }

    private void ensureColumn(Statement st, String table, String column, String definition) throws SQLException {
        boolean exists = false;
        try (ResultSet rs = st.executeQuery("PRAGMA table_info(" + table + ")")) {
            while (rs.next()) {
                if (column.equalsIgnoreCase(rs.getString("name"))) {
                    exists = true;
                    break;
                }
            }
        }
        if (!exists) {
            st.execute("ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
        }
    }

    private void saveCooldowns(Connection con, PlayerState st) throws SQLException {
        try (PreparedStatement del = con.prepareStatement("DELETE FROM raid_cooldowns WHERE attacker_uuid = ?")) {
            del.setString(1, st.uuid.toString());
            del.executeUpdate();
        }

        if (st.raidCooldownUntil.isEmpty()) return;

        try (PreparedStatement ins = con.prepareStatement(
                "INSERT INTO raid_cooldowns(attacker_uuid, victim_uuid, until_ms) VALUES (?, ?, ?)")) {
            for (Map.Entry<UUID, Long> e : st.raidCooldownUntil.entrySet()) {
                ins.setString(1, st.uuid.toString());
                ins.setString(2, e.getKey().toString());
                ins.setLong(3, e.getValue());
                ins.addBatch();
            }
            ins.executeBatch();
        }
    }

    private String encodeItemArray(ItemStack[] items, int expectedSize) {
        ItemStack[] normalized = new ItemStack[Math.max(0, expectedSize)];
        if (items != null) {
            System.arraycopy(items, 0, normalized, 0, Math.min(items.length, normalized.length));
        }
        return Base64.getEncoder().encodeToString(ItemStack.serializeItemsAsBytes(normalized));
    }

    private ItemStack[] decodeItemArray(String encoded, int expectedSize) {
        ItemStack[] empty = new ItemStack[Math.max(0, expectedSize)];
        if (encoded == null || encoded.isBlank()) {
            return empty;
        }

        try {
            ItemStack[] decoded = ItemStack.deserializeItemsFromBytes(Base64.getDecoder().decode(encoded));
            ItemStack[] normalized = new ItemStack[Math.max(0, expectedSize)];
            System.arraycopy(decoded, 0, normalized, 0, Math.min(decoded.length, normalized.length));
            return normalized;
        } catch (RuntimeException ex) {
            plugin.getLogger().warning("Failed to decode stored extra ender chest items: " + ex.getMessage());
            return empty;
        }
    }

    private <E extends Enum<E>> E parseEnum(Class<E> enumClass, String value, E fallback) {
        if (value == null || value.isBlank()) return fallback;
        try {
            return Enum.valueOf(enumClass, value);
        } catch (Exception ignored) {
            return fallback;
        }
    }
}
