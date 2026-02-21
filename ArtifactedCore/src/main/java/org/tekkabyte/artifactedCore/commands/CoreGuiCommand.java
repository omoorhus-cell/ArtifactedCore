package org.tekkabyte.artifactedCore.commands;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.tekkabyte.artifactedCore.data.DataService;
import org.tekkabyte.artifactedCore.gui.GuiManager;

public final class CoreGuiCommand implements CommandExecutor {

    private final DataService data;
    private final GuiManager gui;

    public CoreGuiCommand(DataService data, GuiManager gui) {
        this.data = data;
        this.gui = gui;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Players only.");
            return true;
        }

        var state = data.get(player.getUniqueId());
        if (state.coreLocation == null || state.coreLocation.getWorld() == null) {
            player.sendMessage("You do not have a core placed.");
            return true;
        }

        gui.openCore(player, state.coreLocation.getBlock());
        return true;
    }
}
