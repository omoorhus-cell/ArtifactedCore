package org.tekkabyte.artifactedCore.gui;

import io.papermc.paper.dialog.Dialog;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.sign.Side;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import io.papermc.paper.event.packet.UncheckedSignChangeEvent;
import io.papermc.paper.math.BlockPosition;
import io.papermc.paper.math.Position;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import org.tekkabyte.artifactedCore.ArtifactedCore;
import org.tekkabyte.artifactedCore.core.CoreAuraService;
import org.tekkabyte.artifactedCore.core.CoreService;
import org.tekkabyte.artifactedCore.core.PickupService;
import org.tekkabyte.artifactedCore.core.PrestigeService;
import org.tekkabyte.artifactedCore.customize.PlayerCustomizationService;
import org.tekkabyte.artifactedCore.data.DataService;
import org.tekkabyte.artifactedCore.data.PlayerState;
import org.tekkabyte.artifactedCore.economy.EconomyService;
import org.tekkabyte.artifactedCore.effects.Effects;
import org.tekkabyte.artifactedCore.flag.FlagItemService;
import org.tekkabyte.artifactedCore.integration.TeamsIntegration;
import org.tekkabyte.artifactedCore.upgrades.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.stream.Collectors;

public final class GuiManager {
    public static final String CORE_AURA_GUI_PERMISSION = PlayerCustomizationService.FLAG_CUSTOMIZER_PERMISSION + ".aura.open";
    public static final String DEATH_EFFECTS_GUI_PERMISSION = PlayerCustomizationService.PLAYER_CUSTOMIZER_PERMISSION + ".death.open";
    public static final String ARMOR_TRIM_GUI_PERMISSION = PlayerCustomizationService.PLAYER_CUSTOMIZER_PERMISSION + ".trim.open";

    private final Plugin plugin;
    private final DataService data;
    private final EconomyService economy;
    private final FlagItemService flags;
    private final Effects effects;
    private final CoreService cores;
    private final PickupService pickup;
    private final PlayerCustomizationService customization;

    private final UpgradeService upgrades;

    private final CoreGui coreGui;
    private final TreeBackedGui weaponGui;
    private final TreeBackedGui bowGui;
    private final TreeBackedGui toolGui;
    private final ToolTree toolTree;
    private final ArmorGui armorGui;
    private final UpgradesHubGui upgradesHubGui;
    private final ShopGui shopGui;
    private final ItemsCatalogGui itemsCatalogGui;
    private final PrestigeShopGui prestigeShopGui;
    private final EnderChestGui enderChestGui;
    private final TeamsIntegration teams;
    private final TeamsGui teamsGui;
    private final FlagCustomizerGui flagCustomizerGui;
    private final BannerCustomizerGui bannerCustomizerGui;
    private final CoreEffectsGui coreEffectsGui;
    private final PlayerCustomizerGui playerCustomizerGui;
    private final KillEffectsGui killEffectsGui;
    private final DeathEffectsGui deathEffectsGui;
    private final ArmorTrimGui armorTrimGui;

    private final Map<UUID, GuiSession> sessions = new HashMap<>();
    private final Map<UUID, PendingTextInput> pendingTextInputs = new ConcurrentHashMap<>();
    private final Map<UUID, SignInputSession> signInputSessions = new ConcurrentHashMap<>();

    public GuiManager(Plugin plugin,
                      DataService data,
                      EconomyService economy,
                      FlagItemService flags,
                      Effects effects,
                      CoreService cores,
                      PickupService pickup,
                      PlayerCustomizationService customization) {
        this.plugin = plugin;
        this.data = data;
        this.economy = economy;
        this.flags = flags;
        this.effects = effects;
        this.cores = cores;
        this.pickup = pickup;
        this.customization = customization;

        this.upgrades = new UpgradeService(data, economy, effects, customization);
        this.teams = new TeamsIntegration(plugin);

        this.coreGui = new CoreGui(this, data, effects);

        WeaponTree weaponTree = new WeaponTree(upgrades);
        BowTree bowTree = new BowTree(upgrades);
        ToolTree toolTree = new ToolTree(upgrades);
        this.toolTree = toolTree;

        this.weaponGui = new TreeBackedGui(this, data, effects, weaponTree, Effects.MAIN + "&#3B82F6&lWEAPON UPGRADES", 27, 10, 13, 16);
        this.bowGui = new TreeBackedGui(this, data, effects, bowTree, Effects.MAIN + "&#3B82F6&lBOW UPGRADES", 27, 10, 13, 16);
        this.toolGui = new TreeBackedGui(this, data, effects, toolTree, Effects.MAIN + "&#3B82F6&lTOOL UPGRADES", 27, 10, 13, 16);
        this.armorGui = new ArmorGui(this, data, upgrades);
        this.upgradesHubGui = new UpgradesHubGui(this);
        this.shopGui = new ShopGui(this);
        this.itemsCatalogGui = new ItemsCatalogGui(this, this.shopGui);
        this.prestigeShopGui = new PrestigeShopGui(this);
        this.enderChestGui = new EnderChestGui(this);
        this.teamsGui = new TeamsGui(this);
        this.flagCustomizerGui = new FlagCustomizerGui(this);
        this.bannerCustomizerGui = new BannerCustomizerGui(this);
        this.coreEffectsGui = new CoreEffectsGui(this);
        this.playerCustomizerGui = new PlayerCustomizerGui(this);
        this.killEffectsGui = new KillEffectsGui(this);
        this.deathEffectsGui = new DeathEffectsGui(this);
        this.armorTrimGui = new ArmorTrimGui(this);
    }

    public UpgradeService upgrades() { return upgrades; }
    public DataService data() { return data; }
    public EconomyService economy() { return economy; }
    public Effects effects() { return effects; }
    public FlagItemService flags() { return flags; }
    public CoreService cores() { return cores; }
    public PickupService pickup() { return pickup; }
    public TeamsIntegration teams() { return teams; }
    public PlayerCustomizationService customization() { return customization; }
    public CoreAuraService aura() {
        return plugin instanceof ArtifactedCore artifactedCore ? artifactedCore.getCoreAuraService() : null;
    }

    public boolean canOpenFlagCustomization(Player player) {
        return player != null && player.hasPermission(PlayerCustomizationService.FLAG_CUSTOMIZER_PERMISSION);
    }

    public boolean canOpenPlayerCustomization(Player player) {
        return player != null && player.hasPermission(PlayerCustomizationService.PLAYER_CUSTOMIZER_PERMISSION);
    }

    public boolean canOpenCoreEffectsCustomization(Player player) {
        return canOpenFlagCustomization(player) && player.hasPermission(CORE_AURA_GUI_PERMISSION);
    }

    public boolean canOpenDeathEffectsCustomization(Player player) {
        return canOpenPlayerCustomization(player) && player.hasPermission(DEATH_EFFECTS_GUI_PERMISSION);
    }

    public boolean canOpenArmorTrimCustomization(Player player) {
        return canOpenPlayerCustomization(player) && player.hasPermission(ARMOR_TRIM_GUI_PERMISSION);
    }

    public boolean isPluginGui(Inventory top) {
        return top != null && top.getHolder() instanceof GuiHolder;
    }

    public boolean isEnderChestGui(Inventory top) {
        return top != null
                && top.getHolder() instanceof GuiHolder holder
                && holder.type == GuiType.ENDER_CHEST;
    }

    public boolean shouldLockPlayerInventory(Inventory top) {
        return isPluginGui(top) && !isEnderChestGui(top);
    }

    public boolean isExpectedSession(Player player, Inventory top) {
        if (player == null || top == null) return false;
        GuiSession session = sessions.get(player.getUniqueId());
        if (session == null) return false;
        if (session.inventory != top || session.type == null) return false;
        if (!(top.getHolder() instanceof GuiHolder holder)) return false;
        if (holder.type != session.type) return false;
        if (session.type == GuiType.CORE) {
            return session.coreLoc != null && holder.coreLoc != null
                    && session.coreLoc.getWorld() != null
                    && holder.coreLoc.getWorld() != null
                    && session.coreLoc.getWorld().equals(holder.coreLoc.getWorld())
                    && session.coreLoc.getBlockX() == holder.coreLoc.getBlockX()
                    && session.coreLoc.getBlockY() == holder.coreLoc.getBlockY()
                    && session.coreLoc.getBlockZ() == holder.coreLoc.getBlockZ();
        }
        return true;
    }

    private void playNavSound(Player p) {
        p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.55f, 1.08f);
    }

    public void openCore(Player p, Block coreBlock) {
        if (plugin instanceof ArtifactedCore artifactedCore
                && artifactedCore.getRespawnService().isGhost(p.getUniqueId())) {
            effects.error(p, "You cannot open your core while in ghost mode.");
            return;
        }

        UUID owner = cores.getOwner(coreBlock);
        if (owner == null || !owner.equals(p.getUniqueId())) return;

        Location loc = coreBlock.getLocation();
        if (!canOpenCoreGuiFromDistance(p, loc)) {
            effects.error(p, "You must be within 6 blocks of your core to open this GUI.");
            return;
        }
        GuiHolder holder = new GuiHolder(GuiType.CORE, loc);

        Inventory inv = coreGui.build(holder, p, loc);
        holder.attach(inv);

        sessions.put(p.getUniqueId(), new GuiSession(GuiType.CORE, loc, inv));
        playNavSound(p);
        p.openInventory(inv);
    }

    private boolean canOpenCoreGuiFromDistance(Player p, Location coreLoc) {
        if (p == null || coreLoc == null || coreLoc.getWorld() == null) return false;
        if (p.getWorld() != coreLoc.getWorld()) return false;
        Location center = coreLoc.clone().add(0.5, 0.5, 0.5);
        return p.getLocation().distanceSquared(center) <= (6.0 * 6.0);
    }

    public void openWeapons(Player p) { openTree(p, GuiType.WEAPONS); }
    public void openBows(Player p)    { openTree(p, GuiType.BOWS); }
    public void openTools(Player p)   {
        if (toolTree.shouldOpenWeaponsGui(data.get(p.getUniqueId()))) {
            openWeapons(p);
            return;
        }
        openTree(p, GuiType.TOOLS);
    }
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
        openShop(p, false);
    }

    public void openShop(Player p, boolean standalone) {
        GuiHolder holder = new GuiHolder(GuiType.SHOP, null, standalone);

        Inventory inv = shopGui.build(holder, p);
        holder.attach(inv);

        sessions.put(p.getUniqueId(), new GuiSession(GuiType.SHOP, null, inv));
        playNavSound(p);
        p.openInventory(inv);
    }

    public void openPrestigeShop(Player p) {
        GuiHolder holder = new GuiHolder(GuiType.PRESTIGE_SHOP, null);

        Inventory inv = prestigeShopGui.build(holder, p);
        holder.attach(inv);

        sessions.put(p.getUniqueId(), new GuiSession(GuiType.PRESTIGE_SHOP, null, inv));
        playNavSound(p);
        p.openInventory(inv);
    }

    public void openTeams(Player p) {
        GuiHolder holder = new GuiHolder(GuiType.TEAMS, null);

        Inventory inv = teamsGui.build(holder, p);
        holder.attach(inv);

        sessions.put(p.getUniqueId(), new GuiSession(GuiType.TEAMS, null, inv));
        playNavSound(p);
        p.openInventory(inv);
    }

    public void openItemsCatalog(Player p) {
        GuiHolder holder = new GuiHolder(GuiType.ITEMS, null, true);

        Inventory inv = itemsCatalogGui.build(holder, p);
        holder.attach(inv);

        sessions.put(p.getUniqueId(), new GuiSession(GuiType.ITEMS, null, inv));
        playNavSound(p);
        p.openInventory(inv);
    }

    public void openEnderChest(Player p) {
        openEnderChest(p, false);
    }

    public void openEnderChest(Player p, boolean standalone) {
        GuiHolder holder = new GuiHolder(GuiType.ENDER_CHEST, null, standalone);

        Inventory inv = enderChestGui.build(holder, p);
        holder.attach(inv);

        sessions.put(p.getUniqueId(), new GuiSession(GuiType.ENDER_CHEST, null, inv));
        playNavSound(p);
        p.openInventory(inv);
    }

    public void openFlagCustomizer(Player p) {
        if (!canOpenFlagCustomization(p)) {
            effects.error(p, "No permission.");
            return;
        }
        GuiHolder holder = new GuiHolder(GuiType.FLAG_CUSTOMIZER, null);

        Inventory inv = flagCustomizerGui.build(holder, p);
        holder.attach(inv);

        sessions.put(p.getUniqueId(), new GuiSession(GuiType.FLAG_CUSTOMIZER, null, inv));
        playNavSound(p);
        p.openInventory(inv);
    }

    public void openBannerCustomizer(Player p) {
        if (!canOpenFlagCustomization(p)) {
            effects.error(p, "No permission.");
            return;
        }
        GuiHolder holder = new GuiHolder(GuiType.BANNER_CUSTOMIZER, null);

        Inventory inv = bannerCustomizerGui.build(holder, p);
        holder.attach(inv);

        sessions.put(p.getUniqueId(), new GuiSession(GuiType.BANNER_CUSTOMIZER, null, inv));
        playNavSound(p);
        p.openInventory(inv);
    }

    public void openCoreEffectsCustomizer(Player p) {
        if (!canOpenCoreEffectsCustomization(p)) {
            effects.error(p, "No permission.");
            return;
        }
        GuiHolder holder = new GuiHolder(GuiType.CORE_EFFECTS_CUSTOMIZER, null);

        Inventory inv = coreEffectsGui.build(holder, p);
        holder.attach(inv);

        sessions.put(p.getUniqueId(), new GuiSession(GuiType.CORE_EFFECTS_CUSTOMIZER, null, inv));
        playNavSound(p);
        p.openInventory(inv);
    }

    public void openPlayerCustomizer(Player p) {
        if (!canOpenPlayerCustomization(p)) {
            effects.error(p, "No permission.");
            return;
        }
        GuiHolder holder = new GuiHolder(GuiType.PLAYER_CUSTOMIZER, null);

        Inventory inv = playerCustomizerGui.build(holder, p);
        holder.attach(inv);

        sessions.put(p.getUniqueId(), new GuiSession(GuiType.PLAYER_CUSTOMIZER, null, inv));
        playNavSound(p);
        p.openInventory(inv);
    }

    public void openKillEffectsCustomizer(Player p) {
        if (!canOpenPlayerCustomization(p)) {
            effects.error(p, "No permission.");
            return;
        }
        GuiHolder holder = new GuiHolder(GuiType.KILL_EFFECTS_CUSTOMIZER, null);

        Inventory inv = killEffectsGui.build(holder, p);
        holder.attach(inv);

        sessions.put(p.getUniqueId(), new GuiSession(GuiType.KILL_EFFECTS_CUSTOMIZER, null, inv));
        playNavSound(p);
        p.openInventory(inv);
    }

    public void openDeathEffectsCustomizer(Player p) {
        if (!canOpenDeathEffectsCustomization(p)) {
            effects.error(p, "No permission.");
            return;
        }
        GuiHolder holder = new GuiHolder(GuiType.DEATH_EFFECTS_CUSTOMIZER, null);

        Inventory inv = deathEffectsGui.build(holder, p);
        holder.attach(inv);

        sessions.put(p.getUniqueId(), new GuiSession(GuiType.DEATH_EFFECTS_CUSTOMIZER, null, inv));
        playNavSound(p);
        p.openInventory(inv);
    }

    public void openArmorTrimCustomizer(Player p) {
        if (!canOpenArmorTrimCustomization(p)) {
            effects.error(p, "No permission.");
            return;
        }
        GuiHolder holder = new GuiHolder(GuiType.ARMOR_TRIM_CUSTOMIZER, null);

        Inventory inv = armorTrimGui.build(holder, p);
        holder.attach(inv);

        sessions.put(p.getUniqueId(), new GuiSession(GuiType.ARMOR_TRIM_CUSTOMIZER, null, inv));
        playNavSound(p);
        p.openInventory(inv);
    }

    public void reopenSessionInventory(Player p, GuiHolder holder, Inventory inv) {
        if (p == null || holder == null || inv == null) return;
        holder.attach(inv);
        sessions.put(p.getUniqueId(), new GuiSession(holder.type, holder.coreLoc, inv));
        p.openInventory(inv);
    }

    public void openTeamsInput(Player p, TeamsInputMode mode) {
        if (p == null || mode == null) return;
        cleanupSignSession(p.getUniqueId(), false);
        pendingTextInputs.put(p.getUniqueId(), new PendingTextInput(mode));
        p.closeInventory();
        effects.info(p, mode.promptDetail);
        p.sendMessage(effects.warnMessage("Type your input in chat, or " + Effects.ERR + "cancel" + Effects.WARN + " to stop."));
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
        if (!isExpectedSession(p, top)) {
            e.setCancelled(true);
            p.closeInventory();
            if (hasCursorItem(p)) {
                p.setItemOnCursor(null);
            }
            return;
        }

        if (holder.type == GuiType.ENDER_CHEST) {
            enderChestGui.onClick(p, e);
            return;
        }

        e.setCancelled(true);
        int raw = e.getRawSlot();
        if (raw < 0 || raw >= top.getSize()) return;
        if (GuiUtil.isFillerPane(e.getCurrentItem())) return;

        switch (holder.type) {
            case CORE -> coreGui.onClick(p, e, holder.coreLoc);
            case WEAPONS -> weaponGui.onClick(p, e);
            case BOWS -> bowGui.onClick(p, e);
            case TOOLS -> toolGui.onClick(p, e);
            case ARMOR -> armorGui.onClick(p, e);
            case UPGRADES_HUB -> upgradesHubGui.onClick(p, e);
            case SHOP -> shopGui.onClick(p, e);
            case ITEMS -> itemsCatalogGui.onClick(p, e);
            case PRESTIGE_SHOP -> prestigeShopGui.onClick(p, e);
            case ENDER_CHEST -> enderChestGui.onClick(p, e);
            case TEAMS -> teamsGui.onClick(p, e);
            case FLAG_CUSTOMIZER -> flagCustomizerGui.onClick(p, e);
            case BANNER_CUSTOMIZER -> bannerCustomizerGui.onClick(p, e);
            case CORE_EFFECTS_CUSTOMIZER -> coreEffectsGui.onClick(p, e);
            case PLAYER_CUSTOMIZER -> playerCustomizerGui.onClick(p, e);
            case KILL_EFFECTS_CUSTOMIZER -> killEffectsGui.onClick(p, e);
            case DEATH_EFFECTS_CUSTOMIZER -> deathEffectsGui.onClick(p, e);
            case ARMOR_TRIM_CUSTOMIZER -> armorTrimGui.onClick(p, e);
        }
    }

    public boolean shouldCancelDrag(Inventory top, InventoryDragContext context) {
        if (!(top != null && top.getHolder() instanceof GuiHolder holder)) return false;
        if (holder.type == GuiType.ENDER_CHEST) {
            return enderChestGui.shouldCancelDrag(context);
        }
        return true;
    }

    public void onClose(Player p, Inventory closedTop) {
        if (closedTop == null) return;
        if (closedTop.getHolder() instanceof GuiHolder) {
            if (((GuiHolder) closedTop.getHolder()).type == GuiType.ENDER_CHEST) {
                enderChestGui.syncToPlayerChest(p, closedTop);
            }

            GuiSession session = sessions.get(p.getUniqueId());
            if (session == null || session.inventory != closedTop) {
                return;
            }

            if (((GuiHolder) closedTop.getHolder()).type != GuiType.ENDER_CHEST && hasCursorItem(p)) {
                p.setItemOnCursor(null);
            }
            clearPlayerGuiState(p.getUniqueId());
        }
    }

    public void shutdown() {
        for (UUID playerId : List.copyOf(signInputSessions.keySet())) {
            cleanupSignSession(playerId, true);
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            Inventory top = player.getOpenInventory().getTopInventory();
            if (!isPluginGui(top)) {
                continue;
            }

            if (isEnderChestGui(top)) {
                enderChestGui.syncToPlayerChest(player, top);
            } else if (hasCursorItem(player)) {
                player.setItemOnCursor(null);
            }

            player.closeInventory();
            clearInventory(top);
            player.updateInventory();
        }

        sessions.clear();
        pendingTextInputs.clear();
    }

    public void onSignInput(UncheckedSignChangeEvent event) {
        if (event == null) return;
        Player player = event.getPlayer();
        if (player == null) return;

        SignInputSession session = signInputSessions.get(player.getUniqueId());
        if (session == null) return;
        if (!sameBlock(event.getEditedBlockPosition(), session.location)) return;

        String input = extractSignInput(event);
        if (input.isBlank()) {
            return;
        }

        event.setCancelled(true);
        cleanupSignSession(player.getUniqueId(), true);

        boolean ok = switch (session.mode) {
            case CREATE_TEAM -> teams.createTeam(player, input);
            case INVITE_PLAYER -> teams.invitePlayer(player, input);
            case KICK_PLAYER -> teams.kickPlayer(player, input);
            case VIEW_TEAM_INFO -> teams.showTeamInfo(player, input);
        };

        if (!ok) {
            effects.error(player, "Could not process that teams action.");
        }

        long reopenDelay = session.mode == TeamsInputMode.CREATE_TEAM ? 20L : 2L;
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline()) {
                openTeams(player);
            }
        }, reopenDelay);
    }

    private String extractSignInput(UncheckedSignChangeEvent event) {
        return event.lines().stream()
                .map(component -> component == null ? "" : net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(component))
                .map(GuiManager::cleanInput)
                .filter(line -> !line.isBlank())
                .collect(Collectors.joining(" "));
    }

    private Location virtualSignLocation(Player player) {
        Location base = player.getLocation().getBlock().getLocation();
        int minY = player.getWorld().getMinHeight();
        return new Location(player.getWorld(), base.getBlockX(), minY, base.getBlockZ());
    }

    private boolean sameBlock(BlockPosition position, Location location) {
        return position != null
                && location != null
                && position.blockX() == location.getBlockX()
                && position.blockY() == location.getBlockY()
                && position.blockZ() == location.getBlockZ();
    }

    private void cleanupSignSession(UUID playerId, boolean cancelTimeout) {
        SignInputSession session = signInputSessions.remove(playerId);
        if (session == null) return;
        if (cancelTimeout && session.timeoutTask != null) {
            session.timeoutTask.cancel();
        }
        Player player = plugin.getServer().getPlayer(playerId);
        if (player != null && player.isOnline()) {
            Block block = session.location.getBlock();
            player.sendBlockChange(session.location, block.getBlockData());
        }
    }

    private boolean hasCursorItem(Player player) {
        ItemStack cursor = player.getItemOnCursor();
        return cursor != null && cursor.getType() != Material.AIR;
    }

    private void clearInventory(Inventory inventory) {
        if (inventory == null) return;
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            inventory.setItem(slot, null);
        }
    }

    private void clearPlayerGuiState(UUID playerId) {
        sessions.remove(playerId);
        weaponGui.clear(playerId);
        bowGui.clear(playerId);
        toolGui.clear(playerId);
        armorGui.clear(playerId);
        itemsCatalogGui.clear(playerId);
    }

    public void requestTreeReset(Player p, GuiType type) {
        ResetScope scope = switch (type) {
            case WEAPONS -> ResetScope.WEAPONS;
            case BOWS -> ResetScope.BOWS;
            case TOOLS -> ResetScope.TOOLS;
            default -> null;
        };
        if (scope == null) return;
        p.closeInventory();
        showResetDialog(
                p,
                "Reset " + scope.label + " tree?",
                "This will refund and clear your " + scope.label + " upgrade tree.",
                ignored -> resetTree(p, scope),
                ignored -> reopenResetSource(p, scope)
        );
    }

    public void requestArmorPieceReset(Player p, UpgradeService.ArmorPiece piece) {
        if (piece == null) return;
        p.closeInventory();
        showResetDialog(
                p,
                "Reset " + pieceLabel(piece) + " armor tree?",
                "This will refund and clear your " + pieceLabel(piece) + " armor upgrades.",
                ignored -> {
                    upgrades.resetArmorPiece(p, piece);
                    effects.success(p, pieceLabel(piece) + " armor tree reset.");
                    openArmor(p);
                },
                ignored -> openArmor(p)
        );
    }

    public void requestArmorResetAll(Player p) {
        p.closeInventory();
        showResetDialog(
                p,
                "Reset all armor trees?",
                "This will refund and clear every armor upgrade tree.",
                ignored -> {
                    upgrades.resetArmor(p);
                    effects.success(p, "All armor trees reset.");
                    openArmor(p);
                },
                ignored -> openArmor(p)
        );
    }

    public void requestPrestigeShopReset(Player p) {
        PlayerState st = data.get(p.getUniqueId());
        int refund = PrestigeService.prestigeShopRefundPoints(st);
        if (refund <= 0) {
            effects.info(p, "You have no prestige shop upgrades to reset.");
            return;
        }

        p.closeInventory();
        showResetDialog(
                p,
                "Reset prestige shop?",
                "This will refund " + refund + " prestige point(s) and clear all prestige shop upgrades.",
                ignored -> {
                    int refunded = PrestigeService.resetPrestigeShop(st);
                    effects.success(p, "Prestige shop reset. Refunded " + refunded + " prestige point(s).");
                    openPrestigeShop(p);
                },
                ignored -> openPrestigeShop(p)
        );
    }

    private void resetTree(Player p, ResetScope scope) {
        switch (scope) {
            case WEAPONS -> {
                upgrades.resetWeapons(p);
                effects.success(p, "Weapon tree reset.");
                openWeapons(p);
            }
            case BOWS -> {
                upgrades.resetBows(p);
                effects.success(p, "Bow tree reset.");
                openBows(p);
            }
            case TOOLS -> {
                upgrades.resetTools(p);
                effects.success(p, "Tool tree reset.");
                openTools(p);
            }
            case ARMOR_PIECE, ARMOR_ALL -> openArmor(p);
        }
    }

    private void showResetDialog(Player player, String title, String message, Consumer<Player> onConfirm, Consumer<Player> onCancel) {
        ActionButton confirmButton = ActionButton.builder(effects.mm(Effects.OK + "Confirm"))
                .width(120)
                .action(DialogAction.customClick(
                        (view, audience) -> {
                            if (audience instanceof Player target) {
                                onConfirm.accept(target);
                            }
                        },
                        ClickCallback.Options.builder().uses(1).build()
                ))
                .build();
        ActionButton cancelButton = ActionButton.builder(effects.mm(Effects.ERR + "Cancel"))
                .width(120)
                .action(DialogAction.customClick(
                        (view, audience) -> {
                            if (audience instanceof Player target) {
                                effects.info(target, "Reset cancelled.");
                                onCancel.accept(target);
                            }
                        },
                        ClickCallback.Options.builder().uses(1).build()
                ))
                .build();

        Dialog dialog = Dialog.create(factory -> factory.empty()
                .base(DialogBase.builder(effects.mm(Effects.WARN + title))
                        .canCloseWithEscape(true)
                        .afterAction(DialogBase.DialogAfterAction.CLOSE)
                        .body(List.of(DialogBody.plainMessage(effects.mm(Effects.INFO + message), 260)))
                        .build())
                .type(DialogType.confirmation(confirmButton, cancelButton)));
        player.showDialog(dialog);
    }

    private void reopenResetSource(Player p, ResetScope scope) {
        switch (scope) {
            case WEAPONS -> openWeapons(p);
            case BOWS -> openBows(p);
            case TOOLS -> openTools(p);
            case ARMOR_ALL -> openArmor(p);
            case ARMOR_PIECE -> openArmor(p);
        }
    }

    public boolean hasPendingTextInput(UUID uuid) {
        return pendingTextInputs.containsKey(uuid);
    }

    public boolean consumePendingTextInput(Player player, String message) {
        PendingTextInput pending = pendingTextInputs.get(player.getUniqueId());
        if (pending == null) return false;

        String input = cleanInput(message);
        String normalized = input.toLowerCase();
        if (normalized.equals("abort")) normalized = "cancel";

        if (normalized.equals("cancel")) {
            pendingTextInputs.remove(player.getUniqueId());
            effects.info(player, "Input cancelled.");
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (player.isOnline()) openTeams(player);
            });
            return true;
        }

        if (input.isBlank()) {
            player.sendMessage(effects.warnMessage("Enter a value, or type " + Effects.ERR + "cancel" + Effects.WARN + "."));
            return true;
        }

        pendingTextInputs.remove(player.getUniqueId());
        boolean ok = switch (pending.mode) {
            case CREATE_TEAM -> teams.createTeam(player, input);
            case INVITE_PLAYER -> teams.invitePlayer(player, input);
            case KICK_PLAYER -> teams.kickPlayer(player, input);
            case VIEW_TEAM_INFO -> teams.showTeamInfo(player, input);
        };

        if (!ok) {
            effects.error(player, "Could not process that teams action.");
        }

        long reopenDelay = pending.mode == TeamsInputMode.CREATE_TEAM ? 20L : 2L;
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline()) openTeams(player);
        }, reopenDelay);
        return true;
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
        ARMOR_ALL("armor"),
        ARMOR_PIECE("armor");

        private final String label;

        ResetScope(String label) {
            this.label = label;
        }
    }

    public enum GuiType { CORE, ENDER_CHEST, UPGRADES_HUB, WEAPONS, BOWS, TOOLS, ARMOR, SHOP, ITEMS, PRESTIGE_SHOP, TEAMS, FLAG_CUSTOMIZER, BANNER_CUSTOMIZER, CORE_EFFECTS_CUSTOMIZER, PLAYER_CUSTOMIZER, KILL_EFFECTS_CUSTOMIZER, DEATH_EFFECTS_CUSTOMIZER, ARMOR_TRIM_CUSTOMIZER }

    public enum TeamsInputMode {
        CREATE_TEAM("Team Setup", Material.NAME_TAG, "Type the name for your new team.", "Creating team"),
        INVITE_PLAYER("Invite Player", Material.PLAYER_HEAD, "Type the player name to invite.", "Inviting"),
        KICK_PLAYER("Kick Player", Material.BARRIER, "Type the player name to kick.", "Kicking"),
        VIEW_TEAM_INFO("Team Lookup", Material.BOOK, "Type a team name or tag to inspect.", "Looking up");

        private final String title;
        private final Material icon;
        private final String promptDetail;
        private final String summaryPrefix;

        TeamsInputMode(String title, Material icon, String promptDetail, String summaryPrefix) {
            this.title = title;
            this.icon = icon;
            this.promptDetail = promptDetail;
            this.summaryPrefix = summaryPrefix;
        }
    }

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

    public record InventoryDragContext(
            Iterable<Integer> rawSlots,
            org.bukkit.inventory.ItemStack oldCursor,
            java.util.Map<Integer, org.bukkit.inventory.ItemStack> newItems
    ) implements EnderChestGui.InventoryDragEventLike {}

    public static final class GuiHolder implements InventoryHolder {
        public final GuiType type;
        public final Location coreLoc;
        public final boolean standalone;
        private Inventory inv;

        public GuiHolder(GuiType type, Location coreLoc) {
            this(type, coreLoc, false);
        }

        public GuiHolder(GuiType type, Location coreLoc, boolean standalone) {
            this.type = type;
            this.coreLoc = coreLoc;
            this.standalone = standalone;
        }

        public void attach(Inventory inv) {
            this.inv = inv;
        }

        @Override
        public Inventory getInventory() {
            return inv;
        }
    }

    private static final class SignInputSession {
        private final TeamsInputMode mode;
        private final Location location;
        private final BukkitTask timeoutTask;

        private SignInputSession(TeamsInputMode mode, Location location, BukkitTask timeoutTask) {
            this.mode = mode;
            this.location = location;
            this.timeoutTask = timeoutTask;
        }
    }

    private record PendingTextInput(TeamsInputMode mode) {}

    private static String cleanInput(String raw) {
        return raw == null ? "" : raw.trim();
    }
}
