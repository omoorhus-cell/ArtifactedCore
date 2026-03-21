package org.tekkabyte.artifactedCore.gui;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.tekkabyte.artifactedCore.core.CoreAuraService;
import org.tekkabyte.artifactedCore.effects.Effects;

import java.util.ArrayList;
import java.util.List;

public final class CoreEffectsGui {
    private static final int PREVIEW_SLOT = 31;
    private static final int BACK_SLOT = 45;
    private static final int[] STYLE_SLOTS = {47, 49, 51};
    private static final int[] COLOR_SLOTS = {
            0, 1, 2, 3, 4, 5, 6, 7,
            8, 9, 10, 11, 12, 13, 14, 15
    };

    private final GuiManager manager;

    public CoreEffectsGui(GuiManager manager) {
        this.manager = manager;
    }

    public Inventory build(GuiManager.GuiHolder holder, Player player) {
        Inventory inv = GuiUtil.createGuiInventory(holder, 54, Effects.MAIN + "&#FDE68A&lCORE EFFECTS");
        CoreAuraService aura = manager.aura();
        CoreAuraService.AuraStyle selectedStyle = aura.selectedStyle(player);
        CoreAuraService.AuraColor selectedColor = aura.selectedColor(player);
        List<CoreAuraService.AuraStyle> styles = aura.visibleStyles(player);
        List<CoreAuraService.AuraColor> colors = aura.visibleColors(player);

        inv.setItem(PREVIEW_SLOT, GuiUtil.button(
                selectedColor.icon(),
                "&#FDE68A&lCURRENT AURA",
                List.of(
                        "&7",
                        "&#FDE68Aℹ &fStyle &7- &f" + selectedStyle.plainName(),
                        "&#FDE68Aℹ &fColor &7- &f" + selectedColor.plainName()
                )
        ));
        inv.setItem(BACK_SLOT, GuiUtil.backButton(Effects.MAIN, Effects.MAIN));

        for (int i = 0; i < STYLE_SLOTS.length && i < styles.size(); i++) {
            CoreAuraService.AuraStyle style = styles.get(i);
            inv.setItem(STYLE_SLOTS[i], styleItem(style, style == selectedStyle));
        }

        for (int i = 0; i < COLOR_SLOTS.length && i < colors.size(); i++) {
            CoreAuraService.AuraColor color = colors.get(i);
            inv.setItem(COLOR_SLOTS[i], colorItem(color, color == selectedColor));
        }

        return inv;
    }

    public void onClick(Player player, InventoryClickEvent event) {
        if (!manager.canOpenCoreEffectsCustomization(player)) {
            manager.effects().error(player, "No permission.");
            player.closeInventory();
            return;
        }

        CoreAuraService aura = manager.aura();
        int slot = event.getRawSlot();
        if (slot == BACK_SLOT) {
            manager.openFlagCustomizer(player);
            return;
        }

        List<CoreAuraService.AuraStyle> styles = aura.visibleStyles(player);
        for (int i = 0; i < STYLE_SLOTS.length && i < styles.size(); i++) {
            if (slot != STYLE_SLOTS[i]) continue;
            if (aura.selectStyle(player, styles.get(i))) {
                manager.openCoreEffectsCustomizer(player);
            }
            return;
        }

        List<CoreAuraService.AuraColor> colors = aura.visibleColors(player);
        for (int i = 0; i < COLOR_SLOTS.length && i < colors.size(); i++) {
            if (slot != COLOR_SLOTS[i]) continue;
            if (aura.selectColor(player, colors.get(i))) {
                manager.openCoreEffectsCustomizer(player);
            }
            return;
        }
    }

    private org.bukkit.inventory.ItemStack styleItem(CoreAuraService.AuraStyle style, boolean selected) {
        List<String> lore = new ArrayList<>();
        lore.add("&7");
        lore.add(selected ? "&aCurrently selected" : "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ");
        return GuiUtil.button(
                style.icon(),
                selected ? "&a&l" + style.plainName().toUpperCase() : style.styledName(),
                lore
        );
    }

    private org.bukkit.inventory.ItemStack colorItem(CoreAuraService.AuraColor color, boolean selected) {
        List<String> lore = new ArrayList<>();
        lore.add("&7");
        lore.add(selected ? "&aCurrently selected" : "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ");
        return GuiUtil.button(
                color.icon(),
                (selected ? "&a&l" : "&#F8FAFC&l") + color.plainName().toUpperCase(),
                lore
        );
    }
}
