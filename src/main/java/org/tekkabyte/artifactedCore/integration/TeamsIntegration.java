package org.tekkabyte.artifactedCore.integration;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public final class TeamsIntegration {
    private final Plugin owner;

    public TeamsIntegration(Plugin owner) {
        this.owner = owner;
    }

    public boolean isAvailable() {
        return teamsPlugin() != null;
    }

    public UUID teamIdFor(UUID playerId) {
        Plugin teamsPlugin = teamsPlugin();
        if (teamsPlugin == null || playerId == null) {
            return null;
        }

        try {
            Object teamManager = invoke(teamsPlugin, "getTeamManager");
            Object teamId = invoke(teamManager, "getPlayerTeamIdSync", new Class<?>[]{UUID.class}, playerId);
            return teamId instanceof UUID uuid ? uuid : null;
        } catch (ReflectiveOperationException ex) {
            owner.getLogger().warning("Teams integration failed to read player team: " + ex.getMessage());
            return null;
        }
    }

    public boolean sameTeam(UUID firstPlayerId, UUID secondPlayerId) {
        if (firstPlayerId == null || secondPlayerId == null || firstPlayerId.equals(secondPlayerId)) {
            return firstPlayerId != null && firstPlayerId.equals(secondPlayerId);
        }

        UUID firstTeamId = teamIdFor(firstPlayerId);
        if (firstTeamId == null) {
            return false;
        }
        UUID secondTeamId = teamIdFor(secondPlayerId);
        return firstTeamId.equals(secondTeamId);
    }

    public TeamView viewFor(Player player) {
        if (player == null) {
            return TeamView.unavailable();
        }

        Plugin teamsPlugin = teamsPlugin();
        if (teamsPlugin == null) {
            return TeamView.unavailable();
        }

        try {
            Object teamManager = invoke(teamsPlugin, "getTeamManager");
            UUID playerId = player.getUniqueId();
            UUID teamId = (UUID) invoke(teamManager, "getPlayerTeamIdSync", new Class<?>[]{UUID.class}, playerId);
            boolean teamChatEnabled = isTeamChatEnabled(playerId);
            if (teamId == null) {
                return TeamView.noTeam(teamChatEnabled);
            }

            Object team = invoke(teamManager, "getTeamByIdSync", new Class<?>[]{UUID.class}, teamId);
            if (team == null) {
                return TeamView.noTeam(teamChatEnabled);
            }

            String teamName = stringValue(invoke(team, "getName"));
            String tag = stringValue(invoke(team, "getTag"));
            long xp = longValue(invoke(team, "getXp"));
            int level = intValue(invoke(team, "getLevel"));
            int totalKills = intValue(invoke(team, "getTotalKills"));
            int totalDeaths = intValue(invoke(team, "getTotalDeaths"));
            String leaderName = stringValue(invoke(teamManager, "getLeaderNameSync", new Class<?>[]{UUID.class}, teamId));
            String playerRole = stringValue(invoke(teamManager, "getPlayerRoleSync", new Class<?>[]{UUID.class}, playerId));

            @SuppressWarnings("unchecked")
            List<String> members = (List<String>) invoke(teamManager, "getMemberNamesSync", new Class<?>[]{UUID.class}, teamId);
            int maxMembers = intValue(invoke(teamManager, "getTeamMaxSizeSync", new Class<?>[]{UUID.class}, teamId));

            Object levelManager = invoke(teamsPlugin, "getLevelManager");
            int maxLevel = intValue(invoke(levelManager, "getMaxLevel"));
            long nextLevelXp = level >= maxLevel
                    ? xp
                    : longValue(invoke(levelManager, "xpRequiredForLevel", new Class<?>[]{int.class}, level + 1));

            return TeamView.inTeam(
                    teamName,
                    tag,
                    leaderName,
                    playerRole,
                    xp,
                    nextLevelXp,
                    level,
                    maxLevel,
                    totalKills,
                    totalDeaths,
                    members == null ? List.of() : List.copyOf(members),
                    maxMembers,
                    teamChatEnabled
            );
        } catch (ReflectiveOperationException ex) {
            owner.getLogger().warning("Teams integration failed to load team view: " + ex.getMessage());
            return TeamView.unavailable();
        }
    }

    public Boolean toggleTeamChat(UUID playerId) {
        Plugin teamsPlugin = teamsPlugin();
        if (teamsPlugin == null || playerId == null) {
            return null;
        }

        try {
            Object teamChat = invoke(teamsPlugin, "getTeamChatService");
            Object result = invoke(teamChat, "toggle", new Class<?>[]{UUID.class}, playerId);
            return result instanceof Boolean value && value;
        } catch (ReflectiveOperationException ex) {
            owner.getLogger().warning("Teams integration failed to toggle team chat: " + ex.getMessage());
            return null;
        }
    }

    public boolean joinTeam(Player player) {
        Plugin teamsPlugin = teamsPlugin();
        if (teamsPlugin == null || player == null) {
            return false;
        }

        try {
            Object teamManager = invoke(teamsPlugin, "getTeamManager");
            invoke(teamManager, "join", new Class<?>[]{Player.class}, player);
            return true;
        } catch (ReflectiveOperationException ex) {
            owner.getLogger().warning("Teams integration failed to join team: " + ex.getMessage());
            return false;
        }
    }

    public boolean createTeam(Player player, String teamName) {
        Plugin teamsPlugin = teamsPlugin();
        if (teamsPlugin == null || player == null || teamName == null || teamName.isBlank()) {
            return false;
        }

        try {
            Object teamManager = invoke(teamsPlugin, "getTeamManager");
            invoke(teamManager, "createTeam", new Class<?>[]{Player.class, String.class}, player, teamName);
            return true;
        } catch (ReflectiveOperationException ex) {
            owner.getLogger().warning("Teams integration failed to create team: " + ex.getMessage());
            return false;
        }
    }

    public boolean invitePlayer(Player player, String targetName) {
        Plugin teamsPlugin = teamsPlugin();
        if (teamsPlugin == null || player == null || targetName == null || targetName.isBlank()) {
            return false;
        }

        Player target = Bukkit.getPlayer(targetName.trim());
        if (target == null) {
            sendPluginMessage(player, teamsPlugin, "not-online");
            return true;
        }

        try {
            Object teamManager = invoke(teamsPlugin, "getTeamManager");
            invoke(teamManager, "invite", new Class<?>[]{Player.class, Player.class}, player, target);
            return true;
        } catch (ReflectiveOperationException ex) {
            owner.getLogger().warning("Teams integration failed to invite player: " + ex.getMessage());
            return false;
        }
    }

    public boolean kickPlayer(Player player, String targetName) {
        Plugin teamsPlugin = teamsPlugin();
        if (teamsPlugin == null || player == null || targetName == null || targetName.isBlank()) {
            return false;
        }

        Player target = Bukkit.getPlayer(targetName.trim());
        if (target == null) {
            sendPluginMessage(player, teamsPlugin, "not-online");
            return true;
        }

        try {
            Object teamManager = invoke(teamsPlugin, "getTeamManager");
            invoke(teamManager, "kick", new Class<?>[]{Player.class, Player.class}, player, target);
            return true;
        } catch (ReflectiveOperationException ex) {
            owner.getLogger().warning("Teams integration failed to kick player: " + ex.getMessage());
            return false;
        }
    }

    public boolean showTeamInfo(Player player, String teamName) {
        Plugin teamsPlugin = teamsPlugin();
        if (teamsPlugin == null || player == null) {
            return false;
        }

        try {
            Object teamManager = invoke(teamsPlugin, "getTeamManager");
            invoke(teamManager, "info", new Class<?>[]{Player.class, String.class}, player, teamName);
            return true;
        } catch (ReflectiveOperationException ex) {
            owner.getLogger().warning("Teams integration failed to show team info: " + ex.getMessage());
            return false;
        }
    }

    public boolean leaveTeam(Player player) {
        Plugin teamsPlugin = teamsPlugin();
        if (teamsPlugin == null || player == null) {
            return false;
        }

        try {
            Object teamManager = invoke(teamsPlugin, "getTeamManager");
            invoke(teamManager, "leave", new Class<?>[]{Player.class}, player);
            return true;
        } catch (ReflectiveOperationException ex) {
            owner.getLogger().warning("Teams integration failed to leave team: " + ex.getMessage());
            return false;
        }
    }

    public boolean isTeamChatEnabled(UUID playerId) {
        Plugin teamsPlugin = teamsPlugin();
        if (teamsPlugin == null || playerId == null) {
            return false;
        }

        try {
            Object teamChat = invoke(teamsPlugin, "getTeamChatService");
            Object result = invoke(teamChat, "isToggled", new Class<?>[]{UUID.class}, playerId);
            return result instanceof Boolean value && value;
        } catch (ReflectiveOperationException ex) {
            owner.getLogger().warning("Teams integration failed to read team chat state: " + ex.getMessage());
            return false;
        }
    }

    private Plugin teamsPlugin() {
        Plugin plugin = Bukkit.getPluginManager().getPlugin("Teams");
        if (plugin == null || !plugin.isEnabled()) {
            return null;
        }
        return plugin;
    }

    private Object invoke(Object target, String methodName) throws ReflectiveOperationException {
        return invoke(target, methodName, new Class<?>[0]);
    }

    private Object invoke(Object target, String methodName, Class<?>[] parameterTypes, Object... args) throws ReflectiveOperationException {
        Method method = target.getClass().getMethod(methodName, parameterTypes);
        return method.invoke(target, args);
    }

    private void sendPluginMessage(Player player, Plugin teamsPlugin, String key) {
        try {
            Object message = invoke(teamsPlugin, "msg", new Class<?>[]{String.class}, key);
            if (message instanceof String text && !text.isBlank()) {
                player.sendMessage(text);
            }
        } catch (ReflectiveOperationException ex) {
            owner.getLogger().warning("Teams integration failed to send plugin message: " + ex.getMessage());
        }
    }

    private static String stringValue(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private static long longValue(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }

    private static int intValue(Object value) {
        return value instanceof Number number ? number.intValue() : 0;
    }

    public record TeamView(
            State state,
            String teamName,
            String tag,
            String leaderName,
            String playerRole,
            long xp,
            long nextLevelXp,
            int level,
            int maxLevel,
            int totalKills,
            int totalDeaths,
            List<String> members,
            int maxMembers,
            boolean teamChatEnabled
    ) {
        public static TeamView unavailable() {
            return new TeamView(State.UNAVAILABLE, "", "", "", "", 0L, 0L, 0, 0, 0, 0, Collections.emptyList(), 0, false);
        }

        public static TeamView noTeam(boolean teamChatEnabled) {
            return new TeamView(State.NO_TEAM, "", "", "", "", 0L, 0L, 0, 0, 0, 0, Collections.emptyList(), 0, teamChatEnabled);
        }

        public static TeamView inTeam(
                String teamName,
                String tag,
                String leaderName,
                String playerRole,
                long xp,
                long nextLevelXp,
                int level,
                int maxLevel,
                int totalKills,
                int totalDeaths,
                List<String> members,
                int maxMembers,
                boolean teamChatEnabled
        ) {
            return new TeamView(
                    State.IN_TEAM,
                    teamName,
                    tag,
                    leaderName,
                    playerRole,
                    xp,
                    nextLevelXp,
                    level,
                    maxLevel,
                    totalKills,
                    totalDeaths,
                    members,
                    maxMembers,
                    teamChatEnabled
            );
        }

        public boolean available() {
            return state != State.UNAVAILABLE;
        }

        public boolean hasTeam() {
            return state == State.IN_TEAM;
        }

        public int memberCount() {
            return members == null ? 0 : members.size();
        }
    }

    public enum State {
        UNAVAILABLE,
        NO_TEAM,
        IN_TEAM
    }
}
