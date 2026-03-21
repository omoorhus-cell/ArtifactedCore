package org.tekkabyte.artifactedCore.upgrades;

import java.util.List;

public final class ToolItemTemplates {
    public static final Template BASIC_PICKAXE = new Template("Basic Pickaxe", "&7Basic Pickaxe",
            List.of("&8ᴘɪᴄᴋᴀxᴇ", "&7", "&d⛏ &fMining Speed &7» &d1", ""));
    public static final Template COBBLE_PICKAXE = new Template("Cobble Pickaxe", "&fCobble Pickaxe",
            List.of("&8ᴘɪᴄᴋᴀxᴇ", "&7", "&d⛏ &fMining Speed &7» &d1.5", ""));
    public static final Template HEAVY_PICKAXE = new Template("Heavy Pickaxe", "&#99D8FFHeavy Pickaxe",
            List.of("&8ᴘɪᴄᴋᴀxᴇ", "&7", "&d⛏ &fMining Speed &7» &d2", "&b❉ &fSpeed &7» &b-15%", ""));
    public static final Template HEAVIEST_PICKAXE = new Template("Heaviest Pickaxe", "&#E7A1FFHeaviest Pickaxe",
            List.of("&8ᴘɪᴄᴋᴀxᴇ", "&7", "&d⛏ &fMining Speed &7» &d2.5", "&b❉ &fSpeed &7» &b-25%", ""));
    public static final Template UNSTABLE_PICKAXE = new Template("Unstable Pickaxe", "&#FAF257Unstable Pickaxe",
            List.of("&8ᴘɪᴄᴋᴀxᴇ", "&7", "&d⛏ &fMining Speed &7» &d3", "&b❉ &fSpeed &7» &b-20%", "", "&#53CFFFℹ&f &f&nSpecials", "&7 - &fVery &cunstable&f. Use with caution", ""));
    public static final Template LIGHT_PICKAXE = new Template("Light Pickaxe", "&#FAF257Light Pickaxe",
            List.of("&8ᴘɪᴄᴋᴀxᴇ", "&7", "&d⛏ &fMining Speed &7» &d2.5", "&b❉ &fSpeed &7» &b+20%", "", "&#53CFFFℹ&f &f&nSpecials", "&7 - &fImbued with light magic", ""));

    public static final Template MULTI_TOOL = new Template("Multi-Tool", "&fMulti-Tool",
            List.of("&8ᴘɪᴄᴋᴀxᴇ", "&7", "&d⛏ &fMining Speed &7» &d1", "", "&#53CFFFℹ&f &f&nSpecials", "&7 - &fAll blocks mine at same efficiency, regardless of tool-type", ""));
    public static final Template STONE_MULTITOOL = new Template("Stone Multitool", "&#22C55EStone Multitool",
            List.of("&8ᴘɪᴄᴋᴀxᴇ", "&7", "&d⛏ &fMining Speed &7» &d1.25", "", "&#53CFFFℹ&f &f&nSpecials", "&7 - &fAll blocks mine at same efficiency, regardless of tool-type", ""));
    public static final Template ENHANCED_MULTI_TOOL = new Template("Enhanced Multi-Tool",  "&#99D8FFEnhanced Multi-Tool",
            List.of("&8ᴘɪᴄᴋᴀxᴇ", "&7", "&d⛏ &fMining Speed &7» &d1.5", "", "&#53CFFFℹ&f &f&nSpecials", "&7 - &fAll blocks mine at same efficiency, regardless of tool-type", ""));
    public static final Template GREAT_MULTI_TOOL = new Template("Great Multi-Tool", "&#E7A1FFGreat Multi-Tool",
            List.of("&8ᴘɪᴄᴋᴀxᴇ", "&7", "&d⛏ &fMining Speed &7» &d2", "", "&#53CFFFℹ&f &f&nSpecials", "&7 - &fAll blocks mine at same efficiency, regardless of tool-type", ""));
    public static final Template DYNAMITE = new Template("Dynamite", "&#FAF257Dynamite",
            List.of("&8ᴅʏɴᴀᴍɪᴛᴇ", "&7", "&c⛏ &fExplosive Radius &7» &c1", "&#53CFFFℹ&f &f&nSpecials", "&7 - &fExplodes blocks after a delay, also deals slight damage", ""));

    private ToolItemTemplates() {}

    public record Template(String plainName, String styledName, List<String> styledLore) {}
}
