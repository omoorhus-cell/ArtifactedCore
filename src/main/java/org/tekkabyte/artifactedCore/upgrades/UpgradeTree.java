package org.tekkabyte.artifactedCore.upgrades;

import org.bukkit.entity.Player;
import org.tekkabyte.artifactedCore.data.PlayerState;

import java.util.List;

public interface UpgradeTree {
    List<UpgradeOption> nextOptions(PlayerState st);
    void purchase(Player p, PlayerState st, String optionId);

    default UpgradeOption completedOption(PlayerState st) {
        return null;
    }

    default int[] yellowPaneSlots() {
        return new int[0];
    }

    default int[] redPaneSlots(PlayerState st) {
        return new int[0];
    }

    default int[] orangePaneSlots(PlayerState st) {
        return new int[0];
    }

    default int[] limePaneSlots(PlayerState st) {
        return new int[0];
    }
}
