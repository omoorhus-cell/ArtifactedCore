package org.tekkabyte.artifactedCore.flag;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BannerMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.tekkabyte.artifactedCore.data.DataService;
import org.tekkabyte.artifactedCore.data.PlayerState;
import org.tekkabyte.artifactedCore.core.DevModeService;
import org.tekkabyte.artifactedCore.effects.Effects;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.UUID;

public final class FlagItemService {
    public static final int FLAG_SLOT = 4;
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
    private BukkitTask enforcementTask;

    public FlagItemService(Plugin plugin, DataService data, Effects effects, DevModeService devMode) {
        this.plugin = plugin;
        this.data = data;
        this.effects = effects;
        this.devMode = devMode;
        this.flagKey = new NamespacedKey(plugin, "core_flag");
        this.placedCoreTokenKey = new NamespacedKey(plugin, "core_placed_token");
    }

    public boolean isFlag(ItemStack it) {
        if (it == null || it.getType() == Material.AIR) return false;
        ItemMeta meta = it.getItemMeta();
        if (meta == null) return false;
        Byte b = meta.getPersistentDataContainer().get(flagKey, PersistentDataType.BYTE);
        return b != null && b == (byte)1;
    }

    public boolean isPlacedCoreToken(ItemStack it) {
        if (it == null || it.getType() != Material.NETHER_STAR) return false;
        ItemMeta meta = it.getItemMeta();
        if (meta == null) return false;
        Byte b = meta.getPersistentDataContainer().get(placedCoreTokenKey, PersistentDataType.BYTE);
        return b != null && b == (byte) 1;
    }

    public ItemStack createFlagFor(UUID uuid) {
        PlayerState st = data.get(uuid);
        DyeColor color = randomBannerColor();
        st.bannerColor = color.name();

        Material mat = Material.valueOf(color.name() + "_BANNER");
        ItemStack it = new ItemStack(mat, 1);

        BannerMeta meta = (BannerMeta) it.getItemMeta();
        meta.getPersistentDataContainer().set(flagKey, PersistentDataType.BYTE, (byte)1);
        meta.getPersistentDataContainer().set(new NamespacedKey(plugin, "owner"), PersistentDataType.STRING, uuid.toString());

        meta.setUnbreakable(true);
        meta.addItemFlags(
                org.bukkit.inventory.ItemFlag.HIDE_UNBREAKABLE,
                org.bukkit.inventory.ItemFlag.HIDE_ENCHANTS,
                org.bukkit.inventory.ItemFlag.HIDE_ATTRIBUTES
        );

        applyFlagPresentation(meta);

        it.setItemMeta(meta);
        return it;
    }

    public void ensureFlagPinned(Player p) {
        if (devMode.isEnabled(p)) return;
        PlayerState st = data.get(p.getUniqueId());
        boolean hasCorePlaced = st.coreLocation != null;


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
            ItemStack existing = p.getInventory().getItem(firstFlagSlot);
            if (existing != null && existing.getItemMeta() != null) {
                ItemMeta meta = existing.getItemMeta();
                applyFlagPresentation(meta);
                existing.setItemMeta(meta);
            }
            return;
        }


        int empty = p.getInventory().firstEmpty();
        int targetSlot = empty != -1 ? empty : FLAG_SLOT;
        p.getInventory().setItem(targetSlot, createFlagFor(p.getUniqueId()));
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

    public DyeColor safeDye(String name) {
        try {
            return DyeColor.valueOf(name.toUpperCase());
        } catch (Exception e) {
            return DyeColor.CYAN;
        }
    }

    public void updatePlayerBannerColor(UUID uuid, DyeColor color) {
        PlayerState st = data.get(uuid);
        st.bannerColor = color.name();
    }

    private DyeColor randomBannerColor() {
        List<DyeColor> choices = new ArrayList<>();
        for (DyeColor color : DyeColor.values()) {
            try {
                Material.valueOf(color.name() + "_BANNER");
                choices.add(color);
            } catch (Exception ignored) {}
        }
        if (choices.isEmpty()) return DyeColor.CYAN;
        return choices.get(ThreadLocalRandom.current().nextInt(choices.size()));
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
}
