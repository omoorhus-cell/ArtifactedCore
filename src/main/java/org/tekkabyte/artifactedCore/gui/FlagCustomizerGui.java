package org.tekkabyte.artifactedCore.gui;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.tekkabyte.artifactedCore.effects.Effects;

import java.util.ArrayList;
import java.util.List;

public final class FlagCustomizerGui {
    private static final int BANNER_SLOT = 11;
    private static final int CORE_EFFECTS_SLOT = 15;
    private static final int BACK_SLOT = 18;

    private final GuiManager manager;

    public FlagCustomizerGui(GuiManager manager) {
        this.manager = manager;
    }

    public Inventory build(GuiManager.GuiHolder holder, Player player) {
        Inventory inv = GuiUtil.createGuiInventory(holder, 27, Effects.MAIN + "&#53CFFF&lFLAG CUSTOMIZER");

        inv.setItem(BANNER_SLOT, GuiUtil.button(
                Material.GLOBE_BANNER_PATTERN,
                "&#53CFFF&lBANNER APPEARANCE",
                List.of(
                        "&7",
                        "&#53CFFFℹ &fEdit your banner pattern and colors",
                        "&7",
                        "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ"
                )
        ));
        inv.setItem(CORE_EFFECTS_SLOT, GuiUtil.button(
                Material.END_ROD,
                "&#FDE68A&lCORE EFFECTS",
                coreEffectsLore(player)
        ));
        inv.setItem(BACK_SLOT, GuiUtil.backButton(Effects.MAIN, Effects.MAIN));
        return inv;
    }

    public void onClick(Player player, InventoryClickEvent event) {
        if (!manager.canOpenFlagCustomization(player)) {
            manager.effects().error(player, "No permission.");
            player.closeInventory();
            return;
        }

        int slot = event.getRawSlot();
        if (slot == BACK_SLOT) {
            manager.backToCoreOrClose(player);
            return;
        }
        if (slot == BANNER_SLOT) {
            manager.openBannerCustomizer(player);
            return;
        }
        if (slot == CORE_EFFECTS_SLOT) {
            manager.openCoreEffectsCustomizer(player);
        }
    }

    private List<String> coreEffectsLore(Player player) {
        List<String> lore = new ArrayList<>();
        lore.add("&7");
        lore.add("&#FDE68Aℹ &fChoose the particles floating around your core");
        lore.add("&7");
        if (!manager.canOpenCoreEffectsCustomization(player)) {
            lore.add("&7Requires - &#5D3FD3&lMYTHIC");
        } else {
            lore.add("&7⮩ ᴄʟɪᴄᴋ ᴍᴇ");
        }
        return lore;
    }
}
