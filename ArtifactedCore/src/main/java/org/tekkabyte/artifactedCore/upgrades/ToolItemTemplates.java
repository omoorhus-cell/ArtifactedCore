package org.tekkabyte.artifactedCore.upgrades;

import java.util.List;

public final class ToolItemTemplates {
    public static final Template WOOD_PICK = new Template("Wooden Pickaxe", "&#9CA3AFWooden Pickaxe", List.of("&8tool", "&7", "&#9CA3AFUnlocks tool paths."));
    public static final Template STONE_PICK = new Template("Stone Pickaxe", "&#22C55EStone Pickaxe", List.of("&8tool", "&7", "&#22C55EPickaxe path."));
    public static final Template IRON_PICK = new Template("Iron Pickaxe", "&#3B82F6Iron Pickaxe", List.of("&8tool", "&7", "&#3B82F6Pickaxe path."));
    public static final Template DIAMOND_PICK = new Template("Diamond Pickaxe", "&#8B5CF6Diamond Pickaxe", List.of("&8tool", "&7", "&#8B5CF6Pickaxe path."));
    public static final Template GOLD_PICK = new Template("Golden Pickaxe", "&#F59E0BGolden Pickaxe", List.of("&8tool", "&7", "&#F59E0BPickaxe path."));

    public static final Template WOOD_MULTI = new Template("Wood Multitool", "&#84CC16Wood Multitool", List.of("&8tool", "&7", "&#84CC16Adaptive speed (minus 1 tier)."));
    public static final Template STONE_MULTI = new Template("Stone Multitool", "&#22C55EStone Multitool", List.of("&8tool", "&7", "&#22C55EAdaptive speed (minus 1 tier)."));
    public static final Template IRON_MULTI = new Template("Iron Multitool", "&#3B82F6Iron Multitool", List.of("&8tool", "&7", "&#3B82F6Adaptive speed (minus 1 tier)."));
    public static final Template DIAMOND_MULTI = new Template("Diamond Multitool", "&#8B5CF6Diamond Multitool", List.of("&8tool", "&7", "&#8B5CF6Adaptive speed (minus 1 tier)."));
    public static final Template GOLD_MULTI = new Template("Golden Multitool", "&#F59E0BGolden Multitool", List.of("&8tool", "&7", "&#F59E0BAdaptive speed (minus 1 tier)."));

    private ToolItemTemplates() {}

    public record Template(String plainName, String styledName, List<String> styledLore) {}
}
