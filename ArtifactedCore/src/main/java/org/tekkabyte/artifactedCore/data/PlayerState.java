package org.tekkabyte.artifactedCore.data;

import org.bukkit.Location;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class PlayerState {
    public final UUID uuid;

    public long balance = 0L;
    public int coreLevel = 1;

    public Location coreLocation = null;
    public String coreSupportWorld = null;
    public int coreSupportX = 0;
    public int coreSupportY = 0;
    public int coreSupportZ = 0;
    public String coreSupportBlockData = null;
    public String bannerColor = "CYAN";


    public final Map<UUID, Long> raidCooldownUntil = new HashMap<>();



    public SwordTier swordTier = SwordTier.WOOD;
    public AxeTier axeTier = AxeTier.NONE;
    public TridentChoice tridentChoice = TridentChoice.NONE;
    public boolean upgradedStoneAxeUnlocked = false;
    public boolean maceUnlocked = false;


    public boolean baseCrossbowUnlocked = false;
    public QuickCrossbowTier quickCrossbowTier = QuickCrossbowTier.NONE;
    public BowPunchTier bowPunchTier = BowPunchTier.NONE;
    public PowerCrossbowTier powerCrossbowTier = PowerCrossbowTier.NONE;


    public PickTier pickTier = PickTier.NONE;
    public ShovelTier shovelTier = ShovelTier.NONE;


    public ArmorTier helmetTier = ArmorTier.NONE;
    public ArmorTier chestTier = ArmorTier.NONE;
    public ArmorTier legsTier = ArmorTier.NONE;
    public ArmorTier bootsTier = ArmorTier.NONE;

    public PlayerState(UUID uuid) {
        this.uuid = uuid;
    }

    public enum SwordTier { WOOD, STONE, IRON, COPPER, DIAMOND }
    public enum AxeTier { NONE, WOOD, STONE, IRON }
    public enum TridentChoice { NONE, A, B }

    public enum QuickCrossbowTier { NONE, QC1, QC2, QC3 }
    public enum BowPunchTier { NONE, BOW, PUNCH1, PUNCH2 }
    public enum PowerCrossbowTier { NONE, POWER, MULTISHOT }

    public enum PickTier { NONE, WOOD, STONE, IRON, DIAMOND, GOLD }
    public enum ShovelTier { NONE, WOOD, STONE, IRON, DIAMOND, GOLD }

    public enum ArmorTier { NONE, LEATHER, CHAIN, IRON, DIAMOND }
}
