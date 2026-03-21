package org.tekkabyte.artifactedCore.upgrades;

import org.tekkabyte.artifactedCore.data.PlayerState;

import java.util.List;

public final class WeaponItemTemplates {

    public static final Template BASIC_SWORD = new Template("Basic Sword", "&7Basic Sword",
            List.of("&8Sword", "&7", "&c⚔ &fDamage &7» &c2❤", ""));
    public static final Template COBBLE_SWORD = new Template("Cobble Sword", "&fCobble Sword",
            List.of("&8Sword", "&7", "&c⚔ &fDamage &7» &c3❤", ""));
    public static final Template LONG_SWORD = new Template("Long Sword", "&fLong Sword",
            List.of("&8Sword", "&7", "&c⚔ &fDamage &7» &c2❤", "&e➽ &fAttack Reach &7» &e3.5", ""));
    public static final Template CONDUCTIVE_SWORD = new Template("Conductive Sword", "&#E7A1FFConductive Sword",
            List.of("&8Sword", "&7", "&c⚔ &fDamage &7» &c3❤", "", "&#53CFFFℹ&f &f&nSpecials", "&7 - &fBuild up electricty from falling attacks", "&7 - &fThen unleashes it all upon your enemies", "&7 - &fWorks better in water", ""));
    public static final Template STORM_BREAKER = new Template("Storm Breaker", "&#FAF257Storm Breaker",
            List.of("&8Sword", "&7", "&c⚔ &fDamage &7» &c4❤", "", "&#53CFFFℹ&f &f&nSpecials", "&7 - &fSlowly builds up electricity from fighting", "&7 - &fThen unleashes it in a bolt of lightning", "&7 - &fWorks better in water", ""));

    public static final Template COMBAT_SPEAR = new Template("Combat Spear", "&#99D8FFCombat Spear", List.of("&8Spear", "&7", "&c⚔ &fDamage &7» &c2.5❤", "&e➽ &fAttack Reach &7» &e4", "", "&#53CFFFℹ&f &f&nSpecials", "&7 - &fIgnores armor", "", "&c1.21.11 ONLY"));
    public static final Template POSEIDONS_TRIDENT = new Template("Poseidon's Trident", "&#FAF257Poseidon's Trident", List.of("&8Spear", "&7", "&c⚔ &fDamage &7» &c5❤", "&e➽ &fAttack Reach &7» &e3.5", "", "&#53CFFFℹ&f &f&nSpecials", "&7 - &fCan be used to poke enemies", "&7 - &fWhen in water, inflict drowning on your opponents", "&7 - &fMove faster in water", ""));
    public static final Template WIND_BURST_SPEAR = new Template("Wind Burst Spear", "&#E7A1FFWind Burst Spear", List.of("&8Spear", "&7", "&c⚔ &fDamage &7» &c3❤", "&e➽ &fAttack Reach &7» &e3.5", "", "&#53CFFFℹ&f &f&nSpecials", "&7 - &fCan be used to poke enemies", "&7 - &fSlowly charges up, then lunges forward", "&7 - &fCan be used to travel short distances", "", "&c1.21.11 ONLY"));

    public static final Template BASIC_AXE = new Template("Basic Axe", "&7Basic Axe",
            List.of("&8Axe", "&7", "&c⚔ &fDamage &7» &c3.5❤", ""));
    public static final Template COBBLE_AXE = new Template("Cobble Axe", "Cobble Axe",
            List.of("&8Axe", "&7", "&c⚔ &fDamage &7» &c4.5❤", ""));
    public static final Template RAVANGER_AXE = new Template("Ravanger Axe", "&#99D8FFRavanger Axe",
            List.of("&8Axe", "&7", "&c⚔ &fDamage &7» &c4.5❤", "", "&#53CFFFℹ&f &f&nSpecials", "&7 - &fCrits stun enemies for a short period", ""));
    public static final Template BONKING_DEVICE = new Template("Bonking Device", "&#E7A1FFBonking Device",
            List.of("&8Axe", "&7", "&c⚔ &fDamage &7» &c4❤", "", "&#53CFFFℹ&f &f&nSpecials", "&7 - &fBonk people from above!", ""));
    public static final Template SOUL_BINDER = new Template("Soul Binder", "&#FAF257Soul Weaver",
            List.of("&8Axe", "&7", "&c⚔ &fDamage &7» &c4.5❤", "", "&#53CFFFℹ&f &f&nSpecials", "&7 - &fGain extra soul capacity", "&7 - &fSouls never decay while holding this weapon", ""));

    private WeaponItemTemplates() {}

    public static Template swordForTier(PlayerState.SwordTier tier) {
        return switch (tier) {
            case WOOD -> BASIC_SWORD;
            case STONE -> COBBLE_SWORD;
            case IRON -> LONG_SWORD;
            case COPPER -> CONDUCTIVE_SWORD;
            case DIAMOND -> STORM_BREAKER;
        };
    }

    public static Template swordComplete() {
        return STORM_BREAKER;
    }

    public static Template axeForTier(PlayerState.AxeTier tier) {
        return switch (tier) {
            case NONE, WOOD -> BASIC_AXE;
            case STONE -> COBBLE_AXE;
            case IRON -> SOUL_BINDER;
        };
    }

    public static Template tridentForChoice(PlayerState.TridentChoice choice) {
        return switch (choice) {
            case NONE -> POSEIDONS_TRIDENT;
            case A -> POSEIDONS_TRIDENT;
            case B -> WIND_BURST_SPEAR;
        };
    }

    public static Template axeComplete() {
        return SOUL_BINDER;
    }

    public record Template(String plainName, String styledName, List<String> styledLore) {}
}
