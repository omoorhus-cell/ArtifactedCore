package org.tekkabyte.artifactedCore.upgrades;

import java.util.List;

public final class ArmorItemTemplates {
    public static final Template BASIC_HELMET = new Template("Basic Helmet", "&7Basic Helmet",
            List.of("&8ᴀʀᴍᴏʀ", "&7", "&b⛨ &fArmor&7 » &b+2.5%", ""));
    public static final Template BASIC_CHESTPLATE = new Template("Basic Chestplate", "&7Basic Chestplate",
            List.of("&8ᴀʀᴍᴏʀ", "&7", "&b⛨ &fArmor&7 » &b+2.5%", ""));
    public static final Template BASIC_LEGGINGS = new Template("Basic Leggings", "&7Basic Leggings",
            List.of("&8ᴀʀᴍᴏʀ", "&7", "&b⛨ &fArmor&7 » &b+2.5%", ""));
    public static final Template BASIC_BOOTS = new Template("Basic Boots", "&7Basic Boots",
            List.of("&8ᴀʀᴍᴏʀ", "&7", "&b⛨ &fArmor&7 » &b+2.5%", ""));

    public static final Template NOVICE_HELMET = new Template("Novice Helmet", "&fNovice Helmet",
            List.of("&8ᴀʀᴍᴏʀ", "&7", "&b⛨ &fArmor&7 » &b+5%", ""));
    public static final Template NOVICE_CHESTPLATE = new Template("Novice Chestplate", "&fNovice Chestplate",
            List.of("&8ᴀʀᴍᴏʀ", "&7", "&b⛨ &fArmor&7 » &b+5%", ""));
    public static final Template NOVICE_LEGGINGS = new Template("Novice Leggings", "&fNovice Leggings",
            List.of("&8ᴀʀᴍᴏʀ", "&7", "&b⛨ &fArmor&7 » &b+5%", ""));
    public static final Template NOVICE_BOOTS = new Template("Novice Boots", "&fNovice Boots",
            List.of("&8ᴀʀᴍᴏʀ", "&7", "&b⛨ &fArmor&7 » &b+5%", ""));

    public static final Template WARRIOR_HELMET = new Template("Warrior Helmet", "&fWarrior Helmet",
            List.of("&8ᴀʀᴍᴏʀ", "&7", "&b⛨ &fArmor&7 » &b+7.5%", ""));
    public static final Template WARRIOR_CHESTPLATE = new Template("Warrior Chestplate", "&fWarrior Chestplate",
            List.of("&8ᴀʀᴍᴏʀ", "&7", "&b⛨ &fArmor&7 » &b+7.5%", ""));
    public static final Template WARRIOR_LEGGINGS = new Template("Warrior Leggings", "&fWarrior Leggings",
            List.of("&8ᴀʀᴍᴏʀ", "&7", "&b⛨ &fArmor&7 » &b+7.5%", ""));
    public static final Template WARRIOR_BOOTS = new Template("Warrior Boots", "&fWarrior Boots",
            List.of("&8ᴀʀᴍᴏʀ", "&7", "&b⛨ &fArmor&7 » &b+7.5%", ""));

    public static final Template TURTLE_HELMET = new Template("Turtle Helmet", "&#22C55ATurtle Helmet",
            List.of("&8ᴀʀᴍᴏʀ", "&7", "&b⛨ &fArmor&7 » &b+6.5%", "", "&#53CFFFℹ&f &f&nSpecials", "&7 - &fProtects you from drowning harm", ""));
    public static final Template EXPADITIONIST_HELMET = new Template("Expaditionist Helmet", "&#E7A1FFExpaditionist Helmet",
            List.of("&8ᴀʀᴍᴏʀ", "&7", "&b⛨ &fArmor&7 » &b+6.5%", "", "&#53CFFFℹ&f &f&nSpecials", "&7 - &fIncreased drops for everything", ""));
    public static final Template ABSORPTION_CHESTPLATE = new Template("Absorption Chestplate", "&#99D8FFAbsorption Chestplate",
            List.of("&8ᴀʀᴍᴏʀ", "&7", "&b⛨ &fArmor&7 » &b+6.5%", "", "&#53CFFFℹ&f &f&nSpecials", "&7 - &fPassively gain absorption points when not in combat", ""));
    public static final Template SWIFT_PANTS = new Template("Swift Pants", "&#E7A1FFSwift Pants",
            List.of("&8ᴀʀᴍᴏʀ", "&7", "&b⛨ &fArmor&7 » &b+6.5%", "", "&#53CFFFℹ&f &f&nSpecials", "&7 - &fSneaky faster", ""));
    public static final Template NINJA_PANTS = new Template("Ninja Pants", "&#FAF257Ninja Pants",
            List.of("&8ᴀʀᴍᴏʀ", "&7", "&b⛨ &fArmor&7 » &b+7%", "", "&#53CFFFℹ&f &f&nSpecials", "&7 - &fBecome a sneaky, invisible ninja", ""));
    public static final Template QUICK_BOOTS = new Template("Quick Boots", "&#99D8FFQuick Boots",
            List.of("&8ᴀʀᴍᴏʀ", "&7", "&b⛨ &fArmor&7 » &b+5%", "&b❉ &fSpeed &7» &b+10%", ""));
    public static final Template RUNNER_BOOTS = new Template("Runner Boots", "&#E7A1FFRunner Boots",
            List.of("&8ᴀʀᴍᴏʀ", "&7", "&b⛨ &fArmor&7 » &b+5.5%", "&b❉ &fSpeed &7» &b+20%", ""));
    public static final Template FEATHER_BOOTS = new Template("Feather Boots", "&#99D8FFFeather Boots",
            List.of("&8ᴀʀᴍᴏʀ", "&7", "&b⛨ &fArmor&7 » &b+5.5%", "", "&#53CFFFℹ&f &f&nSpecials", "&7 - &fSneak to gently fall", ""));

    private ArmorItemTemplates() {}

    public record Template(String plainName, String styledName, List<String> styledLore) {}
}