package org.tekkabyte.artifactedCore.gui;

import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.plugin.Plugin;
import org.tekkabyte.artifactedCore.core.CoreService;
import org.tekkabyte.artifactedCore.core.PickupService;
import org.tekkabyte.artifactedCore.data.DataService;
import org.tekkabyte.artifactedCore.economy.EconomyService;
import org.tekkabyte.artifactedCore.effects.Effects;
import org.tekkabyte.artifactedCore.flag.FlagItemService;
import org.tekkabyte.artifactedCore.upgrades.*;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class GuiManager {
    private final Plugin plugin;
    private final DataService data;
    private final EconomyService economy;
    private final FlagItemService flags;
    private final Effects effects;
    private final CoreService cores;
    private final PickupService pickup;

    private final UpgradeService upgrades;

    private final CoreGui coreGui;
    private final TreeBackedGui weaponGui;
    private final TreeBackedGui bowGui;
    private final TreeBackedGui toolGui;
    private final ArmorGui armorGui;
    private final UpgradesHubGui upgradesHubGui;
    private final ShopGui shopGui;

    private final Map<UUID, GuiSession> sessions = new HashMap<>();
    private final Map<UUID, PendingReset> pendingResets = new ConcurrentHashMap<>();

    public GuiManager(Plugin plugin,
                      DataService data,
                      EconomyService economy,
                      FlagItemService flags,
                      Effects effects,
                      CoreService cores,
                      PickupService pickup) {
        this.plugin = plugin;
        this.data = data;
        this.economy = economy;
        this.flags = flags;
        this.effects = effects;
        this.cores = cores;
        this.pickup = pickup;

        this.upgrades = new UpgradeService(data, economy, effects);

        this.coreGui = new CoreGui(this, data, effects);

        WeaponTree weaponTree = new WeaponTree(upgrades);
        BowTree bowTree = new BowTree(upgrades);
        ToolTree toolTree = new ToolTree(upgrades);

        this.weaponGui = new TreeBackedGui(this, data, effects, weaponTree, Effects.MAIN + "Weapon Upgrades", 54, 4, 10, 16, 22, 28, 34, 40);
        this.bowGui = new TreeBackedGui(this, data, effects, bowTree, Effects.MAIN + "Bow Upgrades", 54, 4, 10, 13, 16, 22, 28, 31, 34, 40);
        this.toolGui = new TreeBackedGui(this, data, effects, toolTree, Effects.MAIN + "Tool Upgrades", 54, 4, 10, 13, 16, 22, 28, 31, 34, 40);
        this.armorGui = new ArmorGui(this, data, upgrades);
        this.upgradesHubGui = new UpgradesHubGui(this);
        this.shopGui = new ShopGui(this);
    }

    public UpgradeService upgrades() { return upgrades; }
    public DataService data() { return data; }
    public EconomyService economy() { return economy; }
    public Effects effects() { return effects; }
    public FlagItemService flags() { return flags; }
    public CoreService cores() { return cores; }
    public PickupService pickup() { return pickup; }

    public boolean isPluginGui(Inventory top) {
        return top != null && top.getHolder() instanceof GuiHolder;
    }

    private void playNavSound(Player p) {
        p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.55f, 1.08f);
    }

    public void openCore(Player p, Block coreBlock) {
        UUID owner = cores.getOwner(coreBlock);
        if (owner == null || !owner.equals(p.getUniqueId())) return;

        Location loc = coreBlock.getLocation();
        GuiHolder holder = new GuiHolder(GuiType.CORE, loc);

        Inventory inv = coreGui.build(holder, p, loc);
        holder.attach(inv);

        sessions.put(p.getUniqueId(), new GuiSession(GuiType.CORE, loc, inv));
        playNavSound(p);
        p.openInventory(inv);
    }

    public void openWeapons(Player p) { openTree(p, GuiType.WEAPONS); }
    public void openBows(Player p)    { openTree(p, GuiType.BOWS); }
    public void openTools(Player p)   { openTree(p, GuiType.TOOLS); }
    public void openArmor(Player p)   { openTree(p, GuiType.ARMOR); }
    public void openUpgradesHub(Player p) { openSimple(p, GuiType.UPGRADES_HUB); }

    private void openTree(Player p, GuiType type) {
        GuiHolder holder = new GuiHolder(type, null);

        Inventory inv = switch (type) {
            case WEAPONS -> weaponGui.build(holder, p);
            case BOWS -> bowGui.build(holder, p);
            case TOOLS -> toolGui.build(holder, p);
            case ARMOR -> armorGui.buildHub(holder, p);
            default -> throw new IllegalArgumentException("Not a tree type: " + type);
        };
        holder.attach(inv);

        sessions.put(p.getUniqueId(), new GuiSession(type, null, inv));
        playNavSound(p);
        p.openInventory(inv);
    }

    private void openSimple(Player p, GuiType type) {
        GuiHolder holder = new GuiHolder(type, null);
        Inventory inv = switch (type) {
            case UPGRADES_HUB -> upgradesHubGui.build(holder, p);
            default -> throw new IllegalArgumentException("Not a simple type: " + type);
        };
        holder.attach(inv);

        sessions.put(p.getUniqueId(), new GuiSession(type, null, inv));
        playNavSound(p);
        p.openInventory(inv);
    }

    public void openShop(Player p) {
        GuiHolder holder = new GuiHolder(GuiType.SHOP, null);

        Inventory inv = shopGui.build(holder, p);
        holder.attach(inv);

        sessions.put(p.getUniqueId(), new GuiSession(GuiType.SHOP, null, inv));
        playNavSound(p);
        p.openInventory(inv);
    }

    public void backToCoreOrClose(Player p) {
        var st = data.get(p.getUniqueId());
        if (st.coreLocation != null) {
            openCore(p, st.coreLocation.getBlock());
        } else {
            p.closeInventory();
        }
    }

    public void handleClick(Player p, InventoryClickEvent e) {
        Inventory top = e.getView().getTopInventory();
        if (!(top.getHolder() instanceof GuiHolder holder)) return;

        e.setCancelled(true);
        if (GuiUtil.isFillerPane(e.getCurrentItem())) return;

        switch (holder.type) {
            case CORE -> coreGui.onClick(p, e, holder.coreLoc);
            case WEAPONS -> weaponGui.onClick(p, e);
            case BOWS -> bowGui.onClick(p, e);
            case TOOLS -> toolGui.onClick(p, e);
            case ARMOR -> armorGui.onClick(p, e);
            case UPGRADES_HUB -> upgradesHubGui.onClick(p, e);
            case SHOP -> shopGui.onClick(p, e);
        }
    }

    public void onClose(Player p, Inventory closedTop) {
        if (closedTop == null) return;
        if (!(closedTop.getHolder() instanceof GuiHolder)) return;

        sessions.remove(p.getUniqueId());
    }

    public void requestTreeReset(Player p, GuiType type) {
        ResetScope scope = switch (type) {
            case WEAPONS -> ResetScope.WEAPONS;
            case BOWS -> ResetScope.BOWS;
            case TOOLS -> ResetScope.TOOLS;
            default -> null;
        };
        if (scope == null) return;
        pendingResets.put(p.getUniqueId(), new PendingReset(scope, null));
        p.sendMessage(effects.mm(Effects.ERR + "Type 'confirm' in chat to reset your " + scope.label + " tree. Type 'cancel' to abort."));
    }

    public void requestArmorPieceReset(Player p, UpgradeService.ArmorPiece piece) {
        if (piece == null) return;
        pendingResets.put(p.getUniqueId(), new PendingReset(ResetScope.ARMOR_PIECE, piece));
        p.sendMessage(effects.mm(Effects.ERR + "Type 'confirm' in chat to reset your " + pieceLabel(piece) + " armor tree. Type 'cancel' to abort."));
    }

    public boolean consumeResetChat(Player p, String message) {
        PendingReset pending = pendingResets.get(p.getUniqueId());
        if (pending == null) return false;

        String normalized = message == null ? "" : message.trim().toLowerCase();
        if (!normalized.equals("confirm") && !normalized.equals("cancel")) {
            p.sendMessage(effects.mm(Effects.MAIN + "Type " + Effects.OK + "confirm" + Effects.MAIN + " to reset, or " + Effects.ERR + "cancel" + Effects.MAIN + "."));
            return true;
        }

        pendingResets.remove(p.getUniqueId());
        if (normalized.equals("cancel")) {
            p.sendMessage(effects.mm(Effects.MAIN + "Reset cancelled."));
            return true;
        }

        switch (pending.scope) {
            case WEAPONS -> {
                upgrades.resetWeapons(p);
                p.sendMessage(effects.mm(Effects.OK + "Weapon tree reset."));
                openWeapons(p);
            }
            case BOWS -> {
                upgrades.resetBows(p);
                p.sendMessage(effects.mm(Effects.OK + "Bow tree reset."));
                openBows(p);
            }
            case TOOLS -> {
                upgrades.resetTools(p);
                p.sendMessage(effects.mm(Effects.OK + "Tool tree reset."));
                openTools(p);
            }
            case ARMOR_PIECE -> {
                upgrades.resetArmorPiece(p, pending.piece);
                p.sendMessage(effects.mm(Effects.OK + pieceLabel(pending.piece) + " armor tree reset."));
                openArmor(p);
            }
        }
        return true;
    }

    public boolean hasPendingReset(UUID uuid) {
        return pendingResets.containsKey(uuid);
    }

    private String pieceLabel(UpgradeService.ArmorPiece piece) {
        return switch (piece) {
            case HELMET -> "Helmet";
            case CHESTPLATE -> "Chestplate";
            case LEGGINGS -> "Leggings";
            case BOOTS -> "Boots";
        };
    }

    private enum ResetScope {
        WEAPONS("weapon"),
        BOWS("bow"),
        TOOLS("tool"),
        ARMOR_PIECE("armor");

        private final String label;

        ResetScope(String label) {
            this.label = label;
        }
    }

    private record PendingReset(ResetScope scope, UpgradeService.ArmorPiece piece) {}

    public enum GuiType { CORE, UPGRADES_HUB, WEAPONS, BOWS, TOOLS, ARMOR, SHOP }

    public static final class GuiSession {
        public final GuiType type;
        public final Location coreLoc;
        public final Inventory inventory;
        public GuiSession(GuiType type, Location coreLoc, Inventory inventory) {
            this.type = type;
            this.coreLoc = coreLoc;
            this.inventory = inventory;
        }
    }

    public static final class GuiHolder implements InventoryHolder {
        public final GuiType type;
        public final Location coreLoc;
        private Inventory inv;

        public GuiHolder(GuiType type, Location coreLoc) {
            this.type = type;
            this.coreLoc = coreLoc;
        }

        public void attach(Inventory inv) {
            this.inv = inv;
        }

        @Override
        public Inventory getInventory() {
            return inv;
        }
    }
}
