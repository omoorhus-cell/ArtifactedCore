package org.tekkabyte.artifactedCore.core;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class PlacedBlockService {
    private static final long DECAY_AFTER_MS = 10L * 60L * 1000L;
    private static final long SHOCK_STONE_LIFETIME_MS = 3L * 60L * 1000L;
    private static final long DECAY_CHECK_PERIOD_TICKS = 20L;
    private static final long SHOCK_STONE_TICK_PERIOD_TICKS = 1L;
    private static final double MAX_CORE_DISTANCE_BLOCKS = 30.0d;
    private static final double MAX_CORE_DISTANCE_SQUARED = MAX_CORE_DISTANCE_BLOCKS * MAX_CORE_DISTANCE_BLOCKS;
    private static final double SHOCK_STONE_RADIUS_BLOCKS = 1.5d;
    private static final double SHOCK_STONE_RADIUS_SQUARED = SHOCK_STONE_RADIUS_BLOCKS * SHOCK_STONE_RADIUS_BLOCKS;
    private static final double SHOCK_STONE_DAMAGE = 0.1d;
    private static final Vector SHOCK_STONE_VELOCITY_MULTIPLIER = new Vector(0.1d, 0.1d, 0.1d);
    private static final float DISPLAY_SCALE = 1.0005f;
    private static final float DISPLAY_OFFSET = -(DISPLAY_SCALE - 1.0f) / 2.0f;

    private final Plugin plugin;
    private final Map<BlockKey, TrackedBlock> placed = new HashMap<>();
    private final NamespacedKey displayMarkerKey;
    private BukkitTask decayTask;
    private BukkitTask shockStoneTask;

    public enum TrackedBlockKind {
        STANDARD,
        SHOCK_STONE,
        SOUL_CAMPFIRE
    }

    public PlacedBlockService(Plugin plugin) {
        this.plugin = plugin;
        this.displayMarkerKey = plugin == null ? null : new NamespacedKey(plugin, "tracked_block_display");
    }

    public void start(CoreService cores) {
        stop();
        if (plugin == null) return;
        restoreTrackedDisplays();
        decayTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> decayExpiredBlocks(cores), DECAY_CHECK_PERIOD_TICKS, DECAY_CHECK_PERIOD_TICKS);
        shockStoneTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickShockStones, SHOCK_STONE_TICK_PERIOD_TICKS, SHOCK_STONE_TICK_PERIOD_TICKS);
    }

    public void stop() {
        if (decayTask != null) decayTask.cancel();
        decayTask = null;
        if (shockStoneTask != null) shockStoneTask.cancel();
        shockStoneTask = null;
    }

    public void recordPlaced(Block block, UUID owner, CoreService cores) {
        recordPlaced(block, owner, cores, null, TrackedBlockKind.STANDARD);
    }

    public void recordPlaced(Block block, UUID owner, CoreService cores, Material visualMaterial) {
        recordPlaced(block, owner, cores, visualMaterial, TrackedBlockKind.STANDARD);
    }

    public void recordShockStone(Block block, UUID owner, CoreService cores) {
        recordPlaced(block, owner, cores, null, TrackedBlockKind.SHOCK_STONE);
    }

    public void recordSoulCampfire(Block block, UUID owner, CoreService cores) {
        recordPlaced(block, owner, cores, null, TrackedBlockKind.SOUL_CAMPFIRE);
    }

    public void recordPlaced(Block block, UUID owner, CoreService cores, Material visualMaterial, TrackedBlockKind kind) {
        if (block == null || block.getWorld() == null) return;
        BlockKey placedKey = BlockKey.of(block.getLocation());
        TrackedBlock tracked = new TrackedBlock(placedKey, owner, System.currentTimeMillis(), 0L, visualMaterial, null, kind == null ? TrackedBlockKind.STANDARD : kind);
        tracked = syncVisual(block, tracked);
        placed.put(placedKey, tracked);
        persistNow();
    }

    public int countPlacedByOwnerAndKind(UUID owner, TrackedBlockKind kind) {
        if (owner == null || kind == null) return 0;
        int count = 0;
        for (TrackedBlock tracked : placed.values()) {
            if (owner.equals(tracked.owner()) && tracked.kind() == kind) {
                count++;
            }
        }
        return count;
    }

    public int countPlacedByOwnerAndMaterial(UUID owner, Material material) {
        if (owner == null || material == null) return 0;
        int count = 0;
        for (TrackedBlock tracked : placed.values()) {
            if (!owner.equals(tracked.owner())) {
                continue;
            }
            World world = Bukkit.getWorld(tracked.key().worldName);
            if (world == null) {
                continue;
            }
            Block block = world.getBlockAt(tracked.key().x, tracked.key().y, tracked.key().z);
            Material effectiveType = tracked.visualMaterial() == null ? block.getType() : tracked.visualMaterial();
            if (effectiveType == material) {
                count++;
            }
        }
        return count;
    }

    public boolean isPlayerPlaced(Block block) {
        if (block == null || block.getWorld() == null) return false;
        return placed.containsKey(BlockKey.of(block.getLocation()));
    }

    public UUID ownerOf(Block block) {
        if (block == null || block.getWorld() == null) return null;
        TrackedBlock tracked = placed.get(BlockKey.of(block.getLocation()));
        return tracked == null ? null : tracked.owner();
    }

    public boolean isTrackedKind(Block block, TrackedBlockKind kind) {
        if (block == null || block.getWorld() == null || kind == null) return false;
        TrackedBlock tracked = placed.get(BlockKey.of(block.getLocation()));
        return tracked != null && tracked.kind() == kind;
    }

    public Block findFirstPlacedByOwnerAndKind(UUID owner, TrackedBlockKind kind) {
        if (owner == null || kind == null) return null;
        for (TrackedBlock tracked : placed.values()) {
            if (!owner.equals(tracked.owner()) || tracked.kind() != kind) {
                continue;
            }
            World world = Bukkit.getWorld(tracked.key().worldName);
            if (world == null) {
                continue;
            }
            Block block = world.getBlockAt(tracked.key().x, tracked.key().y, tracked.key().z);
            if (block.getType().isAir()) {
                continue;
            }
            return block;
        }
        return null;
    }

    public Material visualMaterialOf(Block block) {
        if (block == null || block.getWorld() == null) return null;
        TrackedBlock tracked = placed.get(BlockKey.of(block.getLocation()));
        return tracked == null ? null : tracked.visualMaterial();
    }

    public void clearVisual(Block block) {
        if (block == null || block.getWorld() == null) return;
        BlockKey key = BlockKey.of(block.getLocation());
        TrackedBlock tracked = placed.get(key);
        if (tracked == null || tracked.visualMaterial() == null) return;
        removeTrackedDisplay(tracked);
        placed.put(key, tracked.withVisual(null, null));
        persistNow();
    }

    public void untrack(Block block, CoreService cores) {
        if (block == null || block.getWorld() == null) return;
        untrackByKey(BlockKey.of(block.getLocation()), cores);
        persistNow();
    }

    public int clearAllPlacedExceptFlags(CoreService cores) {
        int removed = 0;
        Iterator<Map.Entry<BlockKey, TrackedBlock>> iterator = placed.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<BlockKey, TrackedBlock> entry = iterator.next();
            TrackedBlock tracked = entry.getValue();
            BlockKey key = tracked.key();
            World world = Bukkit.getWorld(key.worldName);
            if (world == null) continue;
            Block block = world.getBlockAt(key.x, key.y, key.z);
            if (cores.isCoreBlock(block)) {
                continue;
            }
            removeTrackedDisplay(tracked);
            if (!block.getType().isAir()) {
                clearDecayAnimation(block, tracked);
                clearBlockWithNeighborUpdates(block);
                removed++;
            }
            iterator.remove();
        }
        persistNow();
        return removed;
    }

    public void loadState(File file) {
        placed.clear();

        if (file == null || !file.exists()) return;

        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);

        List<Map<?, ?>> serialized = cfg.getMapList("placed");
        if (!serialized.isEmpty()) {
            for (Map<?, ?> raw : serialized) {
                TrackedBlock tracked = parseTrackedBlock(raw);
                if (tracked != null) placed.put(tracked.key(), tracked);
            }
            return;
        }

        for (String raw : cfg.getStringList("placed")) {
            BlockKey key = parseKey(raw);
            if (key != null) placed.put(key, new TrackedBlock(key, null, 0L, 0L, null, null, TrackedBlockKind.STANDARD));
        }
    }

    public void saveState(File file) throws IOException {
        if (file == null) return;
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }

        YamlConfiguration cfg = new YamlConfiguration();

        List<Map<String, Object>> placedList = new ArrayList<>(placed.size());
        for (TrackedBlock tracked : placed.values()) {
            placedList.add(tracked.serialize());
        }
        cfg.set("placed", placedList);

        cfg.save(file);
    }

    private void persistNow() {
        if (plugin == null) return;
        try {
            saveState(new File(plugin.getDataFolder(), "placed-blocks.yml"));
        } catch (Exception ex) {
            plugin.getLogger().warning("Failed to save placed block state: " + ex.getMessage());
        }
    }

    private void untrackByKey(BlockKey placedKey, CoreService cores) {
        TrackedBlock tracked = placed.remove(placedKey);
        removeTrackedDisplay(tracked);
        clearDecayAnimation(placedKey, tracked);
    }

    private void restoreTrackedDisplays() {
        boolean changed = false;
        for (Map.Entry<BlockKey, TrackedBlock> entry : placed.entrySet()) {
            TrackedBlock tracked = entry.getValue();
            World world = Bukkit.getWorld(tracked.key().worldName);
            if (world == null) {
                continue;
            }
            Block block = world.getBlockAt(tracked.key().x, tracked.key().y, tracked.key().z);
            if (tracked.kind() == TrackedBlockKind.STANDARD && isLegacyShockStoneMaterial(block, tracked)) {
                tracked = tracked.withKind(TrackedBlockKind.SHOCK_STONE);
                entry.setValue(tracked);
                changed = true;
            }
            if (tracked.visualMaterial() == null) {
                continue;
            }
            if (block.getType().isAir()) {
                removeTrackedDisplay(tracked);
                entry.setValue(tracked.withVisual(null, null));
                changed = true;
                continue;
            }
            TrackedBlock synced = syncVisual(block, tracked);
            if (!synced.equals(tracked)) {
                entry.setValue(synced);
                changed = true;
            }
        }
        if (changed) persistNow();
    }

    private void tickShockStones() {
        if (placed.isEmpty()) {
            return;
        }

        for (TrackedBlock tracked : placed.values()) {
            if (tracked.kind() != TrackedBlockKind.SHOCK_STONE) {
                continue;
            }

            World world = Bukkit.getWorld(tracked.key().worldName);
            if (world == null) {
                continue;
            }

            Block block = world.getBlockAt(tracked.key().x, tracked.key().y, tracked.key().z);
            if (block.getType().isAir()) {
                continue;
            }

            Location damageLocation = block.getLocation().add(0.5d, 0.5d, 0.5d);
            DamageSource damageSource = DamageSource.builder(DamageType.MOB_ATTACK)
                    .withDamageLocation(damageLocation)
                    .build();

            for (Player player : world.getPlayers()) {
                if (!player.isValid() || player.isDead()) {
                    continue;
                }
                if (player.getLocation().distanceSquared(damageLocation) > SHOCK_STONE_RADIUS_SQUARED) {
                    continue;
                }
                player.damage(SHOCK_STONE_DAMAGE, damageSource);
                player.setNoDamageTicks(0);
                player.setVelocity(player.getVelocity().multiply(SHOCK_STONE_VELOCITY_MULTIPLIER));
            }
        }
    }

    private void decayExpiredBlocks(CoreService cores) {
        if (cores == null || placed.isEmpty()) return;

        long now = System.currentTimeMillis();
        boolean changed = false;
        Iterator<Map.Entry<BlockKey, TrackedBlock>> iterator = placed.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<BlockKey, TrackedBlock> entry = iterator.next();
            TrackedBlock tracked = entry.getValue();
            BlockKey key = entry.getKey();

            World world = Bukkit.getWorld(key.worldName);
            if (world == null) {
                iterator.remove();
                changed = true;
                continue;
            }

            Block block = world.getBlockAt(key.x, key.y, key.z);
            if (cores.isCoreBlock(block)) {
                if (tracked.isDecaying()) {
                    clearDecayAnimation(block, tracked);
                    entry.setValue(tracked.withDecayStartedAtMs(0L));
                    changed = true;
                }
                continue;
            }
            if (block.getType().isAir()) {
                removeTrackedDisplay(tracked);
                clearDecayAnimation(block, tracked);
                iterator.remove();
                changed = true;
                continue;
            }

            if (isShockStone(block, tracked)) {
                if (tracked.isDecaying()) {
                    clearDecayAnimation(block, tracked);
                    entry.setValue(tracked.withDecayStartedAtMs(0L));
                    tracked = entry.getValue();
                    changed = true;
                }
                long lifetime = tracked.placedAtMs() <= 0L ? 0L : now - tracked.placedAtMs();
                if (tracked.placedAtMs() > 0L && lifetime >= SHOCK_STONE_LIFETIME_MS) {
                    removeTrackedDisplay(tracked);
                    clearBlockWithNeighborUpdates(block);
                    iterator.remove();
                    changed = true;
                }
                continue;
            }

            if (tracked.kind() == TrackedBlockKind.SOUL_CAMPFIRE) {
                if (tracked.isDecaying()) {
                    clearDecayAnimation(block, tracked);
                    entry.setValue(tracked.withDecayStartedAtMs(0L));
                    changed = true;
                }
                continue;
            }

            if (!shouldDecay(tracked, block, cores)) {
                if (tracked.isDecaying()) {
                    clearDecayAnimation(block, tracked);
                    entry.setValue(tracked.withDecayStartedAtMs(0L));
                    changed = true;
                }
                continue;
            }

            if (!tracked.isDecaying()) {
                tracked = tracked.withDecayStartedAtMs(now);
                entry.setValue(tracked);
                changed = true;
            }

            long elapsed = Math.max(0L, now - tracked.decayStartedAtMs());
            float progress = Math.min(1.0f, elapsed / (float) DECAY_AFTER_MS);
            sendDecayAnimation(block, tracked, progress);

            if (elapsed < DECAY_AFTER_MS) {
                continue;
            }

            clearDecayAnimation(block, tracked);
            removeTrackedDisplay(tracked);
            clearBlockWithNeighborUpdates(block);
            iterator.remove();
            changed = true;
        }

        if (changed) persistNow();
    }

    private boolean shouldDecay(TrackedBlock tracked, Block block, CoreService cores) {
        if (tracked.owner() == null) {
            return false;
        }

        if (!cores.playerHasCorePlaced(tracked.owner())) {
            return true;
        }

        Location coreLocation = cores.getCoreLocation(tracked.owner());
        if (coreLocation == null || coreLocation.getWorld() == null) {
            return true;
        }

        Location blockLocation = block.getLocation();
        if (!coreLocation.getWorld().equals(blockLocation.getWorld())) {
            return true;
        }

        return blockLocation.distanceSquared(coreLocation) > MAX_CORE_DISTANCE_SQUARED;
    }

    private boolean isShockStone(Block block, TrackedBlock tracked) {
        return tracked != null && tracked.kind() == TrackedBlockKind.SHOCK_STONE;
    }

    private boolean isLegacyShockStoneMaterial(Block block, TrackedBlock tracked) {
        Material effectiveType = tracked != null && tracked.visualMaterial() != null
                ? tracked.visualMaterial()
                : block.getType();
        return effectiveType == Material.YELLOW_GLAZED_TERRACOTTA;
    }

    private void sendDecayAnimation(Block block, TrackedBlock tracked, float progress) {
        if (block == null || block.getWorld() == null || tracked == null) return;
        Location location = block.getLocation();
        int sourceId = tracked.damageSourceId();
        for (var player : block.getWorld().getPlayers()) {
            player.sendBlockDamage(location, progress, sourceId);
        }
    }

    private void clearDecayAnimation(Block block, TrackedBlock tracked) {
        if (tracked == null) return;
        sendDecayAnimation(block, tracked, 0.0f);
    }

    private void clearDecayAnimation(BlockKey key, TrackedBlock tracked) {
        if (key == null || tracked == null) return;
        World world = Bukkit.getWorld(key.worldName);
        if (world == null) return;
        clearDecayAnimation(world.getBlockAt(key.x, key.y, key.z), tracked);
    }

    private void clearBlockWithNeighborUpdates(Block block) {
        if (block == null || block.getType().isAir()) {
            return;
        }
        block.setType(Material.AIR, true);
    }

    private TrackedBlock syncVisual(Block block, TrackedBlock tracked) {
        if (tracked == null || tracked.visualMaterial() == null || block == null || block.getWorld() == null) {
            return tracked;
        }

        Entity entity = tracked.displayEntityUuid() == null ? null : Bukkit.getEntity(tracked.displayEntityUuid());
        if (entity instanceof BlockDisplay display && entity.isValid()) {
            if (display.getBlock().getMaterial() != tracked.visualMaterial()) {
                display.setBlock(Bukkit.createBlockData(tracked.visualMaterial()));
            }
            display.setTransformation(reinforcedDisplayTransform());
            return tracked;
        }

        removeTrackedDisplay(tracked);
        BlockDisplay display = block.getWorld().spawn(block.getLocation(), BlockDisplay.class, spawned -> {
            spawned.setBlock(Bukkit.createBlockData(tracked.visualMaterial()));
            spawned.setPersistent(true);
            spawned.setInvulnerable(true);
            spawned.setGravity(false);
            spawned.setSilent(true);
            spawned.setTeleportDuration(0);
            spawned.setInterpolationDuration(0);
            spawned.setViewRange(0.8f);
            spawned.setShadowRadius(0.0f);
            spawned.setShadowStrength(0.0f);
            spawned.setTransformation(reinforcedDisplayTransform());
            if (displayMarkerKey != null) {
                spawned.getPersistentDataContainer().set(displayMarkerKey, PersistentDataType.STRING, tracked.key().serialize());
            }
        });
        return tracked.withVisual(tracked.visualMaterial(), display.getUniqueId());
    }

    private Transformation reinforcedDisplayTransform() {
        return new Transformation(
                new Vector3f(DISPLAY_OFFSET, DISPLAY_OFFSET, DISPLAY_OFFSET),
                new AxisAngle4f(),
                new Vector3f(DISPLAY_SCALE, DISPLAY_SCALE, DISPLAY_SCALE),
                new AxisAngle4f()
        );
    }

    private void removeTrackedDisplay(TrackedBlock tracked) {
        if (tracked == null || tracked.displayEntityUuid() == null) {
            return;
        }
        Entity entity = Bukkit.getEntity(tracked.displayEntityUuid());
        if (entity != null && entity.isValid()) {
            entity.remove();
        }
    }

    private record TrackedBlock(BlockKey key, UUID owner, long placedAtMs, long decayStartedAtMs, Material visualMaterial, UUID displayEntityUuid, TrackedBlockKind kind) {
        boolean isDecaying() {
            return decayStartedAtMs > 0L;
        }

        TrackedBlock withDecayStartedAtMs(long decayStartedAtMs) {
            return new TrackedBlock(key, owner, placedAtMs, decayStartedAtMs, visualMaterial, displayEntityUuid, kind);
        }

        TrackedBlock withVisual(Material visualMaterial, UUID displayEntityUuid) {
            return new TrackedBlock(key, owner, placedAtMs, decayStartedAtMs, visualMaterial, displayEntityUuid, kind);
        }

        TrackedBlock withKind(TrackedBlockKind kind) {
            return new TrackedBlock(key, owner, placedAtMs, decayStartedAtMs, visualMaterial, displayEntityUuid, kind == null ? TrackedBlockKind.STANDARD : kind);
        }

        int damageSourceId() {
            return key.hashCode();
        }

        Map<String, Object> serialize() {
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("world", key.worldName);
            out.put("x", key.x);
            out.put("y", key.y);
            out.put("z", key.z);
            if (owner != null) out.put("owner", owner.toString());
            if (placedAtMs > 0L) out.put("placedAtMs", placedAtMs);
            if (decayStartedAtMs > 0L) out.put("decayStartedAtMs", decayStartedAtMs);
            if (visualMaterial != null) out.put("visualMaterial", visualMaterial.name());
            if (displayEntityUuid != null) out.put("displayEntityUuid", displayEntityUuid.toString());
            if (kind != null && kind != TrackedBlockKind.STANDARD) out.put("kind", kind.name());
            return out;
        }
    }

    private record BlockKey(String worldName, int x, int y, int z) {
        static BlockKey of(Location loc) {
            return new BlockKey(loc.getWorld().getName(), loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
        }

        String serialize() {
            return worldName + ";" + x + ";" + y + ";" + z;
        }
    }

    private static BlockKey parseKey(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String[] parts = raw.split(";", 4);
        if (parts.length != 4) return null;
        try {
            return new BlockKey(parts[0], Integer.parseInt(parts[1]), Integer.parseInt(parts[2]), Integer.parseInt(parts[3]));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static TrackedBlock parseTrackedBlock(Map<?, ?> raw) {
        if (raw == null || raw.isEmpty()) return null;

        String world = asString(raw.get("world"));
        Integer x = asInt(raw.get("x"));
        Integer y = asInt(raw.get("y"));
        Integer z = asInt(raw.get("z"));
        if (world == null || world.isBlank() || x == null || y == null || z == null) return null;

        UUID owner = null;
        String ownerRaw = asString(raw.get("owner"));
        if (ownerRaw != null && !ownerRaw.isBlank()) {
            try {
                owner = UUID.fromString(ownerRaw);
            } catch (IllegalArgumentException ignored) {
            }
        }

        Long placedAtMs = asLong(raw.get("placedAtMs"));
        Long decayStartedAtMs = asLong(raw.get("decayStartedAtMs"));
        Material visualMaterial = null;
        String visualRaw = asString(raw.get("visualMaterial"));
        if (visualRaw != null && !visualRaw.isBlank()) {
            try {
                visualMaterial = Material.valueOf(visualRaw);
            } catch (IllegalArgumentException ignored) {
            }
        }
        UUID displayEntityUuid = null;
        String displayRaw = asString(raw.get("displayEntityUuid"));
        if (displayRaw != null && !displayRaw.isBlank()) {
            try {
                displayEntityUuid = UUID.fromString(displayRaw);
            } catch (IllegalArgumentException ignored) {
            }
        }
        TrackedBlockKind kind = TrackedBlockKind.STANDARD;
        String kindRaw = asString(raw.get("kind"));
        if (kindRaw != null && !kindRaw.isBlank()) {
            try {
                kind = TrackedBlockKind.valueOf(kindRaw);
            } catch (IllegalArgumentException ignored) {
            }
        }
        BlockKey key = new BlockKey(world, x, y, z);
        return new TrackedBlock(key, owner, placedAtMs == null ? 0L : placedAtMs, decayStartedAtMs == null ? 0L : decayStartedAtMs, visualMaterial, displayEntityUuid, kind);
    }

    private static String asString(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static Integer asInt(Object value) {
        if (value instanceof Number number) return number.intValue();
        if (value == null) return null;
        try {
            return Integer.parseInt(String.valueOf(value));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static Long asLong(Object value) {
        if (value instanceof Number number) return number.longValue();
        if (value == null) return null;
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

}
