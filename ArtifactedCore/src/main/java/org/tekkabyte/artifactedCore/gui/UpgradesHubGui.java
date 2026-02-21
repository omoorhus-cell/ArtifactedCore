package org.tekkabyte.artifactedCore.gui;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.tekkabyte.artifactedCore.effects.Effects;

import java.util.List;

public final class UpgradesHubGui {
    private static final int WEAPONS_SLOT = 10;
    private static final int BOWS_SLOT = 12;
    private static final int TOOLS_SLOT = 14;
    private static final int ARMOR_SLOT = 16;
    private static final int BACK_SLOT = 18;

    private final GuiManager manager;

    public UpgradesHubGui(GuiManager manager) {
        this.manager = manager;
    }

    public Inventory build(GuiManager.GuiHolder holder, Player p) {
        Inventory inv = GuiUtil.createGuiInventory(holder, 27, "&#3B82F6&lUPGRADES");

        inv.setItem(WEAPONS_SLOT, ItemBuilder.of(Material.IRON_SWORD)
                .displayName("&#3B82F6&lWEAPON UPGRADES")
                .lore(List.of(" ", "&#3B82F6ℹ &fUpgrade weapons", " ", "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ"))
                .flags(ItemFlag.HIDE_ADDITIONAL_TOOLTIP)
                .build());
        inv.setItem(BOWS_SLOT, GuiUtil.button(
                Material.BOW,
                "&#3B82F6&lBOW UPGRADES",
                List.of(" ", "&#3B82F6ℹ &fUpgrade bows", " ", "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ")
        ));
        inv.setItem(TOOLS_SLOT, ItemBuilder.of(Material.IRON_PICKAXE)
                .displayName("&#3B82F6&lTOOL UPGRADES")
                .lore(List.of(" ", "&#3B82F6ℹ &fUpgrade tools", " ", "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ"))
                .flags(ItemFlag.HIDE_ADDITIONAL_TOOLTIP)
                .build());
        inv.setItem(ARMOR_SLOT, GuiUtil.button(
                Material.SHIELD,
                "&#3B82F6&lARMOR UPGRADES",
                List.of(" ", "&#3B82F6ℹ &fUpgrade armor", " ", "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ")
        ));
        inv.setItem(BACK_SLOT, GuiUtil.backButton(Effects.MAIN, Effects.MAIN));
        return inv;
    }

    public void onClick(Player p, InventoryClickEvent e) {
        int slot = e.getRawSlot();
        switch (slot) {
            case BACK_SLOT -> manager.backToCoreOrClose(p);
            case WEAPONS_SLOT -> manager.openWeapons(p);
            case BOWS_SLOT -> manager.openBows(p);
            case TOOLS_SLOT -> manager.openTools(p);
            case ARMOR_SLOT -> manager.openArmor(p);
            default -> {
            }
        }
    }
}
