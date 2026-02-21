package org.tekkabyte.artifactedCore.upgrades;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.tekkabyte.artifactedCore.data.PlayerState;

import java.util.ArrayList;
import java.util.List;

import static org.tekkabyte.artifactedCore.data.PlayerState.*;

public final class WeaponTree implements UpgradeTree {
    private static final int SLOT_SWORD_COPPER_TO_DIAMOND = 3;
    private static final int SLOT_IRON_SWORD_TO_UPGRADED_STONE_AXE = 13;
    private static final int SLOT_UPGRADED_STONE_TO_IRON_AXE = 15;
    private static final int SLOT_SWORD_IRON_TO_COPPER = 21;
    private static final int SLOT_STONE_AXE_TO_UPGRADED = 23;
    private static final int SLOT_MACE_TO_IRON_AXE = 25;
    private static final int SLOT_IRON_TO_TRIDENT_A = 28;
    private static final int SLOT_IRON_TO_TRIDENT_B = 29;
    private static final int SLOT_IRON_SWORD_TO_STONE_AXE = 31;
    private static final int SLOT_STONE_AXE_TO_MACE = 33;
    private static final int SLOT_SWORD_STONE_TO_IRON = 39;
    private static final int SLOT_AXE_WOOD_TO_STONE = 41;
    private static final int[] CONNECTOR_SLOTS = new int[]{
            SLOT_SWORD_COPPER_TO_DIAMOND,
            SLOT_UPGRADED_STONE_TO_IRON_AXE,
            SLOT_SWORD_IRON_TO_COPPER,
            SLOT_STONE_AXE_TO_UPGRADED,
            SLOT_MACE_TO_IRON_AXE,
            SLOT_IRON_TO_TRIDENT_A,
            SLOT_IRON_TO_TRIDENT_B,
            SLOT_IRON_SWORD_TO_STONE_AXE,
            SLOT_STONE_AXE_TO_MACE,
            SLOT_SWORD_STONE_TO_IRON,
            SLOT_AXE_WOOD_TO_STONE
    };

    public static final String SWORD_WOOD = "weapon.sword.wood";
    public static final String SWORD_STONE = "weapon.sword.stone";
    public static final String SWORD_IRON = "weapon.sword.iron";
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
    public int[] yellowPaneSlots() {
        return CONNECTOR_SLOTS;
    }

    @Override
    public int[] redPaneSlots(PlayerState st) {
        List<Integer> red = new ArrayList<>(CONNECTOR_SLOTS.length + 1);
        for (int slot : CONNECTOR_SLOTS) {
            if (paneColorForSlot(st, slot) == PaneColor.RED) red.add(slot);
        }
        if (slot13Color(st) == PaneColor.RED) red.add(SLOT_IRON_SWORD_TO_UPGRADED_STONE_AXE);
        return red.stream().mapToInt(Integer::intValue).toArray();
    }

    @Override
    public int[] orangePaneSlots(PlayerState st) {
        if (slot13Color(st) == PaneColor.ORANGE) {
            return new int[]{SLOT_IRON_SWORD_TO_UPGRADED_STONE_AXE};
        }
        return new int[0];
    }

    @Override
    public int[] limePaneSlots(PlayerState st) {
        List<Integer> lime = new ArrayList<>(CONNECTOR_SLOTS.length + 1);
        for (int slot : CONNECTOR_SLOTS) {
            if (paneColorForSlot(st, slot) == PaneColor.GREEN) lime.add(slot);
        }
        if (slot13Color(st) == PaneColor.GREEN) lime.add(SLOT_IRON_SWORD_TO_UPGRADED_STONE_AXE);
        return lime.stream().mapToInt(Integer::intValue).toArray();
    }

    @Override
    public List<UpgradeOption> nextOptions(PlayerState st) {
        List<UpgradeOption> out = new ArrayList<>(13);

        boolean swordStoneBridge = st.axeTier.ordinal() >= AxeTier.STONE.ordinal();
        boolean weaponAxePathOpen = canUseWeaponAxePath(st);
        boolean canUseTridentBranch = st.swordTier == SwordTier.IRON;
        boolean hasTridentChoice = st.tridentChoice != TridentChoice.NONE;
        boolean canUnlockUpgradedStoneAxe = st.axeTier == AxeTier.STONE || st.swordTier.ordinal() >= SwordTier.COPPER.ordinal();
        boolean canUnlockIronAxeByBranch = st.upgradedStoneAxeUnlocked || st.maceUnlocked;

        out.add(new UpgradeOption(
                49,
                SWORD_WOOD,
                Material.WOODEN_SWORD,
                WeaponItemTemplates.STARTER_SWORD.plainName(),
                0L,
                false,
                st.swordTier.ordinal() >= SwordTier.WOOD.ordinal(),
                WeaponItemTemplates.STARTER_SWORD.styledName(),
                WeaponItemTemplates.STARTER_SWORD.styledLore()
        ));
        out.add(new UpgradeOption(
                48,
                SWORD_STONE,
                Material.STONE_SWORD,
                WeaponItemTemplates.NOVICE_SWORD.plainName(),
                upgrades.costStoneSword(),
                st.swordTier == SwordTier.WOOD || swordStoneBridge,
                st.swordTier.ordinal() >= SwordTier.STONE.ordinal(),
                WeaponItemTemplates.NOVICE_SWORD.styledName(),
                WeaponItemTemplates.NOVICE_SWORD.styledLore()
        ));
        out.add(new UpgradeOption(
                30,
                SWORD_IRON,
                Material.IRON_SWORD,
                WeaponItemTemplates.ELITE_BLADE.plainName(),
                upgrades.costIronSword(),
                st.swordTier == SwordTier.STONE,
                st.swordTier.ordinal() >= SwordTier.IRON.ordinal(),
                WeaponItemTemplates.ELITE_BLADE.styledName(),
                WeaponItemTemplates.ELITE_BLADE.styledLore()
        ));
        out.add(new UpgradeOption(
                12,
                SWORD_COPPER,
                Material.COPPER_SWORD,
                WeaponItemTemplates.COPPER_SWORD.plainName(),
                upgrades.costCopperSword(),
                st.swordTier == SwordTier.IRON,
                st.swordTier.ordinal() >= SwordTier.COPPER.ordinal(),
                WeaponItemTemplates.COPPER_SWORD.styledName(),
                WeaponItemTemplates.COPPER_SWORD.styledLore()
        ));
        out.add(new UpgradeOption(
                2,
                SWORD_DIAMOND,
                Material.DIAMOND_SWORD,
                WeaponItemTemplates.CHAMPION_KATANA.plainName(),
                upgrades.costDiamondSword(),
                st.swordTier == SwordTier.COPPER,
                st.swordTier.ordinal() >= SwordTier.DIAMOND.ordinal(),
                WeaponItemTemplates.CHAMPION_KATANA.styledName(),
                WeaponItemTemplates.CHAMPION_KATANA.styledLore()
        ));
        out.add(new UpgradeOption(
                19,
                TRIDENT_A,
                Material.TRIDENT,
                WeaponItemTemplates.TRIDENT_A.plainName(),
                upgrades.costTridentA(),
                canUseTridentBranch && !hasTridentChoice,
                st.tridentChoice == TridentChoice.A,
                WeaponItemTemplates.TRIDENT_A.styledName(),
                WeaponItemTemplates.TRIDENT_A.styledLore()
        ));
        out.add(new UpgradeOption(
                37,
                TRIDENT_B,
                Material.TRIDENT,
                WeaponItemTemplates.TRIDENT_B.plainName(),
                upgrades.costTridentB(),
                canUseTridentBranch && !hasTridentChoice,
                st.tridentChoice == TridentChoice.B,
                WeaponItemTemplates.TRIDENT_B.styledName(),
                WeaponItemTemplates.TRIDENT_B.styledLore()
        ));

        out.add(new UpgradeOption(
                50,
                AXE_WOOD,
                Material.WOODEN_AXE,
                WeaponItemTemplates.LUMBER_AXE.plainName(),
                upgrades.costWoodAxe(),
                st.axeTier == AxeTier.NONE && st.swordTier == SwordTier.WOOD,
                st.axeTier.ordinal() >= AxeTier.WOOD.ordinal(),
                WeaponItemTemplates.LUMBER_AXE.styledName(),
                WeaponItemTemplates.LUMBER_AXE.styledLore()
        ));
        out.add(new UpgradeOption(
                32,
                AXE_STONE,
                Material.STONE_AXE,
                WeaponItemTemplates.WAR_AXE.plainName(),
                upgrades.costStoneAxe(),
                weaponAxePathOpen && st.axeTier == AxeTier.WOOD,
                st.axeTier.ordinal() >= AxeTier.STONE.ordinal(),
                WeaponItemTemplates.WAR_AXE.styledName(),
                WeaponItemTemplates.WAR_AXE.styledLore()
        ));
        out.add(new UpgradeOption(
                14,
                AXE_STONE_UPGRADED,
                Material.STONE_AXE,
                WeaponItemTemplates.UPGRADED_STONE_AXE.plainName(),
                upgrades.costUpgradedStoneAxe(),
                weaponAxePathOpen && st.axeTier == AxeTier.STONE && canUnlockUpgradedStoneAxe && !st.upgradedStoneAxeUnlocked,
                st.upgradedStoneAxeUnlocked || st.axeTier.ordinal() >= AxeTier.IRON.ordinal(),
                WeaponItemTemplates.UPGRADED_STONE_AXE.styledName(),
                WeaponItemTemplates.UPGRADED_STONE_AXE.styledLore()
        ));
        out.add(new UpgradeOption(
                34,
                MACE_STONE,
                Material.MACE,
                WeaponItemTemplates.MACE_STONE.plainName(),
                upgrades.costStoneMace(),
                weaponAxePathOpen && st.axeTier == AxeTier.STONE && !st.maceUnlocked,
                st.maceUnlocked || st.axeTier.ordinal() >= AxeTier.IRON.ordinal(),
                WeaponItemTemplates.MACE_STONE.styledName(),
                WeaponItemTemplates.MACE_STONE.styledLore()
        ));
        out.add(new UpgradeOption(
                16,
                AXE_IRON,
                Material.IRON_AXE,
                WeaponItemTemplates.CHAMPIONS_AXE.plainName(),
                upgrades.costIronAxe(),
                weaponAxePathOpen && st.axeTier == AxeTier.STONE && canUnlockIronAxeByBranch,
                st.axeTier.ordinal() >= AxeTier.IRON.ordinal(),
                WeaponItemTemplates.CHAMPIONS_AXE.styledName(),
                WeaponItemTemplates.CHAMPIONS_AXE.styledLore()
        ));
        return out;
    }

    @Override
    public void purchase(Player p, PlayerState st, String optionId) {
        switch (optionId) {
            case SWORD_STONE -> upgrades.buyStoneSword(p);
            case SWORD_IRON -> upgrades.buyIronSword(p);
            case SWORD_COPPER -> upgrades.buyCopperSword(p);
            case SWORD_DIAMOND -> upgrades.buyDiamondSword(p);
            case TRIDENT_A -> upgrades.buyTridentA(p);
            case TRIDENT_B -> upgrades.buyTridentB(p);
            case AXE_WOOD -> {
                if (st.swordTier != SwordTier.WOOD && st.axeTier == AxeTier.NONE) return;
                upgrades.buyWoodAxe(p);
            }
            case AXE_STONE -> {
                if (!canUseWeaponAxePath(st)) return;
                upgrades.buyStoneAxe(p);
            }
            case AXE_STONE_UPGRADED -> upgrades.buyUpgradedStoneAxe(p);
            case MACE_STONE -> upgrades.buyStoneMace(p);
            case AXE_IRON -> {
                if (!canUseWeaponAxePath(st)) return;
                upgrades.buyIronAxe(p);
            }
        }
    }

    private boolean canUseWeaponAxePath(PlayerState st) {
        return true;
    }

    private PaneColor paneColorForSlot(PlayerState st, int slot) {
        boolean weaponAxePathOpen = canUseWeaponAxePath(st);
        boolean hasTridentChoice = st.tridentChoice != TridentChoice.NONE;

        return switch (slot) {
            case SLOT_SWORD_COPPER_TO_DIAMOND -> {
                if (st.swordTier.ordinal() > SwordTier.COPPER.ordinal()) yield PaneColor.GREEN;
                if (st.swordTier == SwordTier.COPPER) yield PaneColor.YELLOW;
                yield PaneColor.RED;
            }
            case SLOT_UPGRADED_STONE_TO_IRON_AXE -> {
                if (weaponAxePathOpen && st.axeTier == AxeTier.STONE && st.upgradedStoneAxeUnlocked) yield PaneColor.YELLOW;
                yield PaneColor.RED;
            }
            case SLOT_SWORD_IRON_TO_COPPER -> {
                if (st.swordTier.ordinal() > SwordTier.COPPER.ordinal()) yield PaneColor.GREEN;
                if (st.swordTier == SwordTier.IRON) yield PaneColor.YELLOW;
                yield PaneColor.RED;
            }
            case SLOT_STONE_AXE_TO_UPGRADED -> {
                if (st.axeTier.ordinal() > AxeTier.STONE.ordinal()) yield PaneColor.GREEN;
                if (weaponAxePathOpen && st.axeTier == AxeTier.STONE && !st.upgradedStoneAxeUnlocked) yield PaneColor.YELLOW;
                yield PaneColor.RED;
            }
            case SLOT_MACE_TO_IRON_AXE -> {
                if (weaponAxePathOpen && st.axeTier == AxeTier.STONE && st.maceUnlocked) yield PaneColor.YELLOW;
                yield PaneColor.RED;
            }
            case SLOT_IRON_TO_TRIDENT_A, SLOT_IRON_TO_TRIDENT_B -> {
                if (st.swordTier == SwordTier.IRON && !hasTridentChoice) yield PaneColor.YELLOW;
                yield PaneColor.RED;
            }
            case SLOT_IRON_SWORD_TO_STONE_AXE -> {
                if (st.axeTier.ordinal() > AxeTier.STONE.ordinal()) yield PaneColor.GREEN;
                if (weaponAxePathOpen && st.swordTier == SwordTier.IRON && st.axeTier == AxeTier.WOOD) yield PaneColor.YELLOW;
                yield PaneColor.RED;
            }
            case SLOT_STONE_AXE_TO_MACE -> {
                if (st.axeTier.ordinal() > AxeTier.STONE.ordinal()) yield PaneColor.GREEN;
                if (weaponAxePathOpen && st.axeTier == AxeTier.STONE && !st.maceUnlocked) yield PaneColor.YELLOW;
                yield PaneColor.RED;
            }
            case SLOT_SWORD_STONE_TO_IRON -> {
                if (st.swordTier.ordinal() > SwordTier.IRON.ordinal()) yield PaneColor.GREEN;
                if (st.swordTier == SwordTier.STONE) yield PaneColor.YELLOW;
                yield PaneColor.RED;
            }
            case SLOT_AXE_WOOD_TO_STONE -> {
                if (st.axeTier.ordinal() > AxeTier.STONE.ordinal()) yield PaneColor.GREEN;
                if (weaponAxePathOpen && st.axeTier == AxeTier.WOOD) yield PaneColor.YELLOW;
                yield PaneColor.RED;
            }
            default -> PaneColor.RED;
        };
    }

    private PaneColor slot13Color(PlayerState st) {




        if (st.axeTier.ordinal() >= AxeTier.STONE.ordinal()) return PaneColor.RED;
        if (st.swordTier == SwordTier.DIAMOND) return PaneColor.RED;
        if (st.upgradedStoneAxeUnlocked) return PaneColor.GREEN;
        return PaneColor.ORANGE;
    }

    private enum PaneColor {
        RED,
        YELLOW,
        ORANGE,
        GREEN
    }
}
