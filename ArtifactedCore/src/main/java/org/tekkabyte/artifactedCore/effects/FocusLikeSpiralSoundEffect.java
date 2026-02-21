package org.tekkabyte.artifactedCore.effects;

import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

public final class FocusLikeSpiralSoundEffect {
    private final Plugin plugin;
    private final Location origin;
    private final int durationTicks;
    private final float startPitch;
    private final float endPitch;
    private final float startVolume;
    private final float endVolume;
    private final int startIntervalTicks;
    private final int endIntervalTicks;

    private BukkitTask task;
    private boolean running;
    private int tick;
    private int nextPlayTick;

    public FocusLikeSpiralSoundEffect(Plugin plugin, Location origin) {
        this(plugin, origin, 26, 0.6f, 1.3f, 0.3f, 1.2f, 4, 1);
    }

    public FocusLikeSpiralSoundEffect(
            Plugin plugin,
            Location origin,
            int durationTicks,
            float startPitch,
            float endPitch,
            float startVolume,
            float endVolume,
            int startIntervalTicks,
            int endIntervalTicks
    ) {
        if (plugin == null) throw new IllegalArgumentException("plugin cannot be null");
        if (origin == null || origin.getWorld() == null) throw new IllegalArgumentException("origin/world cannot be null");
        if (durationTicks <= 0) throw new IllegalArgumentException("durationTicks must be > 0");
        if (startIntervalTicks <= 0 || endIntervalTicks <= 0) throw new IllegalArgumentException("interval ticks must be > 0");
        this.plugin = plugin;
        this.origin = origin.clone();
        this.durationTicks = durationTicks;
        this.startPitch = startPitch;
        this.endPitch = endPitch;
        this.startVolume = startVolume;
        this.endVolume = endVolume;
        this.startIntervalTicks = startIntervalTicks;
        this.endIntervalTicks = endIntervalTicks;
    }

    public synchronized void start() {
        cancel();
        running = true;
        tick = 0;
        nextPlayTick = 0;
        task = new BukkitRunnable() {
            @Override
            public void run() {
                if (!running) {
                    cancelInternal();
                    return;
                }
                World world = origin.getWorld();
                if (world == null) {
                    cancel();
                    return;
                }

                float progress = Math.min(1.0f, tick / (float) durationTicks);
                float eased = easeInOut(progress);
                float tighten = (float) Math.pow(eased, 1.45);

                if (tick >= nextPlayTick) {
                    playLayeredPulse(world, tighten);
                    int interval = Math.max(1, Math.round(lerp(startIntervalTicks, endIntervalTicks, tighten)));
                    nextPlayTick = tick + interval;
                }

                if (tick >= durationTicks) {
                    playRelease(world);
                    playMaskingTail();
                    cancel();
                    return;
                }
                if (tick == durationTicks - 1) {
                    playMaskingLead(world);
                }

                tick++;
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    public synchronized void cancel() {
        running = false;
        cancelInternal();
    }

    public synchronized boolean isRunning() {
        return running;
    }

    private void cancelInternal() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    private void playLayeredPulse(World world, float tighten) {
        float vol = lerp(startVolume, endVolume, (float) Math.pow(tighten, 1.1));
        float pitch = lerp(startPitch, endPitch, tighten);
        float wobble = (float) Math.sin(tick * (0.22 + (tighten * 0.12))) * (0.035f - (tighten * 0.012f));

        float mainPitch = clamp(pitch + wobble, 0.3f, 2.0f);
        float lowPitch = clamp((pitch * 0.73f) - 0.03f, 0.3f, 2.0f);
        float highPitch = clamp(pitch + 0.48f + (tighten * 0.08f), 0.3f, 2.0f);

        float mainVol = vol;
        float lowVol = vol * 0.40f;
        float highVol = vol * 0.24f;

        world.playSound(origin, Sound.BLOCK_PORTAL_TRIGGER, mainVol, mainPitch);
        world.playSound(origin, Sound.BLOCK_PORTAL_TRIGGER, lowVol, lowPitch);
        world.playSound(origin, Sound.BLOCK_PORTAL_TRIGGER, highVol, highPitch);
    }

    private void playRelease(World world) {
        world.playSound(origin, Sound.BLOCK_PORTAL_TRIGGER, endVolume * 1.10f, clamp(endPitch + 0.12f, 0.3f, 2.0f));
        world.playSound(origin, Sound.BLOCK_PORTAL_TRIGGER, endVolume * 0.75f, clamp(endPitch + 0.32f, 0.3f, 2.0f));
        world.playSound(origin, Sound.BLOCK_PORTAL_TRIGGER, endVolume * 0.55f, clamp((endPitch * 0.75f), 0.3f, 2.0f));
    }

    private void playMaskingTail() {
        World world = origin.getWorld();
        if (world == null) return;
        world.playSound(origin, "entity.dragon_fireball.explode", 1.15f, 0.92f);
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            World w = origin.getWorld();
            if (w == null) return;
            w.playSound(origin, "entity.dragon_fireball.explode", 0.85f, 0.78f);
        }, 2L);
    }

    private void playMaskingLead(World world) {
        world.playSound(origin, "entity.dragon_fireball.explode", 0.55f, 1.18f);
    }

    private static float easeInOut(float t) {
        return t * t * (3.0f - 2.0f * t);
    }

    private static float lerp(float a, float b, float t) {
        return a + ((b - a) * t);
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
