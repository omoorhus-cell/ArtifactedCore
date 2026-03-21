package org.tekkabyte.artifactedCore.upgrades;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Color;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ArmorMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.persistence.PersistentDataType;
import org.tekkabyte.artifactedCore.combat.ArmorMath;
import org.tekkabyte.artifactedCore.customize.PlayerCustomizationService;
import org.tekkabyte.artifactedCore.data.DataService;
import org.tekkabyte.artifactedCore.data.PlayerState;
import org.tekkabyte.artifactedCore.economy.EconomyService;
import org.tekkabyte.artifactedCore.effects.Effects;
import org.tekkabyte.artifactedCore.flag.FlagItemService;
import org.tekkabyte.artifactedCore.core.PrestigeService;
import org.tekkabyte.artifactedCore.util.TextStyles;

import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.tekkabyte.artifactedCore.data.PlayerState.*;

public final class UpgradeService {
    public static final double COMBAT_SPEAR_NAKED_DAMAGE_HEARTS = 2.5d;
    public static final String PDC_VIEW_PERMISSION = "artifactedcore.pdc";
    private static final Material DYNAMITE_BASE_MATERIAL = Material.MANGROVE_BUTTON;
    private static final Material DYNAMITE_MODEL_MATERIAL = Material.RED_CANDLE;
    private static final int RELOAD_OFFHAND_SLOT = -1;
    private static final int RELOAD_CURSOR_SLOT = -2;
    private static final Map<String, Double> MANUAL_WEAPON_NAKED_DAMAGE_HEARTS = Map.ofEntries(
            Map.entry("Basic Sword", 2.0d),
            Map.entry("Cobble Sword", 3.0d),
            Map.entry("Long Sword", 2.0d),
            Map.entry("Conductive Sword", 3.0d),
            Map.entry("Storm Breaker", 4.0d),
            Map.entry("Combat Spear", COMBAT_SPEAR_NAKED_DAMAGE_HEARTS),
            Map.entry("Poseidon's Trident", 5.0d),
            Map.entry("Wind Burst Spear", 3.0d),
            Map.entry("Basic Axe", 3.5d),
            Map.entry("Cobble Axe", 4.5d),
            Map.entry("Ravanger Axe", 4.5d),
            Map.entry("Bonking Device", 4.0d),
            Map.entry("Soul Binder", 4.5d)
    );
    private static final Set<Material> MANUAL_DAMAGE_MELEE_MATS = EnumSet.of(
            Material.WOODEN_SWORD,
            Material.STONE_SWORD,
            Material.IRON_SWORD,
            Material.COPPER_SWORD,
            Material.DIAMOND_SWORD,
            Material.IRON_SPEAR,
            Material.DIAMOND_SPEAR,
            Material.WOODEN_AXE,
            Material.STONE_AXE,
            Material.IRON_AXE,
            Material.DIAMOND_AXE,
            Material.MACE,
            Material.TRIDENT
    );
    private static final Set<Material> SWORD_MATS = EnumSet.of(
            Material.WOODEN_SWORD, Material.STONE_SWORD, Material.IRON_SWORD, Material.COPPER_SWORD, Material.DIAMOND_SWORD, Material.IRON_SPEAR, Material.DIAMOND_SPEAR, Material.TRIDENT
    );
    private static final Set<String> SWORD_BRANCH_EXTRA_UPGRADE_IDS = Set.of(
            "upgrade:mace:conductive_sword"
    );
    private static final Set<Material> AXE_MATS = EnumSet.of(
            Material.WOODEN_AXE, Material.STONE_AXE, Material.IRON_AXE, Material.DIAMOND_AXE, Material.MACE
    );
    private static final Set<Material> PICK_MATS = EnumSet.of(
            Material.WOODEN_PICKAXE, Material.STONE_PICKAXE, Material.IRON_PICKAXE, Material.DIAMOND_PICKAXE, Material.GOLDEN_PICKAXE
    );
    private static final Set<Material> MULTI_MATS = EnumSet.of(
            Material.WOODEN_SHOVEL, Material.STONE_SHOVEL, Material.IRON_SHOVEL, Material.DIAMOND_SHOVEL, Material.GOLDEN_SHOVEL
    );
    private static final Set<Material> OPERATOR_PDC_LORE_MATS = EnumSet.of(
            Material.WOODEN_SWORD,
            Material.STONE_SWORD,
            Material.IRON_SWORD,
            Material.COPPER_SWORD,
            Material.DIAMOND_SWORD,
            Material.IRON_SPEAR,
            Material.DIAMOND_SPEAR,
            Material.IRON_INGOT,
            Material.WOODEN_AXE,
            Material.STONE_AXE,
            Material.IRON_AXE,
            Material.DIAMOND_AXE,
            Material.MACE,
            Material.TRIDENT,
            Material.BOW,
            Material.CROSSBOW,
            Material.LEATHER_HORSE_ARMOR,
            Material.WOODEN_PICKAXE,
            Material.STONE_PICKAXE,
            Material.IRON_PICKAXE,
            Material.DIAMOND_PICKAXE,
            Material.GOLDEN_PICKAXE,
            Material.WOODEN_SHOVEL,
            Material.STONE_SHOVEL,
            Material.IRON_SHOVEL,
            Material.DIAMOND_SHOVEL,
            Material.GOLDEN_SHOVEL,
            Material.MANGROVE_BUTTON,
            Material.RED_CANDLE,
            Material.IRON_HORSE_ARMOR,
            Material.WHITE_BUNDLE,
            Material.GRAY_BUNDLE,
            Material.LIME_BUNDLE
    );
    private final DataService data;
    private final EconomyService economy;
    private final Effects effects;
    private final PlayerCustomizationService customization;
    private final NamespacedKey upgradeItemKey;
    private final NamespacedKey upgradeItemIdKey;
    private final NamespacedKey bowDamageLoreKey;
    private final NamespacedKey armorGameplayPointsKey;
    private final NamespacedKey armorVisualPointsKey;

    public UpgradeService(DataService data, EconomyService economy, Effects effects, PlayerCustomizationService customization) {
        this.data = data;
        this.economy = economy;
        this.effects = effects;
        this.customization = customization;
        this.upgradeItemKey = new NamespacedKey(effects.plugin(), "upgrade_item");
        this.upgradeItemIdKey = new NamespacedKey(effects.plugin(), "upgrade_item_id");
        this.bowDamageLoreKey = new NamespacedKey(effects.plugin(), "bow_damage_lore");
        this.armorGameplayPointsKey = new NamespacedKey(effects.plugin(), "armor_gameplay_points");
        this.armorVisualPointsKey = new NamespacedKey(effects.plugin(), "armor_visual_points");
    }

    public Double customArmorGameplayPoints(ItemStack item) {
        return armorPointsFromPdc(item, armorGameplayPointsKey);
    }

    public Double customArmorVisualPoints(ItemStack item) {
        return armorPointsFromPdc(item, armorVisualPointsKey);
    }

    private Double armorPointsFromPdc(ItemStack item, NamespacedKey key) {
        if (item == null || item.getType() == Material.AIR || key == null) return null;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return null;
        return meta.getPersistentDataContainer().get(key, PersistentDataType.DOUBLE);
    }
    public long costStoneSword() { return 50_000L; }
    public long costWoodAxe() { return 25_000L; }
    public long costIronSword() { return 5_000_000L; }
    public long costCopperSword() { return 250_000_000L; }
    public long costCombatSpear() { return 250_000_000L; }
    public long costDiamondSword() { return 4_000_000_000L; }
    public long costStoneAxe() { return 4_000_000L; }
    public long costIronAxe() { return 3_000_000_000L; }
    public long costTridentA() { return 4_000_000_000L; }
    public long costTridentB() { return 4_000_000_000L; }
    public long costUpgradedStoneAxe() { return 250_000_000L; }
    public long costStoneMace() { return 250_000_000L; }

    public long costCrossbowBase() { return 25_000L; }
    public long costQuickCharge2() { return 5_000_000L; }
    public long costQuickCharge3() { return 250_000_000L; }

    public long costBowBase() { return 25_000L; }
    public long costPunch1() { return 5_000_000L; }
    public long costPunch2() { return 250_000_000L; }
    public long costWindBurstBow() { return 5_000_000_000L; }

    public long costPowerCrossbow() { return 5_000_000L; }
    public long costMultishot() { return 250_000_000L; }
    public long costSnowballCannon() { return 5_000_000_000L; }
    public long costWhiteBundle() { return 250_000_000L; }
    public long costGrayBundle() { return 3_000_000_000L; }
    public long costLimeBundle() { return 3_000_000_000L; }

    public long costStonePick() { return 1_000_000L; }
    public long costWoodPick() { return 5_000L; }
    public long costIronPick() { return 250_000_000L; }
    public long costDiamondPick() { return 1_00_000_000L; }
    public long costGoldPick() { return 5_000_000_000L; }

    public long costWoodShovel() { return 25_000L; }
    public long costStoneShovel() { return 2_500_000L; }
    public long costIronShovel() { return 250_000_000L; }
    public long costDiamondShovel() { return 2_500_000_000L; }
    public long costDynamite() { return 1_000_000_000L; }

    public long costLeather() { return 25_000L; }
    public long costChain() { return 5_000_000L; }
    public long costIronArmor() { return 250_000_000L; }
    public long costDiamondArmor() { return 2_500_000_000L; }

    public void ensureStarterLoadout(Player p) {
        PlayerState st = data.get(p.getUniqueId());


        if (st.swordTier == null) st.swordTier = SwordTier.WOOD;
        if (st.pickTier == null) st.pickTier = PickTier.NONE;

        synchronizeOwnedItems(p);
    }

    private boolean buy(Player p, long cost) {
        UUID u = p.getUniqueId();
        long discountedCost = PrestigeService.applyGlobalCostDiscount(cost, data.get(u));
        if (!economy.subtract(u, discountedCost)) {
            effects.error(p, "Not enough money.");
            return false;
        }
        return true;
    }



    public boolean canBuyStoneSword(PlayerState st) { return st.swordTier == SwordTier.WOOD; }
    public boolean canBuyIronSword(PlayerState st) { return st.swordTier == SwordTier.STONE; }
    public boolean canBuyCopperSword(PlayerState st) { return st.swordTier == SwordTier.IRON && st.spearTier == SpearTier.NONE; }
    public boolean canBuyCombatSpear(PlayerState st) { return st.swordTier == SwordTier.IRON && st.spearTier == SpearTier.NONE; }
    public boolean canBuyDiamondSword(PlayerState st) { return st.swordTier == SwordTier.COPPER; }

    public boolean canBuyWoodAxe(PlayerState st) { return st.axeTier == AxeTier.NONE; }
    public boolean canBuyStoneAxe(PlayerState st) { return st.axeTier == AxeTier.WOOD; }
    public boolean canBuyIronAxe(PlayerState st) {
        return st.axeTier == AxeTier.STONE && (st.upgradedStoneAxeUnlocked || st.maceUnlocked);
    }
    public boolean canBuyTridentA(PlayerState st) {
        return st.spearTier == SpearTier.COMBAT && st.tridentChoice == TridentChoice.NONE;
    }
    public boolean canBuyTridentB(PlayerState st) {
        return st.spearTier == SpearTier.COMBAT && st.tridentChoice == TridentChoice.NONE;
    }
    public boolean canBuyUpgradedStoneAxe(PlayerState st) {
        return st.axeTier == AxeTier.STONE && !st.upgradedStoneAxeUnlocked
                && (st.axeTier == AxeTier.STONE || st.swordTier.ordinal() >= SwordTier.COPPER.ordinal());
    }
    public boolean canBuyStoneMace(PlayerState st) {
        return st.axeTier == AxeTier.STONE && !st.maceUnlocked;
    }
    public boolean canBuyToolWoodAxe(PlayerState st) { return st.toolAxeTier == AxeTier.NONE; }
    public boolean canBuyToolStoneAxe(PlayerState st) { return st.toolAxeTier == AxeTier.WOOD; }
    public boolean canBuyToolIronAxe(PlayerState st) {
        return st.toolAxeTier == AxeTier.STONE && (st.toolUpgradedStoneAxeUnlocked || st.toolMaceUnlocked);
    }
    public boolean canBuyToolUpgradedStoneAxe(PlayerState st) {
        return st.toolAxeTier == AxeTier.STONE && !st.toolUpgradedStoneAxeUnlocked;
    }
    public boolean canBuyToolStoneMace(PlayerState st) {
        return st.toolAxeTier == AxeTier.STONE && !st.toolMaceUnlocked;
    }

    public void buyStoneSword(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (!canBuyStoneSword(st)) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costStoneSword())) return;

        st.swordTier = SwordTier.STONE;
        var swordT = WeaponItemTemplates.COBBLE_SWORD;
        replaceHeldTierItem(p, SWORD_MATS, swordTemplateItem(Material.STONE_SWORD, swordT));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyIronSword(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (!canBuyIronSword(st)) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costIronSword())) return;

        st.swordTier = SwordTier.IRON;
        var swordT = WeaponItemTemplates.LONG_SWORD;
        replaceHeldTierItem(p, SWORD_MATS, swordTemplateItem(Material.IRON_SWORD, swordT));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyDiamondSword(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (!canBuyDiamondSword(st)) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costDiamondSword())) return;

        st.swordTier = SwordTier.DIAMOND;
        var swordT = WeaponItemTemplates.STORM_BREAKER;
        replaceHeldTierItem(p, SWORD_MATS, swordTemplateItem(Material.DIAMOND_SWORD, swordT));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyCopperSword(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (!canBuyCopperSword(st)) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costCopperSword())) return;

        st.swordTier = SwordTier.COPPER;
        st.spearTier = SpearTier.NONE;
        var swordT = WeaponItemTemplates.CONDUCTIVE_SWORD;
        replaceHeldTierItem(p, SWORD_MATS, conductiveSwordItem(swordT));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyCombatSpear(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (!canBuyCombatSpear(st)) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costCombatSpear())) return;

        st.spearTier = SpearTier.COMBAT;
        st.tridentChoice = TridentChoice.NONE;
        replaceHeldTierItem(p, SWORD_MATS, combatSpearItem());
        effects.success(p, "Upgrade purchased.");
    }

    public void buyWoodAxe(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (!canBuyWoodAxe(st)) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costWoodAxe())) return;

        st.axeTier = AxeTier.WOOD;
        synchronizeOwnedItems(p);
        effects.success(p, "Upgrade purchased.");
    }

    public void buyToolWoodAxe(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (!canBuyToolWoodAxe(st)) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costWoodAxe())) return;

        st.toolAxeTier = AxeTier.WOOD;
        synchronizeOwnedItems(p);
        effects.success(p, "Upgrade purchased.");
    }

    public void buyStoneAxe(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (!canBuyStoneAxe(st)) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costStoneAxe())) return;

        st.axeTier = AxeTier.STONE;
        synchronizeOwnedItems(p);
        effects.success(p, "Upgrade purchased.");
    }

    public void buyToolStoneAxe(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (!canBuyToolStoneAxe(st)) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costStoneAxe())) return;

        st.toolAxeTier = AxeTier.STONE;
        synchronizeOwnedItems(p);
        effects.success(p, "Upgrade purchased.");
    }

    public void buyIronAxe(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (!canBuyIronAxe(st)) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costIronAxe())) return;

        st.axeTier = AxeTier.IRON;
        synchronizeOwnedItems(p);
        effects.success(p, "Upgrade purchased.");
    }

    public void buyToolIronAxe(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (!canBuyToolIronAxe(st)) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costIronAxe())) return;

        st.toolAxeTier = AxeTier.IRON;
        synchronizeOwnedItems(p);
        effects.success(p, "Upgrade purchased.");
    }

    public void buyTridentA(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (!canBuyTridentA(st)) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costTridentA())) return;
        st.tridentChoice = TridentChoice.A;
        var t = WeaponItemTemplates.POSEIDONS_TRIDENT;
        replaceHeldTierItem(p, SWORD_MATS, tridentTemplateItem(t));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyTridentB(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (!canBuyTridentB(st)) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costTridentB())) return;
        st.tridentChoice = TridentChoice.B;
        var t = WeaponItemTemplates.WIND_BURST_SPEAR;
        replaceHeldTierItem(p, SWORD_MATS, tridentTemplateItem(t));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyUpgradedStoneAxe(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (!canBuyUpgradedStoneAxe(st)) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costUpgradedStoneAxe())) return;
        st.upgradedStoneAxeUnlocked = true;
        synchronizeOwnedItems(p);
        effects.success(p, "Upgrade purchased.");
    }

    public void buyStoneMace(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (!canBuyStoneMace(st)) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costStoneMace())) return;
        st.maceUnlocked = true;
        synchronizeOwnedItems(p);
        effects.success(p, "Upgrade purchased.");
    }

    public void buyToolUpgradedStoneAxe(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (!canBuyToolUpgradedStoneAxe(st)) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costUpgradedStoneAxe())) return;
        st.toolUpgradedStoneAxeUnlocked = true;
        synchronizeOwnedItems(p);
        effects.success(p, "Upgrade purchased.");
    }

    public void buyToolStoneMace(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (!canBuyToolStoneMace(st)) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costStoneMace())) return;
        st.toolMaceUnlocked = true;
        synchronizeOwnedItems(p);
        effects.success(p, "Upgrade purchased.");
    }



    public boolean ownsAnyRanged(PlayerState st) {
        return st.baseCrossbowUnlocked
                || st.quickCrossbowTier != QuickCrossbowTier.NONE
                || st.powerCrossbowTier != PowerCrossbowTier.NONE
                || st.bowPunchTier != BowPunchTier.NONE
                || st.rangedSpecialTier != RangedSpecialTier.NONE;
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
            p.getInventory().addItem(markUpgradeItem(p, bowTemplateItem(Material.CROSSBOW, BowItemTemplates.BASIC_CROSSBOW)));
        }
        effects.success(p, "Upgrade purchased.");
    }

    public void buyQuickCharge1(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.quickCrossbowTier != QuickCrossbowTier.NONE) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costCrossbowBase())) return;

        st.quickCrossbowTier = QuickCrossbowTier.QC1;
        st.bowPunchTier = BowPunchTier.NONE;
        st.powerCrossbowTier = PowerCrossbowTier.NONE;
        st.rangedSpecialTier = RangedSpecialTier.NONE;
        replaceQuickCrossbow(p, bowTemplateItem(Material.CROSSBOW, BowItemTemplates.BASIC_CROSSBOW));
        synchronizeOwnedItems(p);
        effects.success(p, "Upgrade purchased.");
    }

    public void buyQuickCharge2(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.quickCrossbowTier != QuickCrossbowTier.QC1) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costQuickCharge2())) return;

        st.quickCrossbowTier = QuickCrossbowTier.QC2;
        Map<Enchantment, Integer> ench = new HashMap<>();
        ench.put(Enchantment.QUICK_CHARGE, 1);

        replaceQuickCrossbow(p, bowTemplateItemEnchanted(Material.CROSSBOW, BowItemTemplates.FAST_CROSSBOW, ench));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyQuickCharge3(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.quickCrossbowTier != QuickCrossbowTier.QC2) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costQuickCharge3())) return;

        st.quickCrossbowTier = QuickCrossbowTier.QC3;
        Map<Enchantment, Integer> ench = new HashMap<>();
        ench.put(Enchantment.QUICK_CHARGE, 2);

        replaceQuickCrossbow(p, bowTemplateItemEnchanted(Material.CROSSBOW, BowItemTemplates.RAPID_CROSSBOW, ench));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyBaseBow(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.bowPunchTier != BowPunchTier.NONE) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costBowBase())) return;

        st.bowPunchTier = BowPunchTier.BOW;
        st.quickCrossbowTier = QuickCrossbowTier.NONE;
        st.powerCrossbowTier = PowerCrossbowTier.NONE;
        st.rangedSpecialTier = RangedSpecialTier.NONE;
        replaceBowPunch(p, bowTemplateItem(Material.BOW, BowItemTemplates.BASIC_BOW));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyPunch1(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.bowPunchTier != BowPunchTier.BOW) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costPunch1())) return;

        st.bowPunchTier = BowPunchTier.PUNCH1;
        replaceBowPunch(p, bowTemplateItem(Material.BOW, BowItemTemplates.LONG_BOW));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyPunch2(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.bowPunchTier != BowPunchTier.PUNCH1) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costPunch2())) return;

        st.bowPunchTier = BowPunchTier.PUNCH2;
        replaceBowPunch(p, bowTemplateItem(Material.BOW, BowItemTemplates.SNIPER_BOW));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyWindBurstBow(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.bowPunchTier != BowPunchTier.PUNCH2) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costWindBurstBow())) return;

        st.bowPunchTier = BowPunchTier.WIND_BURST;
        Map<Enchantment, Integer> ench = new HashMap<>();
        ench.put(Enchantment.PUNCH, 1);

        replaceBowPunch(p, bowTemplateItemEnchanted(Material.BOW, BowItemTemplates.WIND_BURST_BOW, ench));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyPowerCrossbow(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.powerCrossbowTier != PowerCrossbowTier.NONE) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costPowerCrossbow())) return;

        st.bowPunchTier = BowPunchTier.NONE;
        st.quickCrossbowTier = QuickCrossbowTier.NONE;
        st.powerCrossbowTier = PowerCrossbowTier.POWER;
        st.rangedSpecialTier = RangedSpecialTier.NONE;

        replacePowerCrossbow(p, bowTemplateItem(Material.CROSSBOW, BowItemTemplates.HEAVY_CROSSBOW));
        synchronizeOwnedItems(p);
        effects.success(p, "Upgrade purchased.");
    }

    public void buyMultishotCrossbow(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.powerCrossbowTier != PowerCrossbowTier.POWER) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costMultishot())) return;

        st.powerCrossbowTier = PowerCrossbowTier.MULTISHOT;
        st.rangedSpecialTier = RangedSpecialTier.NONE;

        Map<Enchantment, Integer> ench = new HashMap<>();
        ench.put(Enchantment.MULTISHOT, 1);

        replacePowerCrossbow(p, bowTemplateItemEnchanted(Material.CROSSBOW, BowItemTemplates.VOLLEY_CROSSBOW, ench));
        effects.success(p, "Upgrade purchased.");
    }

    public void buySnowballCannon(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.rangedSpecialTier != RangedSpecialTier.NONE) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costSnowballCannon())) return;
        st.rangedSpecialTier = RangedSpecialTier.SNOWBALL_CANNON;
        synchronizeOwnedItems(p);
        effects.success(p, "Upgrade purchased.");
    }

    public void buyWhiteBundle(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.rangedSpecialTier != RangedSpecialTier.NONE) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costWhiteBundle())) return;
        st.rangedSpecialTier = RangedSpecialTier.WHITE_BUNDLE;
        synchronizeOwnedItems(p);
        effects.success(p, "Upgrade purchased.");
    }

    public void buyGrayBundle(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.rangedSpecialTier != RangedSpecialTier.WHITE_BUNDLE) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costGrayBundle())) return;
        st.rangedSpecialTier = RangedSpecialTier.GRAY_BUNDLE;
        synchronizeOwnedItems(p);
        effects.success(p, "Upgrade purchased.");
    }

    public void buyLimeBundle(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.rangedSpecialTier != RangedSpecialTier.WHITE_BUNDLE) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costLimeBundle())) return;
        st.rangedSpecialTier = RangedSpecialTier.LIME_BUNDLE;
        synchronizeOwnedItems(p);
        effects.success(p, "Upgrade purchased.");
    }



    public void buyWoodPick(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.pickTier != PickTier.NONE) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costWoodPick())) return;
        st.pickTier = PickTier.WOOD;
        var pickT = ToolItemTemplates.BASIC_PICKAXE;
        replaceHeldTierItem(p, PICK_MATS, applyVanillaToolAttackSpeed(
                ItemFactory.unbreakableNamedWithLore(Material.WOODEN_PICKAXE, pickT.styledName(), pickT.styledLore()),
                Material.WOODEN_PICKAXE
        ));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyStonePick(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.pickTier != PickTier.WOOD || st.toolAxeTier != AxeTier.NONE || st.shovelTier != ShovelTier.NONE) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costStonePick())) return;
        st.pickTier = PickTier.STONE;
        var pickT = ToolItemTemplates.COBBLE_PICKAXE;
        replaceHeldTierItem(p, PICK_MATS, applyVanillaToolAttackSpeed(
                ItemFactory.unbreakableNamedWithLore(Material.STONE_PICKAXE, pickT.styledName(), pickT.styledLore()),
                Material.STONE_PICKAXE
        ));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyIronPick(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.pickTier != PickTier.STONE) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costIronPick())) return;
        st.pickTier = PickTier.IRON;
        var pickT = ToolItemTemplates.HEAVY_PICKAXE;
        replaceHeldTierItem(p, PICK_MATS, applyVanillaToolAttackSpeed(
                ItemFactory.unbreakableNamedWithLore(Material.IRON_PICKAXE, pickT.styledName(), pickT.styledLore()),
                Material.IRON_PICKAXE
        ));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyDiamondPick(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.pickTier != PickTier.IRON) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costDiamondPick())) return;
        st.pickTier = PickTier.DIAMOND;
        st.upgradedDiamondPickUnlocked = false;
        var pickT = ToolItemTemplates.HEAVIEST_PICKAXE;
        replaceHeldTierItem(p, PICK_MATS, applyVanillaToolAttackSpeed(
                ItemFactory.unbreakableNamedWithLore(Material.DIAMOND_PICKAXE, pickT.styledName(), pickT.styledLore()),
                Material.DIAMOND_PICKAXE
        ));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyGoldPick(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.pickTier != PickTier.DIAMOND || st.upgradedDiamondPickUnlocked) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costGoldPick())) return;
        st.pickTier = PickTier.GOLD;
        st.upgradedDiamondPickUnlocked = false;
        var pickT = ToolItemTemplates.LIGHT_PICKAXE;
        replaceHeldTierItem(p, PICK_MATS, applyVanillaToolAttackSpeed(
                ItemFactory.unbreakableNamedWithLore(Material.GOLDEN_PICKAXE, pickT.styledName(), pickT.styledLore()),
                Material.GOLDEN_PICKAXE
        ));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyUpgradedDiamondPick(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.pickTier != PickTier.DIAMOND || st.upgradedDiamondPickUnlocked) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costGoldPick())) return;
        st.upgradedDiamondPickUnlocked = true;
        var pickT = ToolItemTemplates.UNSTABLE_PICKAXE;
        replaceHeldTierItem(p, PICK_MATS, applyVanillaToolAttackSpeed(
                ItemFactory.unbreakableNamedWithLore(Material.DIAMOND_PICKAXE, pickT.styledName(), pickT.styledLore()),
                Material.DIAMOND_PICKAXE
        ));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyWoodMultitool(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.pickTier != PickTier.WOOD || st.shovelTier != ShovelTier.NONE || st.toolAxeTier != AxeTier.NONE) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costWoodShovel())) return;
        st.shovelTier = ShovelTier.WOOD;
        st.dynamiteUnlocked = false;
        replaceMultitoolBranchItem(p, multitoolForTier(ShovelTier.WOOD));
        synchronizeOwnedItems(p);
        effects.success(p, "Upgrade purchased.");
    }

    public void buyStoneMultitool(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.shovelTier != ShovelTier.WOOD || st.dynamiteUnlocked) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costStoneShovel())) return;
        st.shovelTier = ShovelTier.STONE;
        replaceMultitoolBranchItem(p, multitoolForTier(ShovelTier.STONE));
        synchronizeOwnedItems(p);
        effects.success(p, "Upgrade purchased.");
    }

    public void buyIronMultitool(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if ((st.shovelTier != ShovelTier.WOOD && st.shovelTier != ShovelTier.STONE) || st.dynamiteUnlocked) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costIronShovel())) return;
        st.shovelTier = ShovelTier.IRON;
        replaceMultitoolBranchItem(p, multitoolForTier(ShovelTier.IRON));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyDiamondMultitool(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.shovelTier != ShovelTier.IRON || st.dynamiteUnlocked) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costDiamondShovel())) return;
        st.shovelTier = ShovelTier.DIAMOND;
        replaceMultitoolBranchItem(p, multitoolForTier(ShovelTier.DIAMOND));
        effects.success(p, "Upgrade purchased.");
    }

    public void buyDynamite(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        if (st.shovelTier != ShovelTier.IRON || st.dynamiteUnlocked) { effects.error(p, "Upgrade unavailable."); return; }
        if (!buy(p, costDynamite())) return;
        st.dynamiteUnlocked = true;
        replaceMultitoolBranchItem(p, dynamiteItem());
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
        List<ArmorTier> options = armorPurchaseOptions(piece, current);
        if (options.size() != 1) {
            effects.error(p, "Upgrade unavailable.");
            return false;
        }
        return buyArmorTier(p, piece, options.getFirst());
    }

    public boolean buyArmorTier(Player p, ArmorPiece piece, ArmorTier target) {
        PlayerState st = data.get(p.getUniqueId());
        ArmorTier current = armorTier(st, piece);
        if (!armorPurchaseOptions(piece, current).contains(target)) {
            effects.error(p, "Upgrade unavailable.");
            return false;
        }

        long cost = armorCost(target);
        if (!buy(p, cost)) return false;

        setArmorTier(st, piece, target);
        equipArmorPiece(p, piece, armorPieceItem(piece, target));
        effects.success(p, "Upgrade purchased.");
        return true;
    }

    public ArmorTier nextArmorTier(ArmorTier current) {
        return switch (current) {
            case NONE -> ArmorTier.LEATHER;
            case LEATHER -> ArmorTier.CHAIN;
            case CHAIN -> ArmorTier.IRON;
            case IRON -> ArmorTier.DIAMOND;
            case DIAMOND,
                 TURTLE_HELMET,
                 GREEN_HARNESS,
                 GOLD,
                 SWIFT_PANTS_I,
                 SWIFT_PANTS_II,
                 GOLD_BOOTS_SPEED_I,
                 GOLD_BOOTS_SPEED_II,
                 LEATHER_BOOTS_REINFORCED -> null;
        };
    }

    public List<ArmorTier> armorPurchaseOptions(ArmorPiece piece, ArmorTier current) {
        return switch (piece) {
            case HELMET -> switch (current) {
                case NONE -> List.of(ArmorTier.LEATHER);
                case LEATHER -> List.of(ArmorTier.CHAIN);
                case CHAIN -> List.of(ArmorTier.IRON);
                case IRON -> List.of(ArmorTier.TURTLE_HELMET, ArmorTier.GREEN_HARNESS);
                default -> List.of();
            };
            case CHESTPLATE -> switch (current) {
                case NONE -> List.of(ArmorTier.LEATHER);
                case LEATHER -> List.of(ArmorTier.CHAIN);
                case CHAIN -> List.of(ArmorTier.IRON);
                case IRON -> List.of(ArmorTier.GOLD);
                default -> List.of();
            };
            case LEGGINGS -> switch (current) {
                case NONE -> List.of(ArmorTier.LEATHER);
                case LEATHER -> List.of(ArmorTier.CHAIN);
                case CHAIN -> List.of(ArmorTier.IRON);
                case IRON -> List.of(ArmorTier.SWIFT_PANTS_I);
                case SWIFT_PANTS_I -> List.of(ArmorTier.SWIFT_PANTS_II);
                default -> List.of();
            };
            case BOOTS -> switch (current) {
                case NONE -> List.of(ArmorTier.LEATHER);
                case LEATHER -> List.of(ArmorTier.CHAIN);
                case CHAIN -> List.of(ArmorTier.GOLD_BOOTS_SPEED_I, ArmorTier.IRON);
                case IRON -> List.of(ArmorTier.LEATHER_BOOTS_REINFORCED);
                case GOLD_BOOTS_SPEED_I -> List.of(ArmorTier.GOLD_BOOTS_SPEED_II);
                default -> List.of();
            };
        };
    }

    public List<ArmorTier> armorTreeTiers(ArmorPiece piece) {
        return switch (piece) {
            case HELMET -> List.of(ArmorTier.LEATHER, ArmorTier.CHAIN, ArmorTier.IRON, ArmorTier.TURTLE_HELMET, ArmorTier.GREEN_HARNESS);
            case CHESTPLATE -> List.of(ArmorTier.LEATHER, ArmorTier.CHAIN, ArmorTier.IRON, ArmorTier.GOLD);
            case LEGGINGS -> List.of(ArmorTier.LEATHER, ArmorTier.CHAIN, ArmorTier.IRON, ArmorTier.SWIFT_PANTS_I, ArmorTier.SWIFT_PANTS_II);
            case BOOTS -> List.of(ArmorTier.LEATHER, ArmorTier.CHAIN, ArmorTier.IRON, ArmorTier.GOLD_BOOTS_SPEED_I, ArmorTier.GOLD_BOOTS_SPEED_II, ArmorTier.LEATHER_BOOTS_REINFORCED);
        };
    }

    public ArmorTier armorParent(ArmorPiece piece, ArmorTier tier) {
        return switch (piece) {
            case HELMET -> switch (tier) {
                case LEATHER -> ArmorTier.NONE;
                case CHAIN -> ArmorTier.LEATHER;
                case IRON -> ArmorTier.CHAIN;
                case TURTLE_HELMET, GREEN_HARNESS, DIAMOND -> ArmorTier.IRON;
                default -> null;
            };
            case CHESTPLATE -> switch (tier) {
                case LEATHER -> ArmorTier.NONE;
                case CHAIN -> ArmorTier.LEATHER;
                case IRON -> ArmorTier.CHAIN;
                case GOLD, DIAMOND -> ArmorTier.IRON;
                default -> null;
            };
            case LEGGINGS -> switch (tier) {
                case LEATHER -> ArmorTier.NONE;
                case CHAIN -> ArmorTier.LEATHER;
                case IRON -> ArmorTier.CHAIN;
                case SWIFT_PANTS_I, DIAMOND -> ArmorTier.IRON;
                case SWIFT_PANTS_II -> ArmorTier.SWIFT_PANTS_I;
                default -> null;
            };
            case BOOTS -> switch (tier) {
                case LEATHER -> ArmorTier.NONE;
                case CHAIN -> ArmorTier.LEATHER;
                case IRON, GOLD_BOOTS_SPEED_I, DIAMOND -> ArmorTier.CHAIN;
                case LEATHER_BOOTS_REINFORCED -> ArmorTier.IRON;
                case GOLD_BOOTS_SPEED_II -> ArmorTier.GOLD_BOOTS_SPEED_I;
                default -> null;
            };
        };
    }

    public boolean armorPathContains(ArmorPiece piece, ArmorTier current, ArmorTier tierToCheck) {
        if (current == null || current == ArmorTier.NONE || tierToCheck == null || tierToCheck == ArmorTier.NONE) return false;
        ArmorTier cursor = current;
        int guard = 0;
        while (cursor != null && cursor != ArmorTier.NONE && guard++ < 16) {
            if (cursor == tierToCheck) return true;
            cursor = armorParent(piece, cursor);
        }
        return false;
    }

    public long armorCost(ArmorTier tier) {
        return switch (tier) {
            case LEATHER -> costLeather();
            case CHAIN -> costChain();
            case IRON -> costIronArmor();
            case DIAMOND,
                 TURTLE_HELMET,
                 GREEN_HARNESS,
                 GOLD,
                 SWIFT_PANTS_I,
                 SWIFT_PANTS_II,
                 GOLD_BOOTS_SPEED_I,
                 GOLD_BOOTS_SPEED_II,
                 LEATHER_BOOTS_REINFORCED -> costDiamondArmor();
            case NONE -> 0L;
        };
    }

    public Material armorMaterial(ArmorPiece piece, ArmorTier tier) {
        return switch (piece) {
            case HELMET -> switch (tier) {
                case LEATHER -> Material.LEATHER_HELMET;
                case CHAIN -> Material.CHAINMAIL_HELMET;
                case IRON -> Material.IRON_HELMET;
                case TURTLE_HELMET -> Material.TURTLE_HELMET;
                case GREEN_HARNESS -> Material.LEATHER_HELMET;
                case DIAMOND -> Material.DIAMOND_HELMET;
                case GOLD, SWIFT_PANTS_I, SWIFT_PANTS_II, GOLD_BOOTS_SPEED_I, GOLD_BOOTS_SPEED_II, LEATHER_BOOTS_REINFORCED -> Material.AIR;
                case NONE -> Material.AIR;
            };
            case CHESTPLATE -> switch (tier) {
                case LEATHER -> Material.LEATHER_CHESTPLATE;
                case CHAIN -> Material.CHAINMAIL_CHESTPLATE;
                case IRON -> Material.IRON_CHESTPLATE;
                case GOLD -> Material.GOLDEN_CHESTPLATE;
                case DIAMOND -> Material.DIAMOND_CHESTPLATE;
                case TURTLE_HELMET, GREEN_HARNESS, SWIFT_PANTS_I, SWIFT_PANTS_II, GOLD_BOOTS_SPEED_I, GOLD_BOOTS_SPEED_II, LEATHER_BOOTS_REINFORCED -> Material.AIR;
                case NONE -> Material.AIR;
            };
            case LEGGINGS -> switch (tier) {
                case LEATHER -> Material.LEATHER_LEGGINGS;
                case CHAIN -> Material.CHAINMAIL_LEGGINGS;
                case IRON -> Material.IRON_LEGGINGS;
                case SWIFT_PANTS_I, SWIFT_PANTS_II -> Material.LEATHER_LEGGINGS;
                case DIAMOND -> Material.DIAMOND_LEGGINGS;
                case TURTLE_HELMET, GREEN_HARNESS, GOLD, GOLD_BOOTS_SPEED_I, GOLD_BOOTS_SPEED_II, LEATHER_BOOTS_REINFORCED -> Material.AIR;
                case NONE -> Material.AIR;
            };
            case BOOTS -> switch (tier) {
                case LEATHER -> Material.LEATHER_BOOTS;
                case CHAIN -> Material.CHAINMAIL_BOOTS;
                case IRON -> Material.IRON_BOOTS;
                case GOLD_BOOTS_SPEED_I, GOLD_BOOTS_SPEED_II -> Material.GOLDEN_BOOTS;
                case LEATHER_BOOTS_REINFORCED -> Material.LEATHER_BOOTS;
                case DIAMOND -> Material.DIAMOND_BOOTS;
                case TURTLE_HELMET, GREEN_HARNESS, GOLD, SWIFT_PANTS_I, SWIFT_PANTS_II -> Material.AIR;
                case NONE -> Material.AIR;
            };
        };
    }

    public String armorItemName(ArmorPiece piece, ArmorTier tier) {
        if (tier == ArmorTier.TURTLE_HELMET) return "Turtle Helmet";
        if (tier == ArmorTier.GREEN_HARNESS) return "Green Harness";
        if (tier == ArmorTier.GOLD && piece == ArmorPiece.CHESTPLATE) return "Gold Chestplate";
        if (tier == ArmorTier.SWIFT_PANTS_I) return "Swift Pants I";
        if (tier == ArmorTier.SWIFT_PANTS_II) return "Swift Pants II";
        if (tier == ArmorTier.GOLD_BOOTS_SPEED_I) return "Swift Gold Boots";
        if (tier == ArmorTier.GOLD_BOOTS_SPEED_II) return "Swift Gold Boots II";
        if (tier == ArmorTier.LEATHER_BOOTS_REINFORCED) return "Reinforced Leather Boots";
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
            case GOLD -> "Gold";
            case DIAMOND -> "Diamond";
            case TURTLE_HELMET,
                 GREEN_HARNESS,
                 SWIFT_PANTS_I,
                 SWIFT_PANTS_II,
                 GOLD_BOOTS_SPEED_I,
                 GOLD_BOOTS_SPEED_II,
                 LEATHER_BOOTS_REINFORCED -> "";
            case NONE -> "None";
        };
        return prefix.isBlank() ? type : prefix + " " + type;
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

        if (st.rangedSpecialTier != RangedSpecialTier.NONE) {
            replaceSpecialRangedItem(p, st.rangedSpecialTier);
        } else {
            removeSpecialRangedItems(p);
        }

        if (st.tridentChoice != TridentChoice.NONE) {
            replaceHeldTierItem(p, SWORD_MATS, tridentItemForChoice(st.tridentChoice));
        } else if (st.spearTier == SpearTier.COMBAT) {
            replaceHeldTierItem(p, SWORD_MATS, combatSpearItem());
        } else if (shouldHideSwordForWeaponAxePath(st)) {
            removeTierItems(p, SWORD_MATS);
        } else {
            replaceHeldTierItem(p, SWORD_MATS, swordItemForTier(st.swordTier));
        }

        removeTierItems(p, AXE_MATS);
        if (st.axeTier != AxeTier.NONE) {
            p.getInventory().addItem(markUpgradeItem(p, weaponAxeItemForState(st)));
        }
        if (st.toolAxeTier != AxeTier.NONE) {
            p.getInventory().addItem(markUpgradeItem(p, toolAxeItemForState(st)));
        }

        if (st.pickTier == PickTier.NONE || shouldHidePickForToolBranches(st)) {
            removeTierItems(p, PICK_MATS);
        } else {
            ensureHeldTierItem(p, PICK_MATS, pickItemForState(st));
        }

        if (st.dynamiteUnlocked) {
            replaceMultitoolBranchItem(p, dynamiteItem());
        } else if (st.shovelTier == ShovelTier.NONE) {
            removeMultitoolBranchItems(p, st.pickTier != PickTier.GOLD);
        } else {
            replaceMultitoolBranchItem(p, multitoolForTier(st.shovelTier));
        }

        if (st.rangedSpecialTier == RangedSpecialTier.NONE) {
            removeItemsMatching(p, it -> it.getType() == Material.BOW || it.getType() == Material.CROSSBOW);
            if (st.baseCrossbowUnlocked
                    && st.quickCrossbowTier == QuickCrossbowTier.NONE
                    && st.bowPunchTier == BowPunchTier.NONE
                    && st.powerCrossbowTier == PowerCrossbowTier.NONE) {
                replaceQuickCrossbow(p, basicCrossbowItem());
            }
            if (st.quickCrossbowTier != QuickCrossbowTier.NONE) replaceQuickCrossbow(p, quickCrossbowForTier(st.quickCrossbowTier));
            if (st.bowPunchTier != BowPunchTier.NONE) replaceBowPunch(p, bowForTier(st.bowPunchTier));
            if (st.powerCrossbowTier != PowerCrossbowTier.NONE) replacePowerCrossbow(p, powerCrossbowForTier(st.powerCrossbowTier));
        } else {
            removeItemsMatching(p, it -> it.getType() == Material.BOW || it.getType() == Material.CROSSBOW);
        }
        ensureArmorPieceOwned(p, ArmorPiece.HELMET, st.helmetTier);
        ensureArmorPieceOwned(p, ArmorPiece.CHESTPLATE, st.chestTier);
        ensureArmorPieceOwned(p, ArmorPiece.LEGGINGS, st.legsTier);
        ensureArmorPieceOwned(p, ArmorPiece.BOOTS, st.bootsTier);
    }

    public void reloadOwnedItems(Player p) {
        if (p == null) {
            return;
        }

        Set<ArmorPiece> equippedArmor = equippedUpgradeArmorPieces(p);
        Map<String, Deque<Integer>> savedReloadSlots = captureReloadSlots(p);
        clearUpgradeItems(p);

        PlayerState st = data.get(p.getUniqueId());
        if (st.rangedSpecialTier != RangedSpecialTier.NONE) {
            giveReloadItem(p, specialRangedItemForTier(st.rangedSpecialTier), savedReloadSlots);
        }

        if (st.tridentChoice != TridentChoice.NONE) {
            giveReloadItem(p, tridentItemForChoice(st.tridentChoice), savedReloadSlots);
        } else if (st.spearTier == SpearTier.COMBAT) {
            giveReloadItem(p, combatSpearItem(), savedReloadSlots);
        } else if (!shouldHideSwordForWeaponAxePath(st)) {
            giveReloadItem(p, swordItemForTier(st.swordTier), savedReloadSlots);
        }

        if (st.axeTier != AxeTier.NONE) {
            giveReloadItem(p, weaponAxeItemForState(st), savedReloadSlots);
        }
        if (st.toolAxeTier != AxeTier.NONE) {
            giveReloadItem(p, toolAxeItemForState(st), savedReloadSlots);
        }
        if (st.pickTier != PickTier.NONE && !shouldHidePickForToolBranches(st)) {
            giveReloadItem(p, pickItemForState(st), savedReloadSlots);
        }

        if (st.dynamiteUnlocked) {
            giveReloadItem(p, dynamiteItem(), savedReloadSlots);
        } else if (st.shovelTier != ShovelTier.NONE) {
            giveReloadItem(p, multitoolForTier(st.shovelTier), savedReloadSlots);
        }

        if (st.rangedSpecialTier == RangedSpecialTier.NONE) {
            if (st.baseCrossbowUnlocked
                    && st.quickCrossbowTier == QuickCrossbowTier.NONE
                    && st.bowPunchTier == BowPunchTier.NONE
                    && st.powerCrossbowTier == PowerCrossbowTier.NONE) {
                giveReloadItem(p, basicCrossbowItem(), savedReloadSlots);
            }
            if (st.quickCrossbowTier != QuickCrossbowTier.NONE) {
                giveReloadItem(p, quickCrossbowForTier(st.quickCrossbowTier), savedReloadSlots);
            }
            if (st.bowPunchTier != BowPunchTier.NONE) {
                giveReloadItem(p, bowForTier(st.bowPunchTier), savedReloadSlots);
            }
            if (st.powerCrossbowTier != PowerCrossbowTier.NONE) {
                giveReloadItem(p, powerCrossbowForTier(st.powerCrossbowTier), savedReloadSlots);
            }
        }

        restoreArmorPieceAfterReload(p, ArmorPiece.HELMET, st.helmetTier, equippedArmor.contains(ArmorPiece.HELMET), savedReloadSlots);
        restoreArmorPieceAfterReload(p, ArmorPiece.CHESTPLATE, st.chestTier, equippedArmor.contains(ArmorPiece.CHESTPLATE), savedReloadSlots);
        restoreArmorPieceAfterReload(p, ArmorPiece.LEGGINGS, st.legsTier, equippedArmor.contains(ArmorPiece.LEGGINGS), savedReloadSlots);
        restoreArmorPieceAfterReload(p, ArmorPiece.BOOTS, st.bootsTier, equippedArmor.contains(ArmorPiece.BOOTS), savedReloadSlots);
    }

    public void syncPlayerInventory(Player player, FlagItemService flags) {
        if (player == null) {
            return;
        }
        reloadOwnedItems(player);
        if (flags != null) {
            flags.ensureFlagPinned(player);
        }
        player.updateInventory();
    }

    public void clearUpgradeItems(Player p) {
        if (p == null) {
            return;
        }

        var inv = p.getInventory();
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack item = inv.getItem(i);
            if (isUpgradeItem(item)) {
                inv.setItem(i, null);
            }
        }

        if (isUpgradeItem(inv.getHelmet())) inv.setHelmet(null);
        if (isUpgradeItem(inv.getChestplate())) inv.setChestplate(null);
        if (isUpgradeItem(inv.getLeggings())) inv.setLeggings(null);
        if (isUpgradeItem(inv.getBoots())) inv.setBoots(null);
        if (isUpgradeItem(inv.getItemInOffHand())) inv.setItemInOffHand(null);
        if (isUpgradeItem(p.getItemOnCursor())) p.setItemOnCursor(null);
    }

    public boolean isUpgradeItem(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) return false;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;
        Byte tagged = meta.getPersistentDataContainer().get(upgradeItemKey, PersistentDataType.BYTE);
        if (tagged != null && tagged == (byte) 1) return true;
        String upgradeId = meta.getPersistentDataContainer().get(upgradeItemIdKey, PersistentDataType.STRING);
        return upgradeId != null && !upgradeId.isBlank();
    }

    private void ensureArmorPieceOwned(Player p, ArmorPiece piece, ArmorTier tier) {
        if (tier == ArmorTier.NONE) return;
        ItemStack desired = markUpgradeItem(p, armorPieceItem(p, piece, tier));
        if (desired == null || desired.getType() == Material.AIR) return;
        String desiredId = null;
        ItemMeta meta = desired.getItemMeta();
        if (meta != null) {
            desiredId = meta.getPersistentDataContainer().get(upgradeItemIdKey, PersistentDataType.STRING);
        }
        if (desiredId != null && containsUpgradeItemIdAnywhere(p, desiredId)) return;
        p.getInventory().addItem(desired);
    }

    private Set<ArmorPiece> equippedUpgradeArmorPieces(Player p) {
        Set<ArmorPiece> equipped = EnumSet.noneOf(ArmorPiece.class);
        var inv = p.getInventory();
        if (isUpgradeItem(inv.getHelmet())) equipped.add(ArmorPiece.HELMET);
        if (isUpgradeItem(inv.getChestplate())) equipped.add(ArmorPiece.CHESTPLATE);
        if (isUpgradeItem(inv.getLeggings())) equipped.add(ArmorPiece.LEGGINGS);
        if (isUpgradeItem(inv.getBoots())) equipped.add(ArmorPiece.BOOTS);
        return equipped;
    }

    private void restoreArmorPieceAfterReload(Player p, ArmorPiece piece, ArmorTier tier, boolean equip, Map<String, Deque<Integer>> savedReloadSlots) {
        if (tier == ArmorTier.NONE) {
            return;
        }

        ItemStack item = markUpgradeItem(p, armorPieceItem(p, piece, tier));
        if (item == null || item.getType() == Material.AIR) {
            return;
        }

        if (equip) {
            switch (piece) {
                case HELMET -> p.getInventory().setHelmet(item);
                case CHESTPLATE -> p.getInventory().setChestplate(item);
                case LEGGINGS -> p.getInventory().setLeggings(item);
                case BOOTS -> p.getInventory().setBoots(item);
            }
            return;
        }

        giveReloadItem(p, item, savedReloadSlots);
    }

    private void replaceHeldTierItem(Player p, Set<Material> mats, ItemStack newItem) {
        removeTierItems(p, mats);
        p.getInventory().addItem(markUpgradeItem(p, newItem));
    }

    private void ensureHeldTierItem(Player p, Set<Material> mats, ItemStack desiredItem) {
        if (p == null || desiredItem == null || desiredItem.getType() == Material.AIR) return;

        ItemStack tagged = markUpgradeItem(p, desiredItem);
        if (tagged == null || tagged.getType() == Material.AIR) return;

        String desiredId = existingUpgradeItemId(tagged.getItemMeta());
        if (desiredId != null && containsUpgradeItemIdAnywhere(p, desiredId)) return;

        removeTierItems(p, mats);
        giveReloadItem(p, tagged);
    }

    private void replaceMultitoolBranchItem(Player p, ItemStack newItem) {
        removeMultitoolBranchItems(p, true);
        p.getInventory().addItem(markUpgradeItem(p, newItem));
    }

    private void removeMultitoolBranchItems(Player p) {
        removeMultitoolBranchItems(p, true);
    }

    private void removeMultitoolBranchItems(Player p, boolean includeGoldPickAlias) {
        removeItemsMatching(p, it -> it.getType() == Material.WOODEN_SHOVEL
                || it.getType() == Material.STONE_SHOVEL
                || it.getType() == Material.IRON_SHOVEL
                || it.getType() == Material.DIAMOND_SHOVEL
                || it.getType() == Material.GOLDEN_SHOVEL
                || it.getType() == Material.MANGROVE_BUTTON
                || it.getType() == Material.RED_CANDLE
                || (includeGoldPickAlias && isToolMultitoolGoldPick(it)));
    }

    private void removeTierItems(Player p, Set<Material> mats) {
        var inv = p.getInventory();
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack it = inv.getItem(i);
            if (it == null) continue;
            if (!isUpgradeItem(it)) continue;
            if (mats.contains(it.getType()) || matchesTierUpgradeId(mats, it)) {
                inv.setItem(i, null);
            }
        }
    }

    private boolean matchesTierUpgradeId(Set<Material> mats, ItemStack item) {
        if (item == null) {
            return false;
        }
        String upgradeId = upgradeItemId(item);
        if (upgradeId == null || upgradeId.isBlank()) {
            return false;
        }
        if (mats == SWORD_MATS) {
            return SWORD_BRANCH_EXTRA_UPGRADE_IDS.contains(upgradeId);
        }
        return false;
    }

    private boolean shouldHideSwordForWeaponAxePath(PlayerState st) {
        if (st.axeTier == AxeTier.NONE) return false;
        return true;
    }

    private boolean shouldHidePickForToolBranches(PlayerState st) {
        if (st.shovelTier != ShovelTier.NONE) return true;
        return st.toolAxeTier != AxeTier.NONE;
    }

    private boolean containsMaterialAnywhere(Player p, Material mat) {
        for (ItemStack it : p.getInventory().getContents()) {
            if (it != null && it.getType() == mat) return true;
        }
        return false;
    }

    private boolean containsUpgradeItemIdAnywhere(Player p, String upgradeId) {
        if (upgradeId == null || upgradeId.isBlank()) return false;
        for (ItemStack it : p.getInventory().getContents()) {
            if (it == null) continue;
            ItemMeta meta = it.getItemMeta();
            if (meta == null) continue;
            String existing = meta.getPersistentDataContainer().get(upgradeItemIdKey, PersistentDataType.STRING);
            if (upgradeId.equals(existing)) return true;
        }
        return false;
    }

    private void replaceQuickCrossbow(Player p, ItemStack item) {
        removeItemsMatching(p, it -> it.getType() == Material.CROSSBOW);
        p.getInventory().addItem(markUpgradeItem(p, item));
    }

    private void replaceBowPunch(Player p, ItemStack item) {
        removeItemsMatching(p, it -> it.getType() == Material.BOW);
        p.getInventory().addItem(markUpgradeItem(p, item));
    }

    private void replacePowerCrossbow(Player p, ItemStack item) {
        removeItemsMatching(p, it -> it.getType() == Material.CROSSBOW);
        p.getInventory().addItem(markUpgradeItem(p, item));
    }

    private void removeItemsMatching(Player p, java.util.function.Predicate<ItemStack> matcher) {
        var inv = p.getInventory();
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack it = inv.getItem(i);
            if (it == null) continue;
            if (isUpgradeItem(it) && matcher.test(it)) inv.setItem(i, null);
        }
    }

    private void replaceSpecialRangedItem(Player p, RangedSpecialTier tier) {
        removeSpecialRangedItems(p);
        switch (tier) {
            case SNOWBALL_CANNON -> p.getInventory().addItem(markUpgradeItem(p, snowballCannonItem()));
            case WHITE_BUNDLE -> p.getInventory().addItem(markUpgradeItem(p, pouchItem(Material.WHITE_BUNDLE, BowItemTemplates.STUN_POUCH)));
            case GRAY_BUNDLE -> p.getInventory().addItem(markUpgradeItem(p, pouchItem(Material.GRAY_BUNDLE, BowItemTemplates.SPIKE_POUCH)));
            case LIME_BUNDLE -> p.getInventory().addItem(markUpgradeItem(p, pouchItem(Material.LIME_BUNDLE, BowItemTemplates.POISON_POUCH)));
            case NONE -> {
            }
        }
    }

    private void removeSpecialRangedItems(Player p) {
        removeItemsMatching(p, this::isSpecialRangedItem);
    }

    private ItemStack specialRangedItemForTier(RangedSpecialTier tier) {
        return switch (tier) {
            case SNOWBALL_CANNON -> snowballCannonItem();
            case WHITE_BUNDLE -> pouchItem(Material.WHITE_BUNDLE, BowItemTemplates.STUN_POUCH);
            case GRAY_BUNDLE -> pouchItem(Material.GRAY_BUNDLE, BowItemTemplates.SPIKE_POUCH);
            case LIME_BUNDLE -> pouchItem(Material.LIME_BUNDLE, BowItemTemplates.POISON_POUCH);
            case NONE -> new ItemStack(Material.AIR);
        };
    }

    private ItemStack basicCrossbowItem() {
        return bowTemplateItem(Material.CROSSBOW, BowItemTemplates.BASIC_CROSSBOW);
    }

    private void giveReloadItem(Player p, ItemStack item) {
        ItemStack tagged = markUpgradeItem(p, item);
        if (tagged == null || tagged.getType() == Material.AIR) {
            return;
        }

        Map<Integer, ItemStack> leftovers = p.getInventory().addItem(tagged);
        for (ItemStack leftover : leftovers.values()) {
            if (leftover != null && leftover.getType() != Material.AIR) {
                p.getWorld().dropItemNaturally(p.getLocation(), leftover);
            }
        }
    }

    private void giveReloadItem(Player p, ItemStack item, Map<String, Deque<Integer>> savedReloadSlots) {
        ItemStack tagged = markUpgradeItem(p, item);
        if (tagged == null || tagged.getType() == Material.AIR) {
            return;
        }

        if (restoreSavedReloadSlot(p, tagged, savedReloadSlots)) {
            return;
        }

        Map<Integer, ItemStack> leftovers = p.getInventory().addItem(tagged);
        for (ItemStack leftover : leftovers.values()) {
            if (leftover != null && leftover.getType() != Material.AIR) {
                p.getWorld().dropItemNaturally(p.getLocation(), leftover);
            }
        }
    }

    private Map<String, Deque<Integer>> captureReloadSlots(Player p) {
        Map<String, Deque<Integer>> savedSlots = new HashMap<>();
        if (p == null) {
            return savedSlots;
        }

        var inv = p.getInventory();
        ItemStack[] storage = inv.getStorageContents();
        for (int i = 0; i < storage.length; i++) {
            rememberReloadSlot(savedSlots, storage[i], i);
        }
        rememberReloadSlot(savedSlots, inv.getItemInOffHand(), RELOAD_OFFHAND_SLOT);
        rememberReloadSlot(savedSlots, p.getItemOnCursor(), RELOAD_CURSOR_SLOT);
        return savedSlots;
    }

    private void rememberReloadSlot(Map<String, Deque<Integer>> savedSlots, ItemStack item, int slot) {
        if (!isUpgradeItem(item)) {
            return;
        }

        ItemMeta meta = item.getItemMeta();
        String upgradeId = existingUpgradeItemId(meta);
        if (upgradeId == null || upgradeId.isBlank()) {
            return;
        }

        savedSlots.computeIfAbsent(upgradeId, ignored -> new ArrayDeque<>()).addLast(slot);
    }

    private boolean restoreSavedReloadSlot(Player p, ItemStack item, Map<String, Deque<Integer>> savedReloadSlots) {
        if (p == null || item == null || savedReloadSlots == null || savedReloadSlots.isEmpty()) {
            return false;
        }

        String upgradeId = existingUpgradeItemId(item.getItemMeta());
        if (upgradeId == null || upgradeId.isBlank()) {
            return false;
        }

        Deque<Integer> slots = savedReloadSlots.get(upgradeId);
        if (slots == null) {
            return false;
        }

        while (!slots.isEmpty()) {
            int slot = slots.removeFirst();
            if (placeReloadItemInSavedSlot(p, item, slot)) {
                if (slots.isEmpty()) {
                    savedReloadSlots.remove(upgradeId);
                }
                return true;
            }
        }

        savedReloadSlots.remove(upgradeId);
        return false;
    }

    private boolean placeReloadItemInSavedSlot(Player p, ItemStack item, int slot) {
        var inv = p.getInventory();
        if (slot == RELOAD_OFFHAND_SLOT) {
            if (inv.getItemInOffHand() != null && inv.getItemInOffHand().getType() != Material.AIR) {
                return false;
            }
            inv.setItemInOffHand(item);
            return true;
        }

        if (slot == RELOAD_CURSOR_SLOT) {
            ItemStack cursor = p.getItemOnCursor();
            if (cursor != null && cursor.getType() != Material.AIR) {
                return false;
            }
            p.setItemOnCursor(item);
            return true;
        }

        ItemStack[] storage = inv.getStorageContents();
        if (slot < 0 || slot >= storage.length) {
            return false;
        }
        if (storage[slot] != null && storage[slot].getType() != Material.AIR) {
            return false;
        }

        inv.setItem(slot, item);
        return true;
    }

    private ItemStack bowTemplateItem(Material mat, BowItemTemplates.Template t) {
        ItemStack it = ItemFactory.unbreakableNamedWithLore(mat, t.styledName(), t.styledLore());
        applyBowDamageLorePdc(it, t);
        if (mat == Material.WHITE_BUNDLE || mat == Material.GRAY_BUNDLE || mat == Material.LIME_BUNDLE) {
            ItemMeta meta = it.getItemMeta();
            if (meta != null) {
                meta.addItemFlags(ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
                it.setItemMeta(meta);
            }
        }
        return it;
    }

    private ItemStack pouchItem(Material itemModelMaterial, BowItemTemplates.Template template) {
        return specialRangedItem(Material.IRON_INGOT, itemModelMaterial, template, null, false);
    }

    private ItemStack snowballCannonItem() {
        return specialRangedItem(Material.LEATHER_HORSE_ARMOR, null, BowItemTemplates.SNOWBALL_CANNON, 0xC8FFFF, true);
    }

    private ItemStack dynamiteItem() {
        ItemStack item = ItemFactory.unbreakableNamedWithLore(DYNAMITE_BASE_MATERIAL, ToolItemTemplates.DYNAMITE.styledName(), ToolItemTemplates.DYNAMITE.styledLore());
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }

        meta.setMaxStackSize(1);
        try {
            meta.setItemModel(DYNAMITE_MODEL_MATERIAL.getKey());
        } catch (NoSuchMethodError ignored) {
        }
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack specialRangedItem(Material baseMaterial,
                                        Material itemModelMaterial,
                                        BowItemTemplates.Template template,
                                        Integer leatherColorRgb,
                                        boolean snowEfficientTool) {
        ItemStack item = ItemFactory.unbreakableNamedWithLore(baseMaterial, template.styledName(), template.styledLore());
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }

        applyBowDamageLorePdc(meta, template);

        meta.setMaxStackSize(1);

        if (itemModelMaterial != null) {
            try {
                meta.setItemModel(itemModelMaterial.getKey());
            } catch (NoSuchMethodError ignored) {
            }
        }

        if (leatherColorRgb != null && meta instanceof LeatherArmorMeta leatherMeta) {
            leatherMeta.setColor(Color.fromRGB(leatherColorRgb));
            meta = leatherMeta;
        }

        if (snowEfficientTool) {
            applySnowMiningTool(meta);
        }

        item.setItemMeta(meta);
        return item;
    }

    private void applyBowDamageLorePdc(ItemStack item, BowItemTemplates.Template template) {
        if (item == null) {
            return;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return;
        }
        applyBowDamageLorePdc(meta, template);
        item.setItemMeta(meta);
    }

    private void applyBowDamageLorePdc(ItemMeta meta, BowItemTemplates.Template template) {
        if (meta == null) {
            return;
        }
        Double damage = bowDamageFromLore(template);
        if (damage == null) {
            meta.getPersistentDataContainer().remove(bowDamageLoreKey);
            return;
        }
        meta.getPersistentDataContainer().set(bowDamageLoreKey, PersistentDataType.DOUBLE, damage);
    }

    private Double bowDamageFromLore(BowItemTemplates.Template template) {
        if (template == null || template.styledLore() == null) {
            return null;
        }
        for (String line : template.styledLore()) {
            if (line == null || !line.contains("Damage")) {
                continue;
            }
            Double parsed = numberBeforeHeartSymbol(stripLegacyFormatting(line));
            if (parsed != null) {
                return parsed;
            }
        }
        return null;
    }

    private String stripLegacyFormatting(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }
        return text
                .replaceAll("(?i)&#[0-9a-f]{6}", "")
                .replaceAll("(?i)&[0-9a-fk-or]", "");
    }

    private Double numberBeforeHeartSymbol(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        int heartIndex = Math.max(text.lastIndexOf('❤'), text.lastIndexOf('♥'));
        if (heartIndex < 0) {
            return null;
        }

        StringBuilder current = new StringBuilder();
        boolean seenDigit = false;
        for (int i = heartIndex - 1; i >= 0; i--) {
            char ch = text.charAt(i);
            if (Character.isDigit(ch)) {
                current.append(ch);
                seenDigit = true;
                continue;
            }
            if (ch == '.' && seenDigit && current.indexOf(".") < 0) {
                current.append(ch);
                continue;
            }
            if (seenDigit) {
                break;
            }
        }
        if (!seenDigit) {
            return null;
        }
        try {
            return Double.parseDouble(current.reverse().toString());
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private void applySnowMiningTool(ItemMeta meta) {
        if (meta == null) {
            return;
        }
        var tool = meta.getTool();
        if (tool == null) {
            return;
        }
        tool.setDefaultMiningSpeed(1.0f);
        tool.setDamagePerBlock(1);
        tool.addRule(List.of(Material.SNOW, Material.SNOW_BLOCK), 12.0f, Boolean.TRUE);
        meta.setTool(tool);
    }

    private boolean isSpecialRangedItem(ItemStack item) {
        if (item == null) {
            return false;
        }
        Material type = item.getType();
        if (type == Material.IRON_HORSE_ARMOR
                || type == Material.WHITE_BUNDLE
                || type == Material.GRAY_BUNDLE
                || type == Material.LIME_BUNDLE) {
            return true;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return false;
        }
        String id = existingUpgradeItemId(meta);
        if (id == null || id.isBlank()) {
            return false;
        }
        return id.equals(upgradeItemIdFor(Material.LEATHER_HORSE_ARMOR, BowItemTemplates.SNOWBALL_CANNON.plainName()))
                || id.equals(upgradeItemIdFor(Material.IRON_HORSE_ARMOR, BowItemTemplates.SNOWBALL_CANNON.plainName()))
                || id.equals(upgradeItemIdFor(Material.IRON_INGOT, BowItemTemplates.STUN_POUCH.plainName()))
                || id.equals(upgradeItemIdFor(Material.WHITE_BUNDLE, BowItemTemplates.STUN_POUCH.plainName()))
                || id.equals(upgradeItemIdFor(Material.IRON_INGOT, BowItemTemplates.SPIKE_POUCH.plainName()))
                || id.equals(upgradeItemIdFor(Material.GRAY_BUNDLE, BowItemTemplates.SPIKE_POUCH.plainName()))
                || id.equals(upgradeItemIdFor(Material.IRON_INGOT, BowItemTemplates.POISON_POUCH.plainName()))
                || id.equals(upgradeItemIdFor(Material.LIME_BUNDLE, BowItemTemplates.POISON_POUCH.plainName()));
    }

    private ItemStack swordItemForTier(SwordTier tier) {
        WeaponItemTemplates.Template template = WeaponItemTemplates.swordForTier(tier);
        if (tier == SwordTier.COPPER) {
            return conductiveSwordItem(template);
        }
        return swordTemplateItem(swordMaterial(tier), template);
    }

    private ItemStack conductiveSwordItem(WeaponItemTemplates.Template template) {
        return swordTemplateItem(Material.MACE, Material.COPPER_SWORD, Material.MACE, template);
    }

    private ItemStack combatSpearItem() {
        return swordTemplateItem(Material.IRON_SPEAR, WeaponItemTemplates.COMBAT_SPEAR);
    }

    private ItemStack tridentItemForChoice(TridentChoice choice) {
        WeaponItemTemplates.Template template = WeaponItemTemplates.tridentForChoice(choice);
        return tridentTemplateItem(template);
    }

    private ItemStack tridentTemplateItem(WeaponItemTemplates.Template template) {
        ItemStack item = template == WeaponItemTemplates.POSEIDONS_TRIDENT
                ? swordTemplateItem(Material.TRIDENT, null, Material.TRIDENT, template)
                : swordTemplateItem(Material.DIAMOND_SPEAR, Material.TRIDENT, Material.TRIDENT, template);
        if (template == WeaponItemTemplates.WIND_BURST_SPEAR || template == WeaponItemTemplates.POSEIDONS_TRIDENT) {
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                if (template == WeaponItemTemplates.POSEIDONS_TRIDENT) {
                    meta.addEnchant(Enchantment.LOYALTY, 3, true);
                }
                if (template == WeaponItemTemplates.WIND_BURST_SPEAR) {
                    meta.addEnchant(Enchantment.LUNGE, 2, true);
                }
                ItemFactory.hideEnchantVisuals(meta);
                item.setItemMeta(meta);
            }
        }
        return item;
    }

    private ItemStack vanillaMaceTemplateItem(WeaponItemTemplates.Template template) {
        return ItemFactory.unbreakableNamedWithLore(Material.MACE, template.styledName(), template.styledLore());
    }

    private ItemStack swordTemplateItem(Material mat, WeaponItemTemplates.Template t) {
        return swordTemplateItem(mat, null, mat, t);
    }

    private ItemStack swordTemplateItem(Material mat, Material itemModelMaterial, Material attackSpeedMaterial, WeaponItemTemplates.Template t) {
        ItemStack it = ItemFactory.unbreakableNamedWithLore(mat, t.styledName(), t.styledLore());
        ItemMeta meta = it.getItemMeta();
        if (meta == null) return it;

        if (itemModelMaterial != null) {
            try {
                meta.setItemModel(itemModelMaterial.getKey());
            } catch (NoSuchMethodError ignored) {
            }
        }

        try {
            meta.removeAttributeModifier(Attribute.ATTACK_DAMAGE);
        } catch (Exception ignored) {
        }

        Double nakedDamageHearts = MANUAL_WEAPON_NAKED_DAMAGE_HEARTS.get(t.plainName());
        Double attackDamage = nakedDamageHearts == null ? null : (nakedDamageHearts * 2.0d) / 1.5d;
        if (attackDamage != null && attackDamage > 0d) {
            double amount = attackDamage - 1.0d;
            meta.addAttributeModifier(
                    Attribute.ATTACK_DAMAGE,
                    new AttributeModifier(
                            UUID.randomUUID(),
                            "artifactedcore_weapon_damage",
                            amount,
                            AttributeModifier.Operation.ADD_NUMBER,
                            EquipmentSlot.HAND
                    )
            );
        }

        Double attackSpeed = attackSpeedOverrideForWeapon(t);
        if (attackSpeed == null) {
            attackSpeed = vanillaAttackSpeedForWeapon(attackSpeedMaterial);
        }
        if (attackSpeed != null) {
            try {
                meta.removeAttributeModifier(Attribute.ATTACK_SPEED);
            } catch (Exception ignored) {
            }
            meta.addAttributeModifier(
                    Attribute.ATTACK_SPEED,
                    new AttributeModifier(
                            UUID.randomUUID(),
                            "artifactedcore_weapon_speed",
                            attackSpeed,
                            AttributeModifier.Operation.ADD_NUMBER,
                            EquipmentSlot.HAND
                    )
            );
        }

        try {
            meta.removeAttributeModifier(Attribute.ENTITY_INTERACTION_RANGE);
        } catch (Exception ignored) {
        }

        Double attackRangeBonus = attackRangeBonusForWeapon(t);
        if (attackRangeBonus != null) {
            meta.addAttributeModifier(
                    Attribute.ENTITY_INTERACTION_RANGE,
                    new AttributeModifier(
                            UUID.randomUUID(),
                            "artifactedcore_weapon_range",
                            attackRangeBonus,
                            AttributeModifier.Operation.ADD_NUMBER,
                            EquipmentSlot.HAND
                    )
            );
        }

        try {
            meta.removeAttributeModifier(Attribute.WATER_MOVEMENT_EFFICIENCY);
        } catch (Exception ignored) {
        }

        Double waterMovementEfficiencyBonus = waterMovementEfficiencyBonusForWeapon(t);
        if (waterMovementEfficiencyBonus != null) {
            meta.addAttributeModifier(
                    Attribute.WATER_MOVEMENT_EFFICIENCY,
                    new AttributeModifier(
                            UUID.randomUUID(),
                            "artifactedcore_weapon_water_movement",
                            waterMovementEfficiencyBonus,
                            AttributeModifier.Operation.ADD_NUMBER,
                            EquipmentSlot.HAND
                    )
            );
        }

        it.setItemMeta(meta);
        return it;
    }

    public static Double weaponCritDamageCapForItem(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) return null;
        if (!MANUAL_DAMAGE_MELEE_MATS.contains(item.getType())) return null;
        ItemMeta meta = item.getItemMeta();
        if (meta == null || !meta.hasDisplayName() || meta.displayName() == null) return null;
        String plainName = PlainTextComponentSerializer.plainText().serialize(meta.displayName());
        Double nakedDamageHearts = MANUAL_WEAPON_NAKED_DAMAGE_HEARTS.get(plainName);
        if (nakedDamageHearts == null) return null;
        return nakedDamageHearts * 2.0d;
    }

    private Double vanillaAttackSpeedForWeapon(Material material) {
        return switch (material) {
            case WOODEN_SWORD, STONE_SWORD, IRON_SWORD, COPPER_SWORD, DIAMOND_SWORD -> -2.4d;
            case WOODEN_SPEAR, STONE_SPEAR, IRON_SPEAR, COPPER_SPEAR, DIAMOND_SPEAR -> -2.9d;
            case WOODEN_AXE, STONE_AXE -> -3.2d;
            case IRON_AXE -> -3.1d;
            case DIAMOND_AXE -> -3.0d;
            case TRIDENT -> -2.9d;
            case MACE -> -3.4d;
            default -> null;
        };
    }

    private Double attackRangeBonusForWeapon(WeaponItemTemplates.Template template) {
        return switch (template.plainName()) {
            case "Combat Spear" -> 1.0d;
            case "Long Sword", "Poseidon's Trident", "Wind Burst Spear" -> 0.5d;
            default -> null;
        };
    }

    private Double attackSpeedOverrideForWeapon(WeaponItemTemplates.Template template) {
        return switch (template.plainName()) {
            case "Conductive Sword" -> -2.4d;
            case "Wind Burst Spear" -> -3.7d;
            default -> null;
        };
    }

    private Double waterMovementEfficiencyBonusForWeapon(WeaponItemTemplates.Template template) {
        return switch (template.plainName()) {
            case "Poseidon's Trident" -> 1.0d;
            default -> null;
        };
    }

    private Double vanillaAttackSpeedForTool(Material material) {
        return switch (material) {
            case WOODEN_PICKAXE, STONE_PICKAXE, IRON_PICKAXE, DIAMOND_PICKAXE, GOLDEN_PICKAXE -> -2.8d;
            case WOODEN_SHOVEL, STONE_SHOVEL, IRON_SHOVEL, DIAMOND_SHOVEL, GOLDEN_SHOVEL -> -3.0d;
            default -> null;
        };
    }

    private ItemStack applyVanillaToolAttackSpeed(ItemStack item, Material material) {
        if (item == null || item.getType() == Material.AIR) return item;
        Double attackSpeed = vanillaAttackSpeedForTool(material);
        if (attackSpeed == null) return item;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;
        try {
            meta.removeAttributeModifier(Attribute.ATTACK_SPEED);
        } catch (Exception ignored) {
        }
        meta.addAttributeModifier(
                Attribute.ATTACK_SPEED,
                new AttributeModifier(
                        UUID.randomUUID(),
                        "artifactedcore_tool_speed",
                        attackSpeed,
                        AttributeModifier.Operation.ADD_NUMBER,
                        EquipmentSlot.HAND
                )
        );
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack bowTemplateItemEnchanted(Material mat, BowItemTemplates.Template t, Map<Enchantment, Integer> ench) {
        ItemStack it = bowTemplateItem(mat, t);
        var meta = it.getItemMeta();
        for (var e : ench.entrySet()) {
            meta.addEnchant(e.getKey(), e.getValue(), true);
        }
        ItemFactory.hideEnchantVisuals(meta);
        it.setItemMeta(meta);
        return it;
    }

    private ItemStack armorPieceItem(ArmorPiece piece, ArmorTier tier) {
        Material mat = armorMaterial(piece, tier);
        if (mat == Material.AIR) return new ItemStack(Material.AIR);
        ItemStack custom = customArmorPieceItem(piece, tier, mat);
        if (custom != null) return finalizeArmorPieceItem(piece, tier, custom);
        ArmorItemTemplates.Template t = armorTemplate(piece, tier);
        if (t == null) return finalizeArmorPieceItem(piece, tier, ItemFactory.unbreakableNamed(mat, Effects.OK + armorItemName(piece, tier)));
        return finalizeArmorPieceItem(piece, tier, ItemFactory.unbreakableNamedWithLore(mat, t.styledName(), t.styledLore()));
    }

    private ItemStack armorPieceItem(Player owner, ArmorPiece piece, ArmorTier tier) {
        return applySelectedArmorTrim(owner, armorPieceItem(piece, tier));
    }

    private ArmorItemTemplates.Template armorTemplate(ArmorPiece piece, ArmorTier tier) {
        return switch (piece) {
            case HELMET -> switch (tier) {
                case LEATHER -> ArmorItemTemplates.BASIC_HELMET;
                case CHAIN -> ArmorItemTemplates.NOVICE_HELMET;
                case IRON -> ArmorItemTemplates.WARRIOR_HELMET;
                case NONE, DIAMOND, GOLD, SWIFT_PANTS_I, SWIFT_PANTS_II, GOLD_BOOTS_SPEED_I, GOLD_BOOTS_SPEED_II, LEATHER_BOOTS_REINFORCED, TURTLE_HELMET, GREEN_HARNESS -> null;
            };
            case CHESTPLATE -> switch (tier) {
                case LEATHER -> ArmorItemTemplates.BASIC_CHESTPLATE;
                case CHAIN -> ArmorItemTemplates.NOVICE_CHESTPLATE;
                case IRON -> ArmorItemTemplates.WARRIOR_CHESTPLATE;
                case GOLD -> ArmorItemTemplates.ABSORPTION_CHESTPLATE;
                case NONE, DIAMOND, TURTLE_HELMET, GREEN_HARNESS, SWIFT_PANTS_I, SWIFT_PANTS_II, GOLD_BOOTS_SPEED_I, GOLD_BOOTS_SPEED_II, LEATHER_BOOTS_REINFORCED -> null;
            };
            case LEGGINGS -> switch (tier) {
                case LEATHER -> ArmorItemTemplates.BASIC_LEGGINGS;
                case CHAIN -> ArmorItemTemplates.NOVICE_LEGGINGS;
                case IRON -> ArmorItemTemplates.WARRIOR_LEGGINGS;
                case NONE, DIAMOND, GOLD, TURTLE_HELMET, GREEN_HARNESS, SWIFT_PANTS_I, SWIFT_PANTS_II, GOLD_BOOTS_SPEED_I, GOLD_BOOTS_SPEED_II, LEATHER_BOOTS_REINFORCED -> null;
            };
            case BOOTS -> switch (tier) {
                case LEATHER -> ArmorItemTemplates.BASIC_BOOTS;
                case CHAIN -> ArmorItemTemplates.NOVICE_BOOTS;
                case IRON -> ArmorItemTemplates.WARRIOR_BOOTS;
                case NONE, DIAMOND, GOLD, TURTLE_HELMET, GREEN_HARNESS, SWIFT_PANTS_I, SWIFT_PANTS_II, GOLD_BOOTS_SPEED_I, GOLD_BOOTS_SPEED_II, LEATHER_BOOTS_REINFORCED -> null;
            };
        };
    }

    private ItemStack customArmorPieceItem(ArmorPiece piece, ArmorTier tier, Material mat) {
        return switch (tier) {
            case TURTLE_HELMET -> ItemFactory.unbreakableNamedWithLore(mat, ArmorItemTemplates.TURTLE_HELMET.styledName(), ArmorItemTemplates.TURTLE_HELMET.styledLore());
            case GREEN_HARNESS -> customArmorItem(
                    mat,
                    ArmorItemTemplates.EXPADITIONIST_HELMET.styledName(),
                    ArmorItemTemplates.EXPADITIONIST_HELMET.styledLore(),
                    piece,
                    0x00821E,
                    Material.GREEN_HARNESS,
                    null,
                    null
            );
            case SWIFT_PANTS_I -> customArmorItem(
                    mat,
                    ArmorItemTemplates.SWIFT_PANTS.styledName(),
                    ArmorItemTemplates.SWIFT_PANTS.styledLore(),
                    piece,
                    0x006464,
                    null,
                    2,
                    null
            );
            case SWIFT_PANTS_II -> customArmorItem(
                    mat,
                    ArmorItemTemplates.NINJA_PANTS.styledName(),
                    ArmorItemTemplates.NINJA_PANTS.styledLore(),
                    piece,
                    0x006464,
                    null,
                    3,
                    null
            );
            case GOLD_BOOTS_SPEED_I -> customArmorItem(
                    mat,
                    ArmorItemTemplates.QUICK_BOOTS.styledName(),
                    ArmorItemTemplates.QUICK_BOOTS.styledLore(),
                    piece,
                    null,
                    null,
                    null,
                    0.10d
            );
            case GOLD_BOOTS_SPEED_II -> customArmorItem(
                    mat,
                    ArmorItemTemplates.RUNNER_BOOTS.styledName(),
                    ArmorItemTemplates.RUNNER_BOOTS.styledLore(),
                    piece,
                    null,
                    null,
                    null,
                    0.20d
            );
            case LEATHER_BOOTS_REINFORCED -> customArmorItem(
                    mat,
                    ArmorItemTemplates.FEATHER_BOOTS.styledName(),
                    ArmorItemTemplates.FEATHER_BOOTS.styledLore(),
                    piece,
                    0xFFE6E6,
                    null,
                    null,
                    null
            );
            default -> null;
        };
    }

    private ItemStack customArmorItem(
            Material mat,
            String displayName,
            List<String> lore,
            ArmorPiece piece,
            Integer leatherColorRgb,
            Material itemModelMaterial,
            Integer swiftSneakLevel,
            Double movementSpeedScalar
    ) {
        ItemStack it = ItemFactory.unbreakableNamedWithLore(mat, displayName, lore);
        ItemMeta meta = it.getItemMeta();
        if (meta == null) return it;

        if (leatherColorRgb != null && meta instanceof LeatherArmorMeta leatherMeta) {
            leatherMeta.setColor(Color.fromRGB(leatherColorRgb));
            addHideDyeFlag(leatherMeta);
            meta = leatherMeta;
        }

        if (itemModelMaterial != null) {
            try {
                meta.setItemModel(itemModelMaterial.getKey());
            } catch (NoSuchMethodError ignored) {
            }
        }

        if (swiftSneakLevel != null && swiftSneakLevel > 0) {
            meta.addEnchant(Enchantment.SWIFT_SNEAK, swiftSneakLevel, true);
            ItemFactory.hideEnchantVisuals(meta);
        }

        if (piece == ArmorPiece.HELMET && mat == Material.GREEN_HARNESS) {
            trySetHeadEquippable(meta);
        }

        if (movementSpeedScalar != null && movementSpeedScalar != 0d) {
            meta.addAttributeModifier(
                    Attribute.MOVEMENT_SPEED,
                    new AttributeModifier(
                            UUID.randomUUID(),
                            "artifactedcore_armor_speed",
                            movementSpeedScalar,
                            AttributeModifier.Operation.ADD_SCALAR,
                            armorEquipmentSlot(piece)
                    )
            );
        }

        it.setItemMeta(meta);
        return it;
    }

    private ItemStack finalizeArmorPieceItem(ArmorPiece piece, ArmorTier tier, ItemStack item) {
        if (item == null || item.getType() == Material.AIR) return item;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;

        if (meta instanceof LeatherArmorMeta leatherMeta) {
            addHideDyeFlag(leatherMeta);
            meta = leatherMeta;
        }

        var pdc = meta.getPersistentDataContainer();
        Double damageReductionPercent = armorDamageReductionPercent(tier);
        if (damageReductionPercent != null) {
            double gameplayArmorPoints = ArmorMath.gameplayArmorPointsForReductionPercent(damageReductionPercent);
            double targetArmorPoints = ArmorMath.visualArmorPointsForGameplay(gameplayArmorPoints);
            pdc.set(armorGameplayPointsKey, PersistentDataType.DOUBLE, gameplayArmorPoints);
            pdc.set(armorVisualPointsKey, PersistentDataType.DOUBLE, targetArmorPoints);
            boolean clearedArmorModifiers = true;
            try {
                meta.removeAttributeModifier(Attribute.ARMOR);
            } catch (Exception ignored) {
                clearedArmorModifiers = false;
            }

            double armorAmount = targetArmorPoints;
            if (!clearedArmorModifiers) {
                armorAmount = targetArmorPoints - baseArmorPointsForMaterial(item.getType());
            }
            if (armorAmount != 0d) {
                meta.addAttributeModifier(
                        Attribute.ARMOR,
                        new AttributeModifier(
                                UUID.randomUUID(),
                                "artifactedcore_armor_delta",
                                armorAmount,
                                AttributeModifier.Operation.ADD_NUMBER,
                                armorEquipmentSlot(piece)
                        )
                );
            }
        } else {
            pdc.remove(armorGameplayPointsKey);
            pdc.remove(armorVisualPointsKey);
        }

        item.setItemMeta(meta);
        return item;
    }

    private ItemStack applySelectedArmorTrim(Player owner, ItemStack item) {
        if (owner == null || item == null || item.getType() == Material.AIR) {
            return item;
        }

        ItemMeta meta = item.getItemMeta();
        if (!(meta instanceof ArmorMeta)) {
            return item;
        }

        customization.applySelectedTrim(owner, meta);
        item.setItemMeta(meta);
        return item;
    }

    private Double armorDamageReductionPercent(ArmorTier tier) {
        return switch (tier) {
            case LEATHER -> 2.5d;
            case CHAIN -> 5.0d;
            case IRON -> 7.5d;
            case TURTLE_HELMET, GREEN_HARNESS, GOLD, SWIFT_PANTS_I -> 6.5d;
            case SWIFT_PANTS_II -> 7.0d;
            case GOLD_BOOTS_SPEED_I -> 5.0d;
            case GOLD_BOOTS_SPEED_II, LEATHER_BOOTS_REINFORCED -> 5.5d;
            case NONE, DIAMOND -> null;
        };
    }

    private double baseArmorPointsForMaterial(Material material) {
        return switch (material) {
            case LEATHER_HELMET, LEATHER_BOOTS, GOLDEN_BOOTS, CHAINMAIL_BOOTS -> 1.0d;
            case LEATHER_LEGGINGS -> 2.0d;
            case LEATHER_CHESTPLATE, CHAINMAIL_HELMET, IRON_HELMET, TURTLE_HELMET, IRON_BOOTS, DIAMOND_BOOTS -> 2.0d;
            case CHAINMAIL_LEGGINGS -> 4.0d;
            case CHAINMAIL_CHESTPLATE, GOLDEN_CHESTPLATE -> 5.0d;
            case IRON_LEGGINGS -> 5.0d;
            case IRON_CHESTPLATE -> 6.0d;
            case DIAMOND_HELMET -> 3.0d;
            case DIAMOND_LEGGINGS -> 6.0d;
            case DIAMOND_CHESTPLATE -> 8.0d;
            default -> 0.0d;
        };
    }

    private EquipmentSlot armorEquipmentSlot(ArmorPiece piece) {
        return switch (piece) {
            case HELMET -> EquipmentSlot.HEAD;
            case CHESTPLATE -> EquipmentSlot.CHEST;
            case LEGGINGS -> EquipmentSlot.LEGS;
            case BOOTS -> EquipmentSlot.FEET;
        };
    }

    private void addHideDyeFlag(ItemMeta meta) {
        if (meta == null) return;
        addItemFlagIfPresent(meta, "HIDE_ADDITIONAL_TOOLTIP");
        addItemFlagIfPresent(meta, "HIDE_ARMOR_TRIM");
        addItemFlagIfPresent(meta, "HIDE_DYE");
        addItemFlagIfPresent(meta, "HIDE_DYED_COLOR");
    }

    private void addItemFlagIfPresent(ItemMeta meta, String flagName) {
        try {
            meta.addItemFlags(ItemFlag.valueOf(flagName));
        } catch (IllegalArgumentException ignored) {
        }
    }

    private void removeItemFlagIfPresent(ItemMeta meta, String flagName) {
        if (meta == null) return;
        try {
            meta.removeItemFlags(ItemFlag.valueOf(flagName));
        } catch (IllegalArgumentException ignored) {
        }
    }

    private void trySetHeadEquippable(ItemMeta meta) {
        if (meta == null) return;
        try {
            var getEquippable = meta.getClass().getMethod("getEquippable");
            Object equippable = getEquippable.invoke(meta);
            if (equippable == null) return;

            try {
                equippable.getClass().getMethod("setSlot", EquipmentSlot.class).invoke(equippable, EquipmentSlot.HEAD);
            } catch (NoSuchMethodException ignored) {
            }

            try {
                equippable.getClass().getMethod("setEquipOnInteract", boolean.class).invoke(equippable, true);
            } catch (NoSuchMethodException ignored) {
            }

            try {
                meta.getClass().getMethod("setEquippable", equippable.getClass()).invoke(meta, equippable);
            } catch (NoSuchMethodException ignored) {
            }
        } catch (ReflectiveOperationException ignored) {
        }
    }

    private String armorPieceLabel(ArmorPiece piece) {
        return switch (piece) {
            case HELMET -> "Helmet";
            case CHESTPLATE -> "Chestplate";
            case LEGGINGS -> "Leggings";
            case BOOTS -> "Boots";
        };
    }

    private void equipArmorPiece(Player p, ArmorPiece piece, ItemStack item) {
        removeArmorPieceItems(p, piece);
        var inv = p.getInventory();
        ItemStack tagged = markUpgradeItem(p, applySelectedArmorTrim(p, item));
        switch (piece) {
            case HELMET -> inv.setHelmet(tagged);
            case CHESTPLATE -> inv.setChestplate(tagged);
            case LEGGINGS -> inv.setLeggings(tagged);
            case BOOTS -> inv.setBoots(tagged);
        }
    }

    private ItemStack markUpgradeItem(Player p, ItemStack item) {
        if (item == null || item.getType() == Material.AIR) return item;
        ItemStack tagged = item.clone();
        ItemMeta meta = tagged.getItemMeta();
        if (meta == null) return tagged;

        String id = existingUpgradeItemId(meta);
        if (id == null || id.isBlank()) {
            id = upgradeItemIdFor(meta, tagged.getType());
        }
        applyUpgradeItemMetadata(meta, tagged.getType(), id, canSeePdc(p));

        tagged.setItemMeta(meta);
        return tagged;
    }

    public boolean canSeePdc(Player player) {
        return player != null && player.hasPermission(PDC_VIEW_PERMISSION);
    }

    public String previewUpgradeItemId(Material material, String plainDisplayName) {
        return upgradeItemIdFor(material, plainDisplayName);
    }

    public String upgradeItemId(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) return null;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return null;
        return existingUpgradeItemId(meta);
    }

    public void refreshUpgradeItemLore(Player p) {
        if (p == null) return;
        var inv = p.getInventory();
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack item = inv.getItem(i);
            if (!isUpgradeItem(item)) continue;
            inv.setItem(i, markUpgradeItem(p, item));
        }
    }

    public ItemStack armorPreviewItem(ArmorPiece piece, ArmorTier tier) {
        return armorPieceItem(piece, tier).clone();
    }

    public List<ItemStack> weaponCatalogItems(Player viewer) {
        List<ItemStack> items = new ArrayList<>();
        addCatalogItem(items, viewer, swordTemplateItem(Material.WOODEN_SWORD, WeaponItemTemplates.BASIC_SWORD));
        addCatalogItem(items, viewer, swordTemplateItem(Material.STONE_SWORD, WeaponItemTemplates.COBBLE_SWORD));
        addCatalogItem(items, viewer, swordTemplateItem(Material.IRON_SWORD, WeaponItemTemplates.LONG_SWORD));
        addCatalogItem(items, viewer, conductiveSwordItem(WeaponItemTemplates.CONDUCTIVE_SWORD));
        addCatalogItem(items, viewer, swordTemplateItem(Material.DIAMOND_SWORD, WeaponItemTemplates.STORM_BREAKER));
        addCatalogItem(items, viewer, combatSpearItem());
        addCatalogItem(items, viewer, tridentTemplateItem(WeaponItemTemplates.POSEIDONS_TRIDENT));
        addCatalogItem(items, viewer, tridentTemplateItem(WeaponItemTemplates.WIND_BURST_SPEAR));
        addCatalogItem(items, viewer, swordTemplateItem(Material.WOODEN_AXE, WeaponItemTemplates.BASIC_AXE));
        addCatalogItem(items, viewer, swordTemplateItem(Material.STONE_AXE, WeaponItemTemplates.COBBLE_AXE));
        addCatalogItem(items, viewer, swordTemplateItem(Material.STONE_AXE, WeaponItemTemplates.RAVANGER_AXE));
        addCatalogItem(items, viewer, vanillaMaceTemplateItem(WeaponItemTemplates.BONKING_DEVICE));
        addCatalogItem(items, viewer, swordTemplateItem(Material.IRON_AXE, WeaponItemTemplates.SOUL_BINDER));
        return items;
    }

    public List<ItemStack> rangedCatalogItems(Player viewer) {
        List<ItemStack> items = new ArrayList<>();
        addCatalogItem(items, viewer, bowTemplateItem(Material.CROSSBOW, BowItemTemplates.BASIC_CROSSBOW));
        addCatalogItem(items, viewer, bowTemplateItemEnchanted(Material.CROSSBOW, BowItemTemplates.FAST_CROSSBOW, Map.of(Enchantment.QUICK_CHARGE, 1)));
        addCatalogItem(items, viewer, bowTemplateItemEnchanted(Material.CROSSBOW, BowItemTemplates.RAPID_CROSSBOW, Map.of(Enchantment.QUICK_CHARGE, 2)));
        addCatalogItem(items, viewer, bowTemplateItem(Material.BOW, BowItemTemplates.BASIC_BOW));
        addCatalogItem(items, viewer, bowTemplateItem(Material.BOW, BowItemTemplates.LONG_BOW));
        addCatalogItem(items, viewer, bowTemplateItem(Material.BOW, BowItemTemplates.SNIPER_BOW));
        addCatalogItem(items, viewer, bowTemplateItemEnchanted(Material.BOW, BowItemTemplates.WIND_BURST_BOW, Map.of(Enchantment.PUNCH, 1)));
        addCatalogItem(items, viewer, bowTemplateItem(Material.CROSSBOW, BowItemTemplates.HEAVY_CROSSBOW));
        addCatalogItem(items, viewer, bowTemplateItemEnchanted(Material.CROSSBOW, BowItemTemplates.VOLLEY_CROSSBOW, Map.of(Enchantment.MULTISHOT, 1)));
        addCatalogItem(items, viewer, snowballCannonItem());
        addCatalogItem(items, viewer, pouchItem(Material.WHITE_BUNDLE, BowItemTemplates.STUN_POUCH));
        addCatalogItem(items, viewer, pouchItem(Material.GRAY_BUNDLE, BowItemTemplates.SPIKE_POUCH));
        addCatalogItem(items, viewer, pouchItem(Material.LIME_BUNDLE, BowItemTemplates.POISON_POUCH));
        return items;
    }

    public List<ItemStack> toolCatalogItems(Player viewer) {
        List<ItemStack> items = new ArrayList<>();
        addCatalogItem(items, viewer, applyVanillaToolAttackSpeed(
                ItemFactory.unbreakableNamedWithLore(Material.WOODEN_PICKAXE, ToolItemTemplates.BASIC_PICKAXE.styledName(), ToolItemTemplates.BASIC_PICKAXE.styledLore()),
                Material.WOODEN_PICKAXE
        ));
        addCatalogItem(items, viewer, applyVanillaToolAttackSpeed(
                ItemFactory.unbreakableNamedWithLore(Material.STONE_PICKAXE, ToolItemTemplates.COBBLE_PICKAXE.styledName(), ToolItemTemplates.COBBLE_PICKAXE.styledLore()),
                Material.STONE_PICKAXE
        ));
        addCatalogItem(items, viewer, applyVanillaToolAttackSpeed(
                ItemFactory.unbreakableNamedWithLore(Material.IRON_PICKAXE, ToolItemTemplates.HEAVY_PICKAXE.styledName(), ToolItemTemplates.HEAVY_PICKAXE.styledLore()),
                Material.IRON_PICKAXE
        ));
        addCatalogItem(items, viewer, applyVanillaToolAttackSpeed(
                ItemFactory.unbreakableNamedWithLore(Material.DIAMOND_PICKAXE, ToolItemTemplates.HEAVIEST_PICKAXE.styledName(), ToolItemTemplates.HEAVIEST_PICKAXE.styledLore()),
                Material.DIAMOND_PICKAXE
        ));
        addCatalogItem(items, viewer, applyVanillaToolAttackSpeed(
                ItemFactory.unbreakableNamedWithLore(Material.DIAMOND_PICKAXE, ToolItemTemplates.UNSTABLE_PICKAXE.styledName(), ToolItemTemplates.UNSTABLE_PICKAXE.styledLore()),
                Material.DIAMOND_PICKAXE
        ));
        addCatalogItem(items, viewer, applyVanillaToolAttackSpeed(
                ItemFactory.unbreakableNamedWithLore(Material.GOLDEN_PICKAXE, ToolItemTemplates.LIGHT_PICKAXE.styledName(), ToolItemTemplates.LIGHT_PICKAXE.styledLore()),
                Material.GOLDEN_PICKAXE
        ));
        addCatalogItem(items, viewer, multitoolForTier(ShovelTier.WOOD));
        addCatalogItem(items, viewer, multitoolForTier(ShovelTier.STONE));
        addCatalogItem(items, viewer, multitoolForTier(ShovelTier.IRON));
        addCatalogItem(items, viewer, multitoolForTier(ShovelTier.DIAMOND));
        addCatalogItem(items, viewer, dynamiteItem());
        return items;
    }

    public List<ItemStack> armorCatalogItems(Player viewer) {
        List<ItemStack> items = new ArrayList<>();
        addCatalogItem(items, viewer, armorPieceItem(viewer, ArmorPiece.HELMET, ArmorTier.LEATHER));
        addCatalogItem(items, viewer, armorPieceItem(viewer, ArmorPiece.HELMET, ArmorTier.CHAIN));
        addCatalogItem(items, viewer, armorPieceItem(viewer, ArmorPiece.HELMET, ArmorTier.IRON));
        addCatalogItem(items, viewer, armorPieceItem(viewer, ArmorPiece.HELMET, ArmorTier.TURTLE_HELMET));
        addCatalogItem(items, viewer, armorPieceItem(viewer, ArmorPiece.HELMET, ArmorTier.GREEN_HARNESS));
        addCatalogItem(items, viewer, armorPieceItem(viewer, ArmorPiece.CHESTPLATE, ArmorTier.LEATHER));
        addCatalogItem(items, viewer, armorPieceItem(viewer, ArmorPiece.CHESTPLATE, ArmorTier.CHAIN));
        addCatalogItem(items, viewer, armorPieceItem(viewer, ArmorPiece.CHESTPLATE, ArmorTier.IRON));
        addCatalogItem(items, viewer, armorPieceItem(viewer, ArmorPiece.CHESTPLATE, ArmorTier.GOLD));
        addCatalogItem(items, viewer, armorPieceItem(viewer, ArmorPiece.LEGGINGS, ArmorTier.LEATHER));
        addCatalogItem(items, viewer, armorPieceItem(viewer, ArmorPiece.LEGGINGS, ArmorTier.CHAIN));
        addCatalogItem(items, viewer, armorPieceItem(viewer, ArmorPiece.LEGGINGS, ArmorTier.IRON));
        addCatalogItem(items, viewer, armorPieceItem(viewer, ArmorPiece.LEGGINGS, ArmorTier.SWIFT_PANTS_I));
        addCatalogItem(items, viewer, armorPieceItem(viewer, ArmorPiece.LEGGINGS, ArmorTier.SWIFT_PANTS_II));
        addCatalogItem(items, viewer, armorPieceItem(viewer, ArmorPiece.BOOTS, ArmorTier.LEATHER));
        addCatalogItem(items, viewer, armorPieceItem(viewer, ArmorPiece.BOOTS, ArmorTier.CHAIN));
        addCatalogItem(items, viewer, armorPieceItem(viewer, ArmorPiece.BOOTS, ArmorTier.IRON));
        addCatalogItem(items, viewer, armorPieceItem(viewer, ArmorPiece.BOOTS, ArmorTier.GOLD_BOOTS_SPEED_I));
        addCatalogItem(items, viewer, armorPieceItem(viewer, ArmorPiece.BOOTS, ArmorTier.GOLD_BOOTS_SPEED_II));
        addCatalogItem(items, viewer, armorPieceItem(viewer, ArmorPiece.BOOTS, ArmorTier.LEATHER_BOOTS_REINFORCED));
        return items;
    }

    private void addCatalogItem(List<ItemStack> items, Player viewer, ItemStack item) {
        if (items == null || item == null || item.getType().isAir()) {
            return;
        }
        items.add(markUpgradeItem(viewer, item));
    }

    public void refreshArmorPieces(Player p) {
        if (p == null) return;
        PlayerState st = data.get(p.getUniqueId());
        refreshArmorPiece(p, ArmorPiece.HELMET, st.helmetTier);
        refreshArmorPiece(p, ArmorPiece.CHESTPLATE, st.chestTier);
        refreshArmorPiece(p, ArmorPiece.LEGGINGS, st.legsTier);
        refreshArmorPiece(p, ArmorPiece.BOOTS, st.bootsTier);
    }

    private void refreshArmorPiece(Player p, ArmorPiece piece, ArmorTier tier) {
        boolean equipped = equippedArmorPiece(p, piece) != null;
        removeArmorPieceItems(p, piece);
        if (tier == ArmorTier.NONE) {
            return;
        }

        ItemStack refreshed = markUpgradeItem(p, armorPieceItem(p, piece, tier));
        if (equipped) {
            switch (piece) {
                case HELMET -> p.getInventory().setHelmet(refreshed);
                case CHESTPLATE -> p.getInventory().setChestplate(refreshed);
                case LEGGINGS -> p.getInventory().setLeggings(refreshed);
                case BOOTS -> p.getInventory().setBoots(refreshed);
            }
            return;
        }

        p.getInventory().addItem(refreshed);
    }

    private ItemStack equippedArmorPiece(Player p, ArmorPiece piece) {
        return switch (piece) {
            case HELMET -> p.getInventory().getHelmet();
            case CHESTPLATE -> p.getInventory().getChestplate();
            case LEGGINGS -> p.getInventory().getLeggings();
            case BOOTS -> p.getInventory().getBoots();
        };
    }

    private String upgradeItemIdFor(ItemMeta meta, Material material) {
        String display = meta.hasDisplayName()
                ? PlainTextComponentSerializer.plainText().serialize(meta.displayName())
                : material.name();
        return upgradeItemIdFor(material, display);
    }

    private String upgradeItemIdFor(Material material, String display) {
        String normalized = display.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "_")
                .replaceAll("^_+|_+$", "");
        if (normalized.isBlank()) normalized = material.name().toLowerCase(Locale.ROOT);
        return "upgrade:" + material.name().toLowerCase(Locale.ROOT) + ":" + normalized;
    }

    private String existingUpgradeItemId(ItemMeta meta) {
        if (meta == null) return null;
        return meta.getPersistentDataContainer().get(upgradeItemIdKey, PersistentDataType.STRING);
    }

    private void applyUpgradeItemMetadata(ItemMeta meta, Material material, String id, boolean showOperatorLore) {
        if (meta == null || id == null || id.isBlank()) return;
        var pdc = meta.getPersistentDataContainer();
        pdc.set(upgradeItemKey, PersistentDataType.BYTE, (byte) 1);
        pdc.set(upgradeItemIdKey, PersistentDataType.STRING, id);
        ItemFactory.hideTrimAndDyeInfo(meta);
        applyHeldMovementSpeedModifier(meta, id);
        applyOperatorPdcLore(meta, id, showOperatorLore && shouldShowOperatorPdcLore(material));
    }

    private void applyOperatorPdcLore(ItemMeta meta, String id, boolean include) {
        if (meta == null) return;
        List<Component> lore = meta.lore() == null ? new ArrayList<>() : new ArrayList<>(meta.lore());
        lore.removeIf(this::isDevPdcLoreLine);
        if (include) {
            removeItemFlagIfPresent(meta, "HIDE_ADDITIONAL_TOOLTIP");
            lore.add(TextStyles.component("&8PDC: &c" + id));
            Double bowDamage = meta.getPersistentDataContainer().get(bowDamageLoreKey, PersistentDataType.DOUBLE);
            if (bowDamage != null) {
                lore.add(TextStyles.component("&8PDC: &cbow_damage_lore=" + formatPdcNumber(bowDamage)));
            }
        }
        meta.lore(lore.isEmpty() ? null : lore);
    }

    private boolean shouldShowOperatorPdcLore(Material material) {
        return material != null && OPERATOR_PDC_LORE_MATS.contains(material);
    }

    private boolean isDevPdcLoreLine(Component line) {
        if (line == null) return false;
        String plain = PlainTextComponentSerializer.plainText().serialize(line);
        return plain.startsWith("PDC: ");
    }

    private String formatPdcNumber(double value) {
        if (Math.rint(value) == value) {
            return Long.toString((long) value);
        }
        return Double.toString(value);
    }

    private void applyHeldMovementSpeedModifier(ItemMeta meta, String upgradeId) {
        if (meta == null) return;
        double amount = switch (upgradeId) {
            case "upgrade:crossbow:heavy_crossbow", "upgrade:crossbow:volley_crossbow" -> -0.25d;
            case "upgrade:iron_pickaxe:heavy_pickaxe" -> -0.15d;
            case "upgrade:diamond_pickaxe:heaviest_pickaxe" -> -0.25d;
            case "upgrade:diamond_pickaxe:unstable_pickaxe" -> -0.20d;
            case "upgrade:golden_pickaxe:light_pickaxe" -> 0.20d;
            default -> 0d;
        };
        if (amount == 0d) return;
        try {
            meta.removeAttributeModifier(Attribute.MOVEMENT_SPEED);
        } catch (Exception ignored) {
            return;
        }
        meta.addAttributeModifier(
                Attribute.MOVEMENT_SPEED,
                new AttributeModifier(
                        UUID.randomUUID(),
                        "artifactedcore_move_speed",
                        amount,
                        AttributeModifier.Operation.ADD_SCALAR,
                        EquipmentSlot.HAND
                )
        );
    }

    private void removeArmorPieceItems(Player p, ArmorPiece piece) {
        Set<Material> mats = switch (piece) {
            case HELMET -> EnumSet.of(Material.LEATHER_HELMET, Material.CHAINMAIL_HELMET, Material.IRON_HELMET, Material.DIAMOND_HELMET, Material.TURTLE_HELMET, Material.GREEN_HARNESS);
            case CHESTPLATE -> EnumSet.of(Material.LEATHER_CHESTPLATE, Material.CHAINMAIL_CHESTPLATE, Material.IRON_CHESTPLATE, Material.DIAMOND_CHESTPLATE, Material.GOLDEN_CHESTPLATE);
            case LEGGINGS -> EnumSet.of(Material.LEATHER_LEGGINGS, Material.CHAINMAIL_LEGGINGS, Material.IRON_LEGGINGS, Material.DIAMOND_LEGGINGS);
            case BOOTS -> EnumSet.of(Material.LEATHER_BOOTS, Material.CHAINMAIL_BOOTS, Material.IRON_BOOTS, Material.DIAMOND_BOOTS, Material.GOLDEN_BOOTS);
        };

        removeTierItems(p, mats);
        var inv = p.getInventory();
        switch (piece) {
            case HELMET -> {
                ItemStack equipped = inv.getHelmet();
                if (equipped != null && isUpgradeItem(equipped) && mats.contains(equipped.getType())) inv.setHelmet(null);
            }
            case CHESTPLATE -> {
                ItemStack equipped = inv.getChestplate();
                if (equipped != null && isUpgradeItem(equipped) && mats.contains(equipped.getType())) inv.setChestplate(null);
            }
            case LEGGINGS -> {
                ItemStack equipped = inv.getLeggings();
                if (equipped != null && isUpgradeItem(equipped) && mats.contains(equipped.getType())) inv.setLeggings(null);
            }
            case BOOTS -> {
                ItemStack equipped = inv.getBoots();
                if (equipped != null && isUpgradeItem(equipped) && mats.contains(equipped.getType())) inv.setBoots(null);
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

    private ItemStack weaponAxeItemForState(PlayerState st) {
        if (st.axeTier == AxeTier.STONE && st.maceUnlocked) {
            return vanillaMaceTemplateItem(WeaponItemTemplates.BONKING_DEVICE);
        }
        var t = (st.axeTier == AxeTier.STONE && st.upgradedStoneAxeUnlocked)
                ? WeaponItemTemplates.RAVANGER_AXE
                : WeaponItemTemplates.axeForTier(st.axeTier);
        return swordTemplateItem(axeMaterial(st.axeTier), t);
    }

    private ItemStack toolAxeItemForState(PlayerState st) {
        if (st.toolAxeTier == AxeTier.STONE && st.toolMaceUnlocked) {
            return vanillaMaceTemplateItem(WeaponItemTemplates.BONKING_DEVICE);
        }
        var t = (st.toolAxeTier == AxeTier.STONE && st.toolUpgradedStoneAxeUnlocked)
                ? WeaponItemTemplates.RAVANGER_AXE
                : WeaponItemTemplates.axeForTier(st.toolAxeTier);
        return swordTemplateItem(axeMaterial(st.toolAxeTier), t);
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

    private ItemStack pickItemForState(PlayerState st) {
        if (st.pickTier == PickTier.GOLD) {
            var t = ToolItemTemplates.LIGHT_PICKAXE;
            return applyVanillaToolAttackSpeed(
                    ItemFactory.unbreakableNamedWithLore(Material.GOLDEN_PICKAXE, t.styledName(), t.styledLore()),
                    Material.GOLDEN_PICKAXE
            );
        }
        if (st.pickTier == PickTier.DIAMOND && st.upgradedDiamondPickUnlocked) {
            var t = ToolItemTemplates.UNSTABLE_PICKAXE;
            return applyVanillaToolAttackSpeed(
                    ItemFactory.unbreakableNamedWithLore(Material.DIAMOND_PICKAXE, t.styledName(), t.styledLore()),
                    Material.DIAMOND_PICKAXE
            );
        }
        if (st.pickTier == PickTier.DIAMOND) {
            var t = ToolItemTemplates.HEAVIEST_PICKAXE;
            return applyVanillaToolAttackSpeed(
                    ItemFactory.unbreakableNamedWithLore(Material.DIAMOND_PICKAXE, t.styledName(), t.styledLore()),
                    Material.DIAMOND_PICKAXE
            );
        }
        ToolItemTemplates.Template t = switch (st.pickTier) {
            case WOOD -> ToolItemTemplates.BASIC_PICKAXE;
            case STONE -> ToolItemTemplates.COBBLE_PICKAXE;
            case IRON -> ToolItemTemplates.HEAVY_PICKAXE;
            case NONE, DIAMOND, GOLD -> null;
        };
        if (t != null) {
            Material mat = pickMaterial(st.pickTier);
            return applyVanillaToolAttackSpeed(
                    ItemFactory.unbreakableNamedWithLore(mat, t.styledName(), t.styledLore()),
                    mat
            );
        }
        Material pickMat = pickMaterial(st.pickTier);
        return applyVanillaToolAttackSpeed(
                ItemFactory.unbreakableNamed(pickMat, Effects.OK + pickName(st.pickTier)),
                pickMat
        );
    }

    private String shovelName(ShovelTier tier) {
        return switch (tier) {
            case WOOD -> "Wood Multitool";
            case STONE -> "Stone Multitool";
            case IRON -> "Iron Multitool";
            case DIAMOND -> "Diamond Multitool";
            case GOLD -> "Light Pickaxe";
            case NONE -> "Multitool";
        };
    }

    private ItemStack multitoolForTier(ShovelTier tier) {
        if (tier == ShovelTier.NONE) return new ItemStack(Material.AIR);
        Material mat = tier == ShovelTier.GOLD ? Material.GOLDEN_PICKAXE : shovelMaterial(tier);
        ToolItemTemplates.Template t = switch (tier) {
            case WOOD -> ToolItemTemplates.MULTI_TOOL;
            case STONE -> ToolItemTemplates.STONE_MULTITOOL;
            case IRON -> ToolItemTemplates.ENHANCED_MULTI_TOOL;
            case DIAMOND -> ToolItemTemplates.GREAT_MULTI_TOOL;
            case GOLD -> ToolItemTemplates.LIGHT_PICKAXE;
            case NONE -> null;
        };
        if (t == null) return new ItemStack(Material.AIR);
        return applyVanillaToolAttackSpeed(
                ItemFactory.unbreakableNamedWithLore(mat, t.styledName(), t.styledLore()),
                mat
        );
    }

    private boolean isToolMultitoolGoldPick(ItemStack it) {
        if (it == null || it.getType() != Material.GOLDEN_PICKAXE) return false;
        var meta = it.getItemMeta();
        if (meta == null || !meta.hasDisplayName()) return false;
        String name = meta.getDisplayName();
        return name.contains("Gold Pickaxe") || name.contains("Golden Multitool") || name.contains("Light Pickaxe");
    }

    private ItemStack quickCrossbowForTier(QuickCrossbowTier tier) {
        Map<Enchantment, Integer> ench = new HashMap<>();
        switch (tier) {
            case QC1 -> { return bowTemplateItem(Material.CROSSBOW, BowItemTemplates.BASIC_CROSSBOW); }
            case QC2 -> {
                ench.put(Enchantment.QUICK_CHARGE, 1);
                return bowTemplateItemEnchanted(Material.CROSSBOW, BowItemTemplates.FAST_CROSSBOW, ench);
            }
            case QC3 -> {
                ench.put(Enchantment.QUICK_CHARGE, 2);
                return bowTemplateItemEnchanted(Material.CROSSBOW, BowItemTemplates.RAPID_CROSSBOW, ench);
            }
            default -> throw new IllegalArgumentException("No quick crossbow for tier: " + tier);
        }
    }

    private ItemStack bowForTier(BowPunchTier tier) {
        if (tier == BowPunchTier.BOW) {
            return bowTemplateItem(Material.BOW, BowItemTemplates.BASIC_BOW);
        }
        if (tier == BowPunchTier.PUNCH1) {
            return bowTemplateItem(Material.BOW, BowItemTemplates.LONG_BOW);
        }
        if (tier == BowPunchTier.PUNCH2) {
            return bowTemplateItem(Material.BOW, BowItemTemplates.SNIPER_BOW);
        }
        Map<Enchantment, Integer> ench = new HashMap<>();
        ench.put(Enchantment.PUNCH, 1);
        return bowTemplateItemEnchanted(Material.BOW, BowItemTemplates.WIND_BURST_BOW, ench);
    }

    private ItemStack powerCrossbowForTier(PowerCrossbowTier tier) {
        if (tier == PowerCrossbowTier.POWER) {
            return bowTemplateItem(Material.CROSSBOW, BowItemTemplates.HEAVY_CROSSBOW);
        }
        Map<Enchantment, Integer> ench = new HashMap<>();
        ench.put(Enchantment.MULTISHOT, 1);
        return bowTemplateItemEnchanted(Material.CROSSBOW, BowItemTemplates.VOLLEY_CROSSBOW, ench);
    }

    public void resetWeapons(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        st.swordTier = SwordTier.WOOD;
        st.axeTier = AxeTier.NONE;
        st.spearTier = SpearTier.NONE;
        st.tridentChoice = TridentChoice.NONE;
        st.upgradedStoneAxeUnlocked = false;
        st.maceUnlocked = false;
        reloadOwnedItems(p);
    }

    public void resetBows(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        st.baseCrossbowUnlocked = false;
        st.quickCrossbowTier = QuickCrossbowTier.NONE;
        st.bowPunchTier = BowPunchTier.NONE;
        st.powerCrossbowTier = PowerCrossbowTier.NONE;
        st.rangedSpecialTier = RangedSpecialTier.NONE;
        reloadOwnedItems(p);
    }

    public void resetTools(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        st.pickTier = PickTier.NONE;
        st.shovelTier = ShovelTier.NONE;
        st.upgradedDiamondPickUnlocked = false;
        st.dynamiteUnlocked = false;
        st.toolAxeBranchActive = false;
        st.toolAxeTier = AxeTier.NONE;
        st.toolUpgradedStoneAxeUnlocked = false;
        st.toolMaceUnlocked = false;
        reloadOwnedItems(p);
    }

    public void resetArmorPiece(Player p, ArmorPiece piece) {
        PlayerState st = data.get(p.getUniqueId());
        setArmorTier(st, piece, ArmorTier.NONE);
        reloadOwnedItems(p);
    }

    public void resetArmor(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        st.helmetTier = ArmorTier.NONE;
        st.chestTier = ArmorTier.NONE;
        st.legsTier = ArmorTier.NONE;
        st.bootsTier = ArmorTier.NONE;
        reloadOwnedItems(p);
    }
}
