package org.tekkabyte.artifactedCore.core;

import org.bukkit.Color;
import org.bukkit.DyeColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.tekkabyte.artifactedCore.customize.PlayerCustomizationService;
import org.tekkabyte.artifactedCore.data.DataService;
import org.tekkabyte.artifactedCore.data.PlayerState;
import org.tekkabyte.artifactedCore.effects.BloomSphereEffect;
import org.tekkabyte.artifactedCore.effects.Effects;
import org.tekkabyte.artifactedCore.effects.FlagHelixEffect;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class CoreAuraService {
    private static final double HEAL_POOL_RADIUS = 6.0d;
    private static final int HEAL_POOL_RADIUS_SQUARED = 36;
    private static final int HEAL_POOL_DURATION_TICKS = 40;
    public static final String AURA_TYPE_PERMISSION_PREFIX = PlayerCustomizationService.FLAG_CUSTOMIZER_PERMISSION + ".aura.type.";
    public static final String AURA_COLOR_PERMISSION_PREFIX = PlayerCustomizationService.FLAG_CUSTOMIZER_PERMISSION + ".aura.color.";

    private final Plugin plugin;
    private final DataService data;
    private final CoreService cores;
    private final Effects effects;

    private final Map<UUID, ActiveAuraEffect> activeEffects = new HashMap<>();
    private final Map<UUID, Location> activeCenters = new HashMap<>();
    private final Map<UUID, AuraConfigKey> activeConfigs = new HashMap<>();

    private BukkitTask syncTask;

    public CoreAuraService(Plugin plugin, DataService data, CoreService cores, Effects effects) {
        this.plugin = plugin;
        this.data = data;
        this.cores = cores;
        this.effects = effects;
    }

    public List<AuraStyle> styles() {
        return List.of(AuraStyle.values());
    }

    public List<AuraStyle> visibleStyles(Player player) {
        List<AuraStyle> visible = new java.util.ArrayList<>();
        for (AuraStyle style : AuraStyle.values()) {
            if (canUseStyle(player, style)) {
                visible.add(style);
            }
        }
        return List.copyOf(visible);
    }

    public List<AuraColor> colors() {
        return List.of(AuraColor.values());
    }

    public List<AuraColor> visibleColors(Player player) {
        List<AuraColor> visible = new java.util.ArrayList<>();
        for (AuraColor color : AuraColor.values()) {
            if (canUseColor(player, color)) {
                visible.add(color);
            }
        }
        return List.copyOf(visible);
    }

    public AuraStyle selectedStyle(Player player) {
        return player == null ? AuraStyle.HELIX : resolveAllowedStyle(player, selectedStyle(player.getUniqueId()));
    }

    public AuraColor selectedColor(Player player) {
        return player == null ? AuraColor.WHITE : resolveAllowedColor(player, selectedColor(player.getUniqueId()));
    }

    public AuraStyle selectedStyle(UUID uuid) {
        if (uuid == null) return AuraStyle.HELIX;
        return AuraStyle.fromKey(data.get(uuid).selectedCoreAuraStyle);
    }

    public AuraColor selectedColor(UUID uuid) {
        if (uuid == null) return AuraColor.WHITE;
        return AuraColor.fromKey(data.get(uuid).selectedCoreAuraColor);
    }

    public boolean selectStyle(Player player, AuraStyle style) {
        if (player == null || style == null) return false;
        if (!player.hasPermission(PlayerCustomizationService.FLAG_CUSTOMIZER_PERMISSION)) {
            effects.error(player, "No permission.");
            return false;
        }
        if (!canUseStyle(player, style)) {
            effects.error(player, "No permission.");
            return false;
        }

        data.get(player.getUniqueId()).selectedCoreAuraStyle = style.name();
        refreshOwner(player.getUniqueId());
        effects.success(player, "Core effect style set to " + style.plainName() + ".");
        return true;
    }

    public boolean selectColor(Player player, AuraColor color) {
        if (player == null || color == null) return false;
        if (!player.hasPermission(PlayerCustomizationService.FLAG_CUSTOMIZER_PERMISSION)) {
            effects.error(player, "No permission.");
            return false;
        }
        if (!canUseColor(player, color)) {
            effects.error(player, "No permission.");
            return false;
        }

        data.get(player.getUniqueId()).selectedCoreAuraColor = color.name();
        refreshOwner(player.getUniqueId());
        effects.success(player, "Core effect color set to " + color.plainName() + ".");
        return true;
    }

    public void start() {
        stop();
        syncTask = plugin.getServer().getScheduler().runTaskTimer(plugin, this::sync, 0L, 20L);
    }

    public void stop() {
        if (syncTask != null) syncTask.cancel();
        syncTask = null;

        for (ActiveAuraEffect effect : activeEffects.values()) {
            effect.stop();
        }
        activeEffects.clear();
        activeCenters.clear();
        activeConfigs.clear();
    }

    public void refreshOwner(UUID owner) {
        if (owner == null) return;
        stopEffect(owner);

        PlayerState st = data.get(owner);
        if (st.coreLocation == null || st.coreLocation.getWorld() == null) return;
        if (!cores.isCoreBlock(st.coreLocation.getBlock())) return;

        startEffect(owner, st.coreLocation.clone().add(0.5, 0.05, 0.5), configKey(owner));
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
            AuraConfigKey config = configKey(owner);
            AuraConfigKey prevConfig = activeConfigs.get(owner);

            if (center.getWorld() != null) {
                center.getWorld().playSound(center, Sound.BLOCK_BEACON_AMBIENT, 0.12f, 1.4f);
            }

            applyHealPool(owner, st.coreLocation);

            if (prevCenter == null || !sameBlock(prevCenter, center) || !config.equals(prevConfig)) {
                stopEffect(owner);
                startEffect(owner, center, config);
            }
        }

        Set<UUID> toStop = new HashSet<>(activeEffects.keySet());
        toStop.removeAll(seen);
        for (UUID owner : toStop) {
            stopEffect(owner);
        }
    }

    private void startEffect(UUID owner, Location center, AuraConfigKey config) {
        ActiveAuraEffect effect = createEffect(config, center);
        activeEffects.put(owner, effect);
        activeCenters.put(owner, center.clone());
        activeConfigs.put(owner, config);
    }

    private ActiveAuraEffect createEffect(AuraConfigKey config, Location center) {
        ParticleSpec particleSpec = particleSpec(config.color);
        switch (config.style) {
            case HELIX -> {
                FlagHelixEffect effect = new FlagHelixEffect(
                        plugin,
                        0.92,
                        0.16,
                        2.85,
                        2.0,
                        0.019,
                        0.045,
                        0.82,
                        particleSpec.particle(),
                        particleSpec.data()
                );
                effect.start(center.clone().add(0.0, 0.02, 0.0));
                return effect::stop;
            }
            case BLOOM -> {
                BloomSphereEffect effect = new BloomSphereEffect(
                        plugin,
                        0.92,
                        2.45,
                        5,
                        1.55,
                        0.08,
                        particleSpec.particle(),
                        particleSpec.data()
                );
                effect.start(center.clone().add(0.0, 0.06, 0.0));
                return effect::stop;
            }
            case CROWN -> {
                FlagHelixEffect effect = new FlagHelixEffect(
                        plugin,
                        0.72,
                        0.34,
                        1.7,
                        3.4,
                        0.024,
                        0.095,
                        1.0,
                        particleSpec.particle(),
                        particleSpec.data()
                );
                effect.start(center.clone().add(0.0, 0.22, 0.0));
                return effect::stop;
            }
        }
        throw new IllegalStateException("Unhandled aura style " + config.style);
    }

    private ParticleSpec particleSpec(AuraColor color) {
        if (color == AuraColor.WHITE) {
            return new ParticleSpec(Particle.END_ROD, null);
        }
        return new ParticleSpec(Particle.DUST, new Particle.DustOptions(color.color(), 1.1f));
    }

    private void applyHealPool(UUID owner, Location coreLocation) {
        var st = data.get(owner);
        if (!PrestigeService.hasHealPool(st)) return;

        Player player = plugin.getServer().getPlayer(owner);
        if (player == null || !player.isOnline() || player.isDead()) return;
        if (player.getWorld() != coreLocation.getWorld()) return;

        Location center = coreLocation.clone().add(0.5, 0.5, 0.5);
        if (player.getLocation().distanceSquared(center) > HEAL_POOL_RADIUS_SQUARED) return;

        player.addPotionEffect(new PotionEffect(
                PotionEffectType.REGENERATION,
                HEAL_POOL_DURATION_TICKS,
                0,
                true,
                false,
                false
        ));
    }

    private AuraConfigKey configKey(UUID owner) {
        return new AuraConfigKey(selectedStyle(owner), selectedColor(owner));
    }

    private void stopEffect(UUID owner) {
        ActiveAuraEffect effect = activeEffects.remove(owner);
        if (effect != null) effect.stop();
        activeCenters.remove(owner);
        activeConfigs.remove(owner);
    }

    private boolean sameBlock(Location a, Location b) {
        return a.getWorld() == b.getWorld()
                && a.getBlockX() == b.getBlockX()
                && a.getBlockY() == b.getBlockY()
                && a.getBlockZ() == b.getBlockZ();
    }

    public String stylePermission(AuraStyle style) {
        AuraStyle resolved = style == null ? AuraStyle.HELIX : style;
        return AURA_TYPE_PERMISSION_PREFIX + resolved.name().toLowerCase(Locale.ROOT);
    }

    public String colorPermission(AuraColor color) {
        AuraColor resolved = color == null ? AuraColor.WHITE : color;
        return AURA_COLOR_PERMISSION_PREFIX + resolved.name().toLowerCase(Locale.ROOT);
    }

    public boolean canUseStyle(Player player, AuraStyle style) {
        return player != null
                && player.hasPermission(PlayerCustomizationService.FLAG_CUSTOMIZER_PERMISSION)
                && style != null
                && player.hasPermission(stylePermission(style));
    }

    public boolean canUseColor(Player player, AuraColor color) {
        return player != null
                && player.hasPermission(PlayerCustomizationService.FLAG_CUSTOMIZER_PERMISSION)
                && color != null
                && player.hasPermission(colorPermission(color));
    }

    private AuraStyle resolveAllowedStyle(Player player, AuraStyle storedStyle) {
        if (player == null) {
            return AuraStyle.HELIX;
        }
        if (canUseStyle(player, storedStyle)) {
            return storedStyle;
        }
        for (AuraStyle style : AuraStyle.values()) {
            if (canUseStyle(player, style)) {
                return style;
            }
        }
        return AuraStyle.HELIX;
    }

    private AuraColor resolveAllowedColor(Player player, AuraColor storedColor) {
        if (player == null) {
            return AuraColor.WHITE;
        }
        if (canUseColor(player, storedColor)) {
            return storedColor;
        }
        for (AuraColor color : AuraColor.values()) {
            if (canUseColor(player, color)) {
                return color;
            }
        }
        return AuraColor.WHITE;
    }

    private interface ActiveAuraEffect {
        void stop();
    }

    private record AuraConfigKey(AuraStyle style, AuraColor color) {
    }

    private record ParticleSpec(Particle particle, Object data) {
    }

    public enum AuraStyle {
        HELIX("Helix", "&#93C5FD&lHELIX", Material.END_ROD),
        BLOOM("Bloom", "&#F9A8D4&lBLOOM", Material.CHORUS_FLOWER),
        CROWN("Crown", "&#C4B5FD&lCROWN", Material.AMETHYST_SHARD);

        private final String plainName;
        private final String styledName;
        private final Material icon;

        AuraStyle(String plainName, String styledName, Material icon) {
            this.plainName = plainName;
            this.styledName = styledName;
            this.icon = icon;
        }

        public String plainName() {
            return plainName;
        }

        public String styledName() {
            return styledName;
        }

        public Material icon() {
            return icon;
        }

        public static AuraStyle fromKey(String key) {
            if (key == null || key.isBlank()) return HELIX;
            try {
                return AuraStyle.valueOf(key.trim().toUpperCase());
            } catch (IllegalArgumentException ignored) {
                return HELIX;
            }
        }
    }

    public enum AuraColor {
        WHITE("White", DyeColor.WHITE),
        LIGHT_GRAY("Light Gray", DyeColor.LIGHT_GRAY),
        GRAY("Gray", DyeColor.GRAY),
        BLACK("Black", DyeColor.BLACK),
        BROWN("Brown", DyeColor.BROWN),
        RED("Red", DyeColor.RED),
        ORANGE("Orange", DyeColor.ORANGE),
        YELLOW("Yellow", DyeColor.YELLOW),
        LIME("Lime", DyeColor.LIME),
        GREEN("Green", DyeColor.GREEN),
        CYAN("Cyan", DyeColor.CYAN),
        LIGHT_BLUE("Light Blue", DyeColor.LIGHT_BLUE),
        BLUE("Blue", DyeColor.BLUE),
        PURPLE("Purple", DyeColor.PURPLE),
        MAGENTA("Magenta", DyeColor.MAGENTA),
        PINK("Pink", DyeColor.PINK);

        private final String plainName;
        private final DyeColor dyeColor;

        AuraColor(String plainName, DyeColor dyeColor) {
            this.plainName = plainName;
            this.dyeColor = dyeColor;
        }

        public String plainName() {
            return plainName;
        }

        public DyeColor dyeColor() {
            return dyeColor;
        }

        public Color color() {
            return dyeColor.getColor();
        }

        public Material icon() {
            return Material.valueOf(dyeColor.name() + "_DYE");
        }

        public static AuraColor fromKey(String key) {
            if (key == null || key.isBlank()) return WHITE;
            try {
                return AuraColor.valueOf(key.trim().toUpperCase());
            } catch (IllegalArgumentException ignored) {
                return WHITE;
            }
        }
    }
}
