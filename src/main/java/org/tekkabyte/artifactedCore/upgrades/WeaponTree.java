package org.tekkabyte.artifactedCore.upgrades;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.tekkabyte.artifactedCore.data.PlayerState;

import java.util.ArrayList;
import java.util.List;

import static org.tekkabyte.artifactedCore.data.PlayerState.*;

public final class WeaponTree implements UpgradeTree {
    private static final int SLOT_SINGLE = 13;
    private static final int SLOT_LEFT = 11;
    private static final int SLOT_RIGHT = 15;
    private static final int SLOT_THREE_LEFT = 10;
    private static final int SLOT_THREE_MID = 13;
    private static final int SLOT_THREE_RIGHT = 16;

    public static final String SWORD_WOOD = "weapon.sword.wood";
    public static final String SWORD_STONE = "weapon.sword.stone";
    public static final String SWORD_IRON = "weapon.sword.iron";
    public static final String SPEAR_COMBAT = "weapon.spear.combat";
    public static final String SWORD_COPPER = "weapon.sword.copper";
    public static final String SWORD_DIAMOND = "weapon.sword.diamond";

    public static final String TRIDENT_A = "weapon.trident.a";
    public static final String TRIDENT_B = "weapon.trident.b";

    public static final String AXE_WOOD = "weapon.axe.wood";
    public static final String AXE_STONE = "weapon.axe.stone";
    public static final String AXE_STONE_UPGRADED = "weapon.axe.stone.upgraded";
    public static final String MACE_STONE = "weapon.mace.stone";
    public static final String AXE_IRON = "weapon.axe.iron";

    private final UpgradeService upgrades;

    public WeaponTree(UpgradeService upgrades) {
        this.upgrades = upgrades;
    }

    @Override
    public List<UpgradeOption> nextOptions(PlayerState st) {
        List<UpgradeOption> out = new ArrayList<>(3);

        if (isTerminal(st)) {
            return out;
        }

        if (isFinalAxeScreen(st)) {
            out.add(new UpgradeOption(
                    SLOT_SINGLE,
                    AXE_IRON,
                    Material.IRON_AXE,
                    WeaponItemTemplates.SOUL_BINDER.plainName(),
                    upgrades.costIronAxe(),
                    upgrades.canBuyIronAxe(st),
                    st.axeTier.ordinal() >= AxeTier.IRON.ordinal(),
                    WeaponItemTemplates.SOUL_BINDER.styledName(),
                    WeaponItemTemplates.SOUL_BINDER.styledLore()
            ));
            return out;
        }

        if (isWoodAxeScreen(st)) {
            out.add(new UpgradeOption(
                    SLOT_SINGLE,
                    AXE_STONE,
                    Material.STONE_AXE,
                    WeaponItemTemplates.COBBLE_AXE.plainName(),
                    upgrades.costStoneAxe(),
                    upgrades.canBuyStoneAxe(st),
                    false,
                    WeaponItemTemplates.COBBLE_AXE.styledName(),
                    WeaponItemTemplates.COBBLE_AXE.styledLore()
            ));
            return out;
        }

        if (isStoneAxePathScreen(st)) {
            out.add(new UpgradeOption(
                    SLOT_LEFT,
                    AXE_STONE_UPGRADED,
                    Material.STONE_AXE,
                    WeaponItemTemplates.RAVANGER_AXE.plainName(),
                    upgrades.costUpgradedStoneAxe(),
                    canBuyAxePathUpgraded(st),
                    st.upgradedStoneAxeUnlocked,
                    WeaponItemTemplates.RAVANGER_AXE.styledName(),
                    WeaponItemTemplates.RAVANGER_AXE.styledLore()
            ));
            out.add(new UpgradeOption(
                    SLOT_RIGHT,
                    MACE_STONE,
                    Material.MACE,
                    WeaponItemTemplates.BONKING_DEVICE.plainName(),
                    upgrades.costStoneMace(),
                    canBuyAxePathMace(st),
                    st.maceUnlocked,
                    WeaponItemTemplates.BONKING_DEVICE.styledName(),
                    WeaponItemTemplates.BONKING_DEVICE.styledLore()
            ));
            return out;
        }

        if (st.swordTier == SwordTier.COPPER) {
            out.add(new UpgradeOption(
                    SLOT_SINGLE,
                    SWORD_DIAMOND,
                    Material.DIAMOND_SWORD,
                    WeaponItemTemplates.STORM_BREAKER.plainName(),
                    upgrades.costDiamondSword(),
                    upgrades.canBuyDiamondSword(st),
                    st.swordTier.ordinal() >= SwordTier.DIAMOND.ordinal(),
                    WeaponItemTemplates.STORM_BREAKER.styledName(),
                    WeaponItemTemplates.STORM_BREAKER.styledLore()
            ));
            return out;
        }

        if (st.spearTier == SpearTier.COMBAT && st.tridentChoice == TridentChoice.NONE && weaponAxeDoesNotBlockSword(st)) {
            out.add(new UpgradeOption(
                    SLOT_LEFT,
                    TRIDENT_A,
                    Material.TRIDENT,
                    WeaponItemTemplates.POSEIDONS_TRIDENT.plainName(),
                    upgrades.costTridentA(),
                    upgrades.canBuyTridentA(st),
                    st.tridentChoice == TridentChoice.A,
                    WeaponItemTemplates.POSEIDONS_TRIDENT.styledName(),
                    WeaponItemTemplates.POSEIDONS_TRIDENT.styledLore()
            ));
            out.add(new UpgradeOption(
                    SLOT_RIGHT,
                    TRIDENT_B,
                    Material.TRIDENT,
                    WeaponItemTemplates.WIND_BURST_SPEAR.plainName(),
                    upgrades.costTridentB(),
                    upgrades.canBuyTridentB(st),
                    st.tridentChoice == TridentChoice.B,
                    WeaponItemTemplates.WIND_BURST_SPEAR.styledName(),
                    WeaponItemTemplates.WIND_BURST_SPEAR.styledLore()
            ));
            return out;
        }

        if (st.swordTier == SwordTier.IRON && st.spearTier == SpearTier.NONE && weaponAxeDoesNotBlockSword(st)) {
            out.add(new UpgradeOption(
                    SLOT_LEFT,
                    SPEAR_COMBAT,
                    Material.IRON_SPEAR,
                    WeaponItemTemplates.COMBAT_SPEAR.plainName(),
                    upgrades.costCombatSpear(),
                    upgrades.canBuyCombatSpear(st),
                    st.spearTier == SpearTier.COMBAT,
                    WeaponItemTemplates.COMBAT_SPEAR.styledName(),
                    WeaponItemTemplates.COMBAT_SPEAR.styledLore()
            ));
            out.add(new UpgradeOption(
                    SLOT_RIGHT,
                    SWORD_COPPER,
                    Material.COPPER_SWORD,
                    WeaponItemTemplates.CONDUCTIVE_SWORD.plainName(),
                    upgrades.costCopperSword(),
                    upgrades.canBuyCopperSword(st),
                    st.swordTier.ordinal() >= SwordTier.COPPER.ordinal(),
                    WeaponItemTemplates.CONDUCTIVE_SWORD.styledName(),
                    WeaponItemTemplates.CONDUCTIVE_SWORD.styledLore()
            ));
            return out;
        }

        if (st.swordTier == SwordTier.STONE && weaponAxeDoesNotBlockSword(st)) {
            out.add(new UpgradeOption(
                    SLOT_LEFT,
                    SWORD_IRON,
                    Material.IRON_SWORD,
                    WeaponItemTemplates.LONG_SWORD.plainName(),
                    upgrades.costIronSword(),
                    upgrades.canBuyIronSword(st),
                    st.swordTier.ordinal() >= SwordTier.IRON.ordinal(),
                    WeaponItemTemplates.LONG_SWORD.styledName(),
                    WeaponItemTemplates.LONG_SWORD.styledLore()
            ));
            out.add(new UpgradeOption(
                    SLOT_RIGHT,
                    AXE_STONE,
                    Material.STONE_AXE,
                    WeaponItemTemplates.COBBLE_AXE.plainName(),
                    upgrades.costStoneAxe(),
                    weaponAxeDoesNotBlockSword(st) && st.swordTier == SwordTier.STONE,
                    false,
                    WeaponItemTemplates.COBBLE_AXE.styledName(),
                    WeaponItemTemplates.COBBLE_AXE.styledLore()
                ));
            return out;
        }

        if (st.swordTier == SwordTier.WOOD && weaponAxeDoesNotBlockSword(st)) {
            out.add(new UpgradeOption(
                    SLOT_LEFT,
                    SWORD_STONE,
                    Material.STONE_SWORD,
                    WeaponItemTemplates.COBBLE_SWORD.plainName(),
                    upgrades.costStoneSword(),
                    upgrades.canBuyStoneSword(st),
                    st.swordTier.ordinal() >= SwordTier.STONE.ordinal(),
                    WeaponItemTemplates.COBBLE_SWORD.styledName(),
                    WeaponItemTemplates.COBBLE_SWORD.styledLore()
            ));
            out.add(new UpgradeOption(
                    SLOT_RIGHT,
                    AXE_WOOD,
                    Material.WOODEN_AXE,
                    WeaponItemTemplates.BASIC_AXE.plainName(),
                    upgrades.costWoodAxe(),
                    upgrades.canBuyWoodAxe(st),
                    st.axeTier.ordinal() >= AxeTier.WOOD.ordinal(),
                    WeaponItemTemplates.BASIC_AXE.styledName(),
                    WeaponItemTemplates.BASIC_AXE.styledLore()
            ));
            return out;
        }

        return out;
    }

    @Override
    public void purchase(Player p, PlayerState st, String optionId) {
        switch (optionId) {
            case SWORD_STONE -> upgrades.buyStoneSword(p);
            case SWORD_IRON -> upgrades.buyIronSword(p);
            case SPEAR_COMBAT -> upgrades.buyCombatSpear(p);
            case SWORD_COPPER -> upgrades.buyCopperSword(p);
            case SWORD_DIAMOND -> upgrades.buyDiamondSword(p);
            case TRIDENT_A -> upgrades.buyTridentA(p);
            case TRIDENT_B -> upgrades.buyTridentB(p);
            case AXE_WOOD -> {
                if (st.axeTier == AxeTier.NONE && st.swordTier == SwordTier.WOOD) {
                    upgrades.buyWoodAxe(p);
                }
            }
            case AXE_STONE -> buyStoneAxePath(p, st);
            case AXE_STONE_UPGRADED -> buyAxePathUpgraded(p, st);
            case MACE_STONE -> buyAxePathMace(p, st);
            case AXE_IRON -> upgrades.buyIronAxe(p);
            default -> {
            }
        }
    }

    @Override
    public UpgradeOption completedOption(PlayerState st) {
        if (st.tridentChoice != TridentChoice.NONE) {
            var t = WeaponItemTemplates.tridentForChoice(st.tridentChoice);
            return new UpgradeOption(13, "weapon.complete", Material.TRIDENT, t.plainName(), 0L, false, true, t.styledName(), t.styledLore());
        }
        if (st.swordTier == SwordTier.DIAMOND) {
            var t = WeaponItemTemplates.STORM_BREAKER;
            return new UpgradeOption(13, "weapon.complete", Material.DIAMOND_SWORD, t.plainName(), 0L, false, true, t.styledName(), t.styledLore());
        }
        if (st.axeTier == AxeTier.IRON) {
            var t = WeaponItemTemplates.SOUL_BINDER;
            return new UpgradeOption(13, "weapon.complete", Material.IRON_AXE, t.plainName(), 0L, false, true, t.styledName(), t.styledLore());
        }
        return null;
    }

    private boolean isWoodAxeScreen(PlayerState st) {
        return st.axeTier == AxeTier.WOOD;
    }

    private boolean isStoneAxePathScreen(PlayerState st) {
        if (st.axeTier != AxeTier.STONE) return false;
        return !st.upgradedStoneAxeUnlocked && !st.maceUnlocked;
    }

    private boolean isFinalAxeScreen(PlayerState st) {
        return st.axeTier == AxeTier.STONE && (st.upgradedStoneAxeUnlocked || st.maceUnlocked);
    }

    private boolean isTerminal(PlayerState st) {
        if (st.tridentChoice != TridentChoice.NONE) return true;
        if (st.swordTier == SwordTier.DIAMOND) return true;
        return st.axeTier.ordinal() >= AxeTier.IRON.ordinal();
    }

    private boolean weaponAxeDoesNotBlockSword(PlayerState st) {
        return st.axeTier == AxeTier.NONE;
    }

    private boolean canBuyAxePathUpgraded(PlayerState st) {
        if (st.upgradedStoneAxeUnlocked) return false;
        return st.axeTier == AxeTier.WOOD || st.axeTier == AxeTier.STONE;
    }

    private boolean canBuyAxePathMace(PlayerState st) {
        if (st.maceUnlocked) return false;
        return st.axeTier == AxeTier.WOOD || st.axeTier == AxeTier.STONE;
    }

    private void buyStoneAxePath(Player p, PlayerState st) {
        if (st.axeTier == AxeTier.WOOD) {
            upgrades.buyStoneAxe(p);
            return;
        }

        if (st.axeTier != AxeTier.NONE || st.swordTier != SwordTier.STONE) {
            return;
        }

        st.axeTier = AxeTier.WOOD;
        upgrades.buyStoneAxe(p);
        if (st.axeTier != AxeTier.STONE) {
            st.axeTier = AxeTier.NONE;
        }
    }

    private void buyAxePathUpgraded(Player p, PlayerState st) {
        if (!canBuyAxePathUpgraded(st)) return;

        boolean promoted = false;
        if (st.axeTier == AxeTier.WOOD) {
            st.axeTier = AxeTier.STONE;
            promoted = true;
        }

        boolean before = st.upgradedStoneAxeUnlocked;
        upgrades.buyUpgradedStoneAxe(p);

        if (!before && !st.upgradedStoneAxeUnlocked && promoted) {
            st.axeTier = AxeTier.WOOD;
        }
    }

    private void buyAxePathMace(Player p, PlayerState st) {
        if (!canBuyAxePathMace(st)) return;

        boolean promoted = false;
        if (st.axeTier == AxeTier.WOOD) {
            st.axeTier = AxeTier.STONE;
            promoted = true;
        }

        boolean before = st.maceUnlocked;
        upgrades.buyStoneMace(p);

        if (!before && !st.maceUnlocked && promoted) {
            st.axeTier = AxeTier.WOOD;
            return;
        }

        if (!before && st.maceUnlocked && promoted) {
            upgrades.synchronizeOwnedItems(p);
        }
    }
}
