package org.tekkabyte.artifactedCore.flag;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.TileState;
import org.bukkit.block.banner.Pattern;
import org.bukkit.block.banner.PatternType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BannerMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.tekkabyte.artifactedCore.core.DevModeService;
import org.tekkabyte.artifactedCore.customize.PlayerCustomizationService;
import org.tekkabyte.artifactedCore.data.DataService;
import org.tekkabyte.artifactedCore.data.PlayerState;
import org.tekkabyte.artifactedCore.effects.Effects;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public final class FlagItemService {
    public static final int FLAG_SLOT = 4;
    public static final String FLAG_COLOR_PERMISSION_PREFIX = PlayerCustomizationService.CUSTOMIZER_PERMISSION + ".flag.color.";
    public static final String FLAG_PATTERN_PERMISSION_PREFIX = PlayerCustomizationService.CUSTOMIZER_PERMISSION + ".flag.pattern.";
    public static final String FLAG_SPECIAL_PATTERN_PERMISSION_PREFIX = PlayerCustomizationService.CUSTOMIZER_PERMISSION + ".flag.pattern.specials.";
    public static final String RANDOM_BANNER_COLOR = "RANDOM";
    private static final int MAX_CUSTOM_PATTERNS = 3;
    private static final List<DyeColor> COLOR_OPTIONS = List.of(
            DyeColor.WHITE, DyeColor.LIGHT_GRAY, DyeColor.GRAY, DyeColor.BLACK,
            DyeColor.BROWN, DyeColor.RED, DyeColor.ORANGE, DyeColor.YELLOW,
            DyeColor.LIME, DyeColor.GREEN, DyeColor.CYAN, DyeColor.LIGHT_BLUE,
            DyeColor.BLUE, DyeColor.PURPLE, DyeColor.MAGENTA, DyeColor.PINK
    );
    private static final List<PatternType> PATTERN_OPTIONS = List.of(
            PatternType.BORDER,
            PatternType.CIRCLE,
            PatternType.RHOMBUS,
            PatternType.STRIPE_CENTER,
            PatternType.STRIPE_MIDDLE,
            PatternType.STRAIGHT_CROSS,
            PatternType.CROSS,
            PatternType.TRIANGLE_TOP,
            PatternType.TRIANGLE_BOTTOM,
            PatternType.TRIANGLES_TOP,
            PatternType.TRIANGLES_BOTTOM,
            PatternType.HALF_HORIZONTAL,
            PatternType.HALF_HORIZONTAL_BOTTOM,
            PatternType.HALF_VERTICAL,
            PatternType.HALF_VERTICAL_RIGHT,
            PatternType.GRADIENT,
            PatternType.GRADIENT_UP,
            PatternType.BRICKS,
            PatternType.CURLY_BORDER,
            PatternType.DIAGONAL_LEFT,
            PatternType.DIAGONAL_RIGHT,
            PatternType.DIAGONAL_UP_LEFT,
            PatternType.DIAGONAL_UP_RIGHT,
            PatternType.SMALL_STRIPES,
            PatternType.SQUARE_BOTTOM_LEFT,
            PatternType.SQUARE_BOTTOM_RIGHT,
            PatternType.SQUARE_TOP_LEFT,
            PatternType.SQUARE_TOP_RIGHT,
            PatternType.STRIPE_BOTTOM,
            PatternType.STRIPE_DOWNLEFT,
            PatternType.STRIPE_DOWNRIGHT,
            PatternType.STRIPE_LEFT,
            PatternType.STRIPE_RIGHT,
            PatternType.STRIPE_TOP,
            PatternType.CREEPER,
            PatternType.FLOWER,
            PatternType.GLOBE,
            PatternType.MOJANG,
            PatternType.PIGLIN,
            PatternType.SKULL,
            PatternType.FLOW,
            PatternType.GUSTER
    );
    private static final List<PatternType> SPECIAL_PATTERN_OPTIONS = List.of(
            PatternType.CREEPER,
            PatternType.FLOWER,
            PatternType.GLOBE,
            PatternType.MOJANG,
            PatternType.PIGLIN,
            PatternType.SKULL,
            PatternType.FLOW,
            PatternType.GUSTER
    );
    private static final List<String> FLAG_LORE_LINES = List.of(
            "&8ᴄᴏʀᴇ",
            "&7",
            "&#53CFFFℹ&f Place to begin profiting income!"
    );

    private final Plugin plugin;
    private final DataService data;
    private final Effects effects;
    private final DevModeService devMode;
    private final NamespacedKey flagKey;
    private final NamespacedKey placedCoreTokenKey;
    private final NamespacedKey coreKey;
    private final NamespacedKey ownerKey;
    private final NamespacedKey randomColorKey;
    private BukkitTask enforcementTask;

    public FlagItemService(Plugin plugin, DataService data, Effects effects, DevModeService devMode) {
        this.plugin = plugin;
        this.data = data;
        this.effects = effects;
        this.devMode = devMode;
        this.flagKey = new NamespacedKey(plugin, "core_flag");
        this.placedCoreTokenKey = new NamespacedKey(plugin, "core_placed_token");
        this.coreKey = new NamespacedKey(plugin, "is_core");
        this.ownerKey = new NamespacedKey(plugin, "owner");
        this.randomColorKey = new NamespacedKey(plugin, "random_color");
    }

    public boolean isFlag(ItemStack it) {
        if (it == null || it.getType() == Material.AIR) return false;
        ItemMeta meta = it.getItemMeta();
        if (meta == null) return false;
        Byte b = meta.getPersistentDataContainer().get(flagKey, PersistentDataType.BYTE);
        return b != null && b == (byte) 1;
    }

    public boolean isPlacedCoreToken(ItemStack it) {
        if (it == null || it.getType() != Material.NETHER_STAR) return false;
        ItemMeta meta = it.getItemMeta();
        if (meta == null) return false;
        Byte b = meta.getPersistentDataContainer().get(placedCoreTokenKey, PersistentDataType.BYTE);
        return b != null && b == (byte) 1;
    }

    public ItemStack createFlagFor(UUID uuid) {
        return createFlagFor(uuid, null);
    }

    private ItemStack createFlagFor(UUID uuid, DyeColor preferredRandomColor) {
        Player player = Bukkit.getPlayer(uuid);
        boolean randomColorMode = usesRandomBannerColor(uuid);
        boolean randomizedInventoryFlag = (player != null && !hasBasePermission(player)) || randomColorMode;
        DyeColor color;
        if (randomizedInventoryFlag) {
            color = preferredRandomColor != null ? preferredRandomColor : randomInventoryColor(player);
        } else {
            color = getBannerColor(uuid);
        }
        ItemStack it = new ItemStack(bannerMaterial(color), 1);

        BannerMeta meta = (BannerMeta) it.getItemMeta();
        meta.getPersistentDataContainer().set(flagKey, PersistentDataType.BYTE, (byte) 1);
        meta.getPersistentDataContainer().set(ownerKey, PersistentDataType.STRING, uuid.toString());
        meta.setPatterns(player != null && !hasBasePermission(player) ? List.of() : getPatterns(uuid));
        markRandomColor(meta, randomColorMode);
        meta.setUnbreakable(true);
        meta.addItemFlags(
                org.bukkit.inventory.ItemFlag.HIDE_UNBREAKABLE,
                org.bukkit.inventory.ItemFlag.HIDE_ENCHANTS,
                org.bukkit.inventory.ItemFlag.HIDE_ATTRIBUTES,
                org.bukkit.inventory.ItemFlag.HIDE_ADDITIONAL_TOOLTIP
        );
        applyFlagPresentation(meta);

        it.setItemMeta(meta);
        return it;
    }

    public DyeColor bannerColorFromItem(ItemStack item) {
        if (item == null) {
            return DyeColor.WHITE;
        }

        Material type = item.getType();
        String name = type.name();
        if (!name.endsWith("_BANNER") || name.endsWith("_WALL_BANNER")) {
            return DyeColor.WHITE;
        }

        String rawColor = name.substring(0, name.length() - "_BANNER".length());
        return safeDye(rawColor);
    }

    public List<Pattern> patternsFromItem(ItemStack item) {
        if (item == null || !(item.getItemMeta() instanceof BannerMeta meta)) {
            return List.of();
        }
        return List.copyOf(meta.getPatterns());
    }

    public void setAppearanceFromItem(UUID uuid, ItemStack item) {
        if (usesRandomBannerColor(item)) {
            setRandomBannerColor(uuid, patternsFromItem(item));
            return;
        }
        setAppearance(uuid, bannerColorFromItem(item), patternsFromItem(item));
    }

    public boolean hasBasePermission(Player player) {
        return player != null && player.hasPermission(PlayerCustomizationService.FLAG_CUSTOMIZER_PERMISSION);
    }

    public boolean usesRandomBannerColor(Player player) {
        return player != null && usesRandomBannerColor(player.getUniqueId());
    }

    public boolean usesRandomBannerColor(UUID uuid) {
        if (uuid == null) {
            return false;
        }
        String value = data.get(uuid).bannerColor;
        return value == null || value.isBlank() || RANDOM_BANNER_COLOR.equalsIgnoreCase(value);
    }

    public boolean usesRandomBannerColor(ItemStack item) {
        if (item == null || !(item.getItemMeta() instanceof BannerMeta meta)) {
            return false;
        }
        Byte marker = meta.getPersistentDataContainer().get(randomColorKey, PersistentDataType.BYTE);
        return marker != null && marker == (byte) 1;
    }

    public List<DyeColor> colorOptions() {
        return COLOR_OPTIONS;
    }

    public List<PatternType> patternOptions() {
        return PATTERN_OPTIONS;
    }

    public String colorPermission(DyeColor color) {
        DyeColor resolved = color == null ? DyeColor.CYAN : color;
        return FLAG_COLOR_PERMISSION_PREFIX + resolved.name().toLowerCase(Locale.ROOT);
    }

    public String patternPermission(PatternType patternType) {
        PatternType resolved = patternType == null ? PatternType.BORDER : patternType;
        String key = resolved.getKey().getKey();
        if (SPECIAL_PATTERN_OPTIONS.contains(resolved)) {
            return FLAG_SPECIAL_PATTERN_PERMISSION_PREFIX + key;
        }
        return FLAG_PATTERN_PERMISSION_PREFIX + key;
    }

    public boolean canUseColor(Player player, DyeColor color) {
        return hasBasePermission(player) && color != null && player.hasPermission(colorPermission(color));
    }

    public boolean canUsePattern(Player player, PatternType patternType) {
        return hasBasePermission(player) && patternType != null && player.hasPermission(patternPermission(patternType));
    }

    public void ensureFlagPinned(Player p) {
        if (devMode.isEnabled(p)) return;
        PlayerState st = data.get(p.getUniqueId());
        boolean hasCorePlaced = hasIntactCorePlaced(st);

        if (hasCorePlaced) {
            removeAllFlags(p);
            removeAllPlacedTokens(p);
            return;
        }

        removeAllPlacedTokens(p);

        int firstFlagSlot = -1;
        for (int i = 0; i < p.getInventory().getSize(); i++) {
            ItemStack it = p.getInventory().getItem(i);
            if (!isFlag(it)) continue;
            if (firstFlagSlot == -1) {
                firstFlagSlot = i;
            } else {
                p.getInventory().setItem(i, null);
            }
        }
        if (firstFlagSlot != -1) {
            if (hasBasePermission(p)) {
                ItemStack existingFlag = p.getInventory().getItem(firstFlagSlot);
                if (shouldRefreshExistingFlag(p, existingFlag)) {
                    DyeColor preservedRandomColor = usesRandomBannerColor(p.getUniqueId())
                            && existingFlag != null
                            && usesRandomBannerColor(existingFlag)
                            ? bannerColorFromItem(existingFlag)
                            : null;
                    p.getInventory().setItem(firstFlagSlot, createFlagFor(p.getUniqueId(), preservedRandomColor));
                }
            }
            return;
        }

        int empty = p.getInventory().firstEmpty();
        int targetSlot = empty != -1 ? empty : FLAG_SLOT;
        p.getInventory().setItem(targetSlot, createFlagFor(p.getUniqueId()));
    }

    public DyeColor safeDye(String name) {
        try {
            return DyeColor.valueOf(name.toUpperCase(Locale.ROOT));
        } catch (Exception e) {
            return DyeColor.WHITE;
        }
    }

    public DyeColor getBannerColor(UUID uuid) {
        Player player = Bukkit.getPlayer(uuid);
        if (player != null) {
            return getBannerColor(player);
        }
        PlayerState st = data.get(uuid);
        if (usesRandomBannerColor(uuid)) {
            return randomBannerColor();
        }

        DyeColor color = safeDye(st.bannerColor);
        st.bannerColor = color.name();
        return color;
    }

    public DyeColor getBannerColor(Player player) {
        return sanitizeAppearance(player).color();
    }

    public List<Pattern> getPatterns(UUID uuid) {
        Player player = Bukkit.getPlayer(uuid);
        if (player != null) {
            return getPatterns(player);
        }
        PlayerState st = data.get(uuid);
        return deserializePatterns(st.bannerPatterns);
    }

    public List<Pattern> getPatterns(Player player) {
        return sanitizeAppearance(player).patterns();
    }

    public void setAppearance(UUID uuid, DyeColor color, List<Pattern> patterns) {
        PlayerState st = data.get(uuid);
        DyeColor resolved = color == null ? DyeColor.WHITE : color;
        st.bannerColor = resolved.name();
        st.bannerPatterns = serializePatterns(patterns);
        Player player = Bukkit.getPlayer(uuid);
        if (player != null) {
            sanitizeAppearance(player);
        }
    }

    public void setRandomBannerColor(UUID uuid, List<Pattern> patterns) {
        PlayerState st = data.get(uuid);
        st.bannerColor = RANDOM_BANNER_COLOR;
        st.bannerPatterns = serializePatterns(patterns);
        Player player = Bukkit.getPlayer(uuid);
        if (player != null) {
            sanitizeAppearance(player);
        }
    }

    public void updatePlayerBannerColor(UUID uuid, DyeColor color) {
        setAppearance(uuid, color, getPatterns(uuid));
    }

    public int maxCustomPatterns() {
        return MAX_CUSTOM_PATTERNS;
    }

    public Material bannerMaterial(DyeColor color) {
        DyeColor resolved = color == null ? DyeColor.WHITE : color;
        return Material.valueOf(resolved.name() + "_BANNER");
    }

    public void startEnforcementTask() {
        stopEnforcementTask();
        enforcementTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) {
                ensureFlagPinned(p);
            }
        }, 20L, 20L * 2L);
    }

    public void stopEnforcementTask() {
        if (enforcementTask != null) enforcementTask.cancel();
        enforcementTask = null;
    }

    private boolean hasIntactCorePlaced(PlayerState st) {
        if (st.coreLocation == null || st.coreLocation.getWorld() == null) {
            clearCoreReference(st);
            return false;
        }

        Block block = st.coreLocation.getBlock();
        Material type = block.getType();
        String name = type.name();
        if (!name.endsWith("_BANNER") || name.endsWith("_WALL_BANNER")) {
            clearCoreReference(st);
            return false;
        }

        if (!(block.getState() instanceof TileState tileState)) {
            clearCoreReference(st);
            return false;
        }

        Byte coreMarker = tileState.getPersistentDataContainer().get(coreKey, PersistentDataType.BYTE);
        if (coreMarker == null || coreMarker != (byte) 1) {
            clearCoreReference(st);
            return false;
        }

        String ownerRaw = tileState.getPersistentDataContainer().get(ownerKey, PersistentDataType.STRING);
        if (ownerRaw == null) {
            clearCoreReference(st);
            return false;
        }

        try {
            UUID owner = UUID.fromString(ownerRaw);
            if (!owner.equals(st.uuid)) {
                clearCoreReference(st);
                return false;
            }
        } catch (IllegalArgumentException ex) {
            clearCoreReference(st);
            return false;
        }
        return true;
    }

    private void clearCoreReference(PlayerState st) {
        st.coreLocation = null;
        st.coreSupportWorld = null;
        st.coreSupportX = 0;
        st.coreSupportY = 0;
        st.coreSupportZ = 0;
        st.coreSupportBlockData = null;
    }

    private void removeAllFlags(Player p) {
        for (int i = 0; i < p.getInventory().getSize(); i++) {
            ItemStack it = p.getInventory().getItem(i);
            if (isFlag(it)) p.getInventory().setItem(i, null);
        }
    }

    private void removeAllPlacedTokens(Player p) {
        for (int i = 0; i < p.getInventory().getSize(); i++) {
            ItemStack it = p.getInventory().getItem(i);
            if (isPlacedCoreToken(it)) p.getInventory().setItem(i, null);
        }
    }

    private boolean shouldRefreshExistingFlag(Player player, ItemStack existingFlag) {
        if (!isFlag(existingFlag) || !flagBelongsTo(existingFlag, player.getUniqueId())) {
            return true;
        }

        String desiredPatterns = serializePatterns(getPatterns(player));
        String existingPatterns = serializePatterns(patternsFromItem(existingFlag));
        if (!desiredPatterns.equals(existingPatterns)) {
            return true;
        }

        if (usesRandomBannerColor(player.getUniqueId())) {
            return !usesRandomBannerColor(existingFlag);
        }

        return usesRandomBannerColor(existingFlag) || bannerColorFromItem(existingFlag) != getBannerColor(player);
    }

    private boolean flagBelongsTo(ItemStack item, UUID owner) {
        if (item == null || owner == null || !(item.getItemMeta() instanceof BannerMeta meta)) {
            return false;
        }
        String rawOwner = meta.getPersistentDataContainer().get(ownerKey, PersistentDataType.STRING);
        if (rawOwner == null || rawOwner.isBlank()) {
            return false;
        }
        try {
            return owner.equals(UUID.fromString(rawOwner));
        } catch (IllegalArgumentException ignored) {
            return false;
        }
    }

    private void applyFlagPresentation(ItemMeta meta) {
        meta.displayName(effects.mm("&#53CFFFCore Flag"));
        if (FLAG_LORE_LINES.isEmpty()) {
            meta.lore(null);
            return;
        }

        List<Component> lore = new ArrayList<>();
        for (String line : FLAG_LORE_LINES) {
            lore.add(effects.mm(line));
        }
        meta.lore(lore);
    }

    private DyeColor randomBannerColor() {
        if (COLOR_OPTIONS.isEmpty()) return DyeColor.WHITE;
        return COLOR_OPTIONS.get(ThreadLocalRandom.current().nextInt(COLOR_OPTIONS.size()));
    }

    private DyeColor randomInventoryColor(Player player) {
        if (player == null || !hasBasePermission(player)) {
            return randomBannerColor();
        }

        List<DyeColor> allowed = new ArrayList<>();
        for (DyeColor option : COLOR_OPTIONS) {
            if (canUseColor(player, option)) {
                allowed.add(option);
            }
        }
        if (allowed.isEmpty()) {
            return DyeColor.WHITE;
        }
        return allowed.get(ThreadLocalRandom.current().nextInt(allowed.size()));
    }

    private Appearance sanitizeAppearance(Player player) {
        if (player == null) {
            return new Appearance(DyeColor.WHITE, List.of());
        }

        PlayerState st = data.get(player.getUniqueId());
        boolean randomColorMode = usesRandomBannerColor(player);
        DyeColor storedColor = randomColorMode
                ? randomInventoryColor(player)
                : safeDye(st.bannerColor);
        DyeColor resolvedColor = resolveAllowedColor(player, storedColor);
        List<Pattern> resolvedPatterns = resolveAllowedPatterns(player, deserializePatterns(st.bannerPatterns), resolvedColor);

        st.bannerColor = randomColorMode ? RANDOM_BANNER_COLOR : resolvedColor.name();
        st.bannerPatterns = serializePatterns(resolvedPatterns);
        return new Appearance(resolvedColor, resolvedPatterns);
    }

    private DyeColor resolveAllowedColor(Player player, DyeColor storedColor) {
        if (!hasBasePermission(player)) {
            return DyeColor.WHITE;
        }
        if (canUseColor(player, storedColor)) {
            return storedColor;
        }
        for (DyeColor option : COLOR_OPTIONS) {
            if (canUseColor(player, option)) {
                return option;
            }
        }
        return DyeColor.WHITE;
    }

    private List<Pattern> resolveAllowedPatterns(Player player, List<Pattern> storedPatterns, DyeColor baseColor) {
        if (!hasBasePermission(player) || storedPatterns == null || storedPatterns.isEmpty()) {
            return List.of();
        }

        List<Pattern> resolved = new ArrayList<>();
        for (Pattern pattern : storedPatterns) {
            if (pattern == null || pattern.getPattern() == null || pattern.getColor() == null) {
                continue;
            }
            if (!canUsePattern(player, pattern.getPattern())) {
                continue;
            }

            DyeColor layerColor = canUseColor(player, pattern.getColor())
                    ? pattern.getColor()
                    : firstAllowedPatternColor(player, baseColor);
            if (layerColor == null) {
                continue;
            }

            resolved.add(new Pattern(layerColor, pattern.getPattern()));
            if (resolved.size() >= MAX_CUSTOM_PATTERNS) {
                break;
            }
        }
        return List.copyOf(resolved);
    }

    private DyeColor firstAllowedPatternColor(Player player, DyeColor baseColor) {
        DyeColor preferred = defaultPatternColor(baseColor);
        if (canUseColor(player, preferred)) {
            return preferred;
        }
        for (DyeColor option : COLOR_OPTIONS) {
            if (canUseColor(player, option)) {
                return option;
            }
        }
        return null;
    }

    private DyeColor defaultPatternColor(DyeColor baseColor) {
        return baseColor == DyeColor.WHITE ? DyeColor.BLACK : DyeColor.WHITE;
    }

    private List<Pattern> deserializePatterns(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }

        List<Pattern> out = new ArrayList<>();
        for (String token : raw.split(";")) {
            if (token == null || token.isBlank()) continue;

            String[] parts = token.split("\\|", 2);
            if (parts.length != 2) continue;

            try {
                PatternType type = PatternType.valueOf(parts[0].trim().toUpperCase(Locale.ROOT));
                DyeColor color = DyeColor.valueOf(parts[1].trim().toUpperCase(Locale.ROOT));
                out.add(new Pattern(color, type));
            } catch (IllegalArgumentException ignored) {
            }

            if (out.size() >= MAX_CUSTOM_PATTERNS) {
                break;
            }
        }
        return List.copyOf(out);
    }

    private String serializePatterns(List<Pattern> patterns) {
        if (patterns == null || patterns.isEmpty()) {
            return "";
        }

        List<String> out = new ArrayList<>();
        for (Pattern pattern : patterns) {
            if (pattern == null || pattern.getPattern() == null || pattern.getColor() == null) continue;
            out.add(pattern.getPattern().getKey().getKey().toUpperCase(Locale.ROOT) + "|" + pattern.getColor().name());
            if (out.size() >= MAX_CUSTOM_PATTERNS) {
                break;
            }
        }
        return String.join(";", out);
    }

    private void markRandomColor(BannerMeta meta, boolean randomColor) {
        if (meta == null) {
            return;
        }
        if (randomColor) {
            meta.getPersistentDataContainer().set(randomColorKey, PersistentDataType.BYTE, (byte) 1);
        } else {
            meta.getPersistentDataContainer().remove(randomColorKey);
        }
    }

    private record Appearance(DyeColor color, List<Pattern> patterns) {
    }
}
