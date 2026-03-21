package org.tekkabyte.artifactedCore.gui;

import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.bukkit.block.banner.Pattern;
import org.bukkit.block.banner.PatternType;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BannerMeta;
import org.tekkabyte.artifactedCore.effects.Effects;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class BannerCustomizerGui {
    private static final int PREVIEW_SLOT = 31;
    private static final int RANDOM_COLOR_SLOT = 16;
    private static final int BACK_SLOT = 45;
    private static final int CLEAR_PATTERNS_SLOT = 53;
    private static final int[] COLOR_SLOTS = {
            0, 1, 2, 3, 4, 5, 6, 7,
            8, 9, 10, 11, 12, 13, 14, 15
    };
    private static final int[] LAYER_SLOTS = {47, 49, 51};

    private final GuiManager manager;

    public BannerCustomizerGui(GuiManager manager) {
        this.manager = manager;
    }

    public Inventory build(GuiManager.GuiHolder holder, Player player) {
        Inventory inv = GuiUtil.createGuiInventory(holder, 54, Effects.MAIN + "&#53CFFF&lBANNER CUSTOMIZER");
        DyeColor baseColor = manager.flags().getBannerColor(player);
        List<Pattern> patterns = manager.flags().getPatterns(player);
        List<DyeColor> colorOptions = visibleColors(player);
        boolean randomColorMode = manager.flags().usesRandomBannerColor(player);

        inv.setItem(PREVIEW_SLOT, previewItem(baseColor, patterns, randomColorMode));
        inv.setItem(BACK_SLOT, GuiUtil.backButton(Effects.MAIN, Effects.MAIN));
        inv.setItem(CLEAR_PATTERNS_SLOT, clearPatternsItem(patterns));
        inv.setItem(RANDOM_COLOR_SLOT, randomColorItem(baseColor, randomColorMode));

        for (int i = 0; i < COLOR_SLOTS.length && i < colorOptions.size(); i++) {
            DyeColor option = colorOptions.get(i);
            inv.setItem(COLOR_SLOTS[i], colorItem(option, !randomColorMode && option == baseColor));
        }

        for (int i = 0; i < LAYER_SLOTS.length; i++) {
            inv.setItem(LAYER_SLOTS[i], layerItem(player, baseColor, patterns, i));
        }

        return inv;
    }

    public void onClick(Player player, InventoryClickEvent event) {
        if (!manager.canOpenFlagCustomization(player)) {
            manager.effects().error(player, "No permission.");
            player.closeInventory();
            return;
        }

        int slot = event.getRawSlot();
        DyeColor baseColor = manager.flags().getBannerColor(player);
        List<Pattern> patterns = new ArrayList<>(manager.flags().getPatterns(player));
        List<DyeColor> colorOptions = visibleColors(player);
        boolean randomColorMode = manager.flags().usesRandomBannerColor(player);

        if (slot == BACK_SLOT) {
            manager.openFlagCustomizer(player);
            return;
        }
        if (slot == CLEAR_PATTERNS_SLOT) {
            if (patterns.isEmpty()) return;
            applyCurrentAppearance(player, baseColor, List.of(), randomColorMode);
            return;
        }
        if (slot == RANDOM_COLOR_SLOT) {
            applyRandomAppearance(player, patterns);
            return;
        }

        for (int i = 0; i < COLOR_SLOTS.length && i < colorOptions.size(); i++) {
            if (slot != COLOR_SLOTS[i]) continue;
            applyAppearance(player, colorOptions.get(i), patterns);
            return;
        }

        for (int i = 0; i < LAYER_SLOTS.length; i++) {
            if (slot != LAYER_SLOTS[i]) continue;
            handleLayerClick(player, event.getClick(), baseColor, patterns, i, randomColorMode);
            return;
        }
    }

    private void handleLayerClick(Player player, ClickType click, DyeColor baseColor, List<Pattern> patterns, int layerIndex, boolean randomColorMode) {
        if (layerIndex > patterns.size()) {
            manager.effects().error(player, "Add the previous pattern layer first.");
            return;
        }

        if (click.isShiftClick()) {
            if (layerIndex < patterns.size()) {
                patterns.remove(layerIndex);
                applyCurrentAppearance(player, baseColor, patterns, randomColorMode);
            }
            return;
        }

        if (layerIndex == patterns.size()) {
            PatternType patternType = firstAllowedPattern(player);
            DyeColor patternColor = firstAllowedPatternColor(player, baseColor);
            if (patternType == null || patternColor == null) {
                manager.effects().error(player, "You do not have permission for any banner pattern options.");
                return;
            }
            patterns.add(new Pattern(patternColor, patternType));
            applyCurrentAppearance(player, baseColor, patterns, randomColorMode);
            return;
        }

        Pattern current = patterns.get(layerIndex);
        if (click == ClickType.RIGHT) {
            DyeColor nextColor = nextAllowedColor(player, current.getColor(), baseColor);
            if (nextColor == null) {
                manager.effects().error(player, "You do not have permission for any banner colors.");
                return;
            }
            patterns.set(layerIndex, new Pattern(nextColor, current.getPattern()));
        } else {
            PatternType nextPattern = nextAllowedPattern(player, current.getPattern());
            if (nextPattern == null) {
                manager.effects().error(player, "You do not have permission for any banner patterns.");
                return;
            }
            patterns.set(layerIndex, new Pattern(current.getColor(), nextPattern));
        }
        applyCurrentAppearance(player, baseColor, patterns, randomColorMode);
    }

    private void applyCurrentAppearance(Player player, DyeColor baseColor, List<Pattern> patterns, boolean randomColorMode) {
        if (randomColorMode) {
            applyRandomAppearance(player, patterns);
            return;
        }
        applyAppearance(player, baseColor, patterns);
    }

    private void applyAppearance(Player player, DyeColor baseColor, List<Pattern> patterns) {
        manager.flags().setAppearance(player.getUniqueId(), baseColor, patterns);
        manager.flags().ensureFlagPinned(player);
        manager.cores().refreshPlacedCoreAppearance(player.getUniqueId());
        manager.cores().refreshPlacedCoreAppearanceSoon(player.getUniqueId());
        player.updateInventory();
        manager.openBannerCustomizer(player);
    }

    private void applyRandomAppearance(Player player, List<Pattern> patterns) {
        manager.flags().setRandomBannerColor(player.getUniqueId(), patterns);
        manager.flags().ensureFlagPinned(player);
        manager.cores().refreshPlacedCoreAppearance(player.getUniqueId());
        manager.cores().refreshPlacedCoreAppearanceSoon(player.getUniqueId());
        player.updateInventory();
        manager.openBannerCustomizer(player);
    }

    private ItemStack previewItem(DyeColor baseColor, List<Pattern> patterns, boolean randomColorMode) {
        return bannerItem(
                baseColor,
                patterns,
                "&#53CFFF&lBANNER PREVIEW",
                List.of(
                        "&7",
                        "&#53CFFFℹ &fBase color &7- &f" + (randomColorMode
                                ? "Random &7(currently &f" + pretty(baseColor.name()) + "&7)"
                                : pretty(baseColor.name())),
                        "&#53CFFFℹ &fPattern layers &7- &f" + patterns.size() + "&7/&f" + manager.flags().maxCustomPatterns()
                )
        );
    }

    private ItemStack colorItem(DyeColor color, boolean selected) {
        List<String> lore = new ArrayList<>();
        lore.add("&7");
        lore.add(selected ? "&aCurrently selected" : "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ");
        return bannerItem(
                color,
                List.of(),
                (selected ? "&a&l" : "&#F8FAFC&l") + pretty(color.name()),
                lore
        );
    }

    private ItemStack randomColorItem(DyeColor previewColor, boolean selected) {
        return GuiUtil.button(
                Material.FIREWORK_STAR,
                selected ? "&a&lRANDOM COLORS" : "&#F8FAFC&lRANDOM COLORS",
                List.of(
                        "&7",
                        selected ? "&aCurrently selected" : "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ"
                )
        );
    }

    private ItemStack layerItem(Player player, DyeColor baseColor, List<Pattern> patterns, int layerIndex) {
        if (layerIndex > patterns.size()) {
            return GuiUtil.button(
                    Material.GRAY_DYE,
                    "&#94A3B8&lLAYER " + (layerIndex + 1) + " LOCKED",
                    List.of("&7", "&#94A3B8ℹ &fAdd layer " + layerIndex + " first")
            );
        }

        if (layerIndex == patterns.size()) {
            if (firstAllowedPattern(player) == null || firstAllowedPatternColor(player, baseColor) == null) {
                return GuiUtil.button(
                        Material.GRAY_DYE,
                        "&#94A3B8&lLAYER " + (layerIndex + 1) + " LOCKED",
                        List.of("&7", "&#94A3B8ℹ &fNo permitted banner patterns are available")
                );
            }

            return GuiUtil.button(
                    Material.LOOM,
                    "&a&lADD LAYER " + (layerIndex + 1),
                    List.of("&7", "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ")
            );
        }

        Pattern pattern = patterns.get(layerIndex);
        return bannerItem(
                baseColor,
                patterns.subList(0, layerIndex + 1),
                "&#FDE68A&lLAYER " + (layerIndex + 1),
                List.of(
                        "&7",
                        "&#FDE68Aℹ &fPattern &7- &f" + prettyPattern(pattern.getPattern()),
                        "&#FDE68Aℹ &fColor &7- &f" + pretty(pattern.getColor().name()),
                        "&7",
                        "&7⮩ ʟᴇꜰᴛ-ᴄʟɪᴄᴋ &7- &fNext pattern",
                        "&7⮩ ʀɪɢʜᴛ-ᴄʟɪᴄᴋ &7- &fNext color",
                        "&7⮩ ꜱʜɪꜰᴛ-ᴄʟɪᴄᴋ  &7- &fRemove this layer"
                )
        );
    }

    private ItemStack clearPatternsItem(List<Pattern> patterns) {
        return GuiUtil.button(
                patterns.isEmpty() ? Material.GRAY_DYE : Material.BARRIER,
                patterns.isEmpty() ? "&#94A3B8&lNO PATTERNS TO CLEAR" : "&#EF4444&lCLEAR ALL PATTERNS",
                List.of("&7", patterns.isEmpty()
                        ? "&#94A3B8ℹ &fYour banner only uses its base color right now"
                        : "&#EF4444ℹ &fRemove every saved pattern layer")
        );
    }

    private ItemStack bannerItem(DyeColor baseColor, List<Pattern> patterns, String name, List<String> lore) {
        ItemStack item = ItemBuilder.of(manager.flags().bannerMaterial(baseColor))
                .displayName(name)
                .lore(lore)
                .flags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS)
                .build();

        BannerMeta meta = (BannerMeta) item.getItemMeta();
        meta.setPatterns(List.copyOf(patterns));
        item.setItemMeta(meta);
        return item;
    }

    private PatternType firstAllowedPattern(Player player) {
        for (PatternType patternType : manager.flags().patternOptions()) {
            if (manager.flags().canUsePattern(player, patternType)) {
                return patternType;
            }
        }
        return null;
    }

    private PatternType nextAllowedPattern(Player player, PatternType current) {
        List<PatternType> options = manager.flags().patternOptions();
        if (options.isEmpty()) return null;

        int startIndex = options.indexOf(current);
        for (int i = 1; i <= options.size(); i++) {
            PatternType candidate = options.get((Math.max(startIndex, -1) + i) % options.size());
            if (manager.flags().canUsePattern(player, candidate)) {
                return candidate;
            }
        }
        return null;
    }

    private DyeColor firstAllowedPatternColor(Player player, DyeColor baseColor) {
        DyeColor preferred = defaultPatternColor(baseColor);
        if (manager.flags().canUseColor(player, preferred)) {
            return preferred;
        }
        for (DyeColor color : visibleColors(player)) {
            if (manager.flags().canUseColor(player, color)) {
                return color;
            }
        }
        return null;
    }

    private DyeColor nextAllowedColor(Player player, DyeColor current, DyeColor baseColor) {
        List<DyeColor> options = visibleColors(player);
        if (options.isEmpty()) {
            return firstAllowedPatternColor(player, baseColor);
        }

        int startIndex = options.indexOf(current);
        for (int i = 1; i <= options.size(); i++) {
            DyeColor candidate = options.get((Math.max(startIndex, -1) + i) % options.size());
            if (manager.flags().canUseColor(player, candidate)) {
                return candidate;
            }
        }
        return firstAllowedPatternColor(player, baseColor);
    }

    private List<DyeColor> visibleColors(Player player) {
        List<DyeColor> visible = new ArrayList<>();
        for (DyeColor color : manager.flags().colorOptions()) {
            if (manager.flags().canUseColor(player, color)) {
                visible.add(color);
            }
        }
        return visible;
    }

    private DyeColor defaultPatternColor(DyeColor baseColor) {
        return baseColor == DyeColor.WHITE ? DyeColor.BLACK : DyeColor.WHITE;
    }

    private String prettyPattern(PatternType patternType) {
        if (patternType == null) return "Unknown";
        return pretty(patternType.getKey().getKey());
    }

    private String pretty(String input) {
        if (input == null || input.isBlank()) return "Unknown";

        String normalized = input.toLowerCase(Locale.ROOT).replace('_', ' ').replace('-', ' ');
        String[] parts = normalized.split(" ");
        StringBuilder out = new StringBuilder();
        for (String part : parts) {
            if (part.isBlank()) continue;
            if (!out.isEmpty()) out.append(' ');
            out.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return out.isEmpty() ? "Unknown" : out.toString();
    }
}
