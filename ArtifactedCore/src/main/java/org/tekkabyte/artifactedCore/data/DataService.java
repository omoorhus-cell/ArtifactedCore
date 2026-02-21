package org.tekkabyte.artifactedCore.data;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.tekkabyte.artifactedCore.data.PlayerState.*;

import java.io.File;
import java.sql.*;
import java.util.*;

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
                    st.bannerColor = Optional.ofNullable(rs.getString("banner_color")).orElse("CYAN");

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
                    st.tridentChoice = parseEnum(TridentChoice.class, rs.getString("trident_choice"), TridentChoice.NONE);
                    st.upgradedStoneAxeUnlocked = rs.getInt("upgraded_stone_axe_unlocked") != 0;
                    st.maceUnlocked = rs.getInt("mace_unlocked") != 0;
                    st.quickCrossbowTier = parseEnum(QuickCrossbowTier.class, rs.getString("quick_crossbow_tier"), QuickCrossbowTier.NONE);
                    st.bowPunchTier = parseEnum(BowPunchTier.class, rs.getString("bow_punch_tier"), BowPunchTier.NONE);
                    st.powerCrossbowTier = parseEnum(PowerCrossbowTier.class, rs.getString("power_crossbow_tier"), PowerCrossbowTier.NONE);
                    st.baseCrossbowUnlocked = rs.getInt("base_crossbow_unlocked") != 0
                            || st.quickCrossbowTier != QuickCrossbowTier.NONE
                            || st.bowPunchTier != BowPunchTier.NONE
                            || st.powerCrossbowTier != PowerCrossbowTier.NONE;
                    st.pickTier = parseEnum(PickTier.class, rs.getString("pick_tier"), PickTier.NONE);
                    st.shovelTier = parseEnum(ShovelTier.class, rs.getString("shovel_tier"), ShovelTier.NONE);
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
                    banner_color TEXT NOT NULL DEFAULT 'CYAN',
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
                    trident_choice TEXT NOT NULL DEFAULT 'NONE',
                    upgraded_stone_axe_unlocked INTEGER NOT NULL DEFAULT 0,
                    mace_unlocked INTEGER NOT NULL DEFAULT 0,
                    quick_crossbow_tier TEXT NOT NULL DEFAULT 'NONE',
                    bow_punch_tier TEXT NOT NULL DEFAULT 'NONE',
                    power_crossbow_tier TEXT NOT NULL DEFAULT 'NONE',
                    base_crossbow_unlocked INTEGER NOT NULL DEFAULT 0,
                    pick_tier TEXT NOT NULL DEFAULT 'NONE',
                    shovel_tier TEXT NOT NULL DEFAULT 'NONE',
                    helmet_tier TEXT NOT NULL DEFAULT 'NONE',
                    chest_tier TEXT NOT NULL DEFAULT 'NONE',
                    legs_tier TEXT NOT NULL DEFAULT 'NONE',
                    boots_tier TEXT NOT NULL DEFAULT 'NONE'
                )
                """);
            ensureColumn(st, "player_states", "trident_choice", "TEXT NOT NULL DEFAULT 'NONE'");
            ensureColumn(st, "player_states", "upgraded_stone_axe_unlocked", "INTEGER NOT NULL DEFAULT 0");
            ensureColumn(st, "player_states", "mace_unlocked", "INTEGER NOT NULL DEFAULT 0");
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
                uuid, balance, core_level, banner_color,
                core_world, core_x, core_y, core_z,
                core_support_world, core_support_x, core_support_y, core_support_z, core_support_data,
                sword_tier, axe_tier, trident_choice, upgraded_stone_axe_unlocked, mace_unlocked,
                quick_crossbow_tier, bow_punch_tier, power_crossbow_tier,
                base_crossbow_unlocked, pick_tier, shovel_tier,
                helmet_tier, chest_tier, legs_tier, boots_tier
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT(uuid) DO UPDATE SET
                balance=excluded.balance,
                core_level=excluded.core_level,
                banner_color=excluded.banner_color,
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
                trident_choice=excluded.trident_choice,
                upgraded_stone_axe_unlocked=excluded.upgraded_stone_axe_unlocked,
                mace_unlocked=excluded.mace_unlocked,
                quick_crossbow_tier=excluded.quick_crossbow_tier,
                bow_punch_tier=excluded.bow_punch_tier,
                power_crossbow_tier=excluded.power_crossbow_tier,
                base_crossbow_unlocked=excluded.base_crossbow_unlocked,
                pick_tier=excluded.pick_tier,
                shovel_tier=excluded.shovel_tier,
                helmet_tier=excluded.helmet_tier,
                chest_tier=excluded.chest_tier,
                legs_tier=excluded.legs_tier,
                boots_tier=excluded.boots_tier
            """)) {
            int i = 1;
            ps.setString(i++, st.uuid.toString());
            ps.setLong(i++, st.balance);
            ps.setInt(i++, Math.max(1, st.coreLevel));
            ps.setString(i++, st.bannerColor == null ? "CYAN" : st.bannerColor);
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
            ps.setString(i++, st.tridentChoice.name());
            ps.setInt(i++, st.upgradedStoneAxeUnlocked ? 1 : 0);
            ps.setInt(i++, st.maceUnlocked ? 1 : 0);
            ps.setString(i++, st.quickCrossbowTier.name());
            ps.setString(i++, st.bowPunchTier.name());
            ps.setString(i++, st.powerCrossbowTier.name());
            ps.setInt(i++, st.baseCrossbowUnlocked ? 1 : 0);
            ps.setString(i++, st.pickTier.name());
            ps.setString(i++, st.shovelTier.name());
            ps.setString(i++, st.helmetTier.name());
            ps.setString(i++, st.chestTier.name());
            ps.setString(i++, st.legsTier.name());
            ps.setString(i++, st.bootsTier.name());
            ps.executeUpdate();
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

    private <E extends Enum<E>> E parseEnum(Class<E> enumClass, String value, E fallback) {
        if (value == null || value.isBlank()) return fallback;
        try {
            return Enum.valueOf(enumClass, value);
        } catch (Exception ignored) {
            return fallback;
        }
    }
}
