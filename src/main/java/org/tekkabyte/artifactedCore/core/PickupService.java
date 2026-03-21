package org.tekkabyte.artifactedCore.core;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.tekkabyte.artifactedCore.data.DataService;
import org.tekkabyte.artifactedCore.data.PlayerState;
import org.tekkabyte.artifactedCore.effects.Effects;
import org.tekkabyte.artifactedCore.flag.FlagItemService;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class PickupService {
    private final Plugin plugin;
    private final DataService data;
    private final FlagItemService flags;
    private final Effects effects;
    private final CoreService cores;

    private final Map<Location, PickupTask> active = new HashMap<>();

    private static final int PICKUP_SECONDS = 25;

    public PickupService(Plugin plugin, DataService data, FlagItemService flags, Effects effects, CoreService cores) {
        this.plugin = plugin;
        this.data = data;
        this.flags = flags;
        this.effects = effects;
        this.cores = cores;
    }

    public boolean isPickupActiveAt(Location blockLoc) {
        return active.containsKey(blockLoc);
    }

    public void cancelPickupAt(Location blockLoc) {
        PickupTask t = active.remove(blockLoc);
        if (t != null) t.stop();
    }

    public boolean tryStartPickup(Player p, Block coreBlock) {
        UUID uuid = p.getUniqueId();
        PlayerState st = data.get(uuid);

        if (st.coreLocation == null) return false;
        if (!st.coreLocation.getBlock().getLocation().equals(coreBlock.getLocation())) return false;
        if (!cores.isCoreBlock(coreBlock)) return false;

        Location loc = coreBlock.getLocation();
        if (active.containsKey(loc)) {
            effects.error(p, "Core pickup already in progress.");
            return true;
        }

        PickupTask task = new PickupTask(p.getUniqueId(), loc);
        active.put(loc, task);
        task.start();

        if (loc.getWorld() != null) {
            loc.getWorld().playSound(loc.clone().add(0.5, 0.5, 0.5), Sound.BLOCK_BEACON_POWER_SELECT, 0.45f, 1.25f);
        }
        effects.success(p, "Picking up core...");
        return true;
    }

    private final class PickupTask {
        private final UUID owner;
        private final Location loc;
        private int remaining = PICKUP_SECONDS;
        private int elapsedSeconds = 0;
        private BukkitTask timer;
        private BukkitTask particles;

        PickupTask(UUID owner, Location loc) {
            this.owner = owner;
            this.loc = loc;
        }

        void start() {
            particles = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
                Block b = loc.getBlock();
                if (!cores.isCoreBlock(b)) return;
                Location c = loc.clone().add(0.5, 0.4, 0.5);
                c.getWorld().spawnParticle(Particle.END_ROD, c, 2, 0.25, 0.1, 0.25, 0.0);
                c.getWorld().spawnParticle(Particle.DUST_PLUME, c, 1, 0.2, 0.1, 0.2, 0.0);
            }, 0L, 2L);

            timer = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
                Block b = loc.getBlock();
                if (!cores.isCoreBlock(b)) {
                    stop();
                    active.remove(loc);
                    return;
                }

                Player p = Bukkit.getPlayer(owner);
                if (p != null && p.isOnline()) {
                    effects.actionbarPriority(p, Effects.MAIN + "⏳ Picking up core... " + remaining + "s", 1200L);
                    if (elapsedSeconds > 0 && (elapsedSeconds % 3) == 0) {
                        Location soundAt = loc.clone().add(0.5, 0.5, 0.5);
                        if (soundAt.getWorld() != null) {
                            soundAt.getWorld().playSound(soundAt, Sound.BLOCK_BEACON_POWER_SELECT, 0.35f, 1.35f);
                        }
                        p.playSound(p.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, 0.25f, 1.35f);
                    }
                }

                elapsedSeconds++;
                remaining--;
                if (remaining < 0) {
                    cores.removeCoreAndRestore(owner);

                    Player p2 = Bukkit.getPlayer(owner);
                    if (p2 != null && p2.isOnline()) {
                        flags.ensureFlagPinned(p2);
                        p2.playSound(p2.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.6f, 1.8f);
                        effects.success(p2, "Core picked up.");
                    }

                    stop();
                    active.remove(loc);
                }
            }, 0L, 20L);
        }

        void stop() {
            if (timer != null) timer.cancel();
            if (particles != null) particles.cancel();
            timer = null;
            particles = null;
        }
    }
}
