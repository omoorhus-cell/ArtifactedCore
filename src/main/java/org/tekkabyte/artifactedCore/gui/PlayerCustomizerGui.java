package org.tekkabyte.artifactedCore.gui;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.tekkabyte.artifactedCore.customize.PlayerCustomizationService;
import org.tekkabyte.artifactedCore.effects.Effects;

import java.util.ArrayList;
import java.util.List;

public final class PlayerCustomizerGui {
    private static final int KILL_EFFECTS_SLOT = 11;
    private static final int DEATH_EFFECTS_SLOT = 13;
    private static final int ARMOR_TRIMS_SLOT = 15;
    private static final int BACK_SLOT = 18;

    private final GuiManager manager;

    public PlayerCustomizerGui(GuiManager manager) {
        this.manager = manager;
    }

    public Inventory build(GuiManager.GuiHolder holder, Player player) {
        Inventory inv = GuiUtil.createGuiInventory(holder, 27, Effects.MAIN + "&#F8FAFC&lPLAYER CUSTOMIZER");
        PlayerCustomizationService customization = manager.customization();

        inv.setItem(KILL_EFFECTS_SLOT, GuiUtil.button(
                Material.FIREWORK_STAR,
                "&a&lKILL EFFECTS",
                List.of(
                        "&7",
                        "&aℹ &fCurrent &7- &f" + customization.selectedKillEffect(player).plainName(),
                        "&7",
                        "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ"
                )
        ));
        inv.setItem(DEATH_EFFECTS_SLOT, GuiUtil.button(
                Material.TOTEM_OF_UNDYING,
                "&c&lDEATH EFFECTS",
                deathEffectsLore(player, customization)
        ));
        inv.setItem(ARMOR_TRIMS_SLOT, GuiUtil.hideAdditionalTooltip(GuiUtil.button(
                Material.DIAMOND,
                "&#60A5FA&lARMOR TRIMS",
                armorTrimLore(player, customization)
        )));
        inv.setItem(BACK_SLOT, GuiUtil.backButton(Effects.MAIN, Effects.MAIN));
        return inv;
    }

    public void onClick(Player player, InventoryClickEvent event) {
        if (!manager.canOpenPlayerCustomization(player)) {
            manager.effects().error(player, "No permission.");
            player.closeInventory();
            return;
        }

        int slot = event.getRawSlot();
        if (slot == BACK_SLOT) {
            manager.backToCoreOrClose(player);
            return;
        }
        if (slot == KILL_EFFECTS_SLOT) {
            manager.openKillEffectsCustomizer(player);
            return;
        }
        if (slot == DEATH_EFFECTS_SLOT) {
            manager.openDeathEffectsCustomizer(player);
            return;
        }
        if (slot == ARMOR_TRIMS_SLOT) {
            manager.openArmorTrimCustomizer(player);
        }
    }

    private List<String> deathEffectsLore(Player player, PlayerCustomizationService customization) {
        List<String> lore = new ArrayList<>();
        lore.add("&7");
        lore.add("&cℹ &fCurrent &7- &f" + customization.selectedDeathEffect(player).plainName());
        lore.add("&7");
        if (!manager.canOpenDeathEffectsCustomization(player)) {
            lore.add("&7Requires - &#5D3FD3&lMYTHIC");
        } else {
            lore.add("&7⮩ ᴄʟɪᴄᴋ ᴍᴇ");
        }
        return lore;
    }

    private List<String> armorTrimLore(Player player, PlayerCustomizationService customization) {
        List<String> lore = new ArrayList<>();
        lore.add("&7");
        lore.add("&#60A5FAℹ &fCurrent &7- &f" + customization.currentTrimLabel(player));
        lore.add("&7");
        if (!manager.canOpenArmorTrimCustomization(player)) {
            lore.add("&7Requires - &#4A90E2&lARTIFACT");
        } else {
            lore.add("&7⮩ ᴄʟɪᴄᴋ ᴍᴇ");
        }
        return lore;
    }
}
