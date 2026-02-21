package org.tekkabyte.artifactedCore.commands;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.tekkabyte.artifactedCore.core.CoreService;
import org.tekkabyte.artifactedCore.core.DevModeService;
import org.tekkabyte.artifactedCore.core.PlacedBlockService;
import org.tekkabyte.artifactedCore.core.RespawnService;
import org.tekkabyte.artifactedCore.data.DataService;
import org.tekkabyte.artifactedCore.data.PlayerState;
import org.tekkabyte.artifactedCore.economy.EconomyService;
import org.tekkabyte.artifactedCore.effects.Effects;
import org.tekkabyte.artifactedCore.flag.FlagItemService;
import org.tekkabyte.artifactedCore.upgrades.UpgradeService;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public final class CoreCommands implements CommandExecutor {
    private final EconomyService economy;
    private final DataService data;
    private final CoreService cores;
    private final PlacedBlockService placedBlocks;
    private final FlagItemService flags;
    private final Effects effects;
    private final UpgradeService upgrades;
    private final DevModeService devMode;
    private final RespawnService respawn;
    private final Runnable persistDevMode;

    public CoreCommands(EconomyService economy, DataService data, CoreService cores, PlacedBlockService placedBlocks, FlagItemService flags, Effects effects, UpgradeService upgrades, DevModeService devMode, RespawnService respawn, Runnable persistDevMode) {
        this.economy = economy;
        this.data = data;
        this.cores = cores;
        this.placedBlocks = placedBlocks;
        this.flags = flags;
        this.effects = effects;
        this.upgrades = upgrades;
        this.devMode = devMode;
        this.respawn = respawn;
        this.persistDevMode = persistDevMode;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String name = command.getName().toLowerCase();
        return switch (name) {
            case "balance" -> handleBalance(sender, args);
            case "baltop" -> handleBaltop(sender, args);
            case "eco" -> handleEco(sender, args);
            case "removecore" -> handleRemoveCore(sender, args);
            case "reloadinv" -> handleReloadInventory(sender, args);
            case "clearplacedblocks" -> handleClearPlacedBlocks(sender, args);
            case "devmode" -> handleDevMode(sender, args);
            default -> false;
        };
    }

    private boolean handleDevMode(CommandSender sender, String[] args) {
        if (!isAdmin(sender)) {
            sender.sendMessage(effects.mm(Effects.ERR + "No permission."));
            return true;
        }

        String sub = args.length == 0 ? "toggle" : args[0].toLowerCase();
        OfflinePlayer target = null;
        if (args.length >= 2) {
            target = resolvePlayer(args[1]);
            if (target == null) {
                sender.sendMessage(effects.mm(Effects.ERR + "Player not found."));
                return true;
            }
        } else if (sender instanceof Player player) {
            target = player;
        }

        if (target == null) {
            sender.sendMessage(effects.mm(Effects.ERR + "Usage: /devmode [on|off|toggle|status] [player]"));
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
                sender.sendMessage(effects.mm(enabled
                        ? Effects.OK + "Dev mode enabled for " + targetName + "."
                        : Effects.OK + "Dev mode disabled for " + targetName + "."));
                return true;
            }
            case "on" -> {
                devMode.setEnabled(targetId, true);
                persistDevMode.run();
                if (target.isOnline() && target.getPlayer() != null) {
                    respawn.stopGhost(target.getPlayer());
                }
                sender.sendMessage(effects.mm(Effects.OK + "Dev mode enabled for " + targetName + "."));
                return true;
            }
            case "off" -> {
                devMode.setEnabled(targetId, false);
                persistDevMode.run();
                sender.sendMessage(effects.mm(Effects.OK + "Dev mode disabled for " + targetName + "."));
                return true;
            }
            case "status" -> {
                sender.sendMessage(effects.mm(Effects.MAIN + "Dev mode for " + targetName + " is currently " + (devMode.isEnabled(targetId) ? Effects.OK + "ON" : Effects.ERR + "OFF")));
                return true;
            }
            default -> {
                sender.sendMessage(effects.mm(Effects.ERR + "Usage: /devmode [on|off|toggle|status] [player]"));
                return true;
            }
        }
    }

    private boolean handleBalance(CommandSender sender, String[] args) {
        if (args.length >= 1) {
            OfflinePlayer target = resolvePlayer(args[0]);
            if (target == null) {
                sender.sendMessage(effects.mm(Effects.ERR + "Player not found."));
                return true;
            }
            sender.sendMessage(effects.mm(
                    Effects.MAIN + displayName(target) + " balance: " + Effects.MONEY + economy.getFormattedBalance(target.getUniqueId())
            ));
            return true;
        }

        if (!(sender instanceof Player p)) {
            sender.sendMessage("Usage: /balance <player>");
            return true;
        }

        p.sendMessage(effects.mm(Effects.MAIN + "Balance: " + Effects.MONEY + economy.getFormattedBalance(p.getUniqueId())));
        return true;
    }

    private boolean handleEco(CommandSender sender, String[] args) {
        if (!isAdmin(sender)) {
            sender.sendMessage(effects.mm(Effects.ERR + "No permission."));
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(effects.mm(Effects.ERR + "Usage: /eco <set|reset|add|remove> <player> [amount]"));
            return true;
        }

        String sub = args[0].toLowerCase();
        OfflinePlayer target = resolvePlayer(args[1]);
        if (target == null) {
            sender.sendMessage(effects.mm(Effects.ERR + "Player not found."));
            return true;
        }

        UUID targetId = target.getUniqueId();
        switch (sub) {
            case "reset" -> {
                economy.set(targetId, 0L);
                sender.sendMessage(effects.mm(Effects.OK + "Reset " + displayName(target) + " balance to " + Effects.MONEY + economy.getFormattedBalance(targetId)));
                if (target.isOnline() && target.getPlayer() != null) {
                    target.getPlayer().sendMessage(effects.mm(Effects.MAIN + "Your balance was reset to " + Effects.MONEY + economy.getFormattedBalance(targetId)));
                }
                return true;
            }
            case "set", "add", "remove" -> {
                if (args.length < 3) {
                    sender.sendMessage(effects.mm(Effects.ERR + "Usage: /eco " + sub + " <player> <amount>"));
                    return true;
                }
                long amount;
                try {
                    amount = Long.parseLong(args[2].replace(",", ""));
                } catch (Exception ex) {
                    sender.sendMessage(effects.mm(Effects.ERR + "Amount must be a whole number."));
                    return true;
                }
                if (amount < 0) {
                    sender.sendMessage(effects.mm(Effects.ERR + "Amount must be 0 or greater."));
                    return true;
                }

                if ("set".equals(sub)) economy.set(targetId, amount);
                else if ("add".equals(sub)) economy.add(targetId, amount);
                else economy.subtract(targetId, amount);

                sender.sendMessage(effects.mm(Effects.OK + "Updated " + displayName(target) + " balance: " + Effects.MONEY + economy.getFormattedBalance(targetId)));
                if (target.isOnline() && target.getPlayer() != null) {
                    target.getPlayer().sendMessage(effects.mm(Effects.MAIN + "Your balance is now " + Effects.MONEY + economy.getFormattedBalance(targetId)));
                }
                return true;
            }
            default -> {
                sender.sendMessage(effects.mm(Effects.ERR + "Usage: /eco <set|reset|add|remove> <player> [amount]"));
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
                sender.sendMessage(effects.mm(Effects.ERR + "Usage: /baltop [page]"));
                return true;
            }
            if (page <= 0) {
                sender.sendMessage(effects.mm(Effects.ERR + "Page must be 1 or greater."));
                return true;
            }
        }

        List<PlayerState> ranked = data.all().stream()
                .sorted(Comparator.comparingLong((PlayerState st) -> st.balance).reversed())
                .toList();

        if (ranked.isEmpty()) {
            sender.sendMessage(effects.mm(Effects.ERR + "No balances found."));
            return true;
        }

        final int pageSize = 10;
        int totalPages = Math.max(1, (ranked.size() + pageSize - 1) / pageSize);
        if (page > totalPages) page = totalPages;

        int start = (page - 1) * pageSize;
        int end = Math.min(start + pageSize, ranked.size());

        sender.sendMessage(effects.mm("&#ffac11⛃ Top Balances ⛃ &#ffd857(" + page + "/" + totalPages + ")"));
        for (int i = start; i < end; i++) {
            PlayerState st = ranked.get(i);
            OfflinePlayer target = Bukkit.getOfflinePlayer(st.uuid);
            sender.sendMessage(effects.mm(
                    Effects.OK + "&#ffac11#" + (i + 1) + " &f" + displayName(target) + "&8: &#ffd857" + EconomyService.formatMoney(st.balance) + " &#ffac11⛃"
            ));
        }
        return true;
    }

    private boolean handleRemoveCore(CommandSender sender, String[] args) {
        if (!isAdmin(sender)) {
            sender.sendMessage(effects.mm(Effects.ERR + "No permission."));
            return true;
        }
        if (args.length < 1) {
            sender.sendMessage(effects.mm(Effects.ERR + "Usage: /removecore <player>"));
            return true;
        }

        OfflinePlayer target = resolvePlayer(args[0]);
        if (target == null) {
            sender.sendMessage(effects.mm(Effects.ERR + "Player not found."));
            return true;
        }

        var loc = cores.getCoreLocation(target.getUniqueId());
        if (loc == null) {
            sender.sendMessage(effects.mm(Effects.ERR + "That player has no core placed."));
            return true;
        }

        var block = loc.getBlock();
        cores.removeCoreAndRestore(target.getUniqueId());
        if (target.isOnline() && target.getPlayer() != null) {
            flags.ensureFlagPinned(target.getPlayer());
            target.getPlayer().sendMessage(effects.mm(Effects.ERR + "An admin removed your core."));
        }

        sender.sendMessage(effects.mm(Effects.OK + "Removed core for " + displayName(target) + "."));
        return true;
    }

    private boolean handleReloadInventory(CommandSender sender, String[] args) {
        if (!isAdmin(sender)) {
            sender.sendMessage(effects.mm(Effects.ERR + "No permission."));
            return true;
        }

        Player target;
        if (args.length >= 1) {
            target = Bukkit.getPlayerExact(args[0]);
            if (target == null) {
                sender.sendMessage(effects.mm(Effects.ERR + "That player must be online."));
                return true;
            }
        } else {
            if (!(sender instanceof Player p)) {
                sender.sendMessage(effects.mm(Effects.ERR + "Usage: /reloadinv <player>"));
                return true;
            }
            target = p;
        }

        upgrades.synchronizeOwnedItems(target);
        flags.ensureFlagPinned(target);
        target.updateInventory();

        sender.sendMessage(effects.mm(Effects.OK + "Reloaded inventory for " + target.getName() + "."));
        if (sender != target) {
            target.sendMessage(effects.mm(Effects.OK + "Your inventory was reloaded by an admin."));
        }
        return true;
    }

    private boolean handleClearPlacedBlocks(CommandSender sender, String[] args) {
        if (!isAdmin(sender)) {
            sender.sendMessage(effects.mm(Effects.ERR + "No permission."));
            return true;
        }
        int removed = placedBlocks.clearAllPlacedExceptFlags(cores);
        sender.sendMessage(effects.mm(Effects.OK + "Cleared " + removed + " player-placed blocks (flags preserved)."));
        return true;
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

    private boolean isAdmin(CommandSender sender) {
        if (sender instanceof Player p) return p.isOp() || p.hasPermission("artifactedcore.admin");
        return sender.hasPermission("artifactedcore.admin") || sender.isOp();
    }
}
