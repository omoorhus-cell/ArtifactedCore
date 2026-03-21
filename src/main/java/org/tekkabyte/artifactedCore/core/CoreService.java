package org.tekkabyte.artifactedCore.core;

import org.bukkit.DyeColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.block.Banner;
import org.bukkit.block.data.Waterlogged;
import org.bukkit.block.Block;
import org.bukkit.block.data.Rotatable;
import org.bukkit.block.TileState;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.tekkabyte.artifactedCore.data.DataService;
import org.tekkabyte.artifactedCore.data.PlayerState;
import org.tekkabyte.artifactedCore.effects.Effects;
import org.tekkabyte.artifactedCore.flag.FlagItemService;

import java.util.UUID;

public final class CoreService {
    private final Plugin plugin;
    private final DataService data;
    private final FlagItemService flags;
    private final Effects effects;

    private final NamespacedKey coreKey;
    private final NamespacedKey ownerKey;

    public CoreService(Plugin plugin, DataService data, FlagItemService flags, Effects effects) {
        this.plugin = plugin;
        this.data = data;
        this.flags = flags;
        this.effects = effects;
        this.coreKey = new NamespacedKey(plugin, "is_core");
        this.ownerKey = new NamespacedKey(plugin, "owner");
    }

    public boolean isStandingBanner(Material mat) {

        String n = mat.name();
        return n.endsWith("_BANNER") && !n.endsWith("_WALL_BANNER");
    }

    public boolean isCoreBlock(Block b) {
        if (b == null) return false;
        if (!isStandingBanner(b.getType())) return false;
        if (!(b.getState() instanceof TileState ts)) return false;
        Byte v = ts.getPersistentDataContainer().get(coreKey, PersistentDataType.BYTE);
        return v != null && v == (byte)1;
    }

    public UUID getOwner(Block b) {
        if (!isCoreBlock(b)) return null;
        TileState ts = (TileState) b.getState();
        String s = ts.getPersistentDataContainer().get(ownerKey, PersistentDataType.STRING);
        if (s != null) {
            try {
                return UUID.fromString(s);
            } catch (Exception ignored) {
            }
        }

        UUID fallbackOwner = findOwnerByTrackedLocation(b);
        if (fallbackOwner != null) {
            ts.getPersistentDataContainer().set(ownerKey, PersistentDataType.STRING, fallbackOwner.toString());
            ts.update(true, false);
        }
        return fallbackOwner;
    }

    public boolean playerHasCorePlaced(UUID uuid) {
        return isCoreIntact(uuid);
    }

    public Location getCoreLocation(UUID uuid) {
        return data.get(uuid).coreLocation;
    }

    public boolean isCoreIntact(UUID owner) {
        PlayerState st = data.get(owner);
        if (st.coreLocation == null) return false;
        if (st.coreLocation.getWorld() == null) {
            clearCore(owner);
            return false;
        }

        Block b = st.coreLocation.getBlock();
        if (!isCoreBlock(b)) {
            clearCore(owner);
            return false;
        }

        UUID actualOwner = getOwner(b);
        if (actualOwner == null || !actualOwner.equals(owner)) {
            clearCore(owner);
            return false;
        }
        return true;
    }

    public int clearBrokenCoreReferences() {
        int cleared = 0;
        for (PlayerState st : data.all()) {
            boolean hadCoreReference = st.coreLocation != null;
            if (hadCoreReference && !isCoreIntact(st.uuid)) {
                cleared++;
            }
        }
        return cleared;
    }

    public void clearCore(UUID uuid) {
        PlayerState st = data.get(uuid);
        st.coreLocation = null;
        st.coreSupportWorld = null;
        st.coreSupportX = 0;
        st.coreSupportY = 0;
        st.coreSupportZ = 0;
        st.coreSupportBlockData = null;
    }

    public boolean isWaterlogged(Block block) {
        return block.getBlockData() instanceof Waterlogged w && w.isWaterlogged();
    }

    public boolean canSupportCore(Block below) {
        return below.getType() != Material.LIGHT && !below.getType().isAir() && !below.isLiquid() && !isWaterlogged(below);
    }

    public boolean placeCore(Player p, Block placedBannerBlock, org.bukkit.inventory.ItemStack placedFlagItem) {
        UUID uuid = p.getUniqueId();
        PlayerState st = data.get(uuid);

        if (st.coreLocation != null) {
            effects.error(p, "You already have a core placed.");
            return false;
        }


        if (!isStandingBanner(placedBannerBlock.getType())) {
            return false;
        }
        Block below = placedBannerBlock.getRelative(0, -1, 0);
        if (!canSupportCore(below)) {
            return false;
        }

        st.coreSupportWorld = below.getWorld().getName();
        st.coreSupportX = below.getX();
        st.coreSupportY = below.getY();
        st.coreSupportZ = below.getZ();
        st.coreSupportBlockData = below.getBlockData().getAsString();

        Material fullSupport = toFullBlockType(below.getType());
        if (fullSupport != below.getType()) {
            below.setType(fullSupport, false);
        }


        if (!(placedBannerBlock.getState() instanceof TileState ts)) return false;

        ts.getPersistentDataContainer().set(coreKey, PersistentDataType.BYTE, (byte)1);
        ts.getPersistentDataContainer().set(ownerKey, PersistentDataType.STRING, uuid.toString());

        DyeColor color = flags.bannerColorFromItem(placedFlagItem);
        var patterns = flags.patternsFromItem(placedFlagItem);
        flags.setAppearanceFromItem(uuid, placedFlagItem);
        Material want = flags.bannerMaterial(color);
        var bannerData = placedBannerBlock.getBlockData();
        if (placedBannerBlock.getType() != want) {
            placedBannerBlock.setType(want, false);
            if (bannerData instanceof Rotatable oldRot && placedBannerBlock.getBlockData() instanceof Rotatable newRot) {
                newRot.setRotation(oldRot.getRotation());
                placedBannerBlock.setBlockData(newRot, false);
            }
        }

        if (!(placedBannerBlock.getState() instanceof Banner banner)) return false;
        banner.getPersistentDataContainer().set(coreKey, PersistentDataType.BYTE, (byte) 1);
        banner.getPersistentDataContainer().set(ownerKey, PersistentDataType.STRING, uuid.toString());
        banner.setBaseColor(color);
        banner.setPatterns(patterns);
        banner.update(true, false);

        st.coreLocation = placedBannerBlock.getLocation();

        flags.ensureFlagPinned(p);

        p.playSound(p.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 0.8f, 1.0f);
        effects.success(p, "Core placed.");
        return true;
    }

    public boolean removeCoreAndRestore(UUID owner) {
        PlayerState st = data.get(owner);
        if (st.coreLocation == null) {
            clearCore(owner);
            return false;
        }

        Block coreBlock = st.coreLocation.getBlock();
        if (isStandingBanner(coreBlock.getType())) {
            coreBlock.setType(Material.AIR, false);
        }

        restoreSupport(st);
        clearCore(owner);
        return true;
    }

    public boolean refreshPlacedCoreAppearance(UUID owner) {
        PlayerState st = data.get(owner);
        if (st.coreLocation == null || st.coreLocation.getWorld() == null) return false;
        Block b = st.coreLocation.getBlock();
        if (!isStandingBanner(b.getType())) return false;

        UUID trackedOwner = findOwnerByTrackedLocation(b);
        if (trackedOwner != null && !trackedOwner.equals(owner)) return false;

        UUID resolvedOwner = getOwner(b);
        if (resolvedOwner == null) {
            resolvedOwner = trackedOwner;
        }
        if (resolvedOwner == null || !resolvedOwner.equals(owner)) return false;

        if (!(b.getState() instanceof Banner existingBanner)) return false;

        var blockData = b.getBlockData();
        DyeColor newColor = flags.usesRandomBannerColor(owner)
                ? existingBanner.getBaseColor()
                : flags.getBannerColor(owner);
        Material newMat = flags.bannerMaterial(newColor);
        if (b.getType() != newMat) {
            b.setType(newMat, false);
            if (blockData instanceof Rotatable oldRot && b.getBlockData() instanceof Rotatable newRot) {
                newRot.setRotation(oldRot.getRotation());
                b.setBlockData(newRot, false);
            }
        }

        if (!(b.getState() instanceof Banner banner)) return false;
        banner.getPersistentDataContainer().set(coreKey, PersistentDataType.BYTE, (byte) 1);
        banner.getPersistentDataContainer().set(ownerKey, PersistentDataType.STRING, owner.toString());
        banner.setBaseColor(newColor);
        banner.setPatterns(flags.getPatterns(owner));
        banner.update(true, true);
        st.coreLocation = b.getLocation();
        return true;
    }

    public void refreshPlacedCoreAppearanceSoon(UUID owner) {
        plugin.getServer().getScheduler().runTask(plugin, () -> refreshPlacedCoreAppearance(owner));
    }

    public void clearAllCoresOnShutdown() {
        for (PlayerState st : data.all()) {
            if (st.coreLocation == null || st.coreLocation.getWorld() == null) {
                st.coreLocation = null;
                st.coreSupportWorld = null;
                st.coreSupportX = 0;
                st.coreSupportY = 0;
                st.coreSupportZ = 0;
                st.coreSupportBlockData = null;
                continue;
            }

            Block b = st.coreLocation.getBlock();
            if (isStandingBanner(b.getType())) {
                b.setType(Material.AIR, false);
            }
            restoreSupport(st);
            st.coreLocation = null;
            st.coreSupportWorld = null;
            st.coreSupportX = 0;
            st.coreSupportY = 0;
            st.coreSupportZ = 0;
            st.coreSupportBlockData = null;
        }
    }

    private void restoreSupport(PlayerState st) {
        if (st.coreSupportWorld == null || st.coreSupportWorld.isBlank()) return;
        if (st.coreSupportBlockData == null || st.coreSupportBlockData.isBlank()) return;
        var world = plugin.getServer().getWorld(st.coreSupportWorld);
        if (world == null) return;
        Block support = world.getBlockAt(st.coreSupportX, st.coreSupportY, st.coreSupportZ);
        try {
            support.setBlockData(plugin.getServer().createBlockData(st.coreSupportBlockData), false);
        } catch (IllegalArgumentException ignored) {
        }
    }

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
        switch (woodBase) {
            case "OAK", "SPRUCE", "BIRCH", "JUNGLE", "ACACIA", "DARK_OAK", "MANGROVE", "CHERRY", "PALE_OAK", "BAMBOO", "CRIMSON", "WARPED" -> {
                return matchMaterial(woodBase + "_PLANKS");
            }
            default -> {
                return null;
            }
        }
    }

    private Material matchMaterial(String name) {
        try {
            Material m = Material.valueOf(name);
            return m.isBlock() ? m : null;
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private UUID findOwnerByTrackedLocation(Block block) {
        Location location = block.getLocation();
        for (PlayerState st : data.all()) {
            if (st.coreLocation == null || st.coreLocation.getWorld() == null) continue;
            if (!st.coreLocation.getWorld().equals(location.getWorld())) continue;
            if (st.coreLocation.getBlockX() != location.getBlockX()) continue;
            if (st.coreLocation.getBlockY() != location.getBlockY()) continue;
            if (st.coreLocation.getBlockZ() != location.getBlockZ()) continue;
            return st.uuid;
        }
        return null;
    }
}
