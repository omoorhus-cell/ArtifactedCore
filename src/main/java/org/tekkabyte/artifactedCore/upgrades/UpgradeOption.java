package org.tekkabyte.artifactedCore.upgrades;

import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;

import java.util.Collections;
import java.util.List;
import java.util.Map;

public final class UpgradeOption {
    public final int slot;
    public final String id;
    public final Material icon;
    public final String namePlain;
    public final long cost;
    public final boolean available;
    public final boolean complete;
    public final Map<Enchantment, Integer> previewEnchants;
    public final String styledDisplayName;
    public final List<String> styledLoreLines;

    public UpgradeOption(String id, Material icon, String namePlain, long cost, boolean available, boolean complete) {
        this(-1, id, icon, namePlain, cost, available, complete, Collections.emptyMap(), null, List.of());
    }

    public UpgradeOption(String id,
                         Material icon,
                         String namePlain,
                         long cost,
                         boolean available,
                         boolean complete,
                         Map<Enchantment, Integer> previewEnchants) {
        this(-1, id, icon, namePlain, cost, available, complete, previewEnchants, null, List.of());
    }

    public UpgradeOption(String id,
                         Material icon,
                         String namePlain,
                         long cost,
                         boolean available,
                         boolean complete,
                         String styledDisplayName,
                         List<String> styledLoreLines) {
        this(-1, id, icon, namePlain, cost, available, complete, Collections.emptyMap(), styledDisplayName, styledLoreLines);
    }

    public UpgradeOption(int slot,
                         String id,
                         Material icon,
                         String namePlain,
                         long cost,
                         boolean available,
                         boolean complete,
                         String styledDisplayName,
                         List<String> styledLoreLines) {
        this(slot, id, icon, namePlain, cost, available, complete, Collections.emptyMap(), styledDisplayName, styledLoreLines);
    }

    public UpgradeOption(int slot,
                         String id,
                         Material icon,
                         String namePlain,
                         long cost,
                         boolean available,
                         boolean complete) {
        this(slot, id, icon, namePlain, cost, available, complete, Collections.emptyMap(), null, List.of());
    }

    public UpgradeOption(String id,
                         Material icon,
                         String namePlain,
                         long cost,
                         boolean available,
                         boolean complete,
                         Map<Enchantment, Integer> previewEnchants,
                         String styledDisplayName,
                         List<String> styledLoreLines) {
        this(-1, id, icon, namePlain, cost, available, complete, previewEnchants, styledDisplayName, styledLoreLines);
    }

    public UpgradeOption(int slot,
                         String id,
                         Material icon,
                         String namePlain,
                         long cost,
                         boolean available,
                         boolean complete,
                         Map<Enchantment, Integer> previewEnchants,
                         String styledDisplayName,
                         List<String> styledLoreLines) {
        this.slot = slot;
        this.id = id;
        this.icon = icon;
        this.namePlain = namePlain;
        this.cost = cost;
        this.available = available;
        this.complete = complete;
        this.previewEnchants = previewEnchants == null ? Collections.emptyMap() : Map.copyOf(previewEnchants);
        this.styledDisplayName = styledDisplayName;
        this.styledLoreLines = styledLoreLines == null ? List.of() : List.copyOf(styledLoreLines);
    }
}
