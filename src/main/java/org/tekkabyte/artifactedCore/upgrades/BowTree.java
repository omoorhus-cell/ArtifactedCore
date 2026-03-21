package org.tekkabyte.artifactedCore.upgrades;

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
    public static final String WIND_BURST = "bow.wind_burst";
    public static final String POWER = "bow.power";
    public static final String MULTI = "bow.multi";
    public static final String SNOWBALL = "bow.snowball_cannon";
    public static final String WHITE_BUNDLE = "bow.bundle.white";
    public static final String GRAY_BUNDLE = "bow.bundle.gray";
    public static final String LIME_BUNDLE = "bow.bundle.lime";

    private final UpgradeService upgrades;

    public BowTree(UpgradeService upgrades) {
        this.upgrades = upgrades;
    }

    @Override
    public List<UpgradeOption> nextOptions(PlayerState st) {
        List<UpgradeOption> out = new ArrayList<>(3);

        if (isTerminal(st)) {
            return out;
        }

        if (st.rangedSpecialTier == RangedSpecialTier.WHITE_BUNDLE) {
            out.add(bundleColorOption(GRAY_BUNDLE, Material.GRAY_BUNDLE, BowItemTemplates.SPIKE_POUCH, upgrades.costGrayBundle()));
            out.add(bundleColorOption(LIME_BUNDLE, Material.LIME_BUNDLE, BowItemTemplates.POISON_POUCH, upgrades.costLimeBundle()));
            return out;
        }

        if (st.quickCrossbowTier == QuickCrossbowTier.QC3 && st.rangedSpecialTier == RangedSpecialTier.NONE) {
            out.add(snowballOption());
            out.add(whiteBundleOption());
            return out;
        }

        if (st.powerCrossbowTier == PowerCrossbowTier.MULTISHOT && st.rangedSpecialTier == RangedSpecialTier.NONE) {
            out.add(snowballOption());
            out.add(whiteBundleOption());
            return out;
        }

        if (st.quickCrossbowTier == QuickCrossbowTier.QC2 && st.rangedSpecialTier == RangedSpecialTier.NONE) {
            out.add(buildQc(st, QC3, QuickCrossbowTier.QC2, QuickCrossbowTier.QC3, upgrades.costQuickCharge3(), 3));
            return out;
        }

        if (st.quickCrossbowTier == QuickCrossbowTier.QC1 && st.rangedSpecialTier == RangedSpecialTier.NONE) {
            out.add(buildQc(st, QC2, QuickCrossbowTier.QC1, QuickCrossbowTier.QC2, upgrades.costQuickCharge2(), 2));
            return out;
        }

        if (st.powerCrossbowTier == PowerCrossbowTier.POWER && st.rangedSpecialTier == RangedSpecialTier.NONE) {
            out.add(buildPower(st, MULTI, PowerCrossbowTier.POWER, PowerCrossbowTier.MULTISHOT, upgrades.costMultishot(), true));
            return out;
        }

        if (st.bowPunchTier == BowPunchTier.PUNCH1 && st.rangedSpecialTier == RangedSpecialTier.NONE) {
            out.add(buildBow(st, PUNCH2, BowPunchTier.PUNCH1, BowPunchTier.PUNCH2, upgrades.costPunch2(), 2));
            return out;
        }

        if (st.bowPunchTier == BowPunchTier.PUNCH2 && st.rangedSpecialTier == RangedSpecialTier.NONE) {
            out.add(buildBow(st, WIND_BURST, BowPunchTier.PUNCH2, BowPunchTier.WIND_BURST, upgrades.costWindBurstBow(), 3));
            return out;
        }

        if (isTier1Ranged(st)) {
            out.add(buildBow(st, PUNCH1, BowPunchTier.BOW, BowPunchTier.PUNCH1, upgrades.costPunch1(), 1));
            out.add(buildQc(st, QC1, QuickCrossbowTier.NONE, QuickCrossbowTier.QC1, upgrades.costCrossbowBase(), 1));
            out.add(buildPower(st, POWER, PowerCrossbowTier.NONE, PowerCrossbowTier.POWER, upgrades.costPowerCrossbow(), false));
            return out;
        }

        if (isStartState(st)) {
            out.add(buildBow(st, BOW, BowPunchTier.NONE, BowPunchTier.BOW, upgrades.costBowBase(), 0));
            return out;
        }

        return out;
    }

    @Override
    public void purchase(Player p, PlayerState st, String optionId) {
        switch (optionId) {
            case BOW -> upgrades.buyBaseBow(p);
            case PUNCH1 -> upgrades.buyPunch1(p);
            case PUNCH2 -> upgrades.buyPunch2(p);
            case WIND_BURST -> upgrades.buyWindBurstBow(p);
            case QC1 -> upgrades.buyQuickCharge1(p);
            case QC2 -> upgrades.buyQuickCharge2(p);
            case QC3 -> upgrades.buyQuickCharge3(p);
            case POWER -> upgrades.buyPowerCrossbow(p);
            case MULTI -> upgrades.buyMultishotCrossbow(p);
            case SNOWBALL -> upgrades.buySnowballCannon(p);
            case WHITE_BUNDLE -> upgrades.buyWhiteBundle(p);
            case GRAY_BUNDLE -> upgrades.buyGrayBundle(p);
            case LIME_BUNDLE -> upgrades.buyLimeBundle(p);
            default -> {
            }
        }
    }

    @Override
    public UpgradeOption completedOption(PlayerState st) {
        if (st.rangedSpecialTier == RangedSpecialTier.SNOWBALL_CANNON) {
            var t = BowItemTemplates.SNOWBALL_CANNON;
            return new UpgradeOption(13, "bow.complete", Material.IRON_HORSE_ARMOR, t.plainName(), 0L, false, true, t.styledName(), t.styledLore());
        }
        if (st.rangedSpecialTier == RangedSpecialTier.GRAY_BUNDLE) {
            var t = BowItemTemplates.SPIKE_POUCH;
            return new UpgradeOption(13, "bow.complete", Material.GRAY_BUNDLE, t.plainName(), 0L, false, true, t.styledName(), t.styledLore());
        }
        if (st.rangedSpecialTier == RangedSpecialTier.LIME_BUNDLE) {
            var t = BowItemTemplates.POISON_POUCH;
            return new UpgradeOption(13, "bow.complete", Material.LIME_BUNDLE, t.plainName(), 0L, false, true, t.styledName(), t.styledLore());
        }
        if (st.bowPunchTier == BowPunchTier.WIND_BURST) {
            var t = BowItemTemplates.WIND_BURST_BOW;
            Map<Enchantment, Integer> ench = new HashMap<>();
            ench.put(Enchantment.PUNCH, 1);
            return new UpgradeOption(13, "bow.complete", Material.BOW, t.plainName(), 0L, false, true, ench, t.styledName(), t.styledLore());
        }
        return null;
    }

    private boolean isStartState(PlayerState st) {
        return st.bowPunchTier == BowPunchTier.NONE
                && st.quickCrossbowTier == QuickCrossbowTier.NONE
                && st.powerCrossbowTier == PowerCrossbowTier.NONE
                && st.rangedSpecialTier == RangedSpecialTier.NONE;
    }

    private boolean isTier1Ranged(PlayerState st) {
        return st.bowPunchTier == BowPunchTier.BOW
                && st.quickCrossbowTier == QuickCrossbowTier.NONE
                && st.powerCrossbowTier == PowerCrossbowTier.NONE
                && st.rangedSpecialTier == RangedSpecialTier.NONE;
    }

    private boolean isTerminal(PlayerState st) {
        if (st.bowPunchTier == BowPunchTier.WIND_BURST) return true;
        return st.rangedSpecialTier == RangedSpecialTier.SNOWBALL_CANNON
                || st.rangedSpecialTier == RangedSpecialTier.GRAY_BUNDLE
                || st.rangedSpecialTier == RangedSpecialTier.LIME_BUNDLE;
    }

    private UpgradeOption snowballOption() {
        var t = BowItemTemplates.SNOWBALL_CANNON;
        return new UpgradeOption(
                SNOWBALL,
                Material.IRON_HORSE_ARMOR,
                t.plainName(),
                upgrades.costSnowballCannon(),
                true,
                false,
                t.styledName(),
                t.styledLore()
        );
    }

    private UpgradeOption whiteBundleOption() {
        var t = BowItemTemplates.STUN_POUCH;
        return new UpgradeOption(
                WHITE_BUNDLE,
                Material.WHITE_BUNDLE,
                t.plainName(),
                upgrades.costWhiteBundle(),
                true,
                false,
                t.styledName(),
                t.styledLore()
        );
    }

    private UpgradeOption bundleColorOption(String id, Material icon, BowItemTemplates.Template t, long cost) {
        return new UpgradeOption(
                id,
                icon,
                t.plainName(),
                cost,
                true,
                false,
                t.styledName(),
                t.styledLore()
        );
    }

    private UpgradeOption buildQc(PlayerState st, String id, QuickCrossbowTier required, QuickCrossbowTier target, long cost, int level) {
        var t = switch (level) {
            case 1 -> BowItemTemplates.BASIC_CROSSBOW;
            case 2 -> BowItemTemplates.FAST_CROSSBOW;
            default -> BowItemTemplates.RAPID_CROSSBOW;
        };
        boolean complete = st.quickCrossbowTier.ordinal() >= target.ordinal();
        boolean available = st.quickCrossbowTier == required && st.rangedSpecialTier == RangedSpecialTier.NONE;
        Map<Enchantment, Integer> ench = new HashMap<>();
        if (level == 2) ench.put(Enchantment.QUICK_CHARGE, 1);
        if (level == 3) ench.put(Enchantment.QUICK_CHARGE, 2);
        return new UpgradeOption(id, Material.CROSSBOW, t.plainName(), cost, available, complete, ench, t.styledName(), t.styledLore());
    }

    private UpgradeOption buildBow(PlayerState st, String id, BowPunchTier required, BowPunchTier target, long cost, int punch) {
        var t = switch (punch) {
            case 0 -> BowItemTemplates.BASIC_BOW;
            case 1 -> BowItemTemplates.LONG_BOW;
            case 2 -> BowItemTemplates.SNIPER_BOW;
            default -> BowItemTemplates.WIND_BURST_BOW;
        };
        boolean complete = st.bowPunchTier.ordinal() >= target.ordinal();
        boolean available = st.bowPunchTier == required && st.rangedSpecialTier == RangedSpecialTier.NONE;
        if (punch == 0 || punch == 1 || punch == 2) {
            return new UpgradeOption(id, Material.BOW, t.plainName(), cost, available, complete, t.styledName(), t.styledLore());
        }
        Map<Enchantment, Integer> ench = new HashMap<>();
        ench.put(Enchantment.PUNCH, 1);
        return new UpgradeOption(id, Material.BOW, t.plainName(), cost, available, complete, ench, t.styledName(), t.styledLore());
    }

    private UpgradeOption buildPower(PlayerState st, String id, PowerCrossbowTier required, PowerCrossbowTier target, long cost, boolean multishot) {
        var t = multishot ? BowItemTemplates.VOLLEY_CROSSBOW : BowItemTemplates.HEAVY_CROSSBOW;
        Map<Enchantment, Integer> ench = new HashMap<>();
        if (multishot) ench.put(Enchantment.MULTISHOT, 1);
        boolean complete = st.powerCrossbowTier.ordinal() >= target.ordinal();
        boolean available = st.powerCrossbowTier == required && st.rangedSpecialTier == RangedSpecialTier.NONE;
        return new UpgradeOption(id, Material.CROSSBOW, t.plainName(), cost, available, complete, ench, t.styledName(), t.styledLore());
    }
}
