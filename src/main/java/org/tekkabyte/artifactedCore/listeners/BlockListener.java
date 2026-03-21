package org.tekkabyte.artifactedCore.listeners;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.type.Door;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDamageAbortEvent;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.tekkabyte.artifactedCore.core.CoreService;
import org.tekkabyte.artifactedCore.core.DevModeService;
import org.tekkabyte.artifactedCore.core.PickupService;
import org.tekkabyte.artifactedCore.core.PlacedBlockService;
import org.tekkabyte.artifactedCore.core.RaidService;
import org.tekkabyte.artifactedCore.effects.Effects;
import org.tekkabyte.artifactedCore.flag.FlagItemService;
import org.tekkabyte.artifactedCore.gui.GuiUtil;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class BlockListener implements Listener {
    private static final long FAKE_MINING_TICK_PERIOD = 1L;
    private static final double FAKE_MINING_BASE_TICKS = 20.0d;
    private static final long FAKE_BREAK_SUPPRESS_MS = 200L;

    private final Plugin plugin;
    private final CoreService cores;
    private final RaidService raids;
    private final PickupService pickup;
    private final PlacedBlockService placedBlocks;
    private final FlagItemService flags;
    private final Effects effects;
    private final DevModeService devMode;
    private final Map<UUID, MiningSession> miningSessions = new HashMap<>();
    private final Map<BlockKey, Long> suppressedFakeBreaks = new HashMap<>();

    public BlockListener(Plugin plugin, CoreService cores, RaidService raids, PickupService pickup, PlacedBlockService placedBlocks, FlagItemService flags, Effects effects, DevModeService devMode) {
        this.plugin = plugin;
        this.cores = cores;
        this.raids = raids;
        this.pickup = pickup;
        this.placedBlocks = placedBlocks;
        this.flags = flags;
        this.effects = effects;
        this.devMode = devMode;
    }

    @EventHandler
    public void onPlace(BlockPlaceEvent e) {
        Player p = e.getPlayer();
        if (devMode.isEnabled(p)) return;
        ItemStack inHand = e.getItemInHand();
        Block b = e.getBlockPlaced();
        Block below = b.getRelative(0, -1, 0);
        Material replaced = e.getBlockReplacedState().getType();

        if (!isAllowedReplacement(replaced)) {
            e.setCancelled(true);
            effects.error(p, "You cannot place blocks in water or other replaceable blocks.");
            return;
        }

        if (cores.isCoreBlock(b.getRelative(0, -1, 0))) {
            e.setCancelled(true);
            effects.error(p, "You cannot place blocks above a placed flag.");
            return;
        }

        if (placedBlocks.isTrackedKind(below, PlacedBlockService.TrackedBlockKind.SOUL_CAMPFIRE)) {
            e.setCancelled(true);
            effects.error(p, "You cannot place blocks above a Soul Campfire.");
            return;
        }

        if (b.getType() == GuiUtil.SHOCK_STONE_MATERIAL
                && placedBlocks.countPlacedByOwnerAndKind(p.getUniqueId(), PlacedBlockService.TrackedBlockKind.SHOCK_STONE) >= GuiUtil.SHOCK_STONE_MAX_IN_PLAYER_INVENTORY) {
            e.setCancelled(true);
            effects.error(p, "Stop it. Max 4 Shock Stone placed at once.");
            return;
        }

        if (b.getType() == Material.SOUL_CAMPFIRE
                && placedBlocks.countPlacedByOwnerAndKind(p.getUniqueId(), PlacedBlockService.TrackedBlockKind.SOUL_CAMPFIRE) >= 1) {
            e.setCancelled(true);
            effects.error(p, "You can only place one Soul Campfire at a time.");
            return;
        }

        if (b.getType() == Material.SOUL_CAMPFIRE && !isAirOrLight(b.getRelative(0, 1, 0).getType())) {
            e.setCancelled(true);
            effects.error(p, "Soul Campfire cannot be placed under a block.");
            return;
        }

        if (!flags.isFlag(inHand)) return;

        if (!cores.isStandingBanner(b.getType())) {
            e.setCancelled(true);
            effects.error(p, "Core cannot be placed on a wall.");
            return;
        }

        if (below.getType() == Material.LIGHT) {
            e.setCancelled(true);
            return;
        }

        if (cores.isWaterlogged(below)) {
            e.setCancelled(true);
            effects.error(p, "Core cannot be placed on a waterlogged block.");
            return;
        }

        if (!cores.canSupportCore(below)) {
            effects.error(p, "Core cannot be placed on a wall.");
            e.setCancelled(true);
            return;
        }

        if (placedBlocks.isPlayerPlaced(below)) {
            e.setCancelled(true);
            effects.error(p, "Core cannot be placed on player-placed blocks.");
            return;
        }

        if (!isAirOrLight(b.getRelative(0, 1, 0).getType())) {
            e.setCancelled(true);
            effects.error(p, "Core cannot be placed under a block.");
            return;
        }

        if (b.isLiquid() || b.getRelative(0, 1, 0).isLiquid()) {
            e.setCancelled(true);
            effects.error(p, "Core cannot replace a block.");
            return;
        }

        if (!cores.placeCore(p, b, inHand)) {
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlaceTrack(BlockPlaceEvent e) {
        Player p = e.getPlayer();
        if (devMode.isEnabled(p)) return;
        if (p.getGameMode() != GameMode.SURVIVAL) return;
        if (flags.isFlag(e.getItemInHand())) return;
        Block placed = e.getBlockPlaced();
        if (placed.getType() == GuiUtil.SHOCK_STONE_MATERIAL) {
            placedBlocks.recordShockStone(placed, p.getUniqueId(), cores);
            return;
        }
        if (placed.getType() == Material.SOUL_CAMPFIRE) {
            placedBlocks.recordSoulCampfire(placed, p.getUniqueId(), cores);
            return;
        }
        if (placed.getType() == Material.REINFORCED_DEEPSLATE) {
            placed.setType(Material.DEEPSLATE, false);
            placedBlocks.recordPlaced(placed, p.getUniqueId(), cores, Material.REINFORCED_DEEPSLATE);
            return;
        }
        placedBlocks.recordPlaced(placed, p.getUniqueId(), cores);
        Block otherHalf = otherDoorHalf(placed);
        if (otherHalf != null && otherHalf.getType() == placed.getType()) {
            placedBlocks.recordPlaced(otherHalf, p.getUniqueId(), cores);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(BlockDamageEvent e) {
        Player player = e.getPlayer();
        if (devMode.isEnabled(player)) return;
        if (player.getGameMode() == GameMode.CREATIVE) return;

        Block block = e.getBlock();
        if (isFakeBreakSuppressed(block)) {
            e.setCancelled(true);
            e.setInstaBreak(false);
            return;
        }
        if (!shouldUseFakeMining(block)) return;

        e.setCancelled(true);
        e.setInstaBreak(false);
        startFakeMining(player, block);
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamageAbort(BlockDamageAbortEvent e) {
        cancelMining(e.getPlayer().getUniqueId(), e.getBlock());
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        Player breaker = e.getPlayer();
        if (devMode.isEnabled(breaker)) return;
        if (breaker.getGameMode() == GameMode.CREATIVE) return;

        Block b = e.getBlock();
        boolean playerPlaced = isTrackedPlayerBlock(b);
        if (!cores.isCoreBlock(b)) {
            if (playerPlaced) {
                e.setCancelled(true);
                e.setDropItems(false);
                e.setExpToDrop(0);
                if (shouldUseFakeMining(b)) {
                    return;
                }

                Material effectiveType = placedBlocks.visualMaterialOf(b);
                if (effectiveType == null) {
                    effectiveType = b.getType();
                }
                Material downgradedType = downgradedPlayerBlockType(effectiveType);
                if (downgradedType != null) {
                    if (placedBlocks.visualMaterialOf(b) != null) {
                        placedBlocks.clearVisual(b);
                    }
                    b.setType(downgradedType, false);
                    return;
                }

                if (isCopperDoor(b.getType()) && handleCopperDoorBreak(e, b)) {
                    return;
                }

                if (isDoorBlock(b)) {
                    breakTrackedDoor(b);
                    return;
                }

                placedBlocks.untrack(b, cores);
                b.setType(Material.AIR, false);
                return;
            }
            e.setCancelled(true);
            effects.error(breaker, "You can only break player-placed blocks.");
            return;
        }

        cancelMiningForBlock(b);

        UUID owner = cores.getOwner(b);
        if (owner == null) {
            e.setCancelled(true);
            effects.error(breaker, "This core has invalid ownership data.");
            return;
        }

        e.setDropItems(false);
        e.setExpToDrop(0);

        if (owner.equals(breaker.getUniqueId())) {
            boolean canForce = breaker.isOp() || breaker.hasPermission("artifactedcore.admin");
            if (canForce && breaker.isSneaking()) {
                e.setCancelled(true);
                cores.removeCoreAndRestore(owner);
                flags.ensureFlagPinned(breaker);
                return;
            }

            e.setCancelled(true);
            pickup.tryStartPickup(breaker, b);
            return;
        }

        if (!raids.canBreak(breaker.getUniqueId(), owner)) {
            e.setCancelled(true);
            long ms = raids.cooldownRemainingMs(breaker.getUniqueId(), owner);
            long sec = ms / 1000L;
            long m = sec / 60L;
            long s = sec % 60L;

            effects.error(breaker, "You must wait " + m + "m " + s + "s to raid this player again.");
            return;
        }

        e.setCancelled(true);
        pickup.cancelPickupAt(b.getLocation());
        raids.handleCoreBroken(breaker, b, owner);
    }

    @EventHandler(ignoreCancelled = true)
    public void onDropItems(BlockDropItemEvent e) {
        Block block = e.getBlock();
        if (block == null || cores.isCoreBlock(block)) {
            return;
        }
        if (isTrackedPlayerBlock(block)) {
            e.setCancelled(true);
            e.getItems().clear();
        }
    }

    private boolean isAllowedReplacement(Material replaced) {
        return replaced.isAir() || replaced == Material.LIGHT;
    }

    private boolean isAirOrLight(Material material) {
        return material != null && (material.isAir() || material == Material.LIGHT);
    }

    private boolean isTrackedPlayerBlock(Block block) {
        if (placedBlocks.isPlayerPlaced(block)) {
            return true;
        }
        Block otherHalf = otherDoorHalf(block);
        return otherHalf != null && placedBlocks.isPlayerPlaced(otherHalf);
    }

    private boolean shouldUseFakeMining(Block block) {
        return block != null
                && !cores.isCoreBlock(block)
                && isTrackedPlayerBlock(block)
                && block.getType() == Material.REINFORCED_DEEPSLATE;
    }

    private void startFakeMining(Player player, Block block) {
        if (player == null || block == null) {
            return;
        }

        MiningSession existing = miningSessions.get(player.getUniqueId());
        BlockKey key = BlockKey.of(block);
        if (existing != null && existing.blockKey().equals(key)) {
            return;
        }
        cancelMining(player.getUniqueId(), null);

        int sourceId = block.getLocation().hashCode() ^ player.getUniqueId().hashCode();
        BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, new Runnable() {
            private double progress = 0.0d;

            @Override
            public void run() {
                Player online = Bukkit.getPlayer(player.getUniqueId());
                if (online == null || !online.isOnline()) {
                    cancelMining(player.getUniqueId(), null);
                    return;
                }

                Block current = blockFromKey(key);
                if (current == null || current.getType().isAir() || !shouldUseFakeMining(current)) {
                    cancelMining(player.getUniqueId(), null);
                    return;
                }

                Block target = online.getTargetBlockExact(6, FluidCollisionMode.NEVER);
                if (!sameBlock(current, target)) {
                    cancelMining(player.getUniqueId(), null);
                    return;
                }

                double miningSpeed = miningSpeedValue(online.getInventory().getItemInMainHand(), current);
                if (miningSpeed <= 0d) {
                    miningSpeed = 0.35d;
                }
                progress = Math.min(1.0d, progress + (miningSpeed / FAKE_MINING_BASE_TICKS));
                sendBlockDamage(current, sourceId, (float) progress);

                if (progress < 1.0d) {
                    return;
                }

                clearBlockDamage(current, sourceId);
                finishFakeMiningBlock(online, current);
                cancelMining(player.getUniqueId(), null);
            }
        }, 0L, FAKE_MINING_TICK_PERIOD);

        miningSessions.put(player.getUniqueId(), new MiningSession(player.getUniqueId(), key, sourceId, task));
    }

    private Material finishFakeMiningBlock(Player player, Block block) {
        if (block == null) {
            return null;
        }
        suppressFakeBreak(block);
        BlockData brokenData = block.getBlockData().clone();
        playBreakEffects(block, brokenData);
        Material downgradedType = downgradedPlayerBlockType(block.getType());
        if (downgradedType != null) {
            block.setType(downgradedType, false);
            resyncBlockState(player, block);
            return downgradedType;
        }
        placedBlocks.untrack(block, cores);
        block.setType(Material.AIR, false);
        resyncBlockState(player, block);
        return Material.AIR;
    }

    private double miningSpeedValue(ItemStack item, Block block) {
        Double loreSpeed = loreMiningSpeedValue(item);
        if (loreSpeed != null && loreSpeed > 0d) {
            if (isMultitool(item)) {
                return loreSpeed;
            }
            if (block == null || !isEfficientToolForBlock(item == null ? null : item.getType(), block.getType())) {
                return Math.max(0.35d, loreSpeed * 0.35d);
            }
            return loreSpeed;
        }
        return 0d;
    }

    private Double loreMiningSpeedValue(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) {
            return null;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return null;
        }
        List<Component> lore = meta.lore();
        if (lore == null) {
            return null;
        }
        for (Component line : lore) {
            String plain = line == null ? "" : PlainTextComponentSerializer.plainText().serialize(line);
            if (!plain.contains("Mining Speed")) {
                continue;
            }
            Double parsed = firstNumberInText(plain);
            if (parsed != null && parsed > 0d) {
                return parsed;
            }
        }
        return null;
    }

    private boolean isMultitool(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null || meta.displayName() == null) {
            return false;
        }
        String plain = PlainTextComponentSerializer.plainText().serialize(meta.displayName());
        String normalized = plain.toLowerCase().replaceAll("[^a-z0-9]+", "");
        return normalized.contains("multitool");
    }

    private boolean isEfficientToolForBlock(Material toolType, Material blockType) {
        if (toolType == null || blockType == null) {
            return false;
        }
        if (isMultitoolMaterial(toolType)) {
            return Tag.MINEABLE_PICKAXE.isTagged(blockType)
                    || Tag.MINEABLE_AXE.isTagged(blockType)
                    || Tag.MINEABLE_SHOVEL.isTagged(blockType)
                    || Tag.MINEABLE_HOE.isTagged(blockType);
        }
        if (toolType.name().endsWith("_PICKAXE")) {
            return Tag.MINEABLE_PICKAXE.isTagged(blockType);
        }
        if (toolType.name().endsWith("_AXE")) {
            return Tag.MINEABLE_AXE.isTagged(blockType);
        }
        if (toolType.name().endsWith("_SHOVEL")) {
            return Tag.MINEABLE_SHOVEL.isTagged(blockType);
        }
        if (toolType.name().endsWith("_HOE")) {
            return Tag.MINEABLE_HOE.isTagged(blockType);
        }
        return false;
    }

    private boolean isMultitoolMaterial(Material material) {
        return material == Material.WOODEN_SHOVEL
                || material == Material.STONE_SHOVEL
                || material == Material.IRON_SHOVEL
                || material == Material.DIAMOND_SHOVEL
                || material == Material.GOLDEN_SHOVEL;
    }

    private Double firstNumberInText(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        StringBuilder current = new StringBuilder();
        boolean seenDigit = false;
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (Character.isDigit(ch)) {
                current.append(ch);
                seenDigit = true;
                continue;
            }
            if (ch == '.' && seenDigit && current.indexOf(".") < 0) {
                current.append(ch);
                continue;
            }
            if (seenDigit) {
                break;
            }
        }
        if (!seenDigit) {
            return null;
        }
        try {
            return Double.parseDouble(current.toString());
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private void playBreakEffects(Block block, BlockData brokenData) {
        if (block == null || block.getWorld() == null || brokenData == null) {
            return;
        }
        var world = block.getWorld();
        var location = block.getLocation().add(0.5, 0.5, 0.5);
        try {
            world.playSound(location, brokenData.getSoundGroup().getBreakSound(), 1.0f, 1.0f);
        } catch (Exception ignored) {
        }
        world.spawnParticle(Particle.BLOCK, location, 24, 0.3d, 0.3d, 0.3d, 0.05d, brokenData);
    }

    private void breakTrackedDoor(Block block) {
        if (block == null || block.getWorld() == null) {
            return;
        }
        Block lowerHalf = lowerDoorHalf(block);
        Block upperHalf = lowerHalf == null ? null : lowerHalf.getRelative(0, 1, 0);
        if (lowerHalf == null || upperHalf == null) {
            placedBlocks.untrack(block, cores);
            block.setType(Material.AIR, false);
            return;
        }

        untrackDoorPair(lowerHalf);
        lowerHalf.setType(Material.AIR, false);
        upperHalf.setType(Material.AIR, false);
    }

    private void cancelMining(UUID playerId, Block expectedBlock) {
        if (playerId == null) {
            return;
        }
        MiningSession session = miningSessions.remove(playerId);
        if (session == null) {
            return;
        }
        Block block = blockFromKey(session.blockKey());
        if (expectedBlock != null && !sameBlock(block, expectedBlock)) {
            miningSessions.put(playerId, session);
            return;
        }
        if (session.task() != null) {
            session.task().cancel();
        }
        clearBlockDamage(block, session.sourceId());
    }

    private void cancelMiningForBlock(Block block) {
        if (block == null) {
            return;
        }
        for (UUID playerId : List.copyOf(miningSessions.keySet())) {
            MiningSession session = miningSessions.get(playerId);
            if (session == null) {
                continue;
            }
            if (sameBlock(blockFromKey(session.blockKey()), block)) {
                cancelMining(playerId, null);
            }
        }
    }

    private void sendBlockDamage(Block block, int sourceId, float progress) {
        if (block == null || block.getWorld() == null) {
            return;
        }
        for (Player viewer : block.getWorld().getPlayers()) {
            viewer.sendBlockDamage(block.getLocation(), progress, sourceId);
        }
    }

    private void clearBlockDamage(Block block, int sourceId) {
        if (block == null || block.getWorld() == null) {
            return;
        }
        sendBlockDamage(block, sourceId, 0.0f);
    }

    private void suppressFakeBreak(Block block) {
        if (block == null) {
            return;
        }
        suppressedFakeBreaks.put(BlockKey.of(block), System.currentTimeMillis() + FAKE_BREAK_SUPPRESS_MS);
    }

    private boolean isFakeBreakSuppressed(Block block) {
        if (block == null) {
            return false;
        }
        BlockKey key = BlockKey.of(block);
        Long until = suppressedFakeBreaks.get(key);
        if (until == null) {
            return false;
        }
        if (System.currentTimeMillis() <= until) {
            return true;
        }
        suppressedFakeBreaks.remove(key);
        return false;
    }

    private void resyncBlockState(Player player, Block block) {
        if (player == null || block == null || !player.isOnline()) {
            return;
        }
        BlockKey key = BlockKey.of(block);
        player.sendBlockChange(block.getLocation(), block.getBlockData());
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            Block current = blockFromKey(key);
            if (current == null || !player.isOnline()) {
                return;
            }
            player.sendBlockChange(current.getLocation(), current.getBlockData());
        }, 1L);
    }

    private Block blockFromKey(BlockKey key) {
        if (key == null) {
            return null;
        }
        var world = Bukkit.getWorld(key.worldName());
        if (world == null) {
            return null;
        }
        return world.getBlockAt(key.x(), key.y(), key.z());
    }

    private boolean sameBlock(Block first, Block second) {
        if (first == null || second == null) {
            return false;
        }
        return first.getWorld() != null
                && second.getWorld() != null
                && first.getWorld().equals(second.getWorld())
                && first.getX() == second.getX()
                && first.getY() == second.getY()
                && first.getZ() == second.getZ();
    }

    private boolean handleCopperDoorBreak(BlockBreakEvent event, Block clickedBlock) {
        Block lowerHalf = lowerDoorHalf(clickedBlock);
        Block upperHalf = lowerHalf == null ? null : lowerHalf.getRelative(0, 1, 0);
        Material currentType = lowerHalf == null ? clickedBlock.getType() : lowerHalf.getType();
        Material lessOxidizedType = lessOxidizedCopperDoor(currentType);
        if (lessOxidizedType == null) {
            breakTrackedDoor(clickedBlock);
            return true;
        }

        event.setCancelled(true);
        event.setDropItems(false);
        event.setExpToDrop(0);
        setDoorHalfMaterial(lowerHalf, lessOxidizedType);
        setDoorHalfMaterial(upperHalf, lessOxidizedType);
        return true;
    }

    private void setDoorHalfMaterial(Block block, Material material) {
        if (block == null || material == null) {
            return;
        }
        if (!(block.getBlockData() instanceof Door oldDoor)) {
            block.setType(material, false);
            return;
        }

        Door newDoor = (Door) Bukkit.createBlockData(material);
        newDoor.setFacing(oldDoor.getFacing());
        newDoor.setHalf(oldDoor.getHalf());
        newDoor.setHinge(oldDoor.getHinge());
        newDoor.setOpen(oldDoor.isOpen());
        newDoor.setPowered(oldDoor.isPowered());
        block.setBlockData(newDoor, false);
    }

    private void untrackDoorPair(Block block) {
        placedBlocks.untrack(block, cores);
        Block otherHalf = otherDoorHalf(block);
        if (otherHalf != null) {
            placedBlocks.untrack(otherHalf, cores);
        }
    }

    private Block otherDoorHalf(Block block) {
        if (!isDoorBlock(block)) {
            return null;
        }
        Door door = (Door) block.getBlockData();
        return door.getHalf() == Bisected.Half.TOP
                ? block.getRelative(0, -1, 0)
                : block.getRelative(0, 1, 0);
    }

    private Block lowerDoorHalf(Block block) {
        if (!isDoorBlock(block)) {
            return null;
        }
        Door door = (Door) block.getBlockData();
        return door.getHalf() == Bisected.Half.TOP ? block.getRelative(0, -1, 0) : block;
    }

    private boolean isDoorBlock(Block block) {
        return block != null && isDoorMaterial(block.getType()) && block.getBlockData() instanceof Door;
    }

    private boolean isDoorMaterial(Material material) {
        return material != null && material.name().endsWith("_DOOR");
    }

    private boolean isCopperDoor(Material material) {
        return material == Material.COPPER_DOOR
                || material == Material.EXPOSED_COPPER_DOOR
                || material == Material.WEATHERED_COPPER_DOOR
                || material == Material.OXIDIZED_COPPER_DOOR;
    }

    private Material lessOxidizedCopperDoor(Material material) {
        return switch (material) {
            case OXIDIZED_COPPER_DOOR -> Material.WEATHERED_COPPER_DOOR;
            case WEATHERED_COPPER_DOOR -> Material.EXPOSED_COPPER_DOOR;
            case EXPOSED_COPPER_DOOR -> Material.COPPER_DOOR;
            default -> null;
        };
    }

    private Material downgradedPlayerBlockType(Material material) {
        return switch (material) {
            case TINTED_GLASS -> Material.GLASS;
            case RED_SANDSTONE -> Material.SANDSTONE;
            case REINFORCED_DEEPSLATE -> Material.CHISELED_DEEPSLATE;
            case CHISELED_DEEPSLATE -> Material.DEEPSLATE_TILES;
            case DEEPSLATE_TILES -> Material.CRACKED_DEEPSLATE_TILES;
            case CRACKED_DEEPSLATE_TILES -> Material.DEEPSLATE;
            case DARK_PRISMARINE -> Material.PRISMARINE_BRICKS;
            case PRISMARINE_BRICKS -> Material.PRISMARINE;
            default -> null;
        };
    }

    private record BlockKey(String worldName, int x, int y, int z) {
        private static BlockKey of(Block block) {
            return new BlockKey(block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
        }
    }

    private record MiningSession(UUID playerId, BlockKey blockKey, int sourceId, BukkitTask task) {}
}
