package org.tekkabyte.artifactedCore.upgrades;

import java.util.List;

public final class BowItemTemplates {
    public static final Template BOW = new Template("Bow", "&#84CC16Bow", List.of("&8ranged", "&7", "&#84CC16Normal bow path starter."));
    public static final Template PUNCH_I = new Template("Punch I Bow", "&#3B82F6Punch I Bow", List.of("&8ranged", "&7", "&#3B82F6Stronger knockback arrows."));
    public static final Template PUNCH_II = new Template("Punch II Bow", "&#8B5CF6Punch II Bow", List.of("&8ranged", "&7", "&#8B5CF6Maximum bow knockback."));

    public static final Template QUICK_CHARGE_I = new Template("Quick Charge I Crossbow", "&#22C55EQuick Charge I Crossbow", List.of("&8ranged", "&7", "&#22C55EReloads faster."));
    public static final Template QUICK_CHARGE_II = new Template("Quick Charge II Crossbow", "&#3B82F6Quick Charge II Crossbow", List.of("&8ranged", "&7", "&#3B82F6Faster reload speed."));
    public static final Template QUICK_CHARGE_III = new Template("Quick Charge III Crossbow", "&#8B5CF6Quick Charge III Crossbow", List.of("&8ranged", "&7", "&#8B5CF6Maximum reload speed."));

    public static final Template POWER = new Template("Power Crossbow", "&#F59E0BPower Crossbow", List.of("&8ranged", "&7", "&#F59E0BHigh single shot damage."));
    public static final Template MULTISHOT = new Template("Multishot Crossbow", "&#EF4444Multishot Crossbow", List.of("&8ranged", "&7", "&#EF4444Fires multiple bolts."));

    private BowItemTemplates() {}

    public record Template(String plainName, String styledName, List<String> styledLore) {}
}
