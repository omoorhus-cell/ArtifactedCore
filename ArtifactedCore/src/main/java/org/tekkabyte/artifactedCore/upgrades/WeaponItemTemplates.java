package org.tekkabyte.artifactedCore.upgrades;

import org.tekkabyte.artifactedCore.data.PlayerState;

import java.util.List;

public final class WeaponItemTemplates {

    public static final Template STARTER_SWORD = new Template("Starter Sword", "&#9CA3AFStarter Sword",
            List.of("&8weapon", "&7", "&#9CA3AFInfo&f A basic blade given to new warriors."));
    public static final Template NOVICE_SWORD = new Template("Novice Sword", "&#22C55ENovice Sword",
            List.of("&8weapon", "&7", "&#22C55EInfo&f Lightly tempered steel, stronger than it looks."));
    public static final Template ELITE_BLADE = new Template("Elite Blade", "&#3B82F6Elite Blade",
            List.of("&8weapon", "&7", "&#3B82F6Info&f Forged for warriors who never fall easily."));
    public static final Template COPPER_SWORD = new Template("Copper Sword", "Copper Sword",
            List.of("Weapon"));
    public static final Template CHAMPION_KATANA = new Template("Champion Katana", "&#8B5CF6Champion Katana",
            List.of("&8weapon", "&7", "&#8B5CF6Info&f Perfectly balanced, crafted by a true master."));

    public static final Template TRIDENT_A = new Template("Trident A", "Trident A", List.of("Weapon"));
    public static final Template TRIDENT_B = new Template("Trident B", "Trident B", List.of("Weapon"));

    public static final Template LUMBER_AXE = new Template("Lumber Axe", "&#74CC16Lumber Axe",
            List.of("&8weapon", "&7", "&#84CC16Info&f Made for chopping wood and your enemies."));
    public static final Template WAR_AXE = new Template("War Axe", "&#3B82F6War Axe",
            List.of("&8weapon", "&7", "&#3B82F6Info&f Built for stronger hits in battle."));
    public static final Template UPGRADED_STONE_AXE = new Template("Upgraded Stone Axe", "Upgraded Stone Axe", List.of("Weapon"));
    public static final Template MACE_STONE = new Template("Mace", "Mace", List.of("Weapon"));
    public static final Template CHAMPIONS_AXE = new Template("Champion's Axe", "&#8B5CF6Champion's Axe",
            List.of("&8weapon", "&7", "&#8B5CF6Info&f Used by warriors who prefer heavy damage."));

    private WeaponItemTemplates() {}

    public static Template swordForTier(PlayerState.SwordTier tier) {
        return switch (tier) {
            case WOOD -> STARTER_SWORD;
            case STONE -> NOVICE_SWORD;
            case IRON -> ELITE_BLADE;
            case COPPER -> COPPER_SWORD;
            case DIAMOND -> CHAMPION_KATANA;
        };
    }

    public static Template swordComplete() {
        return CHAMPION_KATANA;
    }

    public static Template axeForTier(PlayerState.AxeTier tier) {
        return switch (tier) {
            case NONE, WOOD -> LUMBER_AXE;
            case STONE -> WAR_AXE;
            case IRON -> CHAMPIONS_AXE;
        };
    }

    public static Template tridentForChoice(PlayerState.TridentChoice choice) {
        return switch (choice) {
            case NONE -> TRIDENT_A;
            case A -> TRIDENT_A;
            case B -> TRIDENT_B;
        };
    }

    public static Template axeComplete() {
        return CHAMPIONS_AXE;
    }

    public record Template(String plainName, String styledName, List<String> styledLore) {}
}
