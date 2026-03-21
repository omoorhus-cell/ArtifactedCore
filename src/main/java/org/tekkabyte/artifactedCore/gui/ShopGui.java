package org.tekkabyte.artifactedCore.gui;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.FireworkMeta;
import org.tekkabyte.artifactedCore.core.PrestigeService;
import org.tekkabyte.artifactedCore.data.PlayerState;
import org.tekkabyte.artifactedCore.economy.EconomyService;
import org.tekkabyte.artifactedCore.effects.Effects;
import org.tekkabyte.artifactedCore.upgrades.ItemFactory;

import java.util.ArrayList;
import java.util.List;

public final class ShopGui {
    private static final int SHOP_FIREWORK_DAMAGE_EFFECT_COUNT = 3;
    private static final int SHOP_FIREWORK_VISUAL_EFFECT_COUNT = 1;
    private final GuiManager manager;
    private final NamespacedKey shopCostKey;
    private final NamespacedKey shopFireworkBonusDamageKey;

    private static final int BACK_SLOT = 27;

    public ShopGui(GuiManager manager) {
        this.manager = manager;
        this.shopCostKey = new NamespacedKey(manager.effects().plugin(), "shop_cost");
        this.shopFireworkBonusDamageKey = new NamespacedKey(manager.effects().plugin(), "shop_firework_bonus_damage");
    }

    public Inventory build(GuiManager.GuiHolder holder, Player p) {
        boolean includeBackButton = holder == null || !holder.standalone;
        Inventory inv = GuiUtil.createGuiInventory(holder, includeBackButton ? 36 : 36, Effects.MAIN + "&#22C55E&lSHOP");
        PlayerState st = manager.data().get(p.getUniqueId());

        inv.setItem(10, shopItem(st, Material.GLASS, 1, 5000, "Glass", "&8ᴅᴇғᴇɴsᴇ"));
        inv.setItem(19, shopItem(st, Material.TINTED_GLASS, 1, 2_000_000, "Tinted Glass", "&8ᴅᴇғᴇɴsᴇ"));
        inv.setItem(11, shopItem(st, Material.SANDSTONE, 1, 1000, "Sandstone", "&8ᴅᴇғᴇɴsᴇ"));
        inv.setItem(20, shopItem(st, Material.RED_SANDSTONE, 1, 5000, "Red Sandstone", "&8ᴅᴇғᴇɴsᴇ"));
        inv.setItem(12, shopItem(st, Material.DARK_PRISMARINE, 1, 1_000_000, "Dark Prismarine", "&8ᴅᴇғᴇɴsᴇ"));
        inv.setItem(21, shopItem(st, Material.REINFORCED_DEEPSLATE, 1, 250_000_000, "Reinforced Deepslate", "&8ᴅᴇғᴇɴsᴇ"));
        inv.setItem(13, shopItem(st, Material.DRIED_KELP_BLOCK, 1, 100, "&2Shatter kelp", "&8ʙᴜɪʟᴅɪɴɢ"));
        inv.setItem(22, shopItem(st, Material.OAK_TRAPDOOR, 1, 100, "Trapdoor", "&8ʙᴜɪʟᴅɪɴɢ"));
        inv.setItem(14, shopItem(st, Material.ARROW, 1, 1000, "Arrow", "&8ᴀᴍᴍᴏ"));
        inv.setItem(23, shopItem(st, Material.FIREWORK_ROCKET, 1, 100_000, "Firework", "&8ᴀᴍᴍᴏ"));
        inv.setItem(15, shopItem(st, Material.YELLOW_GLAZED_TERRACOTTA, 1, 5_000_000, "&eShock Stone", "&8ᴡᴇᴀᴘᴏɴ"));
        inv.setItem(24, shopItem(st, Material.TNT, 1, 1_000_000, "TNT", "&8ᴡᴇᴀᴘᴏɴ"));
        inv.setItem(16, shopItem(st, Material.OXIDIZED_COPPER_DOOR, 1, 500_000_000, "Copper Door", "&8ᴅᴇғᴇɴsᴇ"));
        inv.setItem(25, shopItem(st, Material.SOUL_CAMPFIRE, 1, 1_000_000, "&#23c0c6Soul Campfire", "&8ʀᴇsᴘᴀᴡɴ ᴘᴏɪɴᴛ"));

        if (includeBackButton) {
            inv.setItem(BACK_SLOT, GuiUtil.backButton(Effects.MAIN, Effects.MAIN));
        }
        return inv;
    }


    public void onClick(Player p, InventoryClickEvent e) {
        int slot = e.getRawSlot();
        boolean includeBackButton = !(e.getView().getTopInventory().getHolder() instanceof GuiManager.GuiHolder holder) || !holder.standalone;
        if (includeBackButton && slot == BACK_SLOT) {
            manager.backToCoreOrClose(p);
            return;
        }

        ItemStack clicked = e.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR) return;
        if (GuiUtil.isFillerPane(clicked)) return;
        if (clicked.getType() == Material.BARRIER) return;

        int purchaseCount = GuiUtil.purchaseCountForClick(e);
        int amount = clicked.getAmount() * Math.max(1, purchaseCount);
        long rawCost = readCost(clicked);
        if (rawCost <= 0L) return;

        if (GuiUtil.isShockStone(clicked)
                && GuiUtil.countShockStoneInPlayerInventory(p) + amount > GuiUtil.SHOCK_STONE_MAX_IN_PLAYER_INVENTORY) {
            manager.effects().error(p, GuiUtil.shockStoneCapMessage());
            return;
        }

        long cost = PrestigeService.applyGlobalCostDiscount(rawCost * Math.max(1L, purchaseCount), manager.data().get(p.getUniqueId()));
        if (!manager.economy().subtract(p.getUniqueId(), cost)) {
            manager.effects().error(p, "Not enough money.");
            return;
        }

        ItemStack purchased = purchasedItemFromShopEntry(clicked);
        givePurchasedItems(p, purchased, amount);
        manager.effects().success(p, "Purchased " + amount + "x " + pretty(clicked) + " for " + EconomyService.formatMoney(cost) + ".");
    }

    private void givePurchasedItems(Player p, ItemStack template, int totalAmount) {
        int remaining = Math.max(0, totalAmount);
        int stackSize = Math.max(1, template.getMaxStackSize());
        while (remaining > 0) {
            int next = Math.min(stackSize, remaining);
            ItemStack stack = template.clone();
            stack.setAmount(next);
            p.getInventory().addItem(stack);
            remaining -= next;
        }
    }

    private ItemStack shopItem(PlayerState st, Material material, int amount, long rawCost) {
        return shopItem(st, material, amount, rawCost, null);
    }

    private ItemStack shopItem(PlayerState st, Material material, int amount, long rawCost, String displayName) {
        return shopItem(st, material, amount, rawCost, displayName, new String[0]);
    }

    private ItemStack shopItem(PlayerState st, Material material, int amount, long rawCost, String displayName, String... extraLore) {
        long displayedCost = PrestigeService.applyGlobalCostDiscount(rawCost, st);
        boolean hasExtraLore = extraLore != null && extraLore.length > 0;
        ItemStack item = new ItemStack(material, amount);
        var meta = item.getItemMeta();
        if (displayName != null && !displayName.isBlank()) {
            meta.displayName(manager.effects().mm(displayName));
        }
        List<net.kyori.adventure.text.Component> lore = new ArrayList<>();
        if (extraLore != null) {
            for (String line : extraLore) {
                lore.add(manager.effects().mm(line == null ? "" : line));
            }
        }
        lore.add(manager.effects().mm("&#ffd857" + EconomyService.formatMoney(displayedCost) + " &#ffac11⛃"));
        if (hasExtraLore) {
            lore.add(manager.effects().mm(" "));
        }
        if (hasExtraLore && lore.size() >= 2) {
            var costLine = lore.remove(lore.size() - 2);
            lore.add(costLine);
        }
        meta.lore(lore);
        meta.getPersistentDataContainer().set(
                shopCostKey,
                org.bukkit.persistence.PersistentDataType.LONG,
                rawCost
        );
        if (material == Material.FIREWORK_ROCKET && meta instanceof FireworkMeta fireworkMeta) {
            int bonusDamage = Math.max(0, (SHOP_FIREWORK_DAMAGE_EFFECT_COUNT - SHOP_FIREWORK_VISUAL_EFFECT_COUNT) * 2);
            meta.getPersistentDataContainer().set(
                    shopFireworkBonusDamageKey,
                    org.bukkit.persistence.PersistentDataType.INTEGER,
                    bonusDamage
            );
            applyMaxDamageFireworkMeta(fireworkMeta);
            meta.setMaxStackSize(1);
            ItemFactory.hideTrimAndDyeInfo(meta);
        }
        item.setItemMeta(meta);
        return item;
    }

    private long readCost(ItemStack it) {
        var meta = it.getItemMeta();
        if (meta == null) return -1L;
        Long value = meta.getPersistentDataContainer().get(shopCostKey, org.bukkit.persistence.PersistentDataType.LONG);
        return value == null ? -1L : value;
    }

    private ItemStack purchasedItemFromShopEntry(ItemStack shopItem) {
        ItemStack purchased = shopItem.clone();
        purchased.setAmount(1);
        var purchasedMeta = purchased.getItemMeta();
        if (purchasedMeta == null) {
            return purchased;
        }

        purchasedMeta.getPersistentDataContainer().remove(shopCostKey);
        if (purchasedMeta.hasLore() && purchasedMeta.lore() != null) {
            java.util.List<net.kyori.adventure.text.Component> lore = new java.util.ArrayList<>(purchasedMeta.lore());
            if (!lore.isEmpty()) {
                lore.remove(lore.size() - 1);
            }
            while (!lore.isEmpty() && PlainTextComponentSerializer.plainText().serialize(lore.get(lore.size() - 1)).isBlank()) {
                lore.remove(lore.size() - 1);
            }
            purchasedMeta.lore(lore.isEmpty() ? null : lore);
        }
        purchased.setItemMeta(purchasedMeta);
        return purchased;
    }

    private void applyMaxDamageFireworkMeta(FireworkMeta meta) {
        if (meta == null) {
            return;
        }

        meta.clearEffects();
        meta.setPower(3);

        meta.addEffect(FireworkEffect.builder()
                .with(FireworkEffect.Type.BURST)
                .withColor(Color.fromRGB(0, 255, 255))
                .withFade(Color.fromRGB(85, 255, 255))
                .trail(false)
                .flicker(false)
                .build());
    }

    private String pretty(ItemStack item) {
        var meta = item.getItemMeta();
        if (meta != null && meta.hasDisplayName() && meta.displayName() != null) {
            return PlainTextComponentSerializer.plainText().serialize(meta.displayName());
        }

        String s = item.getType().name().toLowerCase().replace('_', ' ');
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
