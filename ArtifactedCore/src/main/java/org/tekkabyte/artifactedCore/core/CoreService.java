package org.tekkabyte.artifactedCore.core;

import org.bukkit.DyeColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.block.data.Waterlogged;
import org.bukkit.block.Block;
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
        if (s == null) return null;
        try { return UUID.fromString(s); } catch (Exception e) { return null; }
    }

    public boolean playerHasCorePlaced(UUID uuid) {
        return data.get(uuid).coreLocation != null;
    }

    public Location getCoreLocation(UUID uuid) {
        return data.get(uuid).coreLocation;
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

    public boolean placeCore(Player p, Block placedBannerBlock) {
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


        DyeColor color = flags.safeDye(st.bannerColor);
        Material want = Material.valueOf(color.name() + "_BANNER");
        if (placedBannerBlock.getType() != want) {
            placedBannerBlock.setType(want, false);
            ts = (TileState) placedBannerBlock.getState();
            ts.getPersistentDataContainer().set(coreKey, PersistentDataType.BYTE, (byte)1);
            ts.getPersistentDataContainer().set(ownerKey, PersistentDataType.STRING, uuid.toString());
        }

        ts.update(true, false);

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

    public boolean recolorPlacedCore(UUID owner, DyeColor newColor) {
        PlayerState st = data.get(owner);
        if (st.coreLocation == null) return false;
        Block b = st.coreLocation.getBlock();
        if (!isCoreBlock(b)) return false;
        UUID o = getOwner(b);
        if (o == null || !o.equals(owner)) return false;


        var blockData = b.getBlockData();


        Material newMat = Material.valueOf(newColor.name() + "_BANNER");
        b.setType(newMat, false);
        b.setBlockData(blockData, false);


        if (!(b.getState() instanceof TileState ts)) return false;
        ts.getPersistentDataContainer().set(coreKey, PersistentDataType.BYTE, (byte)1);
        ts.getPersistentDataContainer().set(ownerKey, PersistentDataType.STRING, owner.toString());
        ts.update(true, false);

        st.bannerColor = newColor.name();
        return true;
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
}
