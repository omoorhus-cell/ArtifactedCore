package org.tekkabyte.artifactedCore.effects;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.tekkabyte.artifactedCore.util.TextStyles;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class Effects {
    public static final String MAIN  = "<#53CFFF>";
    public static final String OK    = "<#54F48C>";
    public static final String ERR   = "<#F84040>";
    public static final String MONEY = "<#8bf485>";

    private final Plugin plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    private final Map<UUID, Long> actionbarLockUntil = new HashMap<>();

    public Effects(Plugin plugin) {
        this.plugin = plugin;
    }

    public Plugin plugin() {
        return plugin;
    }

    public Component mm(String s) {
        return mm.deserialize(TextStyles.toMiniMessage(s)).decoration(TextDecoration.ITALIC, false);
    }


    public void actionbarPassive(Player p, String mmText) {}


    public void actionbarPriority(Player p, String mmText) {}


    public void actionbarPriority(Player p, String mmText, long lockMs) {}

    public void actionbarIncome(Player p, String mmText) {
        long now = System.currentTimeMillis();
        long until = actionbarLockUntil.getOrDefault(p.getUniqueId(), 0L);
        if (now < until) return;
        p.sendActionBar(mm(mmText));
    }

    public void actionbarRaidMoney(Player p, String mmText, long lockMs) {
        long now = System.currentTimeMillis();
        actionbarLockUntil.put(p.getUniqueId(), now + Math.max(0L, lockMs));
        p.sendActionBar(mm(mmText));
    }

    public void title(Player p, String title, String subtitle) {
        p.showTitle(net.kyori.adventure.title.Title.title(
                mm(title),
                mm(subtitle)
        ));
    }

    public void error(Player p, String msg) {
        p.sendMessage(mm(ERR + "❌ " + msg));
        p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.8f, 0.6f);
    }

    public void success(Player p, String msg) {
        p.sendMessage(mm("&a\u2714 " + msg));
        p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 1.4f);
    }
}
