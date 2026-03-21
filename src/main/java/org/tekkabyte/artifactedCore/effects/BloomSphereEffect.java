package org.tekkabyte.artifactedCore.effects;

import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;

public final class BloomSphereEffect {
    private final Plugin plugin;
    private final double baseRadius;
    private final double height;
    private final int petalCount;
    private final double twistStrength;
    private final double spinSpeed;
    private final Particle particleType;
    private final Object particleData;

    private BukkitRunnable task;
    private Location center;

    private double spinPhase = 0.0;
    private double risePhase = 0.0;
    private int frameTick = 0;

    public BloomSphereEffect(Plugin plugin,
                             double baseRadius,
                             double height,
                             int petalCount,
                             double twistStrength,
                             double spinSpeed,
                             Particle particleType) {
        this(plugin, baseRadius, height, petalCount, twistStrength, spinSpeed, particleType, null);
    }

    public BloomSphereEffect(Plugin plugin,
                             double baseRadius,
                             double height,
                             int petalCount,
                             double twistStrength,
                             double spinSpeed,
                             Particle particleType,
                             Object particleData) {
        this.plugin = plugin;
        this.baseRadius = Math.max(0.1, baseRadius);
        this.height = Math.max(0.2, height);
        this.petalCount = Math.max(1, petalCount);
        this.twistStrength = twistStrength;
        this.spinSpeed = spinSpeed;
        this.particleType = particleType;
        this.particleData = particleData;
    }

    public void start(Location center) {
        stop();
        this.center = center == null ? null : center.clone();
        if (this.center == null || this.center.getWorld() == null) return;

        task = new BukkitRunnable() {
            @Override
            public void run() {
                if (BloomSphereEffect.this.center == null || BloomSphereEffect.this.center.getWorld() == null) {
                    stop();
                    return;
                }
                renderFrame();
            }
        };
        task.runTaskTimer(plugin, 0L, 1L);
    }

    public void stop() {
        if (task != null) task.cancel();
        task = null;
    }

    private void renderFrame() {
        World world = center.getWorld();
        if (world == null) return;

        frameTick++;
        spinPhase += spinSpeed;
        risePhase = (risePhase + 0.012) % 1.0;


        int trailPoints = 4;
        double[] cardinalAngles = new double[] {
                0.0,
                Math.PI * 0.5,
                Math.PI,
                Math.PI * 1.5
        };
        for (int i = 0; i < trailPoints; i++) {

            if ((frameTick + i) % 4 == 0) continue;


            double laneOffset = (i / (double) trailPoints) * 0.30;
            double u = (risePhase + laneOffset) % 1.0;
            double y = u * height;
            double t = y / height;

            double radius = radialProfile(y, t);
            if (radius <= 0.001) continue;

            double localTwist = (twistStrength * t) + spinPhase;
            double petalAmplitude = radius * (0.08 + (0.14 * (1.0 - t)));


            double laneBase = cardinalAngles[i];
            double baseAngle = laneBase + localTwist;
            double dirX = Math.cos(baseAngle);
            double dirZ = Math.sin(baseAngle);
            double perpX = -dirZ;
            double perpZ = dirX;

            double theta = laneBase + (u * 0.70) + (spinPhase * 0.5);
            double petal = Math.sin((petalCount * theta) + (t * Math.PI * 2.0));
            double radialOut = Math.max(0.0, radius + (petalAmplitude * petal));


            double swayPhase = (i % 2 == 0) ? 0.0 : (Math.PI * 0.5);
            double sway = (baseRadius * 0.32 * (1.0 - (0.35 * t)))
                    * Math.sin((u * Math.PI * 2.0) + swayPhase);

            double x = center.getX() + (dirX * radialOut) + (perpX * sway);
            double z = center.getZ() + (dirZ * radialOut) + (perpZ * sway);
            double yLift = height * 0.10 * t;
            if (particleData == null) {
                world.spawnParticle(particleType, x, center.getY() + y + yLift, z, 1, 0, 0, 0, 0.0);
            } else {
                world.spawnParticle(particleType, x, center.getY() + y + yLift, z, 1, 0, 0, 0, 0.0, particleData);
            }
        }
    }

    private double radialProfile(double y, double t) {
        double baseZone = height * 0.42;
        if (y <= baseZone) {

            double u = y / baseZone;
            double v = u - 1.0;
            return baseRadius * Math.sqrt(Math.max(0.0, 1.0 - (v * v)));
        }


        double u = (y - baseZone) / Math.max(0.0001, (height - baseZone));
        double taper = Math.pow(1.0 - u, 0.78);

        return baseRadius * (0.12 + (0.88 * taper)) * (1.0 - (0.12 * t));
    }

    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
