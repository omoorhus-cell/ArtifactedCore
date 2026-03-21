package org.tekkabyte.artifactedCore.combat;

public final class ArmorMath {
    public static final double LEGACY_IRON_SET_ARMOR_POINTS = 7.5d;
    public static final double TARGET_IRON_SET_VISUAL_ARMOR_POINTS = 20.0d;
    public static final double VISUAL_ARMOR_SCALE = TARGET_IRON_SET_VISUAL_ARMOR_POINTS / LEGACY_IRON_SET_ARMOR_POINTS;

    private ArmorMath() {
    }

    public static double gameplayArmorPointsForReductionPercent(double damageReductionPercent) {
        return damageReductionPercent / 4.0d;
    }

    public static double visualArmorPointsForGameplay(double gameplayArmorPoints) {
        return gameplayArmorPoints * VISUAL_ARMOR_SCALE;
    }

    public static double armorDamageModifier(double damageBeforeArmor, double armorPoints, double armorToughness) {
        if (damageBeforeArmor <= 0d || armorPoints <= 0d) {
            return 0d;
        }

        double toughness = Math.max(0d, armorToughness);
        double effectiveArmor = Math.max(
                armorPoints / 5.0d,
                armorPoints - damageBeforeArmor / (2.0d + toughness / 4.0d)
        );
        effectiveArmor = Math.max(0d, Math.min(20.0d, effectiveArmor));
        return -(damageBeforeArmor * effectiveArmor / 25.0d);
    }
}
