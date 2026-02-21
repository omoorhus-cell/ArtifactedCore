package org.tekkabyte.artifactedCore.core;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class PlacedBlockService {
    private final Set<BlockKey> placed = new HashSet<>();
    private final Map<BlockKey, ConversionState> conversions = new HashMap<>();
    private final Map<BlockKey, Set<BlockKey>> placedToConvertedNeighbors = new HashMap<>();

    public void recordPlaced(Block block, CoreService cores) {
        if (block == null || block.getWorld() == null) return;
        BlockKey placedKey = BlockKey.of(block.getLocation());
        placed.add(placedKey);

        Set<BlockKey> touched = new HashSet<>();
        for (BlockFace face : FACES) {
            Block neighbor = block.getRelative(face);
            if (neighbor == null || neighbor.getWorld() == null) continue;
            if (cores.isCoreBlock(neighbor)) continue;

            Material fullType = toFullBlockType(neighbor.getType());
            if (fullType == neighbor.getType()) continue;

            BlockKey nk = BlockKey.of(neighbor.getLocation());
            ConversionState existing = conversions.get(nk);
            if (existing == null) {
                conversions.put(nk, new ConversionState(neighbor.getBlockData().getAsString(), 1));
                neighbor.setType(fullType, false);
            } else {
                existing.refCount++;
            }
            touched.add(nk);
        }

        if (!touched.isEmpty()) {
            placedToConvertedNeighbors.put(placedKey, touched);
        }
    }

    public boolean isPlayerPlaced(Block block) {
        if (block == null || block.getWorld() == null) return false;
        return placed.contains(BlockKey.of(block.getLocation()));
    }

    public void untrack(Block block, CoreService cores) {
        if (block == null || block.getWorld() == null) return;
        untrackByKey(BlockKey.of(block.getLocation()), cores);
    }

    public int clearAllPlacedExceptFlags(CoreService cores) {
        int removed = 0;
        Set<BlockKey> copy = new HashSet<>(placed);
        placed.clear();

        for (BlockKey key : copy) {
            World world = Bukkit.getWorld(key.worldName);
            if (world == null) continue;
            Block block = world.getBlockAt(key.x, key.y, key.z);
            if (cores.isCoreBlock(block)) {
                placed.add(key);
                continue;
            }
            if (!block.getType().isAir()) {
                block.setType(org.bukkit.Material.AIR, false);
                removed++;
            }
            untrackByKey(key, cores);
        }
        return removed;
    }

    private void untrackByKey(BlockKey placedKey, CoreService cores) {
        placed.remove(placedKey);
        Set<BlockKey> touched = placedToConvertedNeighbors.remove(placedKey);
        if (touched == null || touched.isEmpty()) return;

        for (BlockKey neighborKey : touched) {
            ConversionState state = conversions.get(neighborKey);
            if (state == null) continue;
            state.refCount--;
            if (state.refCount > 0) continue;

            conversions.remove(neighborKey);
            World world = Bukkit.getWorld(neighborKey.worldName);
            if (world == null) continue;
            Block target = world.getBlockAt(neighborKey.x, neighborKey.y, neighborKey.z);
            if (cores.isCoreBlock(target)) continue;
            try {
                target.setBlockData(Bukkit.createBlockData(state.originalBlockData), false);
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    private static final BlockFace[] FACES = new BlockFace[]{
            BlockFace.DOWN, BlockFace.UP, BlockFace.NORTH, BlockFace.SOUTH, BlockFace.WEST, BlockFace.EAST
    };

    private Material toFullBlockType(Material material) {
        String name = material.name();
        if (name.endsWith("_SLAB")) {
            String base = name.substring(0, name.length() - "_SLAB".length());
            Material m = woodPlanksOr(base);
            if (m != null) return m;
            Material direct = matchMaterial(base);
            return direct != null ? direct : material;
        }
        if (name.endsWith("_STAIRS")) {
            String base = name.substring(0, name.length() - "_STAIRS".length());
            Material m = woodPlanksOr(base);
            if (m != null) return m;
            Material direct = matchMaterial(base);
            return direct != null ? direct : material;
        }
        if (name.endsWith("_FENCE")) {
            String base = name.substring(0, name.length() - "_FENCE".length());
            if ("NETHER_BRICK".equals(base)) {
                Material m = matchMaterial("NETHER_BRICKS");
                if (m != null) return m;
            }
            Material m = woodPlanksOr(base);
            if (m != null) return m;
            Material direct = matchMaterial(base);
            return direct != null ? direct : material;
        }
        if (name.endsWith("_WALL")) {
            String base = name.substring(0, name.length() - "_WALL".length());
            Material m = matchMaterial(base + "S");
            if (m != null) return m;
            Material direct = matchMaterial(base);
            return direct != null ? direct : material;
        }
        return material;
    }

    private Material woodPlanksOr(String woodBase) {
        return switch (woodBase) {
            case "OAK", "SPRUCE", "BIRCH", "JUNGLE", "ACACIA", "DARK_OAK", "MANGROVE", "CHERRY", "PALE_OAK", "BAMBOO", "CRIMSON", "WARPED" -> matchMaterial(woodBase + "_PLANKS");
            default -> null;
        };
    }

    private Material matchMaterial(String name) {
        try {
            Material m = Material.valueOf(name);
            return m.isBlock() ? m : null;
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static final class ConversionState {
        private final String originalBlockData;
        private int refCount;

        private ConversionState(String originalBlockData, int refCount) {
            this.originalBlockData = originalBlockData;
            this.refCount = refCount;
        }
    }

    private record BlockKey(String worldName, int x, int y, int z) {
        static BlockKey of(Location loc) {
            return new BlockKey(loc.getWorld().getName(), loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
        }
    }
}
