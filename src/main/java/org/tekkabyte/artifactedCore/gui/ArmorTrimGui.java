package org.tekkabyte.artifactedCore.gui;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.tekkabyte.artifactedCore.customize.PlayerCustomizationService;
import org.tekkabyte.artifactedCore.effects.Effects;

import java.util.ArrayList;
import java.util.List;

public final class ArmorTrimGui {
    private static final int CLEAR_SLOT = 35;
    private static final int PREVIEW_SLOT = 31;
    private static final int BACK_SLOT = 27;
    private static final int[] MATERIAL_SLOTS = {45, 46, 47, 48, 49, 50, 51, 52, 53};

    private final GuiManager manager;

    public ArmorTrimGui(GuiManager manager) {
        this.manager = manager;
    }

    public Inventory build(GuiManager.GuiHolder holder, Player player) {
        Inventory inv = GuiUtil.createGuiInventory(holder, 54, Effects.MAIN + "&#60A5FA&lARMOR TRIMS");
        PlayerCustomizationService customization = manager.customization();
        PlayerCustomizationService.ArmorTrimPatternOption selectedPattern = customization.selectedTrimPattern(player);
        PlayerCustomizationService.ArmorTrimMaterialOption selectedMaterial = customization.selectedTrimMaterial(player);

        List<PlayerCustomizationService.ArmorTrimPatternOption> patterns = visiblePatterns(player);
        for (int i = 0; i < patterns.size() && i < 35; i++) {
            PlayerCustomizationService.ArmorTrimPatternOption option = patterns.get(i);
            inv.setItem(i, patternItem(player, option, option == selectedPattern));
        }

        List<PlayerCustomizationService.ArmorTrimMaterialOption> materials = visibleMaterials(player);
        for (int i = 0; i < MATERIAL_SLOTS.length && i < materials.size(); i++) {
            PlayerCustomizationService.ArmorTrimMaterialOption option = materials.get(i);
            inv.setItem(MATERIAL_SLOTS[i], materialItem(player, option, option == selectedMaterial));
        }

        inv.setItem(CLEAR_SLOT, GuiUtil.button(
                Material.BARRIER,
                "&#EF4444&lCLEAR TRIM",
                List.of(
                        "&7",
                        "&#EF4444ℹ &fRemove your current armor trim",
                        "&7",
                        "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ"
                )
        ));
        inv.setItem(PREVIEW_SLOT, previewItem(player));
        inv.setItem(BACK_SLOT, GuiUtil.backButton(Effects.MAIN, Effects.MAIN));
        return inv;
    }

    public void onClick(Player player, InventoryClickEvent event) {
        if (!manager.canOpenArmorTrimCustomization(player)) {
            manager.effects().error(player, "No permission.");
            player.closeInventory();
            return;
        }

        int slot = event.getRawSlot();
        PlayerCustomizationService customization = manager.customization();

        if (slot == BACK_SLOT) {
            manager.openPlayerCustomizer(player);
            return;
        }
        if (slot == CLEAR_SLOT) {
            if (customization.selectTrimPattern(player, PlayerCustomizationService.ArmorTrimPatternOption.NONE)) {
                manager.upgrades().refreshArmorPieces(player);
                manager.openArmorTrimCustomizer(player);
            }
            return;
        }

        List<PlayerCustomizationService.ArmorTrimPatternOption> patterns = visiblePatterns(player);
        for (int i = 0; i < patterns.size() && i < 35; i++) {
            if (slot != i) continue;
            if (customization.selectTrimPattern(player, patterns.get(i))) {
                manager.upgrades().refreshArmorPieces(player);
                manager.openArmorTrimCustomizer(player);
            }
            return;
        }

        List<PlayerCustomizationService.ArmorTrimMaterialOption> materials = visibleMaterials(player);
        for (int i = 0; i < MATERIAL_SLOTS.length && i < materials.size(); i++) {
            if (slot != MATERIAL_SLOTS[i]) continue;
            if (customization.selectTrimMaterial(player, materials.get(i))) {
                manager.upgrades().refreshArmorPieces(player);
                manager.openArmorTrimCustomizer(player);
            }
            return;
        }
    }

    private org.bukkit.inventory.ItemStack patternItem(Player player, PlayerCustomizationService.ArmorTrimPatternOption option, boolean selected) {
        boolean unlocked = manager.customization().canUse(player, option);
        List<String> lore = new ArrayList<>();
        lore.add("&7");
        lore.add(selected ? "&aCurrently selected" : unlocked ? "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ" : "&cMissing permission");
        return GuiUtil.hideAdditionalTooltip(modeledButton(
                option.icon(),
                selected ? "&a&l" + option.plainName().toUpperCase() : unlocked ? option.styledName() : "&#F87171&l" + option.plainName().toUpperCase(),
                lore
        ));
    }

    private org.bukkit.inventory.ItemStack materialItem(Player player, PlayerCustomizationService.ArmorTrimMaterialOption option, boolean selected) {
        boolean unlocked = manager.customization().canUse(player, option);
        List<String> lore = new ArrayList<>();
        lore.add("&7");
        lore.add(selected ? "&aCurrently selected" : unlocked ? "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ" : "&cMissing permission");
        return modeledButton(
                option.icon(),
                selected ? "&a&l" + option.plainName().toUpperCase() : unlocked ? option.styledName() : "&#F87171&l" + option.plainName().toUpperCase(),
                lore
        );
    }

    private org.bukkit.inventory.ItemStack previewItem(Player player) {
        org.bukkit.inventory.ItemStack item = ItemBuilder.of(Material.IRON_CHESTPLATE)
                .displayName("&#60A5FA&lTRIM PREVIEW")
                .flags(ItemFlag.HIDE_ATTRIBUTES)
                .build();
        var meta = item.getItemMeta();
        manager.customization().applySelectedTrim(player, meta);
        item.setItemMeta(meta);
        return item;
    }

    private List<PlayerCustomizationService.ArmorTrimPatternOption> visiblePatterns(Player player) {
        List<PlayerCustomizationService.ArmorTrimPatternOption> visible = new ArrayList<>();
        for (PlayerCustomizationService.ArmorTrimPatternOption option : manager.customization().trimPatterns()) {
            if (manager.customization().canUse(player, option)) {
                visible.add(option);
            }
        }
        return visible;
    }

    private List<PlayerCustomizationService.ArmorTrimMaterialOption> visibleMaterials(Player player) {
        List<PlayerCustomizationService.ArmorTrimMaterialOption> visible = new ArrayList<>();
        for (PlayerCustomizationService.ArmorTrimMaterialOption option : manager.customization().trimMaterials()) {
            if (manager.customization().canUse(player, option)) {
                visible.add(option);
            }
        }
        return visible;
    }

    private ItemStack modeledButton(Material icon, String name, List<String> lore) {
        return ItemBuilder.of(baseMaterialForModel(icon))
                .displayName(name)
                .lore(lore)
                .flags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS)
                .editMeta(meta -> applyItemModel(meta, icon))
                .build();
    }

    private Material baseMaterialForModel(Material icon) {
        return switch (icon) {
            case SENTRY_ARMOR_TRIM_SMITHING_TEMPLATE,
                 DUNE_ARMOR_TRIM_SMITHING_TEMPLATE,
                 COAST_ARMOR_TRIM_SMITHING_TEMPLATE,
                 WILD_ARMOR_TRIM_SMITHING_TEMPLATE,
                 WARD_ARMOR_TRIM_SMITHING_TEMPLATE,
                 EYE_ARMOR_TRIM_SMITHING_TEMPLATE,
                 VEX_ARMOR_TRIM_SMITHING_TEMPLATE,
                 TIDE_ARMOR_TRIM_SMITHING_TEMPLATE,
                 SNOUT_ARMOR_TRIM_SMITHING_TEMPLATE,
                 RIB_ARMOR_TRIM_SMITHING_TEMPLATE,
                 SPIRE_ARMOR_TRIM_SMITHING_TEMPLATE,
                 WAYFINDER_ARMOR_TRIM_SMITHING_TEMPLATE,
                 SHAPER_ARMOR_TRIM_SMITHING_TEMPLATE,
                 SILENCE_ARMOR_TRIM_SMITHING_TEMPLATE,
                 RAISER_ARMOR_TRIM_SMITHING_TEMPLATE,
                 HOST_ARMOR_TRIM_SMITHING_TEMPLATE,
                 FLOW_ARMOR_TRIM_SMITHING_TEMPLATE,
                 BOLT_ARMOR_TRIM_SMITHING_TEMPLATE -> Material.PAPER;
            default -> Material.PAPER;
        };
    }

    private void applyItemModel(ItemMeta meta, Material icon) {
        try {
            meta.setItemModel(icon.getKey());
        } catch (NoSuchMethodError ignored) {
        }
    }
}
