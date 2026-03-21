package org.tekkabyte.artifactedCore.gui;

import org.bukkit.Bukkit;
import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.block.banner.Pattern;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.meta.BannerMeta;
import org.tekkabyte.artifactedCore.effects.Effects;
import org.tekkabyte.artifactedCore.integration.TeamsIntegration.TeamView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class TeamsGui {
    private static final int OVERVIEW_SLOT = 4;
    private static final int PROGRESS_SLOT = 20;
    private static final int MEMBERS_SLOT = 22;
    private static final int ACTION_SLOT = 24;
    private static final int PRIMARY_INPUT_SLOT = 29;
    private static final int SECONDARY_INPUT_SLOT = 31;
    private static final int TERTIARY_INPUT_SLOT = 33;
    private static final int BACK_SLOT = 36;
    private static final int ADOPT_FLAG_SLOT = 40;

    private final GuiManager manager;

    public TeamsGui(GuiManager manager) {
        this.manager = manager;
    }

    public Inventory build(GuiManager.GuiHolder holder, Player player) {
        Inventory inv = GuiUtil.createGuiInventory(holder, 45, Effects.MAIN + "&a&lTEAMS");
        TeamView view = manager.teams().viewFor(player);

        inv.setItem(OVERVIEW_SLOT, overviewItem(view, resolveLeader(view.leaderName())));
        inv.setItem(PROGRESS_SLOT, progressItem(view));
        inv.setItem(MEMBERS_SLOT, membersItem(view));
        inv.setItem(ACTION_SLOT, actionItem(view));
        inv.setItem(PRIMARY_INPUT_SLOT, primaryInputItem(view));
        inv.setItem(SECONDARY_INPUT_SLOT, secondaryInputItem(view));
        inv.setItem(TERTIARY_INPUT_SLOT, tertiaryInputItem(view));
        inv.setItem(ADOPT_FLAG_SLOT, adoptLeaderFlagItem(player, view));
        inv.setItem(BACK_SLOT, GuiUtil.backButton(Effects.MAIN, Effects.MAIN));

        return inv;
    }

    public void onClick(Player player, InventoryClickEvent event) {
        int slot = event.getRawSlot();
        TeamView view = manager.teams().viewFor(player);

        switch (slot) {
            case BACK_SLOT -> manager.backToCoreOrClose(player);
            case PROGRESS_SLOT -> {
                if (!view.available()) {
                    manager.effects().error(player, "Teams plugin is not available.");
                    return;
                }
                if (!view.hasTeam()) {
                    manager.effects().error(player, "Join or create a team first.");
                    return;
                }
                Boolean enabled = manager.teams().toggleTeamChat(player.getUniqueId());
                if (enabled == null) {
                    manager.effects().error(player, "Could not toggle team chat.");
                    return;
                }
                manager.effects().success(player, enabled ? "Team chat enabled." : "Team chat disabled.");
                manager.openTeams(player);
            }
            case ACTION_SLOT -> {
                if (!view.available()) {
                    manager.effects().error(player, "Teams plugin is not available.");
                    return;
                }
                if (!view.hasTeam()) {
                    return;
                }
                if (!manager.teams().leaveTeam(player)) {
                    manager.effects().error(player, "Could not update your team.");
                    return;
                }
                player.closeInventory();
            }
            case PRIMARY_INPUT_SLOT -> handlePrimaryInput(player, view);
            case SECONDARY_INPUT_SLOT -> handleSecondaryInput(player, view);
            case TERTIARY_INPUT_SLOT -> handleTertiaryInput(player, view);
            case ADOPT_FLAG_SLOT -> handleAdoptLeaderFlag(player, view);
            default -> {
            }
        }
    }

    private void handlePrimaryInput(Player player, TeamView view) {
        if (!view.available()) {
            manager.effects().error(player, "Teams plugin is not available.");
            return;
        }

        manager.openTeamsInput(player, view.hasTeam()
                ? GuiManager.TeamsInputMode.INVITE_PLAYER
                : GuiManager.TeamsInputMode.CREATE_TEAM);
    }

    private void handleSecondaryInput(Player player, TeamView view) {
        if (!view.available()) {
            manager.effects().error(player, "Teams plugin is not available.");
            return;
        }

        if (!view.hasTeam()) {
            if (!manager.teams().joinTeam(player)) {
                manager.effects().error(player, "Could not process team join.");
                return;
            }
            player.closeInventory();
            manager.effects().plugin().getServer().getScheduler().runTaskLater(
                    manager.effects().plugin(),
                    () -> {
                        if (player.isOnline()) {
                            manager.openTeams(player);
                        }
                    },
                    20L
            );
            return;
        }

        manager.openTeamsInput(player, GuiManager.TeamsInputMode.VIEW_TEAM_INFO);
    }

    private void handleTertiaryInput(Player player, TeamView view) {
        if (!view.available()) {
            manager.effects().error(player, "Teams plugin is not available.");
            return;
        }

        if (!view.hasTeam()) {
            manager.openTeamsInput(player, GuiManager.TeamsInputMode.VIEW_TEAM_INFO);
            return;
        }

        if (!"LEADER".equalsIgnoreCase(view.playerRole())) {
            manager.effects().error(player, "Only team leaders can kick players.");
            return;
        }

        manager.openTeamsInput(player, GuiManager.TeamsInputMode.KICK_PLAYER);
    }

    private void handleAdoptLeaderFlag(Player player, TeamView view) {
        if (!view.available()) {
            manager.effects().error(player, "Teams plugin is not available.");
            return;
        }
        if (!view.hasTeam()) {
            manager.effects().error(player, "Join or create a team first.");
            return;
        }
        if (!manager.canOpenFlagCustomization(player)) {
            manager.effects().error(player, "You do not have permission to use flag customization.");
            return;
        }

        OfflinePlayer leader = resolveLeader(view.leaderName());
        if (leader == null) {
            manager.effects().error(player, "Could not find your team leader's saved banner style.");
            return;
        }

        DyeColor leaderColor = manager.flags().getBannerColor(leader.getUniqueId());
        List<Pattern> leaderPatterns = manager.flags().getPatterns(leader.getUniqueId());
        manager.flags().setAppearance(player.getUniqueId(), leaderColor, leaderPatterns);
        manager.flags().ensureFlagPinned(player);
        manager.cores().refreshPlacedCoreAppearance(player.getUniqueId());
        manager.cores().refreshPlacedCoreAppearanceSoon(player.getUniqueId());
        player.updateInventory();
        manager.effects().success(player, "Copied " + safe(view.leaderName()) + "'s flag style.");
        manager.openTeams(player);
    }

    private OfflinePlayer resolveLeader(String leaderName) {
        if (leaderName == null || leaderName.isBlank()) {
            return null;
        }

        Player online = Bukkit.getPlayerExact(leaderName.trim());
        if (online != null) {
            return online;
        }

        OfflinePlayer offline = Bukkit.getOfflinePlayer(leaderName.trim());
        if (!offline.hasPlayedBefore() && !offline.isOnline()) {
            return null;
        }
        return offline;
    }

    private org.bukkit.inventory.ItemStack overviewItem(TeamView view, OfflinePlayer leader) {
        if (!view.available()) {
            return GuiUtil.button(
                    Material.BARRIER,
                    "&#EF4444&lTEAMS OFFLINE",
                    List.of(
                            "&7",
                            "&#F87171ℹ &fThe Teams plugin is not loaded",
                            "&#F87171ℹ &fThis menu will work once it is enabled"
                    )
            );
        }

        if (!view.hasTeam()) {
            return GuiUtil.button(
                    Material.WHITE_BANNER,
                    "&#F8FAFC&lNO TEAM",
                    List.of(
                            "&7",
                            "&#94A3B8ℹ &fYou are not currently in a team",
                            "&aℹ &fUse /teams create <name> to make one",
                            "&aℹ &fOr accept an invite from this menu"
                    )
            );
        }

        List<String> lore = new ArrayList<>();
        lore.add("&7");
        lore.add("&aℹ &fName &7- &a" + safe(view.teamName()));
        lore.add("&aℹ &fLeader &7- &a" + safe(view.leaderName()));
        lore.add("&aℹ &fYour role &7- &a" + prettyRole(view.playerRole()));
        lore.add("&aℹ &fMembers &7- &a" + view.memberCount() + "&7/&a" + Math.max(0, view.maxMembers()));
        lore.add("&aℹ &fLevel &7- &a" + Math.max(0, view.level()));
        lore.add("&aℹ &fXP &7- &a" + view.xp() + "&7/&a" + Math.max(view.xp(), view.nextLevelXp()));
        lore.add("&aℹ &fK/D &7- &a" + view.totalKills() + "&7/&c" + view.totalDeaths());
        if (leader != null) {
            return leaderFlagButton(
                    manager.flags().getBannerColor(leader.getUniqueId()),
                    manager.flags().getPatterns(leader.getUniqueId()),
                    "&a&lTEAM OVERVIEW",
                    lore
            );
        }
        return GuiUtil.button(Material.GREEN_BANNER, "&a&lTEAM OVERVIEW", lore);
    }

    private static org.bukkit.inventory.ItemStack progressItem(TeamView view) {
        if (!view.available()) {
            return GuiUtil.button(
                    Material.GRAY_DYE,
                    "&#94A3B8&lUNAVAILABLE",
                    List.of("&7", "&#94A3B8ℹ &fTeams plugin is offline")
            );
        }

        if (!view.hasTeam()) {
            return GuiUtil.button(
                    Material.GRAY_DYE,
                    "&#94A3B8&lTEAM CHAT LOCKED",
                    List.of(
                            "&7",
                            "&#94A3B8ℹ &fJoin or create a team first",
                            "&7",
                            "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ"
                    )
            );
        }

        return GuiUtil.button(
                view.teamChatEnabled() ? Material.GLOW_INK_SAC : Material.INK_SAC,
                view.teamChatEnabled() ? "&a&lTEAM CHAT ON" : "&#94A3B8&lTEAM CHAT OFF",
                List.of("&7", "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ")
        );
    }

    private static org.bukkit.inventory.ItemStack membersItem(TeamView view) {
        if (!view.available()) {
            return GuiUtil.button(
                    Material.BOOK,
                    "&#94A3B8&lTEAM MEMBERS",
                    List.of("&7", "&#94A3B8ℹ &fNo data available")
            );
        }

        List<String> lore = new ArrayList<>();
        lore.add("&7");
        for (String member : view.members()) {
            boolean leader = member != null && member.equalsIgnoreCase(view.leaderName());
            lore.add((leader ? "&#FDE68Aℹ &e" : "&#F8FAFCℹ &f") + safe(member));
        }
        lore.add("&7");
        lore.add("&#94A3B8ℹ &fLeader is highlighted in gold");
        return GuiUtil.button(Material.BOOK, "&#60A5FA&lTEAM MEMBERS", lore);
    }

    private static org.bukkit.inventory.ItemStack actionItem(TeamView view) {
        if (!view.available()) {
            return GuiUtil.button(
                    Material.BARRIER,
                    "&#EF4444&lDISABLED",
                    List.of("&7", "&#F87171ℹ &fTeams plugin is offline")
            );
        }

        if (!view.hasTeam()) {
            return GuiUtil.button(
                    Material.GRAY_DYE,
                    "&#94A3B8&lTEAM STATUS",
                    List.of(
                            "&7",
                            "&#94A3B8ℹ &fUse the buttons below to create",
                            "&#94A3B8ℹ &fjoin, or look up a team"
                    )
            );
        }

        boolean leader = "LEADER".equalsIgnoreCase(view.playerRole());
        return GuiUtil.button(
                Material.BARRIER,
                leader ? "&#EF4444&lDISBAND TEAM" : "&#EF4444&lLEAVE TEAM",
                List.of(
                        "&7",
                        leader
                                ? "&#F87171ℹ &fAs leader, this will disband the team"
                                : "&#F87171ℹ &fLeave your current team",
                        "&7",
                        "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ"
                )
        );
    }

    private static org.bukkit.inventory.ItemStack primaryInputItem(TeamView view) {
        if (!view.available()) {
            return GuiUtil.button(Material.GRAY_DYE, "&#94A3B8&lINPUT OFFLINE", List.of("&7", "&#94A3B8- &fTeams plugin is offline"));
        }

        if (!view.hasTeam()) {
            return GuiUtil.button(
                    Material.NAME_TAG,
                    "&a&lCREATE TEAM",
                    List.of(
                            "&7",
                            "&aℹ &fType the team name",
                            "&7",
                            "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ"
                    )
            );
        }

        return GuiUtil.button(
                Material.PLAYER_HEAD,
                "&#60A5FA&lINVITE PLAYER",
                List.of(
                        "&7",
                        "&#60A5FAℹ &fType the player name to invite",
                        "&7",
                        "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ"
                )
        );
    }

    private static org.bukkit.inventory.ItemStack secondaryInputItem(TeamView view) {
        if (!view.available()) {
            return GuiUtil.button(Material.GRAY_DYE, "&#94A3B8&lUNAVAILABLE", List.of("&7", "&#94A3B8- &fTeams plugin is offline"));
        }

        if (!view.hasTeam()) {
            return GuiUtil.button(
                    Material.LIME_DYE,
                    "&a&lJOIN INVITE",
                    List.of(
                            "&7",
                            "&aℹ &fAccept a pending invite immediately",
                            "&7",
                            "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ"
                    )
            );
        }

        return GuiUtil.button(
                Material.BOOK,
                "&#FDE68A&lLOOK UP TEAM",
                List.of("&7", "&#FDE68Aℹ &fType a team name")
        );
    }

    private static org.bukkit.inventory.ItemStack tertiaryInputItem(TeamView view) {
        if (!view.available()) {
            return GuiUtil.button(Material.GRAY_DYE, "&#94A3B8&lUNAVAILABLE", List.of("&7", "&#94A3B8- &fTeams plugin is offline"));
        }

        if (!view.hasTeam()) {
            return GuiUtil.button(
                    Material.BOOK,
                    "&#FDE68A&lLOOK UP TEAM",
                    List.of("&7", "&#FDE68Aℹ &fType a team name", "", "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ")
            );
        }

        if (!"LEADER".equalsIgnoreCase(view.playerRole())) {
            return GuiUtil.button(
                    Material.GRAY_DYE,
                    "&#94A3B8&lKICK LOCKED",
                    List.of("&7", "&#94A3B8ℹ &fOnly the team leader can kick players", "", "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ")
            );
        }

        return GuiUtil.button(
                Material.BARRIER,
                "&#EF4444&lKICK PLAYER",
                List.of("&7", "&#EF4444ℹ &fType the player name to kick", "&7", "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ")
        );
    }

    private org.bukkit.inventory.ItemStack adoptLeaderFlagItem(Player player, TeamView view) {
        if (!view.available()) {
            return GuiUtil.button(
                    Material.GRAY_DYE,
                    "&#94A3B8&lFLAG SYNC OFFLINE",
                    List.of("&7", "&#94A3B8ℹ &fTeams plugin is offline")
            );
        }

        if (!view.hasTeam()) {
            return GuiUtil.button(
                    Material.GRAY_DYE,
                    "&#94A3B8&lLEADER FLAG LOCKED",
                    List.of("&7", "&#94A3B8ℹ &fJoin or create a team first")
            );
        }

        if (!manager.canOpenFlagCustomization(player)) {
            return GuiUtil.button(
                Material.GRAY_DYE,
                "&#94A3B8&lFLAG ADOPT LOCKED",
                    List.of("&7", "&#94A3B8ℹ &fRequires the flag customizer permission")
            );
        }

        return GuiUtil.button(
                Material.LOOM,
                "&#53CFFF&lADOPT TEAM FLAG",
                List.of(
                        "&7",
                        "&#53CFFFℹ &fCopy your team leader's saved flag style",
                        "&7",
                        "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ"
                )
        );
    }

    private org.bukkit.inventory.ItemStack leaderFlagButton(DyeColor color, List<Pattern> patterns, String title, List<String> lore) {
        org.bukkit.inventory.ItemStack item = ItemBuilder.of(manager.flags().bannerMaterial(color))
                .displayName(title)
                .lore(lore)
                .flags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_ADDITIONAL_TOOLTIP)
                .build();

        if (item.getItemMeta() instanceof BannerMeta meta) {
            meta.setPatterns(patterns == null ? List.of() : List.copyOf(patterns));
            item.setItemMeta(meta);
        }
        return item;
    }

    private static org.bukkit.inventory.ItemStack helpItem(TeamView view) {
        if (!view.available()) {
            return GuiUtil.button(
                    Material.COMPASS,
                    "&#94A3B8&lREFRESH",
                    List.of("&7", "&#94A3B8ℹ &fTeams plugin is offline", "&7", "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ")
            );
        }

        return GuiUtil.button(
                Material.COMPASS,
                "&#60A5FA&lHELP / REFRESH",
                List.of(
                        "&7",
                        view.hasTeam()
                                ? "&#60A5FAℹ &fSend team management help to chat"
                                : "&#60A5FAℹ &fSend team setup help to chat",
                        "&#60A5FAℹ &fReopen this menu to refresh data",
                        "&7",
                        "&7⮩ ᴄʟɪᴄᴋ ᴍᴇ"
                )
        );
    }

    private static String prettyRole(String role) {
        String raw = safe(role);
        if (raw.isBlank()) {
            return "Unknown";
        }
        String normalized = raw.toLowerCase(Locale.ROOT).replace('_', ' ');
        return Character.toUpperCase(normalized.charAt(0)) + normalized.substring(1);
    }

    private static String safe(String value) {
        return value == null || value.isBlank() ? "Unknown" : value;
    }
}
