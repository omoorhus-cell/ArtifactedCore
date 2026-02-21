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
    public static final String AXE_WOOD = "tool.axe.wood";
    public static final String AXE_STONE = "tool.axe.stone";
    public static final String MULTI_WOOD = "tool.multi.wood";
    public static final String MULTI_STONE = "tool.multi.stone";
    public static final String MULTI_IRON = "tool.multi.iron";
    public static final String MULTI_DIAMOND = "tool.multi.diamond";
    public static final String MULTI_GOLD = "tool.multi.gold";

    private final UpgradeService upgrades;

    public ToolTree(UpgradeService upgrades) {
        this.upgrades = upgrades;
    }

    @Override
    public int[] yellowPaneSlots() {
        return new int[]{39, 41};
    }

    @Override
    public int[] redPaneSlots(PlayerState st) {
        Branch branch = chosenBranch(st);
        if (branch == Branch.NONE) return new int[0];
        return branch == Branch.MULTI ? new int[]{39} : new int[]{41};
    }

    @Override
    public int[] limePaneSlots(PlayerState st) {
        Branch branch = chosenBranch(st);
        if (branch == Branch.NONE) return new int[0];
        return branch == Branch.MULTI ? new int[]{41} : new int[]{39};
    }

    @Override
    public List<UpgradeOption> nextOptions(PlayerState st) {
        List<UpgradeOption> out = new ArrayList<>(13);
        var root = ToolItemTemplates.WOOD_PICK;
        out.add(new UpgradeOption(40, ROOT_WOOD_PICK, Material.WOODEN_PICKAXE, root.plainName(), upgrades.costWoodPick(), st.pickTier == PickTier.NONE, st.pickTier != PickTier.NONE, root.styledName(), root.styledLore()));

        boolean opened = st.pickTier != PickTier.NONE;
        boolean pathPick = st.pickTier.ordinal() >= PickTier.STONE.ordinal();
        boolean pathAxe = st.axeTier != AxeTier.NONE;
        boolean pathMulti = st.shovelTier != ShovelTier.NONE;
        boolean pathChosen = pathPick || pathAxe || pathMulti;
        boolean canChooseBranch = opened && !pathChosen;
        out.add(buildPickNode(38, PICK_STONE, st, PickTier.WOOD, PickTier.STONE, upgrades.costStonePick(), ToolItemTemplates.STONE_PICK, canChooseBranch || pathPick));
        out.add(buildPickNode(29, PICK_IRON, st, PickTier.STONE, PickTier.IRON, upgrades.costIronPick(), ToolItemTemplates.IRON_PICK, pathPick));
        out.add(buildPickNode(20, PICK_DIAMOND, st, PickTier.IRON, PickTier.DIAMOND, upgrades.costDiamondPick(), ToolItemTemplates.DIAMOND_PICK, pathPick));
        out.add(buildPickNode(11, PICK_GOLD, st, PickTier.DIAMOND, PickTier.GOLD, upgrades.costGoldPick(), ToolItemTemplates.GOLD_PICK, pathPick));

        out.add(buildAxeNode(31, AXE_WOOD, st, AxeTier.NONE, AxeTier.WOOD, upgrades.costWoodAxe(), WeaponItemTemplates.LUMBER_AXE, canChooseBranch || pathAxe));
        out.add(buildAxeNode(22, AXE_STONE, st, AxeTier.WOOD, AxeTier.STONE, upgrades.costStoneAxe(), WeaponItemTemplates.WAR_AXE, pathAxe));
        out.add(buildMultiNode(42, MULTI_WOOD, st, ShovelTier.NONE, ShovelTier.WOOD, upgrades.costWoodShovel(), ToolItemTemplates.WOOD_MULTI, canChooseBranch || pathMulti));
        out.add(buildMultiNode(33, MULTI_STONE, st, ShovelTier.WOOD, ShovelTier.STONE, upgrades.costStoneShovel(), ToolItemTemplates.STONE_MULTI, pathMulti));
        out.add(buildMultiNode(24, MULTI_IRON, st, ShovelTier.STONE, ShovelTier.IRON, upgrades.costIronShovel(), ToolItemTemplates.IRON_MULTI, pathMulti));
        out.add(buildMultiNode(15, MULTI_DIAMOND, st, ShovelTier.IRON, ShovelTier.DIAMOND, upgrades.costDiamondShovel(), ToolItemTemplates.DIAMOND_MULTI, pathMulti));
        out.add(buildMultiNode(6, MULTI_GOLD, st, ShovelTier.DIAMOND, ShovelTier.GOLD, upgrades.costGoldShovel(), ToolItemTemplates.GOLD_MULTI, pathMulti));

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
            case AXE_WOOD -> {
                if (st.pickTier != PickTier.WOOD || st.shovelTier != ShovelTier.NONE) return;
                upgrades.buyWoodAxe(p);
            }
            case AXE_STONE -> upgrades.buyStoneAxe(p);
            case MULTI_WOOD -> {
                if (st.pickTier != PickTier.WOOD || st.axeTier != AxeTier.NONE) return;
                upgrades.buyWoodMultitool(p);
            }
            case MULTI_STONE -> upgrades.buyStoneMultitool(p);
            case MULTI_IRON -> upgrades.buyIronMultitool(p);
            case MULTI_DIAMOND -> upgrades.buyDiamondMultitool(p);
            case MULTI_GOLD -> upgrades.buyGoldMultitool(p);
        }
    }

    private UpgradeOption buildPickNode(int slot, String id, PlayerState st, PickTier required, PickTier target, long cost, ToolItemTemplates.Template template, boolean laneOpen) {
        boolean complete = st.pickTier.ordinal() >= target.ordinal();
        boolean available = laneOpen && st.pickTier == required;
        Material icon = switch (target) {
            case STONE -> Material.STONE_PICKAXE;
            case IRON -> Material.IRON_PICKAXE;
            case DIAMOND -> Material.DIAMOND_PICKAXE;
            case GOLD -> Material.GOLDEN_PICKAXE;
            default -> Material.WOODEN_PICKAXE;
        };
        return new UpgradeOption(slot, id, icon, template.plainName(), cost, available, complete, template.styledName(), template.styledLore());
    }

    private UpgradeOption buildAxeNode(int slot, String id, PlayerState st, AxeTier required, AxeTier target, long cost, WeaponItemTemplates.Template template, boolean laneOpen) {
        boolean complete = st.axeTier.ordinal() >= target.ordinal();
        boolean available = laneOpen && st.axeTier == required;
        Material icon = switch (target) {
            case WOOD -> Material.WOODEN_AXE;
            case STONE -> Material.STONE_AXE;
            default -> Material.WOODEN_AXE;
        };
        return new UpgradeOption(slot, id, icon, template.plainName(), cost, available, complete, template.styledName(), template.styledLore());
    }

    private UpgradeOption buildMultiNode(int slot, String id, PlayerState st, ShovelTier required, ShovelTier target, long cost, ToolItemTemplates.Template template, boolean laneOpen) {
        boolean complete = st.shovelTier.ordinal() >= target.ordinal();
        boolean available = laneOpen && st.shovelTier == required;
        Material icon = switch (target) {
            case WOOD -> Material.WOODEN_SHOVEL;
            case STONE -> Material.STONE_SHOVEL;
            case IRON -> Material.IRON_SHOVEL;
            case DIAMOND -> Material.DIAMOND_SHOVEL;
            case GOLD -> Material.GOLDEN_SHOVEL;
            default -> Material.WOODEN_SHOVEL;
        };
        return new UpgradeOption(slot, id, icon, template.plainName(), cost, available, complete, template.styledName(), template.styledLore());
    }

    private Branch chosenBranch(PlayerState st) {
        if (st.shovelTier != ShovelTier.NONE) return Branch.MULTI;
        if (st.axeTier != AxeTier.NONE) return Branch.LEFT;
        if (st.pickTier.ordinal() >= PickTier.STONE.ordinal()) return Branch.LEFT;
        return Branch.NONE;
    }

    private enum Branch {
        NONE,
        LEFT,
        MULTI
    }
}
