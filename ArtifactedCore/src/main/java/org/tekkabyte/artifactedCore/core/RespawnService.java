package org.tekkabyte.artifactedCore.core;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.tekkabyte.artifactedCore.data.DataService;
import org.tekkabyte.artifactedCore.data.PlayerState;
import org.tekkabyte.artifactedCore.effects.Effects;
import org.tekkabyte.artifactedCore.flag.FlagItemService;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.UUID;

public final class RespawnService {
    private final Plugin plugin;
    private final DataService data;
    private final FlagItemService flags;
    private final Effects effects;
    private final CoreService cores;

    private static final int LOCK_SECONDS = 10;
    private static final String ARENA_WORLD = "artifacted";
    private static final int RANDOM_SPAWN_RADIUS = 75;
    private static final int RANDOM_SPAWN_MIN_Y = 90;
    private static final int RANDOM_SPAWN_MAX_Y = 125;
    private static final int RANDOM_SPAWN_ATTEMPTS = 24;
    private static final int SAFE_GROUND_SEARCH_RADIUS_Y = 32;
    private static final int MIN_HEAD_LIGHT_LEVEL = 8;
    private static final float GHOST_FLY_SPEED = 0.01f;

    private final Map<UUID, GhostState> ghost = new HashMap<>();
    private final Map<UUID, Location> lastDeathLocations = new HashMap<>();

    public RespawnService(Plugin plugin, DataService data, FlagItemService flags, Effects effects, CoreService cores) {
        this.plugin = plugin;
        this.data = data;
        this.flags = flags;
        this.effects = effects;
        this.cores = cores;
    }

    public boolean isGhost(UUID uuid) {
        GhostState st = ghost.get(uuid);
        if (st == null) return false;

        if (System.currentTimeMillis() >= st.expiresAtMillis) {
            Player p = Bukkit.getPlayer(uuid);
            if (p != null) {
                stopGhost(p);
            } else {
                ghost.remove(uuid);
            }
            return false;
        }
        return true;
    }

    public Location computeRespawnAnchor(UUID uuid, Location vanillaRespawn) {
        Location safeFlag = safeFlagSpawn(uuid);
        if (safeFlag != null) return safeFlag;

        Location death = lastDeathLocations.get(uuid);
        if (death != null && death.getWorld() != null) {
            Location safeDeath = findNearestSafeGround(death, SAFE_GROUND_SEARCH_RADIUS_Y);
            if (safeDeath != null) return safeDeath;
        }

        Location random = randomArtifactedSpawn();
        if (random != null) return random;

        Location safeVanilla = findNearestSafeGround(vanillaRespawn, SAFE_GROUND_SEARCH_RADIUS_Y);
        return safeVanilla == null ? vanillaRespawn : safeVanilla;
    }

    public Location computeGhostAnchor(UUID uuid, Location vanillaRespawn) {
        Location safeFlag = safeFlagSpawn(uuid);
        if (safeFlag != null) return safeFlag;

        Location death = lastDeathLocations.get(uuid);
        if (death != null && death.getWorld() != null) {
            Location safeDeath = findNearestBasicSafeGround(death, SAFE_GROUND_SEARCH_RADIUS_Y);
            if (safeDeath != null) return safeDeath;
            return death.clone();
        }
        return vanillaRespawn;
    }

    public Location computePostGhostRespawn(UUID uuid, Location fallback) {
        Location safeFlag = safeFlagSpawn(uuid);
        if (safeFlag != null) return safeFlag;
        return computeFirstJoinSpawn(fallback);
    }

    public Location computeFirstJoinSpawn(Location fallback) {
        Location random = randomArtifactedSpawn();
        if (random != null) return random;
        return fallback;
    }

    public void rememberDeathLocation(Player p) {
        if (p == null) return;
        lastDeathLocations.put(p.getUniqueId(), p.getLocation().clone());
    }

    private boolean isSafeGroundSpawn(Location feet) {
        World w = feet.getWorld();
        if (w == null) return false;
        int x = feet.getBlockX();
        int y = feet.getBlockY();
        int z = feet.getBlockZ();
        if (y - 1 < w.getMinHeight() || y + 1 >= w.getMaxHeight()) return false;

        Block below = w.getBlockAt(x, y - 1, z);
        if (!below.getType().isSolid() || below.isLiquid()) return false;

        if (!w.getBlockAt(x, y, z).isPassable()) return false;
        if (!w.getBlockAt(x, y + 1, z).isPassable()) return false;

        return hasHeadLevelLightInEveryDirection(w, x, y + 1, z);
    }

    private boolean hasHeadLevelLightInEveryDirection(World world, int headX, int headY, int headZ) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (world.getBlockAt(headX + dx, headY, headZ + dz).getLightLevel() < MIN_HEAD_LIGHT_LEVEL) return false;
            }
        }
        return true;
    }

    private Location findNearestSafeGround(Location origin, int searchRadiusY) {
        if (origin == null || origin.getWorld() == null) return null;
        World w = origin.getWorld();
        int x = origin.getBlockX();
        int z = origin.getBlockZ();
        int minY = w.getMinHeight() + 1;
        int maxY = w.getMaxHeight() - 2;
        int startY = Math.max(minY, Math.min(maxY, origin.getBlockY()));

        Location atStart = new Location(w, x + 0.5D, startY, z + 0.5D);
        if (isSafeGroundSpawn(atStart)) return atStart;

        for (int offset = 1; offset <= searchRadiusY; offset++) {
            int downY = startY - offset;
            if (downY >= minY) {
                Location down = new Location(w, x + 0.5D, downY, z + 0.5D);
                if (isSafeGroundSpawn(down)) return down;
            }

            int upY = startY + offset;
            if (upY <= maxY) {
                Location up = new Location(w, x + 0.5D, upY, z + 0.5D);
                if (isSafeGroundSpawn(up)) return up;
            }
        }
        return null;
    }

    public void startGhost(Player p, Location anchor) {
        UUID uuid = p.getUniqueId();
        stopGhost(p);

        GhostState st = new GhostState();
        st.anchor = anchor.clone();
        st.originalMode = p.getGameMode();
        st.originalFlySpeed = p.getFlySpeed();
        st.expiresAtMillis = System.currentTimeMillis() + (LOCK_SECONDS * 1000L);
        ghost.put(uuid, st);

        p.teleport(anchor);
        p.setGameMode(GameMode.SPECTATOR);
        p.setSpectatorTarget(null);
        p.setFlySpeed(GHOST_FLY_SPEED);

        st.secondsRemaining = LOCK_SECONDS;
        st.countdownTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (!p.isOnline()) { stopGhost(p); return; }
            GhostState gs = ghost.get(uuid);
            if (gs == null) return;
            if (p.getGameMode() != GameMode.SPECTATOR) {
                p.setGameMode(GameMode.SPECTATOR);
            }
            p.setSpectatorTarget(null);
            if (Math.abs(p.getFlySpeed() - GHOST_FLY_SPEED) > 0.0001f) {
                p.setFlySpeed(GHOST_FLY_SPEED);
            }

            if (gs.secondsRemaining <= 0) {
                effects.title(p, "<color:" + countdownHexColor(1) + ">Go</color>", "");
                p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.6f, 1.6f);
                GhostState old = st;
                Location returnLoc = computePostGhostRespawn(uuid, old.anchor);
                stopGhost(p);
                p.teleport(returnLoc);
                return;
            }

            effects.title(p, countdownTitle(gs.secondsRemaining), "");
            p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 0.2f, 1.8f);
            gs.secondsRemaining--;
        }, 0L, 20L);
    }

    private String countdownTitle(int secondsRemaining) {
        return "<color:" + countdownHexColor(secondsRemaining) + ">" + secondsRemaining + "</color>";
    }

    private String countdownHexColor(int secondsRemaining) {
        double progress = (LOCK_SECONDS - secondsRemaining) / (double) Math.max(1, LOCK_SECONDS - 1);
        progress = Math.max(0.0, Math.min(1.0, progress));
        int startR = 0x8B, startG = 0x00, startB = 0x00;
        int endR = 0x22, endG = 0x8B, endB = 0x22;
        int r = (int) Math.round(startR + ((endR - startR) * progress));
        int g = (int) Math.round(startG + ((endG - startG) * progress));
        int b = (int) Math.round(startB + ((endB - startB) * progress));
        return String.format(Locale.ROOT, "#%02X%02X%02X", r, g, b);
    }

    public void stopGhost(Player p) {
        UUID uuid = p.getUniqueId();
        GhostState st = ghost.remove(uuid);
        if (st == null) return;

        if (st.countdownTask != null) st.countdownTask.cancel();
        if (!p.isOnline()) return;

        p.setSpectatorTarget(null);
        p.setGameMode(st.originalMode == null ? GameMode.SURVIVAL : st.originalMode);
        p.setFlySpeed(st.originalFlySpeed);
    }

    public boolean shouldBlockTeleport(PlayerTeleportEvent e) {
        return isGhost(e.getPlayer().getUniqueId()) && e.getCause() == PlayerTeleportEvent.TeleportCause.SPECTATE;
    }

    public void clearAllGhosts() {
        Set<UUID> ids = new HashSet<>(ghost.keySet());
        for (UUID id : ids) {
            Player p = Bukkit.getPlayer(id);
            if (p != null && p.isOnline()) {
                stopGhost(p);
                continue;
            }
            ghost.remove(id);
        }
    }

    public void syncGhostVisibilityFor(Player viewer) {
        if (viewer == null) return;
    }

    private Location randomArtifactedSpawn() {
        World world = Bukkit.getWorld(ARENA_WORLD);
        if (world == null) return null;

        ThreadLocalRandom rng = ThreadLocalRandom.current();
        for (int i = 0; i < RANDOM_SPAWN_ATTEMPTS; i++) {
            double angle = rng.nextDouble(0.0, Math.PI * 2.0);
            double distance = Math.sqrt(rng.nextDouble()) * RANDOM_SPAWN_RADIUS;
            double x = Math.cos(angle) * distance;
            double z = Math.sin(angle) * distance;
            int y = rng.nextInt(RANDOM_SPAWN_MIN_Y, RANDOM_SPAWN_MAX_Y + 1);
            Location seeded = new Location(world, x + 0.5D, y, z + 0.5D);
            Location safe = findNearestSafeGround(seeded, RANDOM_SPAWN_MAX_Y - RANDOM_SPAWN_MIN_Y);
            if (safe != null && safe.getY() >= RANDOM_SPAWN_MIN_Y && safe.getY() <= RANDOM_SPAWN_MAX_Y) return safe;
        }

        Location fallback = new Location(world, 51.0D, 94.5D, -3.0D);
        Location safeFallback = findNearestSafeGround(fallback, RANDOM_SPAWN_MAX_Y - RANDOM_SPAWN_MIN_Y);
        if (safeFallback != null && safeFallback.getY() >= RANDOM_SPAWN_MIN_Y && safeFallback.getY() <= RANDOM_SPAWN_MAX_Y) {
            return safeFallback;
        }
        return fallback;
    }

    private Location safeFlagSpawn(UUID uuid) {
        PlayerState st = data.get(uuid);
        if (st.coreLocation == null) return null;
        if (st.coreLocation.getWorld() == null || !cores.isCoreBlock(st.coreLocation.getBlock())) {
            cores.clearCore(uuid);
            return null;
        }

        UUID owner = cores.getOwner(st.coreLocation.getBlock());
        if (owner == null || !owner.equals(uuid)) {
            cores.clearCore(uuid);
            return null;
        }

        Location atFlag = st.coreLocation.clone().add(0.5, 0, 0.5);
        Location direct = findNearestBasicSafeGround(atFlag, SAFE_GROUND_SEARCH_RADIUS_Y);
        if (direct != null) return direct;

        World world = atFlag.getWorld();
        if (world == null) return null;
        int baseX = atFlag.getBlockX();
        int baseZ = atFlag.getBlockZ();
        for (int radius = 1; radius <= 2; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.abs(dx) != radius && Math.abs(dz) != radius) continue;
                    Location nearby = new Location(world, baseX + dx + 0.5D, atFlag.getY(), baseZ + dz + 0.5D);
                    Location safeNearby = findNearestBasicSafeGround(nearby, SAFE_GROUND_SEARCH_RADIUS_Y);
                    if (safeNearby != null) return safeNearby;
                }
            }
        }
        return null;
    }

    private boolean isBasicSafeGroundSpawn(Location feet) {
        World w = feet.getWorld();
        if (w == null) return false;
        int x = feet.getBlockX();
        int y = feet.getBlockY();
        int z = feet.getBlockZ();
        if (y - 1 < w.getMinHeight() || y + 1 >= w.getMaxHeight()) return false;

        Block below = w.getBlockAt(x, y - 1, z);
        if (!below.getType().isSolid() || below.isLiquid()) return false;
        return w.getBlockAt(x, y, z).isPassable() && w.getBlockAt(x, y + 1, z).isPassable();
    }

    private Location findNearestBasicSafeGround(Location origin, int searchRadiusY) {
        if (origin == null || origin.getWorld() == null) return null;
        World w = origin.getWorld();
        int x = origin.getBlockX();
        int z = origin.getBlockZ();
        int minY = w.getMinHeight() + 1;
        int maxY = w.getMaxHeight() - 2;
        int startY = Math.max(minY, Math.min(maxY, origin.getBlockY()));

        Location atStart = new Location(w, x + 0.5D, startY, z + 0.5D);
        if (isBasicSafeGroundSpawn(atStart)) return atStart;

        for (int offset = 1; offset <= searchRadiusY; offset++) {
            int downY = startY - offset;
            if (downY >= minY) {
                Location down = new Location(w, x + 0.5D, downY, z + 0.5D);
                if (isBasicSafeGroundSpawn(down)) return down;
            }
            int upY = startY + offset;
            if (upY <= maxY) {
                Location up = new Location(w, x + 0.5D, upY, z + 0.5D);
                if (isBasicSafeGroundSpawn(up)) return up;
            }
        }
        return null;
    }

    private static final class GhostState {
        Location anchor;
        GameMode originalMode;
        float originalFlySpeed;
        long expiresAtMillis;

        int secondsRemaining;

        BukkitTask countdownTask;
    }
}
