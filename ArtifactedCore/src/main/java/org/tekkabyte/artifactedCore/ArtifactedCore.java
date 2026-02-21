package org.tekkabyte.artifactedCore;

import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.entity.Player;
import org.tekkabyte.artifactedCore.commands.CoreCommands;
import org.tekkabyte.artifactedCore.commands.CoreGuiCommand;
import org.tekkabyte.artifactedCore.core.*;
import org.tekkabyte.artifactedCore.data.DataService;
import org.tekkabyte.artifactedCore.economy.EconomyService;
import org.tekkabyte.artifactedCore.effects.Effects;
import org.tekkabyte.artifactedCore.flag.FlagItemService;
import org.tekkabyte.artifactedCore.gui.GuiManager;
import org.tekkabyte.artifactedCore.listeners.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class ArtifactedCore extends JavaPlugin {

    private DataService data;
    private EconomyService economy;
    private FlagItemService flags;
    private CoreService cores;
    private RaidService raids;

    private PickupService pickup;
    private PlacedBlockService placedBlocks;
    private RespawnService respawn;
    private IncomeTicker income;
    private PlayerVitalsService vitals;
    private MultitoolMiningSpeedService multitoolMining;
    private CoreAuraService aura;
    private DevModeService devMode;
    private DevModeActionbarService devModeActionbar;

    private GuiManager gui;
    private Effects effects;

    @Override
    public void onEnable() {
        this.effects = new Effects(this);
        saveDefaultConfig();

        this.data = new DataService(this);
        this.data.loadAll();

        this.economy = new EconomyService(data);
        this.devMode = new DevModeService(loadDevModePlayers());

        this.flags = new FlagItemService(this, data, effects, devMode);
        this.cores = new CoreService(this, data, flags, effects);
        this.raids = new RaidService(this, data, economy, flags, effects, cores);
        this.pickup = new PickupService(this, data, flags, effects, cores);
        this.placedBlocks = new PlacedBlockService();
        this.respawn = new RespawnService(this, data, flags, effects, cores);
        this.income = new IncomeTicker(this, data, economy, cores, effects, devMode);
        this.vitals = new PlayerVitalsService(this, data, devMode);
        this.multitoolMining = new MultitoolMiningSpeedService(this);
        this.aura = new CoreAuraService(this, data, cores);

        this.gui = new GuiManager(this, data, economy, flags, effects, cores, pickup);
        CoreCommands coreCommands = new CoreCommands(economy, data, cores, placedBlocks, flags, effects, gui.upgrades(), devMode, respawn, this::persistDevModeSettings);
        if (getCommand("balance") != null) getCommand("balance").setExecutor(coreCommands);
        if (getCommand("baltop") != null) getCommand("baltop").setExecutor(coreCommands);
        if (getCommand("eco") != null) getCommand("eco").setExecutor(coreCommands);
        if (getCommand("removecore") != null) getCommand("removecore").setExecutor(coreCommands);
        if (getCommand("reloadinv") != null) getCommand("reloadinv").setExecutor(coreCommands);
        if (getCommand("clearplacedblocks") != null) getCommand("clearplacedblocks").setExecutor(coreCommands);
        if (getCommand("devmode") != null) getCommand("devmode").setExecutor(coreCommands);
        if (getCommand("coregui") != null) getCommand("coregui").setExecutor(new CoreGuiCommand(data, gui));

        getServer().getPluginManager().registerEvents(new BlockListener(cores, raids, pickup, placedBlocks, flags, effects, devMode), this);
        getServer().getPluginManager().registerEvents(new PlayerListener(this, flags, respawn, data, gui, devMode), this);
        getServer().getPluginManager().registerEvents(new InventoryListener(gui), this);
        getServer().getPluginManager().registerEvents(new CombatListener(raids, devMode, respawn, vitals), this);
        getServer().getPluginManager().registerEvents(new TeleportListener(respawn, devMode), this);
        getServer().getPluginManager().registerEvents(new InteractListener(flags, cores, pickup, gui, effects, devMode), this);
        getServer().getPluginManager().registerEvents(new RangedListener(gui, devMode), this);
        getServer().getPluginManager().registerEvents(new VitalsListener(vitals, devMode), this);
        getServer().getPluginManager().registerEvents(new ResetConfirmListener(this, gui), this);
        getServer().getPluginManager().registerEvents(new GhostLockListener(respawn, devMode), this);
        this.devModeActionbar = new DevModeActionbarService(this, devMode);
        getServer().getPluginManager().registerEvents(devModeActionbar, this);
        devModeActionbar.start();

        flags.startEnforcementTask();
        income.start();
        vitals.start();
        multitoolMining.start();
        aura.start();
        data.startAutosave();

        getLogger().info("ArtifactedCore enabled.");
    }

    @Override
    public void onDisable() {
        try {
            income.stop();
            vitals.stop();
            if (multitoolMining != null) multitoolMining.stop();
            aura.stop();
            if (devModeActionbar != null) devModeActionbar.stop();
            flags.stopEnforcementTask();
            data.stopAutosave();
            cores.clearAllCoresOnShutdown();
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
    public void openCoreGui(org.bukkit.entity.Player player) {
        if (player == null) return;
        var st = data.get(player.getUniqueId());
        if (st.coreLocation == null || st.coreLocation.getWorld() == null) return;
        gui.openCore(player, st.coreLocation.getBlock());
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
}




