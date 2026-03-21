package org.tekkabyte.artifactedCore.upgrades;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.tekkabyte.artifactedCore.data.PlayerState;

import java.util.ArrayList;
import java.util.List;

import static org.tekkabyte.artifactedCore.data.PlayerState.*;

public final class ToolTree implements UpgradeTree {
    public static final String ROOT_WOOD_PICK = "tool.root.wood_pick";
    public static final String PICK_STONE = "tool.pick.stone";
    public static final String PICK_IRON = "tool.pick.iron";
    public static final String PICK_DIAMOND = "tool.pick.diamond";
    public static final String PICK_GOLD = "tool.pick.gold";
    public static final String PICK_DIAMOND_UPGRADED = "tool.pick.diamond.upgraded";
    public static final String AXE_WOOD = "tool.axe.wood";
    public static final String AXE_STONE = "tool.axe.stone";
    public static final String AXE_STONE_UPGRADED = "tool.axe.stone.upgraded";
    public static final String MACE_STONE = "tool.mace.stone";
    public static final String AXE_IRON = "tool.axe.iron";
    public static final String MULTI_WOOD = "tool.multi.wood";
    public static final String MULTI_IRON = "tool.multi.iron";
    public static final String MULTI_DIAMOND = "tool.multi.diamond";
    public static final String MULTI_GOLD = "tool.multi.gold";
    public static final String MULTI_DYNAMITE = "tool.multi.dynamite";

    private final UpgradeService upgrades;

    public ToolTree(UpgradeService upgrades) {
        this.upgrades = upgrades;
    }

    @Override
    public List<UpgradeOption> nextOptions(PlayerState st) {
        List<UpgradeOption> out = new ArrayList<>(3);

        if (isTerminal(st)) {
            return out;
        }

        if (isStartState(st)) {
            var t = ToolItemTemplates.BASIC_PICKAXE;
            out.add(new UpgradeOption(
                    ROOT_WOOD_PICK,
                    Material.WOODEN_PICKAXE,
                    t.plainName(),
                    upgrades.costWoodPick(),
                    true,
                    false,
                    t.styledName(),
                    t.styledLore()
            ));
            return out;
        }

        if (isToolsMain(st)) {
            out.add(pickOption(PICK_STONE, Material.STONE_PICKAXE, ToolItemTemplates.COBBLE_PICKAXE, upgrades.costStonePick(), true));
            out.add(new UpgradeOption(
                    AXE_WOOD,
                    Material.WOODEN_AXE,
                    WeaponItemTemplates.BASIC_AXE.plainName(),
                    upgrades.costWoodAxe(),
                    true,
                    false,
                    WeaponItemTemplates.BASIC_AXE.styledName(),
                    WeaponItemTemplates.BASIC_AXE.styledLore()
            ));
            out.add(multiOption(MULTI_WOOD, Material.WOODEN_SHOVEL, ToolItemTemplates.MULTI_TOOL, upgrades.costWoodShovel(), true));
            return out;
        }

        if (isToolAxeFinalScreen(st)) {
            out.add(new UpgradeOption(
                    AXE_IRON,
                    Material.IRON_AXE,
                    WeaponItemTemplates.SOUL_BINDER.plainName(),
                    upgrades.costIronAxe(),
                    upgrades.canBuyToolIronAxe(st),
                    st.toolAxeTier == AxeTier.IRON,
                    WeaponItemTemplates.SOUL_BINDER.styledName(),
                    WeaponItemTemplates.SOUL_BINDER.styledLore()
            ));
            return out;
        }

        if (isToolAxeStonePathScreen(st)) {
            out.add(new UpgradeOption(
                    AXE_STONE_UPGRADED,
                    Material.STONE_AXE,
                    WeaponItemTemplates.RAVANGER_AXE.plainName(),
                    upgrades.costUpgradedStoneAxe(),
                    st.toolAxeTier == AxeTier.STONE && !st.toolUpgradedStoneAxeUnlocked,
                    st.toolUpgradedStoneAxeUnlocked,
                    WeaponItemTemplates.RAVANGER_AXE.styledName(),
                    WeaponItemTemplates.RAVANGER_AXE.styledLore()
            ));
            out.add(new UpgradeOption(
                    MACE_STONE,
                    Material.MACE,
                    WeaponItemTemplates.BONKING_DEVICE.plainName(),
                    upgrades.costStoneMace(),
                    st.toolAxeTier == AxeTier.STONE && !st.toolMaceUnlocked,
                    st.toolMaceUnlocked,
                    WeaponItemTemplates.BONKING_DEVICE.styledName(),
                    WeaponItemTemplates.BONKING_DEVICE.styledLore()
            ));
            return out;
        }

        if (st.toolAxeTier == AxeTier.WOOD) {
            out.add(new UpgradeOption(
                    AXE_STONE,
                    Material.STONE_AXE,
                    WeaponItemTemplates.COBBLE_AXE.plainName(),
                    upgrades.costStoneAxe(),
                    true,
                    false,
                    WeaponItemTemplates.COBBLE_AXE.styledName(),
                    WeaponItemTemplates.COBBLE_AXE.styledLore()
            ));
            return out;
        }

        if (st.pickTier == PickTier.STONE && !st.upgradedDiamondPickUnlocked) {
            out.add(pickOption(PICK_IRON, Material.IRON_PICKAXE, ToolItemTemplates.HEAVY_PICKAXE, upgrades.costIronPick(), true));
            return out;
        }

        if (st.pickTier == PickTier.IRON && !st.upgradedDiamondPickUnlocked) {
            out.add(pickOption(PICK_DIAMOND, Material.DIAMOND_PICKAXE, ToolItemTemplates.HEAVIEST_PICKAXE, upgrades.costDiamondPick(), true));
            return out;
        }

        if (st.pickTier == PickTier.DIAMOND && !st.upgradedDiamondPickUnlocked && st.shovelTier == ShovelTier.NONE && st.toolAxeTier == AxeTier.NONE) {
            out.add(pickOption(PICK_DIAMOND_UPGRADED, Material.DIAMOND_PICKAXE, ToolItemTemplates.UNSTABLE_PICKAXE, upgrades.costGoldPick(), true));
            out.add(pickOption(PICK_GOLD, Material.GOLDEN_PICKAXE, ToolItemTemplates.LIGHT_PICKAXE, upgrades.costGoldPick(), true));
            return out;
        }

        if (isWoodMultitoolState(st)) {
            out.add(multiOption(MULTI_IRON, Material.IRON_SHOVEL, ToolItemTemplates.ENHANCED_MULTI_TOOL, upgrades.costIronShovel(), true));
            return out;
        }

        if (st.shovelTier == ShovelTier.IRON && !st.dynamiteUnlocked) {
            out.add(multiOption(MULTI_DIAMOND, Material.DIAMOND_SHOVEL, ToolItemTemplates.GREAT_MULTI_TOOL, upgrades.costDiamondShovel(), true));
            out.add(new UpgradeOption(
                    MULTI_DYNAMITE,
                    Material.RED_CANDLE,
                    ToolItemTemplates.DYNAMITE.plainName(),
                    upgrades.costDynamite(),
                    true,
                    false,
                    ToolItemTemplates.DYNAMITE.styledName(),
                    ToolItemTemplates.DYNAMITE.styledLore()
            ));
            return out;
        }

        if (st.shovelTier == ShovelTier.DIAMOND && !st.dynamiteUnlocked) {
            out.add(new UpgradeOption(
                    MULTI_GOLD,
                    Material.GOLDEN_PICKAXE,
                    ToolItemTemplates.LIGHT_PICKAXE.plainName(),
                    upgrades.costGoldPick(),
                    true,
                    false,
                    ToolItemTemplates.LIGHT_PICKAXE.styledName(),
                    ToolItemTemplates.LIGHT_PICKAXE.styledLore()
            ));
            return out;
        }

        if (st.shovelTier == ShovelTier.STONE && !st.dynamiteUnlocked) {
            out.add(multiOption(MULTI_IRON, Material.IRON_SHOVEL, ToolItemTemplates.ENHANCED_MULTI_TOOL, upgrades.costIronShovel(), true));
            return out;
        }

        return out;
    }

    @Override
    public void purchase(Player p, PlayerState st, String optionId) {
        switch (optionId) {
            case ROOT_WOOD_PICK -> upgrades.buyWoodPick(p);
            case PICK_STONE -> upgrades.buyStonePick(p);
            case PICK_IRON -> upgrades.buyIronPick(p);
            case PICK_DIAMOND -> upgrades.buyDiamondPick(p);
            case PICK_GOLD -> upgrades.buyGoldPick(p);
            case PICK_DIAMOND_UPGRADED -> upgrades.buyUpgradedDiamondPick(p);
            case AXE_WOOD -> {
                if (!isToolsMain(st)) return;
                upgrades.buyToolWoodAxe(p);
            }
            case AXE_STONE -> {
                if (st.toolAxeTier != AxeTier.WOOD) return;
                upgrades.buyToolStoneAxe(p);
            }
            case AXE_STONE_UPGRADED -> {
                if (!(st.toolAxeTier == AxeTier.STONE && !st.toolUpgradedStoneAxeUnlocked)) return;
                upgrades.buyToolUpgradedStoneAxe(p);
            }
            case MACE_STONE -> {
                if (!(st.toolAxeTier == AxeTier.STONE && !st.toolMaceUnlocked)) return;
                upgrades.buyToolStoneMace(p);
            }
            case AXE_IRON -> {
                if (st.toolAxeTier == AxeTier.NONE) return;
                upgrades.buyToolIronAxe(p);
            }
            case MULTI_WOOD -> {
                if (!isToolsMain(st)) return;
                upgrades.buyWoodMultitool(p);
            }
            case MULTI_IRON -> upgrades.buyIronMultitool(p);
            case MULTI_DIAMOND -> upgrades.buyDiamondMultitool(p);
            case MULTI_DYNAMITE -> upgrades.buyDynamite(p);
            default -> {
            }
        }
    }

    @Override
    public UpgradeOption completedOption(PlayerState st) {
        if (st.upgradedDiamondPickUnlocked) {
            var t = ToolItemTemplates.UNSTABLE_PICKAXE;
            return new UpgradeOption(13, "tool.complete", Material.DIAMOND_PICKAXE, t.plainName(), 0L, false, true, t.styledName(), t.styledLore());
        }
        if (st.pickTier == PickTier.GOLD || st.shovelTier == ShovelTier.GOLD) {
            var t = ToolItemTemplates.LIGHT_PICKAXE;
            return new UpgradeOption(13, "tool.complete", Material.GOLDEN_PICKAXE, t.plainName(), 0L, false, true, t.styledName(), t.styledLore());
        }
        if (st.dynamiteUnlocked) {
            var t = ToolItemTemplates.DYNAMITE;
            return new UpgradeOption(13, "tool.complete", Material.RED_CANDLE, t.plainName(), 0L, false, true, t.styledName(), t.styledLore());
        }
        if (st.toolAxeTier == AxeTier.IRON) {
            var t = WeaponItemTemplates.SOUL_BINDER;
            return new UpgradeOption(13, "tool.complete", Material.IRON_AXE, t.plainName(), 0L, false, true, t.styledName(), t.styledLore());
        }
        return null;
    }

    public boolean shouldOpenWeaponsGui(PlayerState st) {
        return false;
    }

    private boolean isStartState(PlayerState st) {
                return st.pickTier == PickTier.NONE
                && st.shovelTier == ShovelTier.NONE
                && st.toolAxeTier == AxeTier.NONE
                && !st.upgradedDiamondPickUnlocked
                && !st.dynamiteUnlocked;
    }

    private boolean isToolsMain(PlayerState st) {
        return st.pickTier == PickTier.WOOD
                && st.shovelTier == ShovelTier.NONE
                && st.toolAxeTier == AxeTier.NONE
                && !st.upgradedDiamondPickUnlocked
                && !st.dynamiteUnlocked;
    }

    private boolean isWoodMultitoolState(PlayerState st) {
        return (st.shovelTier == ShovelTier.WOOD || st.shovelTier == ShovelTier.STONE) && !st.dynamiteUnlocked;
    }

    private boolean isTerminal(PlayerState st) {
        if (st.upgradedDiamondPickUnlocked) return true;
        if (st.pickTier == PickTier.GOLD) return true;
        if (st.dynamiteUnlocked) return true;
        if (st.toolAxeTier == AxeTier.IRON) return true;
        return st.shovelTier == ShovelTier.GOLD;
    }

    private boolean isToolAxeStonePathScreen(PlayerState st) {
        if (st.toolAxeTier != AxeTier.STONE) return false;
        return !st.toolUpgradedStoneAxeUnlocked && !st.toolMaceUnlocked;
    }

    private boolean isToolAxeFinalScreen(PlayerState st) {
        return st.toolAxeTier == AxeTier.STONE
                && (st.toolUpgradedStoneAxeUnlocked || st.toolMaceUnlocked);
    }

    private UpgradeOption pickOption(String id, Material icon, ToolItemTemplates.Template t, long cost, boolean available) {
        return new UpgradeOption(id, icon, t.plainName(), cost, available, false, t.styledName(), t.styledLore());
    }

    private UpgradeOption multiOption(String id, Material icon, ToolItemTemplates.Template t, long cost, boolean available) {
        return new UpgradeOption(id, icon, t.plainName(), cost, available, false, t.styledName(), t.styledLore());
    }
}
