package org.tekkabyte.artifactedCore.upgrades;

import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.tekkabyte.artifactedCore.data.DataService;
import org.tekkabyte.artifactedCore.data.PlayerState;
import org.tekkabyte.artifactedCore.economy.EconomyService;
import org.tekkabyte.artifactedCore.effects.Effects;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.tekkabyte.artifactedCore.data.PlayerState.*;

public final class UpgradeService {
    private static final Set<Material> SWORD_MATS = EnumSet.of(
            Material.WOODEN_SWORD, Material.STONE_SWORD, Material.IRON_SWORD, Material.COPPER_SWORD, Material.DIAMOND_SWORD
    );
    private static final Set<Material> AXE_MATS = EnumSet.of(
            Material.WOODEN_AXE, Material.STONE_AXE, Material.IRON_AXE, Material.DIAMOND_AXE
    );
    private static final Set<Material> PICK_MATS = EnumSet.of(
            Material.WOODEN_PICKAXE, Material.STONE_PICKAXE, Material.IRON_PICKAXE, Material.DIAMOND_PICKAXE, Material.GOLDEN_PICKAXE
    );
    private static final Set<Material> MULTI_MATS = EnumSet.of(
            Material.WOODEN_SHOVEL, Material.STONE_SHOVEL, Material.IRON_SHOVEL, Material.DIAMOND_SHOVEL, Material.GOLDEN_SHOVEL
    );
    private final DataService data;
    private final EconomyService economy;
    private final Effects effects;

    public UpgradeService(DataService data, EconomyService economy, Effects effects) {
        this.data = data;
        this.economy = economy;
        this.effects = effects;
    }



    public long costStoneSword() { return 25_000L; }
    public long costWoodAxe() { return 25_000L; }
    public long costIronSword() { return 80_000L; }
    public long costCopperSword() { return 120_000L; }
    public long costDiamondSword() { return 160_000L; }
    public long costStoneAxe() { return 60_000L; }
    public long costIronAxe() { return 120_000L; }
    public long costTridentA() { return 90_000L; }
    public long costTridentB() { return 90_000L; }
    public long costUpgradedStoneAxe() { return 85_000L; }
    public long costStoneMace() { return 85_000L; }

    public long costCrossbowBase() { return 40_000L; }
    public long costQuickCharge2() { return 70_000L; }
    public long costQuickCharge3() { return 110_000L; }

    public long costBowBase() { return 40_000L; }
    public long costPunch1() { return 70_000L; }
    public long costPunch2() { return 110_000L; }

    public long costPowerCrossbow() { return 55_000L; }
    public long costMultishot() { return 120_000L; }

    public long costStonePick() { return 30_000L; }
    public long costWoodPick() { return 15_000L; }
    public long costIronPick() { return 70_000L; }
    public long costDiamondPick() { return 140_000L; }
    public long costGoldPick() { return 220_000L; }

    public long costWoodShovel() { return 30_000L; }
    public long costStoneShovel() { return 55_000L; }
    public long costIronShovel() { return 110_000L; }
    public long costDiamondShovel() { return 190_000L; }
    public long costGoldShovel() { return 260_000L; }

    public long costLeather() { return 45_000L; }
    public long costChain() { return 90_000L; }
    public long costIronArmor() { return 170_000L; }
    public long costDiamondArmor() { return 300_000L; }

    public void ensureStarterLoadout(Player p) {
        PlayerState st = data.get(p.getUniqueId());


        if (st.swordTier == null) st.swordTier = SwordTier.WOOD;
        if (st.pickTier == null) st.pickTier = PickTier.NONE;

        synchronizeOwnedItems(p);
    }

    private boolean buy(Player p, long cost) {
        UUID u = p.getUniqueId();
        if (!economy.subtract(u, cost)) {
            effects.error(p, "Not enough money.");
            return false;
        }
        return true;
    }



    public boolean canBuyStoneSword(PlayerState st) { return st.swordTier == SwordTier.WOOD; }
    public boolean canBuyIronSword(PlayerState st) { return st.swordTier == SwordTier.STONE; }
    public boolean canBuyCopperSword(PlayerState st) { return st.swordTier == SwordTier.IRON; }
    public boolean canBuyDiamondSword(PlayerState st) { return st.swordTier == SwordTier.COPPER; }

    public boolean canBuyWoodAxe(PlayerState st) { return st.axeTier == AxeTier.NONE; }
    public boolean canBuyStoneAxe(PlayerState st) { return st.axeTier == AxeTier.WOOD; }
    public boolean canBuyIronAxe(PlayerState st) {
        return st.axeTier == AxeTier.STONE && (st.upgradedStoneAxeUnlocked || st.maceUnlocked);
    }
    public boolean canBuyTridentA(PlayerState st) {
        return st.swordTier == SwordTier.IRON && st.tridentChoice == TridentChoice.NONE;
    }
    public boolean canBuyTridentB(PlayerState st) {
        return st.swordTier == SwordTier.IRON && st.tridentChoice == TridentChoice.NONE;
    }
    public boolean canBuyUpgradedStoneAxe(PlayerState st) {
        return st.axeTier == AxeTier.STONE && !st.upgradedStoneAxeUnlocked
                && (st.axeTier == AxeTier.STONE || st.swordTier.ordinal() >= SwordTier.COPPER.ordinal());
    }
    public boolean canBuyStoneMace(PlayerState st) {
        return st.axeTier == AxeTier.STONE && !st.maceUnlocked;
    }

    public void buyStoneSword(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (!canBuyStoneSword(st)) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costStoneSword())) return;

        st.swordTier = SwordTier.STONE;
        var swordT = WeaponItemTemplates.NOVICE_SWORD;
        replaceHeldTierItem(p, SWORD_MATS, ItemFactory.unbreakableNamedWithLore(Material.STONE_SWORD, swordT.styledName(), swordT.styledLore()));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyIronSword(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (!canBuyIronSword(st)) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costIronSword())) return;

        st.swordTier = SwordTier.IRON;
        var swordT = WeaponItemTemplates.ELITE_BLADE;
        replaceHeldTierItem(p, SWORD_MATS, ItemFactory.unbreakableNamedWithLore(Material.IRON_SWORD, swordT.styledName(), swordT.styledLore()));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyDiamondSword(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (!canBuyDiamondSword(st)) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costDiamondSword())) return;

        st.swordTier = SwordTier.DIAMOND;
        var swordT = WeaponItemTemplates.CHAMPION_KATANA;
        replaceHeldTierItem(p, SWORD_MATS, ItemFactory.unbreakableNamedWithLore(Material.DIAMOND_SWORD, swordT.styledName(), swordT.styledLore()));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyCopperSword(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (!canBuyCopperSword(st)) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costCopperSword())) return;

        st.swordTier = SwordTier.COPPER;
        var swordT = WeaponItemTemplates.COPPER_SWORD;
        replaceHeldTierItem(p, SWORD_MATS, ItemFactory.unbreakableNamedWithLore(Material.COPPER_SWORD, swordT.styledName(), swordT.styledLore()));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyWoodAxe(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (!canBuyWoodAxe(st)) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costWoodAxe())) return;

        st.axeTier = AxeTier.WOOD;
        var axeT = WeaponItemTemplates.LUMBER_AXE;
        replaceHeldTierItem(p, AXE_MATS, ItemFactory.unbreakableNamedWithLore(Material.WOODEN_AXE, axeT.styledName(), axeT.styledLore()));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyStoneAxe(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (!canBuyStoneAxe(st)) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costStoneAxe())) return;

        st.axeTier = AxeTier.STONE;
        var axeT = WeaponItemTemplates.WAR_AXE;
        replaceHeldTierItem(p, AXE_MATS, ItemFactory.unbreakableNamedWithLore(Material.STONE_AXE, axeT.styledName(), axeT.styledLore()));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyIronAxe(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (!canBuyIronAxe(st)) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costIronAxe())) return;

        st.axeTier = AxeTier.IRON;
        var axeT = WeaponItemTemplates.CHAMPIONS_AXE;
        replaceHeldTierItem(p, AXE_MATS, ItemFactory.unbreakableNamedWithLore(Material.IRON_AXE, axeT.styledName(), axeT.styledLore()));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyTridentA(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (!canBuyTridentA(st)) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costTridentA())) return;
        st.tridentChoice = TridentChoice.A;
        var t = WeaponItemTemplates.TRIDENT_A;
        p.getInventory().addItem(ItemFactory.unbreakableNamedWithLore(Material.TRIDENT, t.styledName(), t.styledLore()));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyTridentB(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (!canBuyTridentB(st)) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costTridentB())) return;
        st.tridentChoice = TridentChoice.B;
        var t = WeaponItemTemplates.TRIDENT_B;
        p.getInventory().addItem(ItemFactory.unbreakableNamedWithLore(Material.TRIDENT, t.styledName(), t.styledLore()));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyUpgradedStoneAxe(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (!canBuyUpgradedStoneAxe(st)) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costUpgradedStoneAxe())) return;
        st.upgradedStoneAxeUnlocked = true;
        var t = WeaponItemTemplates.UPGRADED_STONE_AXE;
        replaceHeldTierItem(p, AXE_MATS, ItemFactory.unbreakableNamedWithLore(Material.STONE_AXE, t.styledName(), t.styledLore()));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyStoneMace(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (!canBuyStoneMace(st)) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costStoneMace())) return;
        st.maceUnlocked = true;
        var t = WeaponItemTemplates.MACE_STONE;
        p.getInventory().addItem(ItemFactory.unbreakableNamedWithLore(Material.MACE, t.styledName(), t.styledLore()));
        effects.success(p, "Upgrade purchased.");
    }



    public boolean ownsAnyRanged(PlayerState st) {
        return st.baseCrossbowUnlocked
                || st.quickCrossbowTier != QuickCrossbowTier.NONE
                || st.powerCrossbowTier != PowerCrossbowTier.NONE
                || st.bowPunchTier != BowPunchTier.NONE;
    }

    public boolean hasBaseCrossbowUnlocked(PlayerState st) {
        return st.baseCrossbowUnlocked;
    }

    public void buyBaseCrossbow(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.baseCrossbowUnlocked) {
            effects.error(p, "Upgrade unavailable.");
            return;
        }
        if (!buy(p, costCrossbowBase())) return;

        st.baseCrossbowUnlocked = true;
        if (!containsMaterialAnywhere(p, Material.CROSSBOW)) {
            p.getInventory().addItem(ItemFactory.unbreakableNamed(Material.CROSSBOW, Effects.OK + "Base Crossbow"));
        }
        effects.success(p, "Upgrade purchased.");
    }

    public void buyQuickCharge1(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.quickCrossbowTier != QuickCrossbowTier.NONE) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costCrossbowBase())) return;

        st.quickCrossbowTier = QuickCrossbowTier.QC1;
        Map<Enchantment, Integer> ench = new HashMap<>();
        ench.put(Enchantment.QUICK_CHARGE, 1);

        replaceQuickCrossbow(p, ItemFactory.unbreakableNamedEnchantedHidden(Material.CROSSBOW, Effects.OK + "Quick Charge I Crossbow", ench));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyQuickCharge2(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.quickCrossbowTier != QuickCrossbowTier.QC1) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costQuickCharge2())) return;

        st.quickCrossbowTier = QuickCrossbowTier.QC2;
        Map<Enchantment, Integer> ench = new HashMap<>();
        ench.put(Enchantment.QUICK_CHARGE, 2);

        replaceQuickCrossbow(p, ItemFactory.unbreakableNamedEnchantedHidden(Material.CROSSBOW, Effects.OK + "Quick Charge II Crossbow", ench));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyQuickCharge3(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.quickCrossbowTier != QuickCrossbowTier.QC2) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costQuickCharge3())) return;

        st.quickCrossbowTier = QuickCrossbowTier.QC3;
        Map<Enchantment, Integer> ench = new HashMap<>();
        ench.put(Enchantment.QUICK_CHARGE, 3);

        replaceQuickCrossbow(p, ItemFactory.unbreakableNamedEnchantedHidden(Material.CROSSBOW, Effects.OK + "Quick Charge III Crossbow", ench));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyBaseBow(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.bowPunchTier != BowPunchTier.NONE) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costBowBase())) return;

        st.bowPunchTier = BowPunchTier.BOW;
        replaceBowPunch(p, ItemFactory.unbreakableNamed(Material.BOW, Effects.OK + "Bow"));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyPunch1(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.bowPunchTier != BowPunchTier.BOW) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costPunch1())) return;

        st.bowPunchTier = BowPunchTier.PUNCH1;
        Map<Enchantment, Integer> ench = new HashMap<>();
        ench.put(Enchantment.PUNCH, 1);

        replaceBowPunch(p, ItemFactory.unbreakableNamedEnchantedHidden(Material.BOW, Effects.OK + "Punch I Bow", ench));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyPunch2(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.bowPunchTier != BowPunchTier.PUNCH1) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costPunch2())) return;

        st.bowPunchTier = BowPunchTier.PUNCH2;
        Map<Enchantment, Integer> ench = new HashMap<>();
        ench.put(Enchantment.PUNCH, 2);

        replaceBowPunch(p, ItemFactory.unbreakableNamedEnchantedHidden(Material.BOW, Effects.OK + "Punch II Bow", ench));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyPowerCrossbow(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.powerCrossbowTier != PowerCrossbowTier.NONE) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costPowerCrossbow())) return;

        st.powerCrossbowTier = PowerCrossbowTier.POWER;

        Map<Enchantment, Integer> ench = new HashMap<>();
        ench.put(Enchantment.PIERCING, 2);

        replacePowerCrossbow(p, ItemFactory.unbreakableNamedEnchantedHidden(Material.CROSSBOW, Effects.OK + "Power Crossbow", ench));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyMultishotCrossbow(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.powerCrossbowTier != PowerCrossbowTier.POWER) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costMultishot())) return;

        st.powerCrossbowTier = PowerCrossbowTier.MULTISHOT;

        Map<Enchantment, Integer> ench = new HashMap<>();
        ench.put(Enchantment.MULTISHOT, 1);

        replacePowerCrossbow(p, ItemFactory.unbreakableNamedEnchantedHidden(Material.CROSSBOW, Effects.OK + "Multishot Crossbow", ench));
        effects.success(p, "Upgrade purchased.");
    }



    public void buyWoodPick(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.pickTier != PickTier.NONE) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costWoodPick())) return;
        st.pickTier = PickTier.WOOD;
        var pickT = ToolItemTemplates.WOOD_PICK;
        p.getInventory().addItem(ItemFactory.unbreakableNamedWithLore(Material.WOODEN_PICKAXE, pickT.styledName(), pickT.styledLore()));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyStonePick(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.pickTier != PickTier.WOOD || st.axeTier != AxeTier.NONE || st.shovelTier != ShovelTier.NONE) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costStonePick())) return;
        st.pickTier = PickTier.STONE;
        var pickT = ToolItemTemplates.STONE_PICK;
        p.getInventory().addItem(ItemFactory.unbreakableNamedWithLore(Material.STONE_PICKAXE, pickT.styledName(), pickT.styledLore()));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyIronPick(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.pickTier != PickTier.STONE) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costIronPick())) return;
        st.pickTier = PickTier.IRON;
        var pickT = ToolItemTemplates.IRON_PICK;
        p.getInventory().addItem(ItemFactory.unbreakableNamedWithLore(Material.IRON_PICKAXE, pickT.styledName(), pickT.styledLore()));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyDiamondPick(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.pickTier != PickTier.IRON) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costDiamondPick())) return;
        st.pickTier = PickTier.DIAMOND;
        var pickT = ToolItemTemplates.DIAMOND_PICK;
        p.getInventory().addItem(ItemFactory.unbreakableNamedWithLore(Material.DIAMOND_PICKAXE, pickT.styledName(), pickT.styledLore()));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyGoldPick(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.pickTier != PickTier.DIAMOND) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costGoldPick())) return;
        st.pickTier = PickTier.GOLD;
        var pickT = ToolItemTemplates.GOLD_PICK;
        p.getInventory().addItem(ItemFactory.unbreakableNamedWithLore(Material.GOLDEN_PICKAXE, pickT.styledName(), pickT.styledLore()));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyWoodMultitool(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.pickTier != PickTier.WOOD || st.shovelTier != ShovelTier.NONE || st.axeTier != AxeTier.NONE) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costWoodShovel())) return;
        st.shovelTier = ShovelTier.WOOD;
        p.getInventory().addItem(multitoolForTier(ShovelTier.WOOD));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyStoneMultitool(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.shovelTier != ShovelTier.WOOD) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costStoneShovel())) return;
        st.shovelTier = ShovelTier.STONE;
        p.getInventory().addItem(multitoolForTier(ShovelTier.STONE));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyIronMultitool(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.shovelTier != ShovelTier.STONE) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costIronShovel())) return;
        st.shovelTier = ShovelTier.IRON;
        p.getInventory().addItem(multitoolForTier(ShovelTier.IRON));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyDiamondMultitool(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.shovelTier != ShovelTier.IRON) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costDiamondShovel())) return;
        st.shovelTier = ShovelTier.DIAMOND;
        p.getInventory().addItem(multitoolForTier(ShovelTier.DIAMOND));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyGoldMultitool(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.shovelTier != ShovelTier.DIAMOND) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costGoldShovel())) return;
        st.shovelTier = ShovelTier.GOLD;
        p.getInventory().addItem(multitoolForTier(ShovelTier.GOLD));
        effects.success(p, "Upgrade purchased.");
    }



    public enum ArmorPiece {
        HELMET,
        CHESTPLATE,
        LEGGINGS,
        BOOTS
    }

    public ArmorTier armorTier(PlayerState st, ArmorPiece piece) {
        return switch (piece) {
            case HELMET -> st.helmetTier;
            case CHESTPLATE -> st.chestTier;
            case LEGGINGS -> st.legsTier;
            case BOOTS -> st.bootsTier;
        };
    }

    public boolean buyArmorNext(Player p, ArmorPiece piece) {
        PlayerState st = data.get(p.getUniqueId());
        ArmorTier current = armorTier(st, piece);
        ArmorTier next = nextArmorTier(current);
        if (next == null) {
            effects.error(p, "Upgrade unavailable.");
            return false;
        }

        long cost = armorCost(next);
        if (!buy(p, cost)) return false;

        setArmorTier(st, piece, next);
        equipArmorPiece(p, piece, ItemFactory.unbreakableNamed(armorMaterial(piece, next), Effects.OK + armorItemName(piece, next)));
        effects.success(p, "Upgrade purchased.");
        return true;
    }

    public ArmorTier nextArmorTier(ArmorTier current) {
        return switch (current) {
            case NONE -> ArmorTier.LEATHER;
            case LEATHER -> ArmorTier.CHAIN;
            case CHAIN -> ArmorTier.IRON;
            case IRON -> ArmorTier.DIAMOND;
            case DIAMOND -> null;
        };
    }

    public long armorCost(ArmorTier tier) {
        return switch (tier) {
            case LEATHER -> costLeather();
            case CHAIN -> costChain();
            case IRON -> costIronArmor();
            case DIAMOND -> costDiamondArmor();
            case NONE -> 0L;
        };
    }

    public Material armorMaterial(ArmorPiece piece, ArmorTier tier) {
        return switch (piece) {
            case HELMET -> switch (tier) {
                case LEATHER -> Material.LEATHER_HELMET;
                case CHAIN -> Material.CHAINMAIL_HELMET;
                case IRON -> Material.IRON_HELMET;
                case DIAMOND -> Material.DIAMOND_HELMET;
                case NONE -> Material.AIR;
            };
            case CHESTPLATE -> switch (tier) {
                case LEATHER -> Material.LEATHER_CHESTPLATE;
                case CHAIN -> Material.CHAINMAIL_CHESTPLATE;
                case IRON -> Material.IRON_CHESTPLATE;
                case DIAMOND -> Material.DIAMOND_CHESTPLATE;
                case NONE -> Material.AIR;
            };
            case LEGGINGS -> switch (tier) {
                case LEATHER -> Material.LEATHER_LEGGINGS;
                case CHAIN -> Material.CHAINMAIL_LEGGINGS;
                case IRON -> Material.IRON_LEGGINGS;
                case DIAMOND -> Material.DIAMOND_LEGGINGS;
                case NONE -> Material.AIR;
            };
            case BOOTS -> switch (tier) {
                case LEATHER -> Material.LEATHER_BOOTS;
                case CHAIN -> Material.CHAINMAIL_BOOTS;
                case IRON -> Material.IRON_BOOTS;
                case DIAMOND -> Material.DIAMOND_BOOTS;
                case NONE -> Material.AIR;
            };
        };
    }

    public String armorItemName(ArmorPiece piece, ArmorTier tier) {
        String type = switch (piece) {
            case HELMET -> "Helmet";
            case CHESTPLATE -> "Chestplate";
            case LEGGINGS -> "Leggings";
            case BOOTS -> "Boots";
        };
        String prefix = switch (tier) {
            case LEATHER -> "Leather";
            case CHAIN -> "Chain";
            case IRON -> "Iron";
            case DIAMOND -> "Diamond";
            case NONE -> "None";
        };
        return prefix + " " + type;
    }

    private void setArmorTier(PlayerState st, ArmorPiece piece, ArmorTier tier) {
        switch (piece) {
            case HELMET -> st.helmetTier = tier;
            case CHESTPLATE -> st.chestTier = tier;
            case LEGGINGS -> st.legsTier = tier;
            case BOOTS -> st.bootsTier = tier;
        }
    }

    public void synchronizeOwnedItems(Player p) {
        PlayerState st = data.get(p.getUniqueId());

        var swordTemplate = WeaponItemTemplates.swordForTier(st.swordTier);
        replaceHeldTierItem(p, SWORD_MATS, ItemFactory.unbreakableNamedWithLore(swordMaterial(st.swordTier), swordTemplate.styledName(), swordTemplate.styledLore()));

        if (st.axeTier == AxeTier.NONE) {
            removeTierItems(p, AXE_MATS);
        } else {
            var axeTemplate = (st.axeTier == AxeTier.STONE && st.upgradedStoneAxeUnlocked)
                    ? WeaponItemTemplates.UPGRADED_STONE_AXE
                    : WeaponItemTemplates.axeForTier(st.axeTier);
            replaceHeldTierItem(p, AXE_MATS, ItemFactory.unbreakableNamedWithLore(axeMaterial(st.axeTier), axeTemplate.styledName(), axeTemplate.styledLore()));
        }

        if (st.pickTier == PickTier.NONE) {
            removeTierItems(p, PICK_MATS);
        } else {
            Material pickMat = pickMaterial(st.pickTier);
            if (!containsMaterialAnywhere(p, pickMat)) {
                p.getInventory().addItem(ItemFactory.unbreakableNamed(pickMat, Effects.OK + pickName(st.pickTier)));
            }
        }

        if (st.shovelTier == ShovelTier.NONE) {
            removeTierItems(p, MULTI_MATS);
        } else {
            replaceHeldTierItem(p, MULTI_MATS, multitoolForTier(st.shovelTier));
        }

        if (st.quickCrossbowTier != QuickCrossbowTier.NONE) replaceQuickCrossbow(p, quickCrossbowForTier(st.quickCrossbowTier));
        if (st.bowPunchTier != BowPunchTier.NONE) replaceBowPunch(p, bowForTier(st.bowPunchTier));
        if (st.powerCrossbowTier != PowerCrossbowTier.NONE) replacePowerCrossbow(p, powerCrossbowForTier(st.powerCrossbowTier));
        if (st.tridentChoice != TridentChoice.NONE && !containsMaterialAnywhere(p, Material.TRIDENT)) {
            var t = WeaponItemTemplates.tridentForChoice(st.tridentChoice);
            p.getInventory().addItem(ItemFactory.unbreakableNamedWithLore(Material.TRIDENT, t.styledName(), t.styledLore()));
        }
        ensureArrowIfRanged(p, st);

        ensureArmorPieceOwned(p, ArmorPiece.HELMET, st.helmetTier);
        ensureArmorPieceOwned(p, ArmorPiece.CHESTPLATE, st.chestTier);
        ensureArmorPieceOwned(p, ArmorPiece.LEGGINGS, st.legsTier);
        ensureArmorPieceOwned(p, ArmorPiece.BOOTS, st.bootsTier);
    }

    private void ensureArmorPieceOwned(Player p, ArmorPiece piece, ArmorTier tier) {
        if (tier == ArmorTier.NONE) return;
        Material mat = armorMaterial(piece, tier);
        if (containsMaterialAnywhere(p, mat)) return;
        p.getInventory().addItem(ItemFactory.unbreakableNamed(mat, Effects.OK + armorItemName(piece, tier)));
    }

    private void replaceHeldTierItem(Player p, Set<Material> mats, ItemStack newItem) {
        removeTierItems(p, mats);
        p.getInventory().addItem(newItem);
    }

    private void removeTierItems(Player p, Set<Material> mats) {
        var inv = p.getInventory();
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack it = inv.getItem(i);
            if (it == null) continue;
            if (mats.contains(it.getType())) inv.setItem(i, null);
        }
    }

    private boolean containsMaterialAnywhere(Player p, Material mat) {
        for (ItemStack it : p.getInventory().getContents()) {
            if (it != null && it.getType() == mat) return true;
        }
        return false;
    }

    private void replaceQuickCrossbow(Player p, ItemStack item) {
        removeItemsMatching(p, it -> it.getType() == Material.CROSSBOW
                && it.getItemMeta() != null
                && it.getItemMeta().hasEnchant(Enchantment.QUICK_CHARGE));
        p.getInventory().addItem(item);
    }

    private void replaceBowPunch(Player p, ItemStack item) {
        removeItemsMatching(p, it -> it.getType() == Material.BOW);
        p.getInventory().addItem(item);
    }

    private void replacePowerCrossbow(Player p, ItemStack item) {
        removeItemsMatching(p, it -> it.getType() == Material.CROSSBOW
                && it.getItemMeta() != null
                && (it.getItemMeta().hasEnchant(Enchantment.PIERCING) || it.getItemMeta().hasEnchant(Enchantment.MULTISHOT)));
        p.getInventory().addItem(item);
    }

    private void removeItemsMatching(Player p, java.util.function.Predicate<ItemStack> matcher) {
        var inv = p.getInventory();
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack it = inv.getItem(i);
            if (it == null) continue;
            if (matcher.test(it)) inv.setItem(i, null);
        }
    }

    private void equipArmorPiece(Player p, ArmorPiece piece, ItemStack item) {
        removeArmorPieceItems(p, piece);
        var inv = p.getInventory();
        switch (piece) {
            case HELMET -> inv.setHelmet(item);
            case CHESTPLATE -> inv.setChestplate(item);
            case LEGGINGS -> inv.setLeggings(item);
            case BOOTS -> inv.setBoots(item);
        }
    }

    private void removeArmorPieceItems(Player p, ArmorPiece piece) {
        Set<Material> mats = switch (piece) {
            case HELMET -> EnumSet.of(Material.LEATHER_HELMET, Material.CHAINMAIL_HELMET, Material.IRON_HELMET, Material.DIAMOND_HELMET);
            case CHESTPLATE -> EnumSet.of(Material.LEATHER_CHESTPLATE, Material.CHAINMAIL_CHESTPLATE, Material.IRON_CHESTPLATE, Material.DIAMOND_CHESTPLATE);
            case LEGGINGS -> EnumSet.of(Material.LEATHER_LEGGINGS, Material.CHAINMAIL_LEGGINGS, Material.IRON_LEGGINGS, Material.DIAMOND_LEGGINGS);
            case BOOTS -> EnumSet.of(Material.LEATHER_BOOTS, Material.CHAINMAIL_BOOTS, Material.IRON_BOOTS, Material.DIAMOND_BOOTS);
        };

        removeTierItems(p, mats);
        var inv = p.getInventory();
        switch (piece) {
            case HELMET -> {
                ItemStack equipped = inv.getHelmet();
                if (equipped != null && mats.contains(equipped.getType())) inv.setHelmet(null);
            }
            case CHESTPLATE -> {
                ItemStack equipped = inv.getChestplate();
                if (equipped != null && mats.contains(equipped.getType())) inv.setChestplate(null);
            }
            case LEGGINGS -> {
                ItemStack equipped = inv.getLeggings();
                if (equipped != null && mats.contains(equipped.getType())) inv.setLeggings(null);
            }
            case BOOTS -> {
                ItemStack equipped = inv.getBoots();
                if (equipped != null && mats.contains(equipped.getType())) inv.setBoots(null);
            }
        }
    }

    private Material swordMaterial(SwordTier tier) {
        return switch (tier) {
            case WOOD -> Material.WOODEN_SWORD;
            case STONE -> Material.STONE_SWORD;
            case IRON -> Material.IRON_SWORD;
            case COPPER -> Material.COPPER_SWORD;
            case DIAMOND -> Material.DIAMOND_SWORD;
        };
    }

    private Material axeMaterial(AxeTier tier) {
        return switch (tier) {
            case WOOD -> Material.WOODEN_AXE;
            case STONE -> Material.STONE_AXE;
            case IRON -> Material.IRON_AXE;
            case NONE -> Material.AIR;
        };
    }

    private Material pickMaterial(PickTier tier) {
        return switch (tier) {
            case NONE -> Material.AIR;
            case WOOD -> Material.WOODEN_PICKAXE;
            case STONE -> Material.STONE_PICKAXE;
            case IRON -> Material.IRON_PICKAXE;
            case DIAMOND -> Material.DIAMOND_PICKAXE;
            case GOLD -> Material.GOLDEN_PICKAXE;
        };
    }

    private Material shovelMaterial(ShovelTier tier) {
        return switch (tier) {
            case WOOD -> Material.WOODEN_SHOVEL;
            case STONE -> Material.STONE_SHOVEL;
            case IRON -> Material.IRON_SHOVEL;
            case DIAMOND -> Material.DIAMOND_SHOVEL;
            case GOLD -> Material.GOLDEN_SHOVEL;
            case NONE -> Material.AIR;
        };
    }

    private String pickName(PickTier tier) {
        return switch (tier) {
            case NONE -> "Pickaxe";
            case WOOD -> "Wooden Pickaxe";
            case STONE -> "Stone Pickaxe";
            case IRON -> "Iron Pickaxe";
            case DIAMOND -> "Diamond Pickaxe";
            case GOLD -> "Golden Pickaxe";
        };
    }

    private String shovelName(ShovelTier tier) {
        return switch (tier) {
            case WOOD -> "Wood Multitool";
            case STONE -> "Stone Multitool";
            case IRON -> "Iron Multitool";
            case DIAMOND -> "Diamond Multitool";
            case GOLD -> "Golden Multitool";
            case NONE -> "Multitool";
        };
    }

    private ItemStack multitoolForTier(ShovelTier tier) {
        Material mat = shovelMaterial(tier);
        if (mat == Material.AIR) return new ItemStack(Material.AIR);
        return ItemFactory.unbreakableNamed(mat, Effects.OK + shovelName(tier));
    }

    private ItemStack quickCrossbowForTier(QuickCrossbowTier tier) {
        Map<Enchantment, Integer> ench = new HashMap<>();
        switch (tier) {
            case QC1 -> {
                ench.put(Enchantment.QUICK_CHARGE, 1);
                return ItemFactory.unbreakableNamedEnchantedHidden(Material.CROSSBOW, Effects.OK + "Quick Charge I Crossbow", ench);
            }
            case QC2 -> {
                ench.put(Enchantment.QUICK_CHARGE, 2);
                return ItemFactory.unbreakableNamedEnchantedHidden(Material.CROSSBOW, Effects.OK + "Quick Charge II Crossbow", ench);
            }
            case QC3 -> {
                ench.put(Enchantment.QUICK_CHARGE, 3);
                return ItemFactory.unbreakableNamedEnchantedHidden(Material.CROSSBOW, Effects.OK + "Quick Charge III Crossbow", ench);
            }
            default -> throw new IllegalArgumentException("No quick crossbow for tier: " + tier);
        }
    }

    private ItemStack bowForTier(BowPunchTier tier) {
        if (tier == BowPunchTier.BOW) {
            return ItemFactory.unbreakableNamed(Material.BOW, Effects.OK + "Bow");
        }
        Map<Enchantment, Integer> ench = new HashMap<>();
        if (tier == BowPunchTier.PUNCH1) {
            ench.put(Enchantment.PUNCH, 1);
            return ItemFactory.unbreakableNamedEnchantedHidden(Material.BOW, Effects.OK + "Punch I Bow", ench);
        }
        ench.put(Enchantment.PUNCH, 2);
        return ItemFactory.unbreakableNamedEnchantedHidden(Material.BOW, Effects.OK + "Punch II Bow", ench);
    }

    private ItemStack powerCrossbowForTier(PowerCrossbowTier tier) {
        Map<Enchantment, Integer> ench = new HashMap<>();
        if (tier == PowerCrossbowTier.POWER) {
            ench.put(Enchantment.PIERCING, 2);
            return ItemFactory.unbreakableNamedEnchantedHidden(Material.CROSSBOW, Effects.OK + "Power Crossbow", ench);
        }
        ench.put(Enchantment.MULTISHOT, 1);
        return ItemFactory.unbreakableNamedEnchantedHidden(Material.CROSSBOW, Effects.OK + "Multishot Crossbow", ench);
    }

    private void ensureArrowIfRanged(Player p, PlayerState st) {
        if (!ownsAnyRanged(st)) return;
        int total = 0;
        for (ItemStack it : p.getInventory().getContents()) {
            if (it == null || it.getType() != Material.ARROW) continue;
            total += it.getAmount();
            if (total > 0) return;
        }
        p.getInventory().addItem(new ItemStack(Material.ARROW, 1));
    }

    public void ensureArrowSupply(Player p) {
        ensureArrowIfRanged(p, data.get(p.getUniqueId()));
    }

    public void resetWeapons(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        st.swordTier = SwordTier.WOOD;
        st.axeTier = AxeTier.NONE;
        st.tridentChoice = TridentChoice.NONE;
        st.upgradedStoneAxeUnlocked = false;
        st.maceUnlocked = false;
        synchronizeOwnedItems(p);
    }

    public void resetBows(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        st.baseCrossbowUnlocked = false;
        st.quickCrossbowTier = QuickCrossbowTier.NONE;
        st.bowPunchTier = BowPunchTier.NONE;
        st.powerCrossbowTier = PowerCrossbowTier.NONE;
        removeItemsMatching(p, it -> it.getType() == Material.BOW || it.getType() == Material.CROSSBOW);
        synchronizeOwnedItems(p);
    }

    public void resetTools(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        st.pickTier = PickTier.NONE;
        st.shovelTier = ShovelTier.NONE;
        removeTierItems(p, PICK_MATS);
        removeTierItems(p, MULTI_MATS);
        synchronizeOwnedItems(p);
    }

    public void resetArmorPiece(Player p, ArmorPiece piece) {
        PlayerState st = data.get(p.getUniqueId());
        setArmorTier(st, piece, ArmorTier.NONE);
        removeArmorPieceItems(p, piece);
        synchronizeOwnedItems(p);
    }
}
