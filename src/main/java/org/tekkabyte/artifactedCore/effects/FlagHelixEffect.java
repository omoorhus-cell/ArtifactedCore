package org.tekkabyte.artifactedCore.effects;

import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;

public final class FlagHelixEffect {
    private final Plugin plugin;
    private final double startRadius;
    private final double endRadius;
    private final double height;
    private final double turns;
    private final double risePerTick;
    private final double angularSpeed;
    private final double maxProgress;
    private final Particle particle;
    private final Object particleData;

    private BukkitRunnable task;
    private Location center;
    private double progress;
    private double angle;

    public FlagHelixEffect(Plugin plugin,
                           double startRadius,
                           double endRadius,
                           double height,
                           double turns,
                           double risePerTick,
                           double angularSpeed,
                           double maxProgress,
                           Particle particle) {
        this(plugin, startRadius, endRadius, height, turns, risePerTick, angularSpeed, maxProgress, particle, null);
    }

    public FlagHelixEffect(Plugin plugin,
                           double startRadius,
                           double endRadius,
                           double height,
                           double turns,
                           double risePerTick,
                           double angularSpeed,
                           double maxProgress,
                           Particle particle,
                           Object particleData) {
        this.plugin = plugin;
        this.startRadius = Math.max(0.05, startRadius);
        this.endRadius = Math.max(0.01, Math.min(this.startRadius - 0.01, endRadius));
        this.height = Math.max(0.2, height);
        this.turns = Math.max(0.2, turns);
        this.risePerTick = Math.max(0.002, risePerTick);
        this.angularSpeed = Math.max(0.01, angularSpeed);
        this.maxProgress = Math.max(0.05, Math.min(1.0, maxProgress));
        this.particle = particle;
        this.particleData = particleData;
    }

    public void start(Location center) {
        stop();
        this.center = center == null ? null : center.clone();
        this.progress = 0.0;
        this.angle = 0.0;
        if (this.center == null || this.center.getWorld() == null) {
            return;
        }
        task = new BukkitRunnable() {
            @Override
            public void run() {
                if (FlagHelixEffect.this.center == null || FlagHelixEffect.this.center.getWorld() == null) {
                    stop();
                    return;
                }
                render();
            }
        };
        task.runTaskTimer(plugin, 0L, 1L);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
        }
        task = null;
    }

    private void render() {
        World world = center.getWorld();
        if (world == null) {
            return;
        }
        double t = progress;
        double y = center.getY() + (height * t);
        double r = startRadius + ((endRadius - startRadius) * t);
        double theta = angle + ((Math.PI * 2.0) * turns * t);

        double x1 = center.getX() + (Math.cos(theta) * r);
        double z1 = center.getZ() + (Math.sin(theta) * r);
        double x2 = center.getX() + (Math.cos(theta + Math.PI) * r);
        double z2 = center.getZ() + (Math.sin(theta + Math.PI) * r);

        if (particleData == null) {
            world.spawnParticle(particle, x1, y, z1, 1, 0, 0, 0, 0.0);
            world.spawnParticle(particle, x2, y, z2, 1, 0, 0, 0, 0.0);
        } else {
            world.spawnParticle(particle, x1, y, z1, 1, 0, 0, 0, 0.0, particleData);
            world.spawnParticle(particle, x2, y, z2, 1, 0, 0, 0, 0.0, particleData);
        }

        progress += risePerTick;
        angle += angularSpeed;
        if (progress >= maxProgress) {
            progress = 0.0;
            angle += Math.PI * 0.25;
        }
    }
}
