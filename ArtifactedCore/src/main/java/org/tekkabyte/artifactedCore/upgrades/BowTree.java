package org.tekkabyte.artifactedCore.upgrades;

import org.tekkabyte.artifactedCore.upgrades.UpgradeTree;

import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.tekkabyte.artifactedCore.data.PlayerState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.tekkabyte.artifactedCore.data.PlayerState.*;

public final class BowTree implements UpgradeTree {
    public static final String QC1 = "bow.qc.1";
    public static final String QC2 = "bow.qc.2";
    public static final String QC3 = "bow.qc.3";
    public static final String BOW = "bow.normal";
    public static final String PUNCH1 = "bow.p1";
    public static final String PUNCH2 = "bow.p2";
    public static final String POWER = "bow.power";
    public static final String MULTI = "bow.multi";

    private final UpgradeService upgrades;

    public BowTree(UpgradeService upgrades) {
        this.upgrades = upgrades;
    }

    @Override
    public int[] yellowPaneSlots() {
        return new int[]{39, 41};
    }

    @Override
    public List<UpgradeOption> nextOptions(PlayerState st) {
        List<UpgradeOption> out = new ArrayList<>(8);
        out.add(buildQc(st, 38, QC1, QuickCrossbowTier.NONE, QuickCrossbowTier.QC1, upgrades.costCrossbowBase(), 1));
        out.add(buildQc(st, 29, QC2, QuickCrossbowTier.QC1, QuickCrossbowTier.QC2, upgrades.costQuickCharge2(), 2));
        out.add(buildQc(st, 20, QC3, QuickCrossbowTier.QC2, QuickCrossbowTier.QC3, upgrades.costQuickCharge3(), 3));

        out.add(buildBow(st, 40, BOW, BowPunchTier.NONE, BowPunchTier.BOW, upgrades.costBowBase(), 0));
        out.add(buildBow(st, 31, PUNCH1, BowPunchTier.BOW, BowPunchTier.PUNCH1, upgrades.costPunch1(), 1));
        out.add(buildBow(st, 22, PUNCH2, BowPunchTier.PUNCH1, BowPunchTier.PUNCH2, upgrades.costPunch2(), 2));

        out.add(buildPower(st, 42, POWER, PowerCrossbowTier.NONE, PowerCrossbowTier.POWER, upgrades.costPowerCrossbow(), false));
        out.add(buildPower(st, 33, MULTI, PowerCrossbowTier.POWER, PowerCrossbowTier.MULTISHOT, upgrades.costMultishot(), true));
        return out;
    }

    @Override
    public void purchase(Player p, PlayerState st, String optionId) {
        switch (optionId) {
            case QC1 -> upgrades.buyQuickCharge1(p);
            case QC2 -> upgrades.buyQuickCharge2(p);
            case QC3 -> upgrades.buyQuickCharge3(p);
            case BOW -> upgrades.buyBaseBow(p);
            case PUNCH1 -> upgrades.buyPunch1(p);
            case PUNCH2 -> upgrades.buyPunch2(p);
            case POWER -> upgrades.buyPowerCrossbow(p);
            case MULTI -> upgrades.buyMultishotCrossbow(p);
        }
    }

    private UpgradeOption buildQc(PlayerState st, int slot, String id, QuickCrossbowTier required, QuickCrossbowTier target, long cost, int level) {
        var t = switch (level) {
            case 1 -> BowItemTemplates.QUICK_CHARGE_I;
            case 2 -> BowItemTemplates.QUICK_CHARGE_II;
            default -> BowItemTemplates.QUICK_CHARGE_III;
        };
        Map<Enchantment, Integer> ench = new HashMap<>();
        ench.put(Enchantment.QUICK_CHARGE, level);
        boolean complete = st.quickCrossbowTier.ordinal() >= target.ordinal();
        boolean available = st.quickCrossbowTier == required;
        return new UpgradeOption(slot, id, Material.CROSSBOW, t.plainName(), cost, available, complete, ench, t.styledName(), t.styledLore());
    }

    private UpgradeOption buildBow(PlayerState st, int slot, String id, BowPunchTier required, BowPunchTier target, long cost, int punch) {
        var t = switch (punch) {
            case 0 -> BowItemTemplates.BOW;
            case 1 -> BowItemTemplates.PUNCH_I;
            default -> BowItemTemplates.PUNCH_II;
        };
        boolean complete = st.bowPunchTier.ordinal() >= target.ordinal();
        boolean available = st.bowPunchTier == required;
        if (punch == 0) {
            return new UpgradeOption(slot, id, Material.BOW, t.plainName(), cost, available, complete, t.styledName(), t.styledLore());
        }
        Map<Enchantment, Integer> ench = new HashMap<>();
        ench.put(Enchantment.PUNCH, punch);
        return new UpgradeOption(slot, id, Material.BOW, t.plainName(), cost, available, complete, ench, t.styledName(), t.styledLore());
    }

    private UpgradeOption buildPower(PlayerState st, int slot, String id, PowerCrossbowTier required, PowerCrossbowTier target, long cost, boolean multishot) {
        var t = multishot ? BowItemTemplates.MULTISHOT : BowItemTemplates.POWER;
        Map<Enchantment, Integer> ench = new HashMap<>();
        if (multishot) ench.put(Enchantment.MULTISHOT, 1);
        else ench.put(Enchantment.PIERCING, 2);
        boolean complete = st.powerCrossbowTier.ordinal() >= target.ordinal();
        boolean available = st.powerCrossbowTier == required;
        return new UpgradeOption(slot, id, Material.CROSSBOW, t.plainName(), cost, available, complete, ench, t.styledName(), t.styledLore());
    }
}
