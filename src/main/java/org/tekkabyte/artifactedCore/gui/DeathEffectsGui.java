package org.tekkabyte.artifactedCore.gui;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.tekkabyte.artifactedCore.customize.PlayerCustomizationService;
import org.tekkabyte.artifactedCore.effects.Effects;

import java.util.ArrayList;
import java.util.List;

public final class DeathEffectsGui {
    private static final int[] OPTION_SLOTS = {10, 11, 12, 13, 14, 15, 16};
    private static final int BACK_SLOT = 18;

    private final GuiManager manager;

    public DeathEffectsGui(GuiManager manager) {
        this.manager = manager;
    }

    public Inventory build(GuiManager.GuiHolder holder, Player player) {
        Inventory inv = GuiUtil.createGuiInventory(holder, 27, Effects.MAIN + "&c&lDEATH EFFECTS");
        PlayerCustomizationService customization = manager.customization();
        PlayerCustomizationService.DeathEffectOption selected = customization.selectedDeathEffect(player);

        inv.setItem(BACK_SLOT, GuiUtil.backButton(Effects.MAIN, Effects.MAIN));

        List<PlayerCustomizationService.DeathEffectOption> options = visibleOptions(player);
        for (int i = 0; i < OPTION_SLOTS.length && i < options.size(); i++) {
            PlayerCustomizationService.DeathEffectOption option = options.get(i);
            inv.setItem(OPTION_SLOTS[i], optionItem(player, option, option == selected));
        }
        return inv;
    }

    public void onClick(Player player, InventoryClickEvent event) {
        if (!manager.canOpenDeathEffectsCustomization(player)) {
            manager.effects().error(player, "No permission.");
            player.closeInventory();
            return;
        }

        int slot = event.getRawSlot();
        if (slot == BACK_SLOT) {
            manager.openPlayerCustomizer(player);
            return;
        }

        List<PlayerCustomizationService.DeathEffectOption> options = visibleOptions(player);
        for (int i = 0; i < OPTION_SLOTS.length && i < options.size(); i++) {
            if (slot != OPTION_SLOTS[i]) continue;
            if (manager.customization().selectDeathEffect(player, options.get(i))) {
                manager.openDeathEffectsCustomizer(player);
            }
            return;
        }
    }

    private org.bukkit.inventory.ItemStack optionItem(Player player, PlayerCustomizationService.DeathEffectOption option, boolean selected) {
        boolean unlocked = manager.customization().canUse(player, option);
        List<String> lore = new ArrayList<>();
        lore.add("&7");
        lore.add(selected ? "&aCurrently selected" : unlocked ? "&7Click me" : "&cMissing permission");
        return GuiUtil.button(
                option.icon(),
                selected ? "&a&l" + option.plainName().toUpperCase() : unlocked ? option.styledName() : "&#F87171&l" + option.plainName().toUpperCase(),
                lore
        );
    }

    private List<PlayerCustomizationService.DeathEffectOption> visibleOptions(Player player) {
        List<PlayerCustomizationService.DeathEffectOption> visible = new ArrayList<>();
        for (PlayerCustomizationService.DeathEffectOption option : manager.customization().deathEffects()) {
            if (manager.customization().canUse(player, option)) {
                visible.add(option);
            }
        }
        return visible;
    }
}
