package org.tekkabyte.artifactedCore.core;

import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.tekkabyte.artifactedCore.data.DataService;
import org.tekkabyte.artifactedCore.effects.FlagHelixEffect;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class CoreAuraService {
    private final Plugin plugin;
    private final DataService data;
    private final CoreService cores;

    private final Map<UUID, FlagHelixEffect> activeEffects = new HashMap<>();
    private final Map<UUID, Location> activeCenters = new HashMap<>();

    private BukkitTask syncTask;

    public CoreAuraService(Plugin plugin, DataService data, CoreService cores) {
        this.plugin = plugin;
        this.data = data;
        this.cores = cores;
    }

    public void start() {
        stop();
        syncTask = plugin.getServer().getScheduler().runTaskTimer(plugin, this::sync, 0L, 20L);
    }

    public void stop() {
        if (syncTask != null) syncTask.cancel();
        syncTask = null;

        for (FlagHelixEffect effect : activeEffects.values()) {
            effect.stop();
        }
        activeEffects.clear();
        activeCenters.clear();
    }

    private void sync() {
        Set<UUID> seen = new HashSet<>();

        for (var st : data.all()) {
            if (st.coreLocation == null || st.coreLocation.getWorld() == null) continue;
            if (!cores.isCoreBlock(st.coreLocation.getBlock())) continue;

            UUID owner = st.uuid;
            seen.add(owner);

            Location center = st.coreLocation.clone().add(0.5, 0.05, 0.5);
            Location prevCenter = activeCenters.get(owner);

            if (center.getWorld() != null) {
                center.getWorld().playSound(center, Sound.BLOCK_BEACON_AMBIENT, 0.12f, 1.4f);
            }

            if (prevCenter == null || !sameBlock(prevCenter, center)) {
                stopEffect(owner);
                startEffect(owner, center);
            }
        }

        Set<UUID> toStop = new HashSet<>(activeEffects.keySet());
        toStop.removeAll(seen);
        for (UUID owner : toStop) {
            stopEffect(owner);
        }
    }

    private void startEffect(UUID owner, Location center) {
        FlagHelixEffect effect = new FlagHelixEffect(
                plugin,
                0.92,
                0.16,
                2.85,
                2.0,
                0.019,
                0.045,
                0.82,
                Particle.END_ROD
        );
        effect.start(center.clone().add(0.0, 0.02, 0.0));
        activeEffects.put(owner, effect);
        activeCenters.put(owner, center.clone());
    }

    private void stopEffect(UUID owner) {
        FlagHelixEffect effect = activeEffects.remove(owner);
        if (effect != null) effect.stop();
        activeCenters.remove(owner);
    }

    private boolean sameBlock(Location a, Location b) {
        return a.getWorld() == b.getWorld()
                && a.getBlockX() == b.getBlockX()
                && a.getBlockY() == b.getBlockY()
                && a.getBlockZ() == b.getBlockZ();
    }
}
