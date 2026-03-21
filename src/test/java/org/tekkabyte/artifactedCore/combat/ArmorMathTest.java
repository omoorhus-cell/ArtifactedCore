package org.tekkabyte.artifactedCore.combat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ArmorMathTest {

    @Test
    void ironSetScalesToAFullArmorBar() {
        double ironPieceGameplayArmor = ArmorMath.gameplayArmorPointsForReductionPercent(7.5d);
        double ironSetVisualArmor = ArmorMath.visualArmorPointsForGameplay(ironPieceGameplayArmor) * 4.0d;

        assertEquals(20.0d, ironSetVisualArmor, 1.0e-9);
    }

    @Test
    void lowerTiersScaleByTheSameRatio() {
        double leatherSetVisualArmor = ArmorMath.visualArmorPointsForGameplay(
                ArmorMath.gameplayArmorPointsForReductionPercent(2.5d)
        ) * 4.0d;
        double chainSetVisualArmor = ArmorMath.visualArmorPointsForGameplay(
                ArmorMath.gameplayArmorPointsForReductionPercent(5.0d)
        ) * 4.0d;

        assertEquals(20.0d / 3.0d, leatherSetVisualArmor, 1.0e-9);
        assertEquals(40.0d / 3.0d, chainSetVisualArmor, 1.0e-9);
    }

    @Test
    void armorModifierMatchesVanillaFormulaForLegacyArmorPoints() {
        assertEquals(-1.0d, ArmorMath.armorDamageModifier(10.0d, 7.5d, 0.0d), 1.0e-9);
        assertEquals(0.0d, ArmorMath.armorDamageModifier(10.0d, 0.0d, 0.0d), 1.0e-9);
    }
}
