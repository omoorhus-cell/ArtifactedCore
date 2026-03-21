package org.tekkabyte.artifactedCore.gui;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.tekkabyte.artifactedCore.effects.Effects;

import java.util.ArrayList;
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

        inv.setItem(WEAPONS_SLOT, GuiUtil.button(
                Material.IRON_SWORD,
                "&#3B82F6&lWEAPON UPGRADES",
                withDevPdcLore(p, Material.IRON_SWORD, "WEAPON UPGRADES", List.of(" ", "&#3B82F6ℹ &fUpgrade weapons", " ", "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ"))
        ));
        inv.setItem(BOWS_SLOT, GuiUtil.button(
                Material.BOW,
                "&#3B82F6&lBOW UPGRADES",
                withDevPdcLore(p, Material.BOW, "BOW UPGRADES", List.of(" ", "&#3B82F6ℹ &fUpgrade bows", " ", "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ"))
        ));
        inv.setItem(TOOLS_SLOT, GuiUtil.button(
                Material.IRON_PICKAXE,
                "&#3B82F6&lTOOL UPGRADES",
                withDevPdcLore(p, Material.IRON_PICKAXE, "TOOL UPGRADES", List.of(" ", "&#3B82F6ℹ &fUpgrade tools", " ", "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ"))
        ));
        inv.setItem(ARMOR_SLOT, GuiUtil.button(
                Material.SHIELD,
                "&#3B82F6&lARMOR UPGRADES",
                withDevPdcLore(p, Material.SHIELD, "ARMOR UPGRADES", List.of(" ", "&#3B82F6ℹ &fUpgrade armor", " ", "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ"))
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

    private List<String> withDevPdcLore(Player player, Material material, String plainDisplayName, List<String> lore) {
        if (!manager.upgrades().canSeePdc(player)) {
            return lore;
        }
        List<String> out = new ArrayList<>(lore);
        out.add("&8PDC: &c" + manager.upgrades().previewUpgradeItemId(material, plainDisplayName));
        return out;
    }

}
