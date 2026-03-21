package org.tekkabyte.artifactedCore;

import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.entity.Player;
import org.tekkabyte.artifactedCore.commands.CoreCommands;
import org.tekkabyte.artifactedCore.commands.CoreGuiCommand;
import org.tekkabyte.artifactedCore.core.*;
import org.tekkabyte.artifactedCore.customize.PlayerCustomizationService;
import org.tekkabyte.artifactedCore.data.DataService;
import org.tekkabyte.artifactedCore.economy.EconomyService;
import org.tekkabyte.artifactedCore.effects.Effects;
import org.tekkabyte.artifactedCore.flag.FlagItemService;
import org.tekkabyte.artifactedCore.gui.GuiManager;
import org.tekkabyte.artifactedCore.listeners.*;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class ArtifactedCore extends JavaPlugin {
    private static final String PICKUP_CORES_ON_RELOAD_PATH = "cores.pickup-cores-on-reload";
    private static final String GLOBAL_INCOME_MULTIPLIER_PATH = "global-multipliers.income";
    private static final String GLOBAL_INCOME_MULTIPLIER_UNTIL_PATH = "global-multipliers.income-until-epoch-ms";

    private DataService data;
    private EconomyService economy;
    private FlagItemService flags;
    private CoreService cores;
    private RaidService raids;
    private FlagBreakLogService flagBreakLog;
    private PlayerCustomizationService customization;

    private PickupService pickup;
    private PlacedBlockService placedBlocks;
    private RespawnService respawn;
    private IncomeTicker income;
    private PlayerVitalsService vitals;
    private MultitoolMiningSpeedService multitoolMining;
    private CoreAuraService aura;
    private DevModeService devMode;
    private DevModeActionbarService devModeActionbar;
    private GlobalMultiplierService globalMultipliers;
    private boolean pickupCoresOnReload = true;

    private GuiManager gui;
    private Effects effects;

    @Override
    public void onEnable() {
        this.effects = new Effects(this);
        saveDefaultConfig();
        if (!getConfig().isSet(PICKUP_CORES_ON_RELOAD_PATH)) {
            getConfig().set(PICKUP_CORES_ON_RELOAD_PATH, true);
            saveConfig();
        }
        if (!getConfig().isSet(GLOBAL_INCOME_MULTIPLIER_PATH)) {
            getConfig().set(GLOBAL_INCOME_MULTIPLIER_PATH, 1.0d);
            saveConfig();
        }
        if (!getConfig().isSet(GLOBAL_INCOME_MULTIPLIER_UNTIL_PATH)) {
            getConfig().set(GLOBAL_INCOME_MULTIPLIER_UNTIL_PATH, 0L);
            saveConfig();
        }
        this.pickupCoresOnReload = getConfig().getBoolean(PICKUP_CORES_ON_RELOAD_PATH, true);
        PrestigeService.setBalanceConfig(BalanceConfig.defaults());

        this.data = new DataService(this);
        this.data.loadAll();

        this.economy = new EconomyService(data);
        this.devMode = new DevModeService(loadDevModePlayers());
        this.globalMultipliers = new GlobalMultiplierService(
                this,
                getConfig().getDouble(GLOBAL_INCOME_MULTIPLIER_PATH, 1.0d),
                getConfig().getLong(GLOBAL_INCOME_MULTIPLIER_UNTIL_PATH, 0L)
        );
        this.globalMultipliers.setPersistCallback(this::persistGlobalMultiplierSettings);

        this.customization = new PlayerCustomizationService(data, effects);
        this.flags = new FlagItemService(this, data, effects, devMode);
        this.cores = new CoreService(this, data, flags, effects);
        this.flagBreakLog = new FlagBreakLogService(this);
        this.raids = new RaidService(this, data, economy, flags, effects, cores, flagBreakLog);
        this.pickup = new PickupService(this, data, flags, effects, cores);
        this.placedBlocks = new PlacedBlockService(this);
        try {
            this.placedBlocks.loadState(placedBlocksStateFile());
        } catch (Exception ex) {
            getLogger().warning("Failed to load placed block state: " + ex.getMessage());
        }
        this.respawn = new RespawnService(this, data, flags, effects, cores, placedBlocks);
        this.income = new IncomeTicker(this, data, economy, cores, effects, devMode, globalMultipliers);
        this.vitals = new PlayerVitalsService(this, data, devMode);
        this.multitoolMining = new MultitoolMiningSpeedService(this);
        this.aura = new CoreAuraService(this, data, cores, effects);
        int clearedBrokenCoreRefs = cores.clearBrokenCoreReferences();
        if (clearedBrokenCoreRefs > 0) {
            getLogger().info("Cleared " + clearedBrokenCoreRefs + " broken core references during startup.");
        }

        this.gui = new GuiManager(this, data, economy, flags, effects, cores, pickup, customization);
        CoreCommands coreCommands = new CoreCommands(
                economy,
                data,
                cores,
                placedBlocks,
                flags,
                effects,
                gui,
                gui.upgrades(),
                devMode,
                respawn,
                globalMultipliers,
                this::persistDevModeSettings,
                this::persistGlobalMultiplierSettings,
                this::isPickupCoresOnReload,
                this::setPickupCoresOnReload
        );
        registerCommand("balance", coreCommands);
        registerCommand("baltop", coreCommands);
        registerCommand("leveltop", coreCommands);
        registerCommand("eco", coreCommands);
        registerCommand("removecore", coreCommands);
        registerCommand("reloadinv", coreCommands);
        registerCommand("cores", coreCommands);
        registerCommand("shop", coreCommands);
        registerCommand("items", coreCommands);
        registerCommand("enderchest", coreCommands);
        registerCommand("clearplacedblocks", coreCommands);
        registerCommand("devmode", coreCommands);
        registerCommand("multiplier", coreCommands);
        registerCommand("setcorelevel", coreCommands);
        registerCommand("setprestige", coreCommands);
        registerCommand("setprestigepoints", coreCommands);
        registerCommand("resetplayerdata", coreCommands);
        if (getCommand("coregui") != null) getCommand("coregui").setExecutor(new CoreGuiCommand(data, gui, effects));

        getServer().getPluginManager().registerEvents(new BlockListener(this, cores, raids, pickup, placedBlocks, flags, effects, devMode), this);
        getServer().getPluginManager().registerEvents(new PlayerListener(this, flags, respawn, data, devMode, gui.upgrades()), this);
        getServer().getPluginManager().registerEvents(new InventoryListener(gui, devMode), this);
        getServer().getPluginManager().registerEvents(new CombatListener(raids, devMode, respawn, vitals, data, customization, gui.upgrades(), placedBlocks), this);
        getServer().getPluginManager().registerEvents(new TeleportListener(respawn, devMode), this);
        getServer().getPluginManager().registerEvents(new InteractListener(flags, cores, pickup, placedBlocks, gui, effects, devMode), this);
        getServer().getPluginManager().registerEvents(new SkriptBoosterListener(globalMultipliers, effects), this);
        getServer().getPluginManager().registerEvents(new WeaponInteractListener(this, devMode), this);
        getServer().getPluginManager().registerEvents(new RangedListener(gui, devMode), this);
        getServer().getPluginManager().registerEvents(new VitalsListener(vitals, devMode), this);
        getServer().getPluginManager().registerEvents(new ResetConfirmListener(this, gui), this);
        getServer().getPluginManager().registerEvents(new GhostLockListener(respawn, devMode), this);
        this.devModeActionbar = new DevModeActionbarService(this, devMode);
        getServer().getPluginManager().registerEvents(devModeActionbar, this);
        devModeActionbar.start();

        flags.startEnforcementTask();
        placedBlocks.start(cores);
        income.start();
        vitals.start();
        multitoolMining.start();
        aura.start();
        globalMultipliers.start();
        data.startAutosave();

        getLogger().info("ArtifactedCore enabled.");
    }

    @Override
    public void onDisable() {
        try {
            if (gui != null) gui.shutdown();
            income.stop();
            vitals.stop();
            if (multitoolMining != null) multitoolMining.stop();
            aura.stop();
            if (devModeActionbar != null) devModeActionbar.stop();
            if (globalMultipliers != null) globalMultipliers.stop();
            flags.stopEnforcementTask();
            if (placedBlocks != null) placedBlocks.stop();
            data.stopAutosave();
            if (placedBlocks != null) placedBlocks.saveState(placedBlocksStateFile());
            if (pickupCoresOnReload) {
                cores.clearAllCoresOnShutdown();
            }
            data.saveAll();
        } catch (Exception ignored) {}
        getLogger().info("ArtifactedCore disabled.");
    }

    public EconomyService getEconomyService() {
        return economy;
    }

    public DataService getDataService() {
        return data;
    }

    public FlagItemService getFlagItemService() {
        return flags;
    }

    public CoreService getCoreService() {
        return cores;
    }

    public RaidService getRaidService() {
        return raids;
    }

    public PickupService getPickupService() {
        return pickup;
    }

    public PlacedBlockService getPlacedBlockService() {
        return placedBlocks;
    }

    public RespawnService getRespawnService() {
        return respawn;
    }

    public IncomeTicker getIncomeTicker() {
        return income;
    }

    public PlayerVitalsService getPlayerVitalsService() {
        return vitals;
    }

    public MultitoolMiningSpeedService getMultitoolMiningSpeedService() {
        return multitoolMining;
    }

    public CoreAuraService getCoreAuraService() {
        return aura;
    }

    public DevModeService getDevModeService() {
        return devMode;
    }

    public DevModeActionbarService getDevModeActionbarService() {
        return devModeActionbar;
    }

    public GlobalMultiplierService getGlobalMultiplierService() {
        return globalMultipliers;
    }

    public GuiManager getGuiManager() {
        return gui;
    }

    public Effects getEffects() {
        return effects;
    }

    public org.tekkabyte.artifactedCore.data.PlayerState getPlayerState(UUID uuid) {
        if (uuid == null) return null;
        return data.get(uuid);
    }

    public org.tekkabyte.artifactedCore.data.PlayerState getPlayerState(Player player) {
        if (player == null) return null;
        return data.get(player.getUniqueId());
    }

    public long getCurrentIncome(Player player) {
        if (player == null) return 0L;
        return income.getCurrentIncome(player);
    }

    public long getCurrentIncome(UUID uuid) {
        if (uuid == null) return 0L;
        return income.getCurrentIncome(uuid);
    }

    public String getFormattedCurrentIncome(Player player) {
        if (player == null) return "0";
        return income.getFormattedCurrentIncome(player);
    }

    public String getFormattedCurrentIncome(UUID uuid) {
        if (uuid == null) return "0";
        return income.getFormattedCurrentIncome(uuid);
    }

    public int getUnlockedRelicLoadoutSlots(Player player) {
        if (player == null) return 4;
        return PrestigeService.unlockedRelicLoadoutSlots(data.get(player.getUniqueId()));
    }

    public int getUnlockedRelicLoadoutSlots(UUID uuid) {
        if (uuid == null) return 4;
        return PrestigeService.unlockedRelicLoadoutSlots(data.get(uuid));
    }

    public void openCoreGui(org.bukkit.entity.Player player) {
        if (player == null) return;
        var st = data.get(player.getUniqueId());
        if (st.coreLocation == null || st.coreLocation.getWorld() == null) return;
        gui.openCore(player, st.coreLocation.getBlock());
    }

    public boolean isPickupCoresOnReload() {
        return pickupCoresOnReload;
    }

    public void setPickupCoresOnReload(boolean enabled) {
        this.pickupCoresOnReload = enabled;
        getConfig().set(PICKUP_CORES_ON_RELOAD_PATH, enabled);
        saveConfig();
    }

    private List<UUID> loadDevModePlayers() {
        List<String> raw = getConfig().getStringList("dev-mode.players");
        List<UUID> out = new ArrayList<>();
        for (String value : raw) {
            try {
                out.add(UUID.fromString(value));
            } catch (IllegalArgumentException ex) {
                getLogger().warning("Ignoring invalid UUID in dev-mode.players: " + value);
            }
        }
        return out;
    }

    private void persistDevModeSettings() {
        List<String> serialized = devMode.getEnabledPlayers().stream()
                .map(UUID::toString)
                .sorted()
                .toList();
        getConfig().set("dev-mode.players", serialized);
        getConfig().set("dev-mode.enabled", null);
        saveConfig();
    }

    private void persistGlobalMultiplierSettings() {
        getConfig().set(GLOBAL_INCOME_MULTIPLIER_PATH, globalMultipliers.incomeMultiplier());
        getConfig().set(GLOBAL_INCOME_MULTIPLIER_UNTIL_PATH, globalMultipliers.incomeMultiplierEndsAtMs());
        saveConfig();
    }

    private File placedBlocksStateFile() {
        return new File(getDataFolder(), "placed-blocks.yml");
    }

    private void registerCommand(String name, CoreCommands executor) {
        var command = getCommand(name);
        if (command == null) return;
        command.setExecutor(executor);
        command.setTabCompleter(executor);
    }

}




