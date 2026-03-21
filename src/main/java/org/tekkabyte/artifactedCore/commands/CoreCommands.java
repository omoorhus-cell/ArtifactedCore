package org.tekkabyte.artifactedCore.commands;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.event.ClickCallback;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.command.RemoteConsoleCommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.tekkabyte.artifactedCore.core.CoreService;
import org.tekkabyte.artifactedCore.core.DevModeService;
import org.tekkabyte.artifactedCore.core.GlobalMultiplierService;
import org.tekkabyte.artifactedCore.core.PlacedBlockService;
import org.tekkabyte.artifactedCore.core.RespawnService;
import org.tekkabyte.artifactedCore.data.DataService;
import org.tekkabyte.artifactedCore.data.PlayerState;
import org.tekkabyte.artifactedCore.economy.EconomyService;
import org.tekkabyte.artifactedCore.effects.Effects;
import org.tekkabyte.artifactedCore.flag.FlagItemService;
import org.tekkabyte.artifactedCore.gui.CoreGui;
import org.tekkabyte.artifactedCore.gui.GuiManager;
import org.tekkabyte.artifactedCore.upgrades.UpgradeService;

import java.util.Comparator;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public final class CoreCommands implements CommandExecutor, TabCompleter {
    private static final long RESET_CONFIRM_WINDOW_MS = 15_000L;

    private final EconomyService economy;
    private final DataService data;
    private final CoreService cores;
    private final PlacedBlockService placedBlocks;
    private final FlagItemService flags;
    private final Effects effects;
    private final GuiManager gui;
    private final UpgradeService upgrades;
    private final DevModeService devMode;
    private final RespawnService respawn;
    private final GlobalMultiplierService globalMultipliers;
    private final Runnable persistDevMode;
    private final Runnable persistGlobalMultipliers;
    private final BooleanSupplier pickupCoresOnReloadSupplier;
    private final Consumer<Boolean> pickupCoresOnReloadSetter;
    private final Map<String, PendingDataReset> pendingDataResets = new HashMap<>();

    public CoreCommands(EconomyService economy, DataService data, CoreService cores, PlacedBlockService placedBlocks, FlagItemService flags, Effects effects, GuiManager gui, UpgradeService upgrades, DevModeService devMode, RespawnService respawn, GlobalMultiplierService globalMultipliers, Runnable persistDevMode, Runnable persistGlobalMultipliers, BooleanSupplier pickupCoresOnReloadSupplier, Consumer<Boolean> pickupCoresOnReloadSetter) {
        this.economy = economy;
        this.data = data;
        this.cores = cores;
        this.placedBlocks = placedBlocks;
        this.flags = flags;
        this.effects = effects;
        this.gui = gui;
        this.upgrades = upgrades;
        this.devMode = devMode;
        this.respawn = respawn;
        this.globalMultipliers = globalMultipliers;
        this.persistDevMode = persistDevMode;
        this.persistGlobalMultipliers = persistGlobalMultipliers;
        this.pickupCoresOnReloadSupplier = pickupCoresOnReloadSupplier;
        this.pickupCoresOnReloadSetter = pickupCoresOnReloadSetter;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String name = command.getName().toLowerCase();
        return switch (name) {
            case "balance" -> handleBalance(sender, args);
            case "baltop" -> handleBaltop(sender, args);
            case "leveltop" -> handleLevelTop(sender, args);
            case "cores" -> handleCores(sender, args);
            case "eco" -> handleEco(sender, args);
            case "removecore" -> handleRemoveCore(sender, args);
            case "reloadinv" -> handleReloadInventory(sender, args);
            case "clearplacedblocks" -> handleClearPlacedBlocks(sender, args);
            case "shop" -> handleOpenShop(sender);
            case "items" -> handleOpenItems(sender);
            case "enderchest" -> handleOpenEnderChest(sender);
            case "devmode" -> handleDevMode(sender, args);
            case "multiplier" -> handleGlobalMultiplier(sender, args);
            case "setcorelevel" -> handleSetCoreLevel(sender, args);
            case "setprestige" -> handleSetPrestige(sender, args);
            case "setprestigepoints" -> handleSetPrestigePoints(sender, args);
            case "resetplayerdata" -> handleResetPlayerData(sender, args);
            default -> false;
        };
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        String name = command.getName().toLowerCase(Locale.ROOT);
        return switch (name) {
            case "balance" -> args.length == 1 ? completeKnownPlayers(args[0]) : List.of();
            case "baltop" -> args.length == 1 ? complete(args[0], List.of("1", "2", "3", "4", "5")) : List.of();
            case "leveltop" -> args.length == 1 ? complete(args[0], List.of("1", "2", "3", "4", "5")) : List.of();
            case "cores" -> completeCores(args);
            case "eco" -> completeEco(args);
            case "removecore" -> args.length == 1 ? completeCoreOwners(args[0]) : List.of();
            case "reloadinv" -> args.length == 1 ? completeOnlinePlayers(args[0]) : List.of();
            case "clearplacedblocks" -> List.of();
            case "shop", "items", "enderchest" -> List.of();
            case "devmode" -> completeDevMode(args);
            case "multiplier" -> completeGlobalMultiplier(args);
            case "setcorelevel" -> completeSetCoreLevel(args);
            case "setprestige" -> completeSetPrestige(args);
            case "setprestigepoints" -> completeSetPrestigePoints(args);
            case "resetplayerdata" -> completeResetPlayerData(sender, args);
            default -> List.of();
        };
    }

    private boolean handleSetCoreLevel(CommandSender sender, String[] args) {
        if (!isAdmin(sender)) {
            effects.error(sender, "No permission.");
            return true;
        }
        if (args.length < 2) {
            effects.error(sender, "Usage: /setcorelevel <player> <level>");
            return true;
        }

        OfflinePlayer target = resolvePlayer(args[0]);
        if (target == null) {
            effects.error(sender, "Player not found.");
            return true;
        }

        int requested;
        try {
            requested = Integer.parseInt(args[1]);
        } catch (Exception ex) {
            effects.error(sender, "Level must be a whole number.");
            return true;
        }

        PlayerState st = data.get(target.getUniqueId());
        int cap = CoreGui.coreLevelCap(st);
        int clamped = Math.max(1, Math.min(cap, requested));
        st.coreLevel = clamped;

        String suffix = clamped != requested ? " (clamped to cap " + cap + ")" : "";
        effects.success(sender, "Set " + displayName(target) + " core level to " + clamped + suffix + ".");
        if (target.isOnline() && target.getPlayer() != null) {
            effects.success(target.getPlayer(), "Your core level was set to " + clamped + " by an admin.");
        }
        return true;
    }

    private boolean handleSetPrestige(CommandSender sender, String[] args) {
        if (!isAdmin(sender)) {
            effects.error(sender, "No permission.");
            return true;
        }
        if (args.length < 2) {
            effects.error(sender, "Usage: /setprestige <player> <prestige>");
            return true;
        }

        OfflinePlayer target = resolvePlayer(args[0]);
        if (target == null) {
            effects.error(sender, "Player not found.");
            return true;
        }

        int requested;
        try {
            requested = Integer.parseInt(args[1]);
        } catch (Exception ex) {
            effects.error(sender, "Prestige must be a whole number.");
            return true;
        }

        PlayerState st = data.get(target.getUniqueId());
        st.prestigeLevel = Math.max(0, requested);
        st.coreLevel = Math.max(1, Math.min(st.coreLevel, CoreGui.coreLevelCap(st)));

        effects.success(sender, "Set " + displayName(target) + " prestige to " + st.prestigeLevel + ".");
        if (target.isOnline() && target.getPlayer() != null) {
            effects.success(target.getPlayer(), "Your prestige was set to " + st.prestigeLevel + " by an admin.");
        }
        return true;
    }

    private boolean handleSetPrestigePoints(CommandSender sender, String[] args) {
        if (!isAdmin(sender)) {
            effects.error(sender, "No permission.");
            return true;
        }
        if (args.length < 2) {
            effects.error(sender, "Usage: /setprestigepoints <player> <points>");
            return true;
        }

        OfflinePlayer target = resolvePlayer(args[0]);
        if (target == null) {
            effects.error(sender, "Player not found.");
            return true;
        }

        int requested;
        try {
            requested = Integer.parseInt(args[1]);
        } catch (Exception ex) {
            effects.error(sender, "Prestige points must be a whole number.");
            return true;
        }

        PlayerState st = data.get(target.getUniqueId());
        st.prestigePoints = Math.max(0, requested);
        st.skillPoints = st.prestigePoints;

        effects.success(sender, "Set " + displayName(target) + " prestige points to " + st.prestigePoints + ".");
        if (target.isOnline() && target.getPlayer() != null) {
            effects.success(target.getPlayer(), "Your prestige points were set to " + st.prestigePoints + " by an admin.");
        }
        return true;
    }

    private boolean handleResetPlayerData(CommandSender sender, String[] args) {
        if (!isAdmin(sender)) {
            effects.error(sender, "No permission.");
            return true;
        }

        if (args.length < 1) {
            effects.error(sender, "Usage: /resetplayerdata <player>");
            return true;
        }

        String senderKey = pendingResetKey(sender);
        long now = System.currentTimeMillis();

        if ("confirm".equalsIgnoreCase(args[0])) {
            PendingDataReset pending = pendingDataResets.get(senderKey);
            if (pending == null) {
                effects.error(sender, "No pending reset. Run /resetplayerdata <player> first.");
                return true;
            }
            if (pending.expiresAtMs < now) {
                pendingDataResets.remove(senderKey);
                effects.error(sender, "Reset confirmation expired. Run the command again.");
                return true;
            }

            pendingDataResets.remove(senderKey);
            performFullPlayerReset(sender, pending);
            return true;
        }

        if ("cancel".equalsIgnoreCase(args[0])) {
            if (pendingDataResets.remove(senderKey) != null) {
                effects.info(sender, "Pending player data reset cancelled.");
            } else {
                effects.error(sender, "No pending reset to cancel.");
            }
            return true;
        }

        OfflinePlayer target = resolvePlayer(args[0]);
        if (target == null) {
            effects.error(sender, "Player not found.");
            return true;
        }

        String targetName = displayName(target);
        PendingDataReset pending = new PendingDataReset(target.getUniqueId(), targetName, now + RESET_CONFIRM_WINDOW_MS);
        if (sender instanceof Player player) {
            showResetPlayerDataDialog(player, pending);
            return true;
        }

        pendingDataResets.put(senderKey, pending);
        effects.warn(sender, "This will fully reset " + targetName + "'s saved data (balance, core, upgrades, cooldowns).");
        sender.sendMessage(effects.warnMessage(
                "Type " + Effects.OK + "/resetplayerdata confirm" + Effects.WARN + " within 15s to proceed, or "
                        + Effects.ERR + "/resetplayerdata cancel" + Effects.WARN + "."
        ));
        return true;
    }

    private boolean handleDevMode(CommandSender sender, String[] args) {
        if (!isAdmin(sender)) {
            effects.error(sender, "No permission.");
            return true;
        }

        String sub = args.length == 0 ? "toggle" : args[0].toLowerCase();
        OfflinePlayer target = null;
        if (args.length >= 2) {
            target = resolvePlayer(args[1]);
            if (target == null) {
                effects.error(sender, "Player not found.");
                return true;
            }
        } else if (sender instanceof Player player) {
            target = player;
        }

        if (target == null) {
            effects.error(sender, "Usage: /devmode [on|off|toggle|status] [player]");
            return true;
        }

        UUID targetId = target.getUniqueId();
        String targetName = displayName(target);
        switch (sub) {
            case "toggle" -> {
                boolean enabled = devMode.toggle(targetId);
                persistDevMode.run();
                if (enabled && target.isOnline() && target.getPlayer() != null) {
                    respawn.stopGhost(target.getPlayer());
                }
                if (enabled) {
                    effects.success(sender, "Dev mode enabled for " + targetName + ".");
                } else {
                    effects.success(sender, "Dev mode disabled for " + targetName + ".");
                }
                return true;
            }
            case "on" -> {
                devMode.setEnabled(targetId, true);
                persistDevMode.run();
                if (target.isOnline() && target.getPlayer() != null) {
                    respawn.stopGhost(target.getPlayer());
                }
                effects.success(sender, "Dev mode enabled for " + targetName + ".");
                return true;
            }
            case "off" -> {
                devMode.setEnabled(targetId, false);
                persistDevMode.run();
                effects.success(sender, "Dev mode disabled for " + targetName + ".");
                return true;
            }
            case "status" -> {
                sender.sendMessage(effects.infoMessage(
                        "Dev mode for " + targetName + " is currently " + (devMode.isEnabled(targetId) ? Effects.OK + "ON" : Effects.ERR + "OFF")
                ));
                return true;
            }
            default -> {
                effects.error(sender, "Usage: /devmode [on|off|toggle|status] [player]");
                return true;
            }
        }
    }

    private boolean handleGlobalMultiplier(CommandSender sender, String[] args) {
        if (args.length < 1) {
            effects.error(sender, "Usage: /multiplier <status|activate|deactivate>");
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "status" -> {
                if (!(sender instanceof Player)) {
                    effects.error(sender, "Only players can use /multiplier status.");
                    return true;
                }
                if (!sender.hasPermission("artifactedcore.multiplier.status")) {
                    effects.error(sender, "No permission.");
                    return true;
                }

                if (!globalMultipliers.hasActiveIncomeMultiplier()) {
                    sender.sendMessage(effects.infoMessage("Global income multiplier is currently " + Effects.ERR + "inactive" + Effects.INFO + "."));
                    return true;
                }

                String formatted = GlobalMultiplierService.formatMultiplier(globalMultipliers.incomeMultiplier());
                String remaining = GlobalMultiplierService.formatDuration(globalMultipliers.remainingIncomeMultiplierMs());
                sender.sendMessage(effects.infoMessage("Global income multiplier is currently " + Effects.OK + formatted + Effects.INFO + "."));
                sender.sendMessage(effects.infoMessage("Remaining time: " + Effects.OK + remaining));
                sender.sendMessage(effects.infoMessage("Bossbar title: " + Effects.OK + formatted + " Income Multiplier"));
                return true;
            }
            case "activate" -> {
                if (!isAdmin(sender)) {
                    effects.error(sender, "No permission.");
                    return true;
                }
                if (args.length < 3) {
                    effects.error(sender, "Usage: /multiplier activate <multiplier> <duration>");
                    return true;
                }

                double multiplier;
                try {
                    multiplier = Double.parseDouble(args[1]);
                } catch (NumberFormatException ex) {
                    effects.error(sender, "Multiplier must be a number greater than 0.");
                    return true;
                }

                if (!Double.isFinite(multiplier) || multiplier <= 0.0d) {
                    effects.error(sender, "Multiplier must be greater than 0.");
                    return true;
                }

                long durationMs = parseDurationMillis(args[2]);
                if (durationMs <= 0L) {
                    effects.error(sender, "Duration must use d, h, m, or s. Example: 1h30m");
                    return true;
                }

                globalMultipliers.activateIncomeMultiplier(multiplier, durationMs);
                String formatted = GlobalMultiplierService.formatMultiplier(multiplier);
                effects.success(sender, "Activated " + formatted + " income multiplier for " + GlobalMultiplierService.formatDuration(durationMs) + ".");
                return true;
            }
            case "deactivate", "disable", "off" -> {
                if (!isAdmin(sender)) {
                    effects.error(sender, "No permission.");
                    return true;
                }
                globalMultipliers.deactivateIncomeMultiplier();
                effects.success(sender, "Global income multiplier deactivated.");
                return true;
            }
            default -> {
                effects.error(sender, "Usage: /multiplier <status|activate|deactivate>");
                return true;
            }
        }
    }

    private boolean handleBalance(CommandSender sender, String[] args) {
        if (args.length >= 1) {
            OfflinePlayer target = resolvePlayer(args[0]);
            if (target == null) {
                effects.error(sender, "Player not found.");
                return true;
            }
            sender.sendMessage(effects.mm( "&8" +
                    displayName(target) + " balance: &#ffd857" + economy.getFormattedBalance(target.getUniqueId()) + " &#ffac11⛃"
            ));
            return true;
        }

        if (!(sender instanceof Player p)) {
            effects.error(sender, "Usage: /balance <player>");
            return true;
        }

        p.sendMessage(effects.mm("&8Balance: &#ffd857" + economy.getFormattedBalance(p.getUniqueId()) + " &#ffac11⛃"));
        return true;
    }

    private boolean handleEco(CommandSender sender, String[] args) {
        if (!isAdmin(sender)) {
            effects.error(sender, "No permission.");
            return true;
        }
        if (args.length < 2) {
            effects.error(sender, "Usage: /eco <set|reset|add|remove> <player> [amount]");
            return true;
        }

        String sub = args[0].toLowerCase();
        OfflinePlayer target = resolvePlayer(args[1]);
        if (target == null) {
            effects.error(sender, "Player not found.");
            return true;
        }

        UUID targetId = target.getUniqueId();
        switch (sub) {
            case "reset" -> {
                economy.set(targetId, 0L);
                sender.sendMessage(effects.successMessage(
                        "Reset " + displayName(target) + " balance to " + Effects.MONEY + economy.getFormattedBalance(targetId)
                ));
                if (target.isOnline() && target.getPlayer() != null) {
                    target.getPlayer().sendMessage(effects.successMessage(
                            "Your balance was reset to " + Effects.MONEY + economy.getFormattedBalance(targetId)
                    ));
                }
                return true;
            }
            case "set", "add", "remove" -> {
                if (args.length < 3) {
                    effects.error(sender, "Usage: /eco " + sub + " <player> <amount>");
                    return true;
                }
                long amount;
                try {
                    amount = Long.parseLong(args[2].replace(",", ""));
                } catch (Exception ex) {
                    effects.error(sender, "Amount must be a whole number.");
                    return true;
                }
                if (amount < 0) {
                    effects.error(sender, "Amount must be 0 or greater.");
                    return true;
                }

                if ("set".equals(sub)) economy.set(targetId, amount);
                else if ("add".equals(sub)) economy.add(targetId, amount);
                else economy.subtract(targetId, amount);

                sender.sendMessage(effects.successMessage(
                        "Updated " + displayName(target) + " balance: " + Effects.MONEY + economy.getFormattedBalance(targetId)
                ));
                if (target.isOnline() && target.getPlayer() != null) {
                    target.getPlayer().sendMessage(effects.successMessage(
                            "Your balance is now " + Effects.MONEY + economy.getFormattedBalance(targetId)
                    ));
                }
                return true;
            }
            default -> {
                effects.error(sender, "Usage: /eco <set|reset|add|remove> <player> [amount]");
                return true;
            }
        }
    }

    private boolean handleBaltop(CommandSender sender, String[] args) {
        int page = 1;
        if (args.length >= 1) {
            try {
                page = Integer.parseInt(args[0]);
            } catch (Exception ex) {
                effects.error(sender, "Usage: /baltop [page]");
                return true;
            }
            if (page <= 0) {
                effects.error(sender, "Page must be 1 or greater.");
                return true;
            }
        }

        List<PlayerState> ranked = data.all().stream()
                .sorted(Comparator.comparingLong((PlayerState st) -> st.balance).reversed())
                .toList();

        if (ranked.isEmpty()) {
            effects.error(sender, "No balances found.");
            return true;
        }

        final int pageSize = 10;
        int totalPages = Math.max(1, (ranked.size() + pageSize - 1) / pageSize);
        if (page > totalPages) page = totalPages;

        int start = (page - 1) * pageSize;
        int end = Math.min(start + pageSize, ranked.size());

        sender.sendMessage(effects.mm("&#ffac11⛃ Top Balances ⛃ &8(" + page + "/" + totalPages + ")"));
        for (int i = start; i < end; i++) {
            PlayerState st = ranked.get(i);
            OfflinePlayer target = Bukkit.getOfflinePlayer(st.uuid);
            sender.sendMessage(effects.mm(
                    Effects.OK + "&#ffac11#" + (i + 1) + " &f" + displayName(target) + "&8: &#ffd857" + EconomyService.formatMoney(st.balance) + " &#ffac11⛃"
            ));
        }
        if (sender instanceof Player player) {
            int playerRank = -1;
            for (int i = 0; i < ranked.size(); i++) {
                if (ranked.get(i).uuid.equals(player.getUniqueId())) {
                    playerRank = i + 1;
                    break;
                }
            }

            if (playerRank > 0) {
                sender.sendMessage(effects.mm(""));
                sender.sendMessage(effects.mm("&#ffac11&lYOUR POSITION"));
                sender.sendMessage(effects.mm(
                        "&#ffac11#" + playerRank + " &f" + player.getName() + "&8: &#ffd857"
                                + economy.getFormattedBalance(player.getUniqueId()) + " &#ffac11⛃"
                ));
            }
        }
        return true;
    }

    private boolean handleLevelTop(CommandSender sender, String[] args) {
        int page = 1;
        if (args.length >= 1) {
            try {
                page = Integer.parseInt(args[0]);
            } catch (Exception ex) {
                effects.error(sender, "Usage: /leveltop [page]");
                return true;
            }
            if (page <= 0) {
                effects.error(sender, "Page must be 1 or greater.");
                return true;
            }
        }

        List<PlayerState> ranked = data.all().stream()
                .sorted(Comparator.<PlayerState>comparingInt(st -> st.prestigeLevel)
                        .thenComparingInt(st -> st.coreLevel)
                        .thenComparingLong(st -> st.balance)
                        .reversed())
                .toList();

        if (ranked.isEmpty()) {
            effects.error(sender, "No player progression found.");
            return true;
        }

        final int pageSize = 10;
        int totalPages = Math.max(1, (ranked.size() + pageSize - 1) / pageSize);
        if (page > totalPages) page = totalPages;

        int start = (page - 1) * pageSize;
        int end = Math.min(start + pageSize, ranked.size());

        sender.sendMessage(effects.mm("&#d946ef✦ Top Prestige & Levels ✦ &8(" + page + "/" + totalPages + ")"));
        for (int i = start; i < end; i++) {
            PlayerState st = ranked.get(i);
            OfflinePlayer target = Bukkit.getOfflinePlayer(st.uuid);
            sender.sendMessage(effects.mm(
                    Effects.OK + "&#d946ef#" + (i + 1) + " &f" + displayName(target)
                            + "&8: &d✦ &f" + st.prestigeLevel
                            + " &8| &aLevel &f" + st.coreLevel
            ));
        }
        if (sender instanceof Player player) {
            int playerRank = -1;
            PlayerState playerState = null;
            for (int i = 0; i < ranked.size(); i++) {
                PlayerState st = ranked.get(i);
                if (st.uuid.equals(player.getUniqueId())) {
                    playerRank = i + 1;
                    playerState = st;
                    break;
                }
            }

            if (playerRank > 0 && playerState != null) {
                sender.sendMessage(effects.mm(""));
                sender.sendMessage(effects.mm("&#d946ef&lYOUR POSITION"));
                sender.sendMessage(effects.mm(
                        "&#d946ef#" + playerRank
                                + " &f" + player.getName() + "&8: &d✦ &f" + playerState.prestigeLevel
                                + " &8| &aLevel &f" + playerState.coreLevel
                ));
            }
        }
        return true;
    }

    private boolean handleRemoveCore(CommandSender sender, String[] args) {
        if (!isAdmin(sender)) {
            effects.error(sender, "No permission.");
            return true;
        }
        if (args.length < 1) {
            effects.error(sender, "Usage: /removecore <player>");
            return true;
        }

        OfflinePlayer target = resolvePlayer(args[0]);
        if (target == null) {
            effects.error(sender, "Player not found.");
            return true;
        }

        var loc = cores.getCoreLocation(target.getUniqueId());
        if (loc == null) {
            effects.error(sender, "That player has no core placed.");
            return true;
        }

        var block = loc.getBlock();
        cores.removeCoreAndRestore(target.getUniqueId());
        if (target.isOnline() && target.getPlayer() != null) {
            flags.ensureFlagPinned(target.getPlayer());
            effects.error(target.getPlayer(), "An admin removed your core.");
        }

        effects.success(sender, "Removed core for " + displayName(target) + ".");
        return true;
    }

    private boolean handleReloadInventory(CommandSender sender, String[] args) {
        if (!isAdmin(sender)) {
            effects.error(sender, "No permission.");
            return true;
        }

        Player target;
        if (args.length >= 1) {
            target = Bukkit.getPlayerExact(args[0]);
            if (target == null) {
                effects.error(sender, "That player must be online.");
                return true;
            }
        } else {
            if (!(sender instanceof Player p)) {
                effects.error(sender, "Usage: /reloadinv <player>");
                return true;
            }
            target = p;
        }

        upgrades.syncPlayerInventory(target, flags);

        effects.success(sender, "Reloaded inventory for " + target.getName() + ".");
        if (sender != target) {
            effects.success(target, "Your inventory was reloaded by an admin.");
        }
        return true;
    }

    private boolean handleCores(CommandSender sender, String[] args) {
        if (!isAdmin(sender)) {
            effects.error(sender, "No permission.");
            return true;
        }
        if (args.length < 1 || !args[0].equalsIgnoreCase("pickupcores")) {
            effects.error(sender, "Usage: /cores pickupcores <on|off|toggle|status>");
            return true;
        }

        String mode = args.length >= 2 ? args[1].toLowerCase() : "status";
        switch (mode) {
            case "status" -> {
                sender.sendMessage(effects.infoMessage(
                        "Placed core pickup on shutdown/reload is currently "
                                + (pickupCoresOnReloadSupplier.getAsBoolean() ? Effects.OK + "ENABLED" : Effects.ERR + "DISABLED")
                ));
                return true;
            }
            case "on", "off" -> {
                boolean enabled = mode.equals("on");
                pickupCoresOnReloadSetter.accept(enabled);
                effects.success(sender, "Placed core pickup on shutdown/reload " + (enabled ? "enabled." : "disabled."));
                return true;
            }
            case "toggle" -> {
                boolean enabled = !pickupCoresOnReloadSupplier.getAsBoolean();
                pickupCoresOnReloadSetter.accept(enabled);
                effects.success(sender, "Placed core pickup on shutdown/reload " + (enabled ? "enabled." : "disabled."));
                return true;
            }
            default -> {
                effects.error(sender, "Usage: /cores pickupcores <on|off|toggle|status>");
                return true;
            }
        }
    }

    private boolean handleClearPlacedBlocks(CommandSender sender, String[] args) {
        if (!isAdmin(sender)) {
            effects.error(sender, "No permission.");
            return true;
        }
        int removed = placedBlocks.clearAllPlacedExceptFlags(cores);
        effects.success(sender, "Cleared " + removed + " player-placed blocks (flags preserved).");
        return true;
    }

    private boolean handleOpenShop(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            effects.error(sender, "Players only.");
            return true;
        }
        if (!player.hasPermission("artifactedcore.command.shop")) {
            effects.error(player, "No permission.");
            return true;
        }
        gui.openShop(player, true);
        return true;
    }

    private boolean handleOpenItems(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            effects.error(sender, "Players only.");
            return true;
        }
        if (!player.isOp()) {
            effects.error(player, "No permission.");
            return true;
        }
        gui.openItemsCatalog(player);
        return true;
    }

    private boolean handleOpenEnderChest(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            effects.error(sender, "Players only.");
            return true;
        }
        if (!player.hasPermission("artifactedcore.command.enderchest")) {
            effects.error(player, "No permission.");
            return true;
        }
        gui.openEnderChest(player, true);
        return true;
    }

    private List<String> completeCores(String[] args) {
        if (args.length == 1) {
            return complete(args[0], List.of("pickupcores"));
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("pickupcores")) {
            return complete(args[1], List.of("on", "off", "toggle", "status"));
        }
        return List.of();
    }

    private List<String> completeEco(String[] args) {
        if (args.length == 1) {
            return complete(args[0], List.of("set", "reset", "add", "remove"));
        }
        if (args.length == 2) {
            return completeKnownPlayers(args[1]);
        }
        if (args.length == 3 && !args[0].equalsIgnoreCase("reset")) {
            return complete(args[2], List.of("1000", "10000", "1000000"));
        }
        return List.of();
    }

    private List<String> completeDevMode(String[] args) {
        if (args.length == 1) {
            return complete(args[0], List.of("on", "off", "toggle", "status"));
        }
        if (args.length == 2) {
            return completeKnownPlayers(args[1]);
        }
        return List.of();
    }

    private List<String> completeGlobalMultiplier(String[] args) {
        if (args.length == 1) {
            return complete(args[0], List.of("activate", "deactivate", "status"));
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("activate")) {
            return complete(args[1], List.of("1.5", "2", "3"));
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("activate")) {
            return complete(args[2], List.of("30m", "1h", "12h", "1d"));
        }
        return List.of();
    }

    private List<String> completeSetCoreLevel(String[] args) {
        if (args.length == 1) {
            return completeKnownPlayers(args[0]);
        }
        if (args.length == 2) {
            return complete(args[1], List.of("1", "10", "25", "50", "100"));
        }
        return List.of();
    }

    private List<String> completeSetPrestige(String[] args) {
        if (args.length == 1) {
            return completeKnownPlayers(args[0]);
        }
        if (args.length == 2) {
            return complete(args[1], List.of("0", "1", "5", "10"));
        }
        return List.of();
    }

    private List<String> completeSetPrestigePoints(String[] args) {
        if (args.length == 1) {
            return completeKnownPlayers(args[0]);
        }
        if (args.length == 2) {
            return complete(args[1], List.of("0", "1", "5", "10", "25"));
        }
        return List.of();
    }

    private void showResetPlayerDataDialog(Player player, PendingDataReset pending) {
        ActionButton confirmButton = ActionButton.builder(effects.mm(Effects.OK + "Confirm reset"))
                .width(160)
                .action(DialogAction.customClick(
                        (view, audience) -> {
                            if (audience instanceof Player target) {
                                performFullPlayerReset(target, pending);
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
                                effects.info(target, "Player data reset cancelled.");
                            }
                        },
                        ClickCallback.Options.builder().uses(1).build()
                ))
                .build();

        Dialog dialog = Dialog.create(factory -> factory.empty()
                .base(DialogBase.builder(effects.mm(Effects.WARN + "Reset " + pending.targetName + "'s data?"))
                        .canCloseWithEscape(true)
                        .afterAction(DialogBase.DialogAfterAction.CLOSE)
                        .body(List.of(DialogBody.plainMessage(
                                effects.mm(Effects.INFO + "This will fully reset balance, core, upgrades, and cooldown data."),
                                320
                        )))
                        .build())
                .type(DialogType.confirmation(confirmButton, cancelButton)));
        player.showDialog(dialog);
    }

    private List<String> completeResetPlayerData(CommandSender sender, String[] args) {
        if (args.length == 1) {
            Set<String> options = new LinkedHashSet<>(completeKnownPlayers(args[0]));
            if (isConsoleSender(sender) || pendingDataResets.containsKey(pendingResetKey(sender))) {
                options.addAll(complete(args[0], List.of("confirm", "cancel")));
            }
            return List.copyOf(options);
        }
        return List.of();
    }

    private List<String> completeKnownPlayers(String token) {
        Set<String> names = new LinkedHashSet<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            names.add(player.getName());
        }
        for (PlayerState state : data.all()) {
            OfflinePlayer offline = Bukkit.getOfflinePlayer(state.uuid);
            if (offline.getName() != null && !offline.getName().isBlank()) {
                names.add(offline.getName());
            }
        }
        return complete(token, names);
    }

    private List<String> completeOnlinePlayers(String token) {
        List<String> names = Bukkit.getOnlinePlayers().stream()
                .map(Player::getName)
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
        return complete(token, names);
    }

    private List<String> completeCoreOwners(String token) {
        Set<String> names = new LinkedHashSet<>();
        for (PlayerState state : data.all()) {
            if (state.coreLocation == null || state.coreLocation.getWorld() == null) continue;
            OfflinePlayer offline = Bukkit.getOfflinePlayer(state.uuid);
            if (offline.getName() != null && !offline.getName().isBlank()) {
                names.add(offline.getName());
            }
        }
        return complete(token, names);
    }

    private List<String> complete(String token, Iterable<String> options) {
        String prefix = token == null ? "" : token.toLowerCase(Locale.ROOT);
        List<String> matches = new java.util.ArrayList<>();
        for (String option : options) {
            if (option == null || option.isBlank()) continue;
            if (prefix.isEmpty() || option.toLowerCase(Locale.ROOT).startsWith(prefix)) {
                matches.add(option);
            }
        }
        matches.sort(String.CASE_INSENSITIVE_ORDER);
        return matches.isEmpty() ? Collections.emptyList() : matches;
    }

    private void performFullPlayerReset(CommandSender sender, PendingDataReset pending) {
        UUID targetId = pending.targetId;
        OfflinePlayer target = Bukkit.getOfflinePlayer(targetId);
        String targetName = target.getName() != null ? target.getName() : pending.targetName;

        cores.removeCoreAndRestore(targetId);

        if (devMode.isEnabled(targetId)) {
            devMode.setEnabled(targetId, false);
            persistDevMode.run();
        }

        data.resetPlayerCompletely(targetId);

        if (target.isOnline() && target.getPlayer() != null) {
            Player online = target.getPlayer();
            respawn.stopGhost(online);

            upgrades.resetWeapons(online);
            upgrades.resetBows(online);
            upgrades.resetTools(online);
            upgrades.resetArmorPiece(online, UpgradeService.ArmorPiece.HELMET);
            upgrades.resetArmorPiece(online, UpgradeService.ArmorPiece.CHESTPLATE);
            upgrades.resetArmorPiece(online, UpgradeService.ArmorPiece.LEGGINGS);
            upgrades.resetArmorPiece(online, UpgradeService.ArmorPiece.BOOTS);

            flags.ensureFlagPinned(online);
            online.updateInventory();
            online.closeInventory();
            effects.error(online, "An admin fully reset your player data.");
        }

        effects.success(sender, "Fully reset player data for " + targetName + ".");
    }

    private OfflinePlayer resolvePlayer(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) return online;

        OfflinePlayer offline = Bukkit.getOfflinePlayer(name);
        if (!offline.hasPlayedBefore() && !offline.isOnline()) return null;
        return offline;
    }

    private String displayName(OfflinePlayer p) {
        return p.getName() != null ? p.getName() : p.getUniqueId().toString();
    }

    private String pendingResetKey(CommandSender sender) {
        if (sender instanceof Player p) return "player:" + p.getUniqueId();
        return "console:" + sender.getName().toLowerCase();
    }

    private boolean isAdmin(CommandSender sender) {
        if (sender instanceof Player p) return p.isOp() || p.hasPermission("artifactedcore.admin");
        return sender.hasPermission("artifactedcore.admin") || sender.isOp();
    }

    private boolean isConsoleSender(CommandSender sender) {
        return sender instanceof ConsoleCommandSender || sender instanceof RemoteConsoleCommandSender;
    }

    private long parseDurationMillis(String input) {
        if (input == null) {
            return 0L;
        }

        String normalized = input.trim().toLowerCase(Locale.ROOT);
        if (normalized.isBlank()) {
            return 0L;
        }

        long totalMs = 0L;
        int index = 0;
        while (index < normalized.length()) {
            int start = index;
            while (index < normalized.length() && Character.isDigit(normalized.charAt(index))) {
                index++;
            }
            if (start == index || index >= normalized.length()) {
                return 0L;
            }

            long value;
            try {
                value = Long.parseLong(normalized.substring(start, index));
            } catch (NumberFormatException ex) {
                return 0L;
            }

            char unit = normalized.charAt(index++);
            long factor = switch (unit) {
                case 's' -> 1000L;
                case 'm' -> 60_000L;
                case 'h' -> 3_600_000L;
                case 'd' -> 86_400_000L;
                default -> 0L;
            };
            if (factor <= 0L) {
                return 0L;
            }

            long addition;
            try {
                addition = Math.multiplyExact(value, factor);
                totalMs = Math.addExact(totalMs, addition);
            } catch (ArithmeticException ex) {
                return Long.MAX_VALUE;
            }
        }

        return totalMs;
    }

    private static final class PendingDataReset {
        private final UUID targetId;
        private final String targetName;
        private final long expiresAtMs;

        private PendingDataReset(UUID targetId, String targetName, long expiresAtMs) {
            this.targetId = targetId;
            this.targetName = targetName;
            this.expiresAtMs = expiresAtMs;
        }
    }
}
