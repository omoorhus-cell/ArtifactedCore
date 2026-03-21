package org.tekkabyte.artifactedCore.core;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.tekkabyte.artifactedCore.data.DataService;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class PlayerVitalsService {
    private static final int NIGHT_VISION_DURATION_TICKS = PotionEffect.INFINITE_DURATION;
    private static final int NIGHT_VISION_LIGHT_THRESHOLD = 7;

    private final Plugin plugin;
    private final DataService data;
    private final DevModeService devMode;

    private BukkitTask tickTask;
    private BukkitTask focusTask;


    private final Set<UUID> focusing = new HashSet<>();
    private final Map<UUID, Long> focusStartMs = new HashMap<>();
    private final Map<UUID, Long> focusCompleteAtMs = new HashMap<>();
    private final Map<UUID, Long> lastChargeSoundMs = new HashMap<>();


    private static final long FOCUS_CHARGE_MS = 2000L;
    private static final double FOCUS_HEAL_AMOUNT = 6.0D;
    private static final float LOOK_DOWN_PITCH = 85.0F;

    public PlayerVitalsService(Plugin plugin, DataService data, DevModeService devMode) {
        this.plugin = plugin;
        this.data = data;
        this.devMode = devMode;
    }

    public void start() {
        stop();

        tickTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) {
                enforce(p);
            }
        }, 0L, 20L);

        focusTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (devMode.isEnabled(p)) continue;
                handleFocus(p);
            }
        }, 0L, 1L);
    }

    public void stop() {
        if (tickTask != null) tickTask.cancel();
        tickTask = null;

        if (focusTask != null) focusTask.cancel();
        focusTask = null;


        for (Player p : Bukkit.getOnlinePlayers()) {
            p.removePotionEffect(PotionEffectType.BLINDNESS);
            p.removePotionEffect(PotionEffectType.NIGHT_VISION);
        }

        focusing.clear();
        focusStartMs.clear();
        focusCompleteAtMs.clear();
        lastChargeSoundMs.clear();
    }


    public void enforce(Player p) {
        ensureDoubleHealth(p);
        ensureNightVision(p);
        if (devMode.isEnabled(p)) return;

        int coreLevel = data.get(p.getUniqueId()).coreLevel;
        if (p.getLevel() != coreLevel) p.setLevel(coreLevel);
        if (p.getExp() != 1.0f) p.setExp(1.0f);

        if (p.getFoodLevel() != 20) p.setFoodLevel(20);
        if (p.getSaturation() != 0f) p.setSaturation(0f);

    }

    private void ensureNightVision(Player p) {
        PotionEffect current = p.getPotionEffect(PotionEffectType.NIGHT_VISION);
        if (!shouldEnableNightVision(p)) {
            if (isManagedNightVision(current)) {
                p.removePotionEffect(PotionEffectType.NIGHT_VISION);
            }
            return;
        }

        if (isManagedNightVision(current)) {
            return;
        }

        p.addPotionEffect(new PotionEffect(
                PotionEffectType.NIGHT_VISION,
                NIGHT_VISION_DURATION_TICKS,
                0,
                true,
                false,
                false
        ), true);
    }

    private boolean shouldEnableNightVision(Player p) {
        return p != null
                && p.getWorld() != null
                && p.getEyeLocation().getBlock().getLightLevel() <= NIGHT_VISION_LIGHT_THRESHOLD;
    }

    private boolean isManagedNightVision(PotionEffect effect) {
        if (effect == null) {
            return false;
        }

        return effect.getAmplifier() == 0
                && effect.getDuration() > 60
                && effect.isAmbient()
                && !effect.hasParticles()
                && !effect.hasIcon();
    }

    private void ensureDoubleHealth(Player p) {
        AttributeInstance maxHealth = p.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth == null) return;

        if (maxHealth.getBaseValue() != 40.0D) {
            maxHealth.setBaseValue(40.0D);
        }
        if (p.getHealth() > 40.0D) {
            p.setHealth(40.0D);
        }
    }

    public void cancelFocus(Player p) {
        UUID id = p.getUniqueId();
        focusing.remove(id);
        focusStartMs.remove(id);
        focusCompleteAtMs.remove(id);
        lastChargeSoundMs.remove(id);

        p.stopSound(Sound.ENTITY_WITHER_SHOOT);


        p.removePotionEffect(PotionEffectType.BLINDNESS);
    }

    private void handleFocus(Player p) {
        GameMode mode = p.getGameMode();
        if (mode == GameMode.SPECTATOR || mode == GameMode.CREATIVE) {
            cancelFocus(p);
            return;
        }

        AttributeInstance maxHealthAttr = p.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealthAttr == null) return;


        boolean lookingDown = p.getLocation().getPitch() >= LOOK_DOWN_PITCH;
        boolean channeling = p.isSneaking() && lookingDown;

        if (!channeling) {
            if (focusing.contains(p.getUniqueId())) cancelFocus(p);
            return;
        }



        p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 25, 0, true, false, false));

        long now = System.currentTimeMillis();
        UUID id = p.getUniqueId();

        if (!focusing.contains(id)) {
            focusing.add(id);
            focusStartMs.put(id, now);
            focusCompleteAtMs.put(id, now + FOCUS_CHARGE_MS);
            lastChargeSoundMs.put(id, 0L);
        }

        long start = focusStartMs.getOrDefault(id, now);
        long completeAt = focusCompleteAtMs.getOrDefault(id, now + FOCUS_CHARGE_MS);

        double progress = clamp01((now - start) / (double) FOCUS_CHARGE_MS);

        spawnFocusRingMinimal(p, progress);
        playChargeWhoosh(p, progress, now);

        if (now < completeAt) return;


        double maxHealth = maxHealthAttr.getValue();
        double before = p.getHealth();
        double after = Math.min(maxHealth, before + FOCUS_HEAL_AMOUNT);
        if (after > before + 0.0001D) {
            p.setHealth(after);
        }




        if (p.getFireTicks() > 0) p.setFireTicks(0);
        clearOneNegativeEffectExcludingBlindness(p);

        spawnFocusBurstMinimal(p);
        playFocusExplosionSound(p.getLocation(), p);


        focusStartMs.put(id, now);
        focusCompleteAtMs.put(id, now + FOCUS_CHARGE_MS);
        lastChargeSoundMs.put(id, 0L);
    }

    private void clearOneNegativeEffectExcludingBlindness(Player p) {
        for (PotionEffect eff : p.getActivePotionEffects()) {
            PotionEffectType type = eff.getType();
            if (type.equals(PotionEffectType.BLINDNESS)) continue;
            if (isNegative(type)) {
                p.removePotionEffect(type);
                return;
            }
        }
    }

    private boolean isNegative(PotionEffectType type) {
        return type.equals(PotionEffectType.POISON)
                || type.equals(PotionEffectType.WITHER)
                || type.equals(PotionEffectType.INSTANT_DAMAGE)
                || type.equals(PotionEffectType.DARKNESS)
                || type.equals(PotionEffectType.SLOWNESS)
                || type.equals(PotionEffectType.WEAKNESS)
                || type.equals(PotionEffectType.MINING_FATIGUE)
                || type.equals(PotionEffectType.NAUSEA)
                || type.equals(PotionEffectType.HUNGER)
                || type.equals(PotionEffectType.LEVITATION)
                || type.equals(PotionEffectType.UNLUCK);
    }

    private void spawnFocusRingMinimal(Player p, double progress) {
        var world = p.getWorld();
        Location center = p.getLocation().add(0, 0.05, 0);

        double radius = 0.75 - (progress * 0.2);
        int points = 4;

        double spin = System.currentTimeMillis() / 450.0;

        for (int i = 0; i < points; i++) {
            double angle = (Math.PI * 2 * i) / points + spin;
            double x = Math.cos(angle) * radius;
            double z = Math.sin(angle) * radius;

            world.spawnParticle(
                    Particle.END_ROD,
                    center.clone().add(x, 0, z),
                    1,
                    0, 0, 0,
                    0
            );
        }
    }

    private void spawnFocusBurstMinimal(Player p) {
        var world = p.getWorld();
        Location origin = p.getLocation().add(0, 0.9, 0);

        int count = 26;
        double spreadXZ = 0.6;
        double spreadY = 0.9;
        double speed = 0.16;

        world.spawnParticle(
                Particle.END_ROD,
                origin,
                count,
                spreadXZ, spreadY, spreadXZ,
                speed
        );
    }

    private void playChargeWhoosh(Player p, double progress, long nowMs) {
        UUID id = p.getUniqueId();
        long lastMs = lastChargeSoundMs.getOrDefault(id, 0L);

        double curve = Math.pow(progress, 1.6);
        long intervalMs = (long) lerp(260.0, 110.0, curve);

        if (nowMs - lastMs < intervalMs) return;
        lastChargeSoundMs.put(id, nowMs);

        float volume = (float) lerp(0.08, 0.55, curve);
        float pitch = (float) lerp(0.35, 1.15, curve);

        p.playSound(p.getLocation(), Sound.ENTITY_WITHER_SHOOT, volume, pitch);
    }

    private void playFocusExplosionSound(Location at, Player source) {
        var world = at.getWorld();
        if (world == null) return;

        world.playSound(at, Sound.ENTITY_DRAGON_FIREBALL_EXPLODE, SoundCategory.MASTER, 0.9f, 1.0f);
        source.playSound(at, Sound.ENTITY_DRAGON_FIREBALL_EXPLODE, 0.9f, 1.0f);
    }

    private static double clamp01(double v) {
        if (v < 0) return 0;
        if (v > 1) return 1;
        return v;
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }
}
