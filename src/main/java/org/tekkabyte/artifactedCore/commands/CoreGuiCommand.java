package org.tekkabyte.artifactedCore.commands;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.tekkabyte.artifactedCore.data.DataService;
import org.tekkabyte.artifactedCore.effects.Effects;
import org.tekkabyte.artifactedCore.gui.GuiManager;

public final class CoreGuiCommand implements CommandExecutor {

    private final DataService data;
    private final GuiManager gui;
    private final Effects effects;

    public CoreGuiCommand(DataService data, GuiManager gui, Effects effects) {
        this.data = data;
        this.gui = gui;
        this.effects = effects;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            effects.error(sender, "Players only.");
            return true;
        }

        var state = data.get(player.getUniqueId());
        if (state.coreLocation == null || state.coreLocation.getWorld() == null) {
            effects.error(player, "You do not have a core placed.");
            return true;
        }

        gui.openCore(player, state.coreLocation.getBlock());
        return true;
    }
}
