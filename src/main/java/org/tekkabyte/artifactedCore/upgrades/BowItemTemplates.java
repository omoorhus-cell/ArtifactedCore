package org.tekkabyte.artifactedCore.upgrades;

import java.util.List;

public final class BowItemTemplates {
    public static final Template BASIC_BOW = new Template("Basic Bow", "&7Basic Bow",
            List.of("&8ʙᴏᴡ", "&7", "&c⚔ &fDamage &7» &c1❤", ""));
    public static final Template LONG_BOW = new Template("Long Bow", "&fLong Bow",
            List.of("&8ʙᴏᴡ", "&7", "&c⚔ &fDamage &7» &c2❤", "", "&#53CFFFℹ&f &f&nSpecials", "&7 - &fThe farther away from your enemy", "&7 &7&o &7&o &7&o &fthe more damage is done", ""));
    public static final Template SNIPER_BOW = new Template("Sniper Bow", "&fSniper Bow",
            List.of("&8ʙᴏᴡ", "&7", "&c⚔ &fDamage &7» &c3❤", "", "&#53CFFFℹ&f &f&nSpecials", "&7 - &fExtreme accuracy", ""));
    public static final Template WIND_BURST_BOW = new Template("Wind Burst Bow", "&fWind Burst Bow",
            List.of("&8ʙᴏᴡ", "&7", "&c⚔ &fDamage &7» &c2❤", "", "&#53CFFFℹ&f &f&nSpecials", "&7 - &fEnchanted with Punch", ""));

    public static final Template BASIC_CROSSBOW = new Template("Basic Crossbow", "&7Basic Crossbow",
            List.of("&8ʙᴏᴡ", "&7", "&c⚔ &fDamage &7» &c2.5❤", "&e✀ &fReload &7» &e100%", ""));
    public static final Template FAST_CROSSBOW = new Template("Fast Crossbow", "&fFast Crossbow",
            List.of("&8ʙᴏᴡ", "&7", "&c⚔ &fDamage &7» &c2.5❤", "&e✀ &fReload &7» &e125%", ""));
    public static final Template RAPID_CROSSBOW = new Template("Rapid Crossbow", "&#99D8FFRapid Crossbow",
            List.of("&8ʙᴏᴡ", "&7", "&c⚔ &fDamage &7» &c2.5❤", "&e✀ &fReload &7» &e150%", ""));

    public static final Template HEAVY_CROSSBOW = new Template("Heavy Crossbow", "&#99D8FFHeavy Crossbow",
            List.of("&8ʙᴏᴡ", "&7", "&c⚔ &fDamage &7» &c3.5❤", "&e✀ &fReload &7» &e100%", "&b❉ &fSpeed &7» &b-25%", ""));
    public static final Template VOLLEY_CROSSBOW = new Template("Volley Crossbow", "&#99D8FFVolley Crossbow",
            List.of("&8ʙᴏᴡ", "&7", "&c⚔ &fDamage &7» &c2❤", "&e✀ &fReload &7» &e100%", "&b❉ &fSpeed &7» &b-25%", ""));

    public static final Template SNOWBALL_CANNON = new Template("Snowball Cannon", "&#E7A1FFSnowball Cannon",
            List.of("&7", "&c⚔ &fDamage &7» &c2.5❤", "", "&#53CFFFℹ&f &f&nSpecials", "&7 - &fMine snow around the map", "&7 - &fThen shoot snowballs!", "", "&#53CFFF⛇ &fSnow &7» &f0/64", ""));

    public static final Template STUN_POUCH = new Template("Stun Pouch", "&#99D8FFStun Pouch",
            List.of("&7", "&#53CFFFℹ&f &f&nSpecials", "&7 - &fShoot a low range projectile that", "&7 - &fBlinds and slows enemies nearby", ""));
    public static final Template SPIKE_POUCH = new Template("Spike Pouch", "&#E7A1FFSpike Pouch",
            List.of("&7", "&#53CFFFℹ&f &f&nSpecials", "&7 - &fShoot a couple spikes at your enemies", ""));
    public static final Template POISON_POUCH = new Template("Poison Pouch", "&#E7A1FFPoison Pouch",
            List.of("&7", "&#53CFFFℹ&f &f&nSpecials", "&7 - &fShoot a low range projectile that", "&7 - &fPoisons and damages enemies nearby", ""));

    private BowItemTemplates() {}

    public record Template(String plainName, String styledName, List<String> styledLore) {}
}

