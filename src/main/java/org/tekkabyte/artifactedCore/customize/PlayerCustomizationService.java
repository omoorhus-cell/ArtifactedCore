package org.tekkabyte.artifactedCore.customize;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.meta.ArmorMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.trim.ArmorTrim;
import org.bukkit.inventory.meta.trim.TrimMaterial;
import org.bukkit.inventory.meta.trim.TrimPattern;
import org.tekkabyte.artifactedCore.data.DataService;
import org.tekkabyte.artifactedCore.data.PlayerState;
import org.tekkabyte.artifactedCore.effects.Effects;

import java.util.List;

public final class PlayerCustomizationService {
    public static final String CUSTOMIZER_PERMISSION = "core.customize";
    public static final String FLAG_CUSTOMIZER_PERMISSION = CUSTOMIZER_PERMISSION + ".flag";
    public static final String PLAYER_CUSTOMIZER_PERMISSION = CUSTOMIZER_PERMISSION + ".player";

    private static final List<KillEffectOption> KILL_EFFECTS = List.of(
            KillEffectOption.NONE,
            KillEffectOption.CELESTIAL_BURST,
            KillEffectOption.LIGHTNING_STRIKE,
            KillEffectOption.SOUL_FLARE,
            KillEffectOption.VOID_BLOOM,
            KillEffectOption.DRAGON_BREATH,
            KillEffectOption.SOLAR_FLARE
    );
    private static final List<DeathEffectOption> DEATH_EFFECTS = List.of(
            DeathEffectOption.NONE,
            DeathEffectOption.TOTEM_REQUIEM,
            DeathEffectOption.ASH_CLOUD,
            DeathEffectOption.FROST_NOVA,
            DeathEffectOption.SHADOW_COLLAPSE,
            DeathEffectOption.HEARTFALL,
            DeathEffectOption.STARFALL
    );
    private static final List<ArmorTrimPatternOption> TRIM_PATTERNS = List.of(
            ArmorTrimPatternOption.SENTRY,
            ArmorTrimPatternOption.DUNE,
            ArmorTrimPatternOption.COAST,
            ArmorTrimPatternOption.WILD,
            ArmorTrimPatternOption.WARD,
            ArmorTrimPatternOption.EYE,
            ArmorTrimPatternOption.VEX,
            ArmorTrimPatternOption.TIDE,
            ArmorTrimPatternOption.SNOUT,
            ArmorTrimPatternOption.RIB,
            ArmorTrimPatternOption.SPIRE,
            ArmorTrimPatternOption.WAYFINDER,
            ArmorTrimPatternOption.SHAPER,
            ArmorTrimPatternOption.SILENCE,
            ArmorTrimPatternOption.RAISER,
            ArmorTrimPatternOption.HOST,
            ArmorTrimPatternOption.FLOW,
            ArmorTrimPatternOption.BOLT
    );
    private static final List<ArmorTrimMaterialOption> TRIM_MATERIALS = List.of(
            ArmorTrimMaterialOption.IRON,
            ArmorTrimMaterialOption.GOLD,
            ArmorTrimMaterialOption.DIAMOND,
            ArmorTrimMaterialOption.EMERALD,
            ArmorTrimMaterialOption.REDSTONE,
            ArmorTrimMaterialOption.LAPIS,
            ArmorTrimMaterialOption.QUARTZ,
            ArmorTrimMaterialOption.AMETHYST,
            ArmorTrimMaterialOption.NETHERITE
    );

    private final DataService data;
    private final Effects effects;

    public PlayerCustomizationService(DataService data, Effects effects) {
        this.data = data;
        this.effects = effects;
    }

    public List<KillEffectOption> killEffects() {
        return KILL_EFFECTS;
    }

    public List<DeathEffectOption> deathEffects() {
        return DEATH_EFFECTS;
    }

    public List<ArmorTrimPatternOption> trimPatterns() {
        return TRIM_PATTERNS;
    }

    public List<ArmorTrimMaterialOption> trimMaterials() {
        return TRIM_MATERIALS;
    }

    public KillEffectOption selectedKillEffect(Player player) {
        KillEffectOption stored = KillEffectOption.fromKey(state(player).selectedKillEffect);
        return canUse(player, stored) ? stored : KillEffectOption.NONE;
    }

    public DeathEffectOption selectedDeathEffect(Player player) {
        DeathEffectOption stored = DeathEffectOption.fromKey(state(player).selectedDeathEffect);
        return canUse(player, stored) ? stored : DeathEffectOption.NONE;
    }

    public ArmorTrimPatternOption selectedTrimPattern(Player player) {
        ArmorTrimPatternOption stored = ArmorTrimPatternOption.fromKey(state(player).selectedArmorTrimPattern);
        return canUse(player, stored) ? stored : ArmorTrimPatternOption.NONE;
    }

    public ArmorTrimMaterialOption selectedTrimMaterial(Player player) {
        ArmorTrimMaterialOption stored = ArmorTrimMaterialOption.fromKey(state(player).selectedArmorTrimMaterial);
        if (canUse(player, stored)) {
            return stored;
        }
        for (ArmorTrimMaterialOption option : TRIM_MATERIALS) {
            if (canUse(player, option)) {
                return option;
            }
        }
        return ArmorTrimMaterialOption.IRON;
    }

    public String currentTrimLabel(Player player) {
        ArmorTrimPatternOption pattern = selectedTrimPattern(player);
        if (pattern == ArmorTrimPatternOption.NONE) {
            return "None";
        }
        ArmorTrimMaterialOption material = selectedTrimMaterial(player);
        if (!canUse(player, material)) {
            return pattern.plainName() + " / Locked Material";
        }
        return pattern.plainName() + " / " + material.plainName();
    }

    public boolean selectKillEffect(Player player, KillEffectOption option) {
        if (!canSelect(player, option)) {
            return false;
        }
        state(player).selectedKillEffect = option.name();
        effects.success(player, "Kill effect set to " + option.plainName() + ".");
        return true;
    }

    public boolean selectDeathEffect(Player player, DeathEffectOption option) {
        if (!canSelect(player, option)) {
            return false;
        }
        state(player).selectedDeathEffect = option.name();
        effects.success(player, "Death effect set to " + option.plainName() + ".");
        return true;
    }

    public boolean selectTrimPattern(Player player, ArmorTrimPatternOption option) {
        if (!canSelect(player, option)) {
            return false;
        }
        state(player).selectedArmorTrimPattern = option.name();
        effects.success(player, option == ArmorTrimPatternOption.NONE
                ? "Armor trim cleared."
                : "Armor trim style set to " + option.plainName() + ".");
        return true;
    }

    public boolean selectTrimMaterial(Player player, ArmorTrimMaterialOption option) {
        if (!canSelect(player, option)) {
            return false;
        }
        state(player).selectedArmorTrimMaterial = option.name();
        effects.success(player, "Armor trim material set to " + option.plainName() + ".");
        return true;
    }

    public void playKillEffect(Player killer, Player victim) {
        if (killer == null || victim == null) return;
        playKillEffect(selectedKillEffect(killer), victim.getLocation());
    }

    public void playDeathEffect(Player victim) {
        if (victim == null) return;
        playDeathEffect(selectedDeathEffect(victim), victim.getLocation());
    }

    public void applySelectedTrim(Player player, ItemMeta meta) {
        if (player == null || !(meta instanceof ArmorMeta armorMeta)) {
            return;
        }

        ArmorTrimPatternOption pattern = selectedTrimPattern(player);
        if (pattern == ArmorTrimPatternOption.NONE) {
            armorMeta.setTrim(null);
            return;
        }

        ArmorTrimMaterialOption material = selectedTrimMaterial(player);
        if (!canUse(player, material)) {
            armorMeta.setTrim(null);
            return;
        }
        armorMeta.setTrim(new ArmorTrim(material.trimMaterial(), pattern.trimPattern()));
    }

    public boolean hasBasePermission(Player player) {
        return player != null && player.hasPermission(PLAYER_CUSTOMIZER_PERMISSION);
    }

    public boolean canUse(Player player, CosmeticOption option) {
        return player != null
                && option != null
                && (option.permission() == null || option.permission().isBlank() || player.hasPermission(option.permission()));
    }

    public boolean canSelect(Player player, CosmeticOption option) {
        if (player == null || option == null) {
            return false;
        }
        if (!hasBasePermission(player)) {
            effects.error(player, "No permission.");
            return false;
        }
        if (!canUse(player, option)) {
            effects.error(player, "You do not have permission for " + option.plainName() + ".");
            return false;
        }
        return true;
    }

    private PlayerState state(Player player) {
        return data.get(player.getUniqueId());
    }

    private void playKillEffect(KillEffectOption option, Location location) {
        World world = world(location);
        if (world == null || option == null) return;

        Location center = centered(location);
        switch (option) {
            case NONE -> {
            }
            case CELESTIAL_BURST -> {
                world.spawnParticle(Particle.FIREWORK, center, 30, 0.45, 0.45, 0.45, 0.08);
                world.spawnParticle(Particle.END_ROD, center, 24, 0.55, 0.55, 0.55, 0.02);
                world.playSound(center, Sound.ENTITY_FIREWORK_ROCKET_BLAST, 0.9f, 1.2f);
            }
            case LIGHTNING_STRIKE -> {
                world.strikeLightningEffect(center);
                world.spawnParticle(Particle.ELECTRIC_SPARK, center, 28, 0.45, 0.65, 0.45, 0.15);
                world.playSound(center, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 0.45f, 1.35f);
            }
            case SOUL_FLARE -> {
                world.spawnParticle(Particle.SOUL_FIRE_FLAME, center, 36, 0.4, 0.7, 0.4, 0.01);
                world.spawnParticle(Particle.SMALL_FLAME, center, 18, 0.3, 0.45, 0.3, 0.01);
                world.playSound(center, Sound.ENTITY_BLAZE_SHOOT, 0.8f, 0.8f);
            }
            case VOID_BLOOM -> {
                world.spawnParticle(Particle.PORTAL, center, 48, 0.55, 0.8, 0.55, 0.35);
                world.spawnParticle(Particle.END_ROD, center, 12, 0.25, 0.35, 0.25, 0.01);
                world.playSound(center, Sound.ENTITY_ENDERMAN_TELEPORT, 0.9f, 0.7f);
            }
            case DRAGON_BREATH -> {
                world.spawnParticle(Particle.DRAGON_BREATH, center, 42, 0.55, 0.55, 0.55, 0.02);
                world.spawnParticle(Particle.ENCHANT, center, 20, 0.4, 0.5, 0.4, 0.2);
                world.playSound(center, Sound.ENTITY_ENDER_DRAGON_FLAP, 0.75f, 1.3f);
            }
            case SOLAR_FLARE -> {
                world.spawnParticle(Particle.FLAME, center, 32, 0.4, 0.55, 0.4, 0.03);
                world.spawnParticle(Particle.WAX_ON, center, 28, 0.45, 0.45, 0.45, 0.01);
                world.playSound(center, Sound.ITEM_FIRECHARGE_USE, 0.9f, 1.25f);
            }
        }
    }

    private void playDeathEffect(DeathEffectOption option, Location location) {
        World world = world(location);
        if (world == null || option == null) return;

        Location center = centered(location);
        switch (option) {
            case NONE -> {
            }
            case TOTEM_REQUIEM -> {
                world.spawnParticle(Particle.TOTEM_OF_UNDYING, center, 40, 0.45, 0.8, 0.45, 0.15);
                world.spawnParticle(Particle.END_ROD, center, 14, 0.3, 0.5, 0.3, 0.02);
                world.playSound(center, Sound.ITEM_TOTEM_USE, 0.8f, 0.75f);
            }
            case ASH_CLOUD -> {
                world.spawnParticle(Particle.ASH, center, 44, 0.55, 0.45, 0.55, 0.02);
                world.spawnParticle(Particle.SMOKE, center, 18, 0.4, 0.3, 0.4, 0.02);
                world.playSound(center, Sound.BLOCK_FIRE_EXTINGUISH, 0.8f, 0.8f);
            }
            case FROST_NOVA -> {
                world.spawnParticle(Particle.SNOWFLAKE, center, 38, 0.75, 0.55, 0.75, 0.03);
                world.spawnParticle(Particle.END_ROD, center, 10, 0.2, 0.2, 0.2, 0.01);
                world.playSound(center, Sound.BLOCK_GLASS_BREAK, 0.7f, 1.5f);
            }
            case SHADOW_COLLAPSE -> {
                world.spawnParticle(Particle.SMOKE, center, 36, 0.6, 0.4, 0.6, 0.04);
                world.spawnParticle(Particle.PORTAL, center, 24, 0.45, 0.35, 0.45, 0.2);
                world.playSound(center, Sound.ENTITY_WITHER_HURT, 0.6f, 0.7f);
            }
            case HEARTFALL -> {
                world.spawnParticle(Particle.HEART, center, 18, 0.45, 0.55, 0.45, 0.02);
                world.spawnParticle(Particle.END_ROD, center, 18, 0.3, 0.45, 0.3, 0.01);
                world.playSound(center, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.85f, 1.2f);
            }
            case STARFALL -> {
                world.spawnParticle(Particle.END_ROD, center, 34, 0.55, 0.7, 0.55, 0.04);
                world.spawnParticle(Particle.FIREWORK, center, 20, 0.45, 0.45, 0.45, 0.02);
                world.playSound(center, Sound.ENTITY_FIREWORK_ROCKET_TWINKLE, 0.9f, 1.1f);
            }
        }
    }

    private World world(Location location) {
        return location == null ? null : location.getWorld();
    }

    private Location centered(Location location) {
        return location == null ? null : location.clone().add(0.0, 0.6, 0.0);
    }

    public interface CosmeticOption {
        String permission();
        String plainName();
        String styledName();
        Material icon();
    }

    public enum KillEffectOption implements CosmeticOption {
        NONE(null, "None", "&#94A3B8&lNO KILL EFFECT", Material.BARRIER),
        CELESTIAL_BURST("core.customize.kill.celestial_burst", "Celestial Burst", "&#FDE68A&lCELESTIAL BURST", Material.FIREWORK_STAR),
        LIGHTNING_STRIKE("core.customize.kill.lightning_strike", "Lightning Strike", "&#60A5FA&lLIGHTNING STRIKE", Material.LIGHTNING_ROD),
        SOUL_FLARE("core.customize.kill.soul_flare", "Soul Flare", "&#A855F7&lSOUL FLARE", Material.SOUL_TORCH),
        VOID_BLOOM("core.customize.kill.void_bloom", "Void Bloom", "&#7C3AED&lVOID BLOOM", Material.CHORUS_FRUIT),
        DRAGON_BREATH("core.customize.kill.dragon_breath", "Dragon Breath", "&#EC4899&lDRAGON BREATH", Material.DRAGON_BREATH),
        SOLAR_FLARE("core.customize.kill.solar_flare", "Solar Flare", "&#F59E0B&lSOLAR FLARE", Material.BLAZE_POWDER);

        private final String permission;
        private final String plainName;
        private final String styledName;
        private final Material icon;

        KillEffectOption(String permission, String plainName, String styledName, Material icon) {
            this.permission = permission;
            this.plainName = plainName;
            this.styledName = styledName;
            this.icon = icon;
        }

        public static KillEffectOption fromKey(String key) {
            try {
                return valueOf(key == null ? "NONE" : key.trim().toUpperCase());
            } catch (IllegalArgumentException ignored) {
                return NONE;
            }
        }

        @Override
        public String permission() { return permission; }

        @Override
        public String plainName() { return plainName; }

        @Override
        public String styledName() { return styledName; }

        @Override
        public Material icon() { return icon; }
    }

    public enum DeathEffectOption implements CosmeticOption {
        NONE(null, "None", "&#94A3B8&lNO DEATH EFFECT", Material.BARRIER),
        TOTEM_REQUIEM("core.customize.death.totem_requiem", "Totem Requiem", "&#22C55E&lTOTEM REQUIEM", Material.TOTEM_OF_UNDYING),
        ASH_CLOUD("core.customize.death.ash_cloud", "Ash Cloud", "&#F97316&lASH CLOUD", Material.CAMPFIRE),
        FROST_NOVA("core.customize.death.frost_nova", "Frost Nova", "&#93C5FD&lFROST NOVA", Material.POWDER_SNOW_BUCKET),
        SHADOW_COLLAPSE("core.customize.death.shadow_collapse", "Shadow Collapse", "&#64748B&lSHADOW COLLAPSE", Material.WITHER_ROSE),
        HEARTFALL("core.customize.death.heartfall", "Heartfall", "&#FB7185&lHEARTFALL", Material.PINK_PETALS),
        STARFALL("core.customize.death.starfall", "Starfall", "&#FDE68A&lSTARFALL", Material.NETHER_STAR);

        private final String permission;
        private final String plainName;
        private final String styledName;
        private final Material icon;

        DeathEffectOption(String permission, String plainName, String styledName, Material icon) {
            this.permission = permission;
            this.plainName = plainName;
            this.styledName = styledName;
            this.icon = icon;
        }

        public static DeathEffectOption fromKey(String key) {
            try {
                return valueOf(key == null ? "NONE" : key.trim().toUpperCase());
            } catch (IllegalArgumentException ignored) {
                return NONE;
            }
        }

        @Override
        public String permission() { return permission; }

        @Override
        public String plainName() { return plainName; }

        @Override
        public String styledName() { return styledName; }

        @Override
        public Material icon() { return icon; }
    }

    public enum ArmorTrimPatternOption implements CosmeticOption {
        NONE(null, "None", "&#94A3B8&lNO TRIM", Material.BARRIER, null),
        SENTRY("core.customize.trim.pattern.sentry", "Sentry", "&#CBD5E1&lSENTRY", Material.SENTRY_ARMOR_TRIM_SMITHING_TEMPLATE, TrimPattern.SENTRY),
        DUNE("core.customize.trim.pattern.dune", "Dune", "&#F59E0B&lDUNE", Material.DUNE_ARMOR_TRIM_SMITHING_TEMPLATE, TrimPattern.DUNE),
        COAST("core.customize.trim.pattern.coast", "Coast", "&#38BDF8&lCOAST", Material.COAST_ARMOR_TRIM_SMITHING_TEMPLATE, TrimPattern.COAST),
        WILD("core.customize.trim.pattern.wild", "Wild", "&#84CC16&lWILD", Material.WILD_ARMOR_TRIM_SMITHING_TEMPLATE, TrimPattern.WILD),
        WARD("core.customize.trim.pattern.ward", "Ward", "&#22C55E&lWARD", Material.WARD_ARMOR_TRIM_SMITHING_TEMPLATE, TrimPattern.WARD),
        EYE("core.customize.trim.pattern.eye", "Eye", "&#F97316&lEYE", Material.EYE_ARMOR_TRIM_SMITHING_TEMPLATE, TrimPattern.EYE),
        VEX("core.customize.trim.pattern.vex", "Vex", "&#C084FC&lVEX", Material.VEX_ARMOR_TRIM_SMITHING_TEMPLATE, TrimPattern.VEX),
        TIDE("core.customize.trim.pattern.tide", "Tide", "&#60A5FA&lTIDE", Material.TIDE_ARMOR_TRIM_SMITHING_TEMPLATE, TrimPattern.TIDE),
        SNOUT("core.customize.trim.pattern.snout", "Snout", "&#FB7185&lSNOUT", Material.SNOUT_ARMOR_TRIM_SMITHING_TEMPLATE, TrimPattern.SNOUT),
        RIB("core.customize.trim.pattern.rib", "Rib", "&#E5E7EB&lRIB", Material.RIB_ARMOR_TRIM_SMITHING_TEMPLATE, TrimPattern.RIB),
        SPIRE("core.customize.trim.pattern.spire", "Spire", "&#A78BFA&lSPIRE", Material.SPIRE_ARMOR_TRIM_SMITHING_TEMPLATE, TrimPattern.SPIRE),
        WAYFINDER("core.customize.trim.pattern.wayfinder", "Wayfinder", "&#FDE68A&lWAYFINDER", Material.WAYFINDER_ARMOR_TRIM_SMITHING_TEMPLATE, TrimPattern.WAYFINDER),
        SHAPER("core.customize.trim.pattern.shaper", "Shaper", "&#2DD4BF&lSHAPER", Material.SHAPER_ARMOR_TRIM_SMITHING_TEMPLATE, TrimPattern.SHAPER),
        SILENCE("core.customize.trim.pattern.silence", "Silence", "&#94A3B8&lSILENCE", Material.SILENCE_ARMOR_TRIM_SMITHING_TEMPLATE, TrimPattern.SILENCE),
        RAISER("core.customize.trim.pattern.raiser", "Raiser", "&#FB923C&lRAISER", Material.RAISER_ARMOR_TRIM_SMITHING_TEMPLATE, TrimPattern.RAISER),
        HOST("core.customize.trim.pattern.host", "Host", "&#F87171&lHOST", Material.HOST_ARMOR_TRIM_SMITHING_TEMPLATE, TrimPattern.HOST),
        FLOW("core.customize.trim.pattern.flow", "Flow", "&#67E8F9&lFLOW", Material.FLOW_ARMOR_TRIM_SMITHING_TEMPLATE, TrimPattern.FLOW),
        BOLT("core.customize.trim.pattern.bolt", "Bolt", "&#FACC15&lBOLT", Material.BOLT_ARMOR_TRIM_SMITHING_TEMPLATE, TrimPattern.BOLT);

        private final String permission;
        private final String plainName;
        private final String styledName;
        private final Material icon;
        private final TrimPattern trimPattern;

        ArmorTrimPatternOption(String permission, String plainName, String styledName, Material icon, TrimPattern trimPattern) {
            this.permission = permission;
            this.plainName = plainName;
            this.styledName = styledName;
            this.icon = icon;
            this.trimPattern = trimPattern;
        }

        public static ArmorTrimPatternOption fromKey(String key) {
            try {
                return valueOf(key == null ? "NONE" : key.trim().toUpperCase());
            } catch (IllegalArgumentException ignored) {
                return NONE;
            }
        }

        public TrimPattern trimPattern() { return trimPattern; }

        @Override
        public String permission() { return permission; }

        @Override
        public String plainName() { return plainName; }

        @Override
        public String styledName() { return styledName; }

        @Override
        public Material icon() { return icon; }
    }

    public enum ArmorTrimMaterialOption implements CosmeticOption {
        IRON("core.customize.trim.material.iron", "Iron", "&#CBD5E1&lIRON", Material.IRON_INGOT, TrimMaterial.IRON),
        GOLD("core.customize.trim.material.gold", "Gold", "&#F59E0B&lGOLD", Material.GOLD_INGOT, TrimMaterial.GOLD),
        DIAMOND("core.customize.trim.material.diamond", "Diamond", "&#38BDF8&lDIAMOND", Material.DIAMOND, TrimMaterial.DIAMOND),
        EMERALD("core.customize.trim.material.emerald", "Emerald", "&#22C55E&lEMERALD", Material.EMERALD, TrimMaterial.EMERALD),
        REDSTONE("core.customize.trim.material.redstone", "Redstone", "&#EF4444&lREDSTONE", Material.REDSTONE, TrimMaterial.REDSTONE),
        LAPIS("core.customize.trim.material.lapis", "Lapis", "&#2563EB&lLAPIS", Material.LAPIS_LAZULI, TrimMaterial.LAPIS),
        QUARTZ("core.customize.trim.material.quartz", "Quartz", "&#F8FAFC&lQUARTZ", Material.QUARTZ, TrimMaterial.QUARTZ),
        AMETHYST("core.customize.trim.material.amethyst", "Amethyst", "&#C084FC&lAMETHYST", Material.AMETHYST_SHARD, TrimMaterial.AMETHYST),
        NETHERITE("core.customize.trim.material.netherite", "Netherite", "&#78716C&lNETHERITE", Material.NETHERITE_INGOT, TrimMaterial.NETHERITE);

        private final String permission;
        private final String plainName;
        private final String styledName;
        private final Material icon;
        private final TrimMaterial trimMaterial;

        ArmorTrimMaterialOption(String permission, String plainName, String styledName, Material icon, TrimMaterial trimMaterial) {
            this.permission = permission;
            this.plainName = plainName;
            this.styledName = styledName;
            this.icon = icon;
            this.trimMaterial = trimMaterial;
        }

        public static ArmorTrimMaterialOption fromKey(String key) {
            try {
                return valueOf(key == null ? "IRON" : key.trim().toUpperCase());
            } catch (IllegalArgumentException ignored) {
                return IRON;
            }
        }

        public TrimMaterial trimMaterial() { return trimMaterial; }

        @Override
        public String permission() { return permission; }

        @Override
        public String plainName() { return plainName; }

        @Override
        public String styledName() { return styledName; }

        @Override
        public Material icon() { return icon; }
    }
}
