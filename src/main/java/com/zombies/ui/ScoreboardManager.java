package com.zombies.ui;

import com.zombies.api.EnemyService;
import com.zombies.api.GameContext;
import com.zombies.api.GameSession;
import com.zombies.api.WaveService;
import com.zombies.model.Difficulty;
import com.zombies.model.GameState;
import com.zombies.model.PlayerLifeState;
import com.zombies.model.PlayerSession;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Flicker-free Minecraft 1.8.8 sidebar scoreboard manager using 15 Team entries (<=16 prefix + <=16 suffix).
 * Supports PreScoreboard (8 lines) and ZScoreboard (15 lines) with exact replay styling.
 */
public class ScoreboardManager {

    public static final int MAX_LINES = 15;
    public static final int MAX_SEGMENT_LENGTH = 16;

    private static final String OBJECTIVE_NAME = "zombies_sb";
    private static final String TITLE_YELLOW = "\u00a7e\u00a7lZOMBIES";
    private static final String TITLE_WHITE = "\u00a7f\u00a7lZOMBIES";

    private static final String[] LINE_ENTRIES = new String[]{
            "\u00a70\u00a7r", "\u00a71\u00a7r", "\u00a72\u00a7r", "\u00a73\u00a7r", "\u00a74\u00a7r",
            "\u00a75\u00a7r", "\u00a76\u00a7r", "\u00a77\u00a7r", "\u00a78\u00a7r", "\u00a79\u00a7r",
            "\u00a7a\u00a7r", "\u00a7b\u00a7r", "\u00a7c\u00a7r", "\u00a7d\u00a7r", "\u00a7e\u00a7r"
    };

    private final GameContext context;
    private final Map<UUID, Scoreboard> playerScoreboards = new HashMap<UUID, Scoreboard>();
    private final Map<UUID, Integer> playerLineCounts = new HashMap<UUID, Integer>();
    private boolean titleAlternate;

    public ScoreboardManager(GameContext context) {
        this.context = context;
    }

    /**
     * Splits any text into a strictly <=16-char prefix and <=16-char suffix for Spigot 1.8.8 Teams,
     * preserving active color codes across the split without dangling section signs.
     */
    public static String[] splitLine(String rawLine) {
        String line = rawLine != null ? rawLine : "";
        if (line.length() <= MAX_SEGMENT_LENGTH) {
            if (line.endsWith("\u00a7")) {
                return new String[]{line.substring(0, line.length() - 1), ""};
            }
            return new String[]{line, ""};
        }

        int splitIndex = MAX_SEGMENT_LENGTH;
        if (line.charAt(splitIndex - 1) == '\u00a7') {
            splitIndex = MAX_SEGMENT_LENGTH - 1;
        }

        String prefix = line.substring(0, splitIndex);
        String remainder = line.substring(splitIndex);

        String lastColors = ChatColor.getLastColors(prefix);
        String combinedSuffix = lastColors + remainder;
        if (combinedSuffix.length() > MAX_SEGMENT_LENGTH) {
            int cut = MAX_SEGMENT_LENGTH;
            if (combinedSuffix.charAt(cut - 1) == '\u00a7') {
                cut = MAX_SEGMENT_LENGTH - 1;
            }
            combinedSuffix = combinedSuffix.substring(0, cut);
        } else if (combinedSuffix.endsWith("\u00a7")) {
            combinedSuffix = combinedSuffix.substring(0, combinedSuffix.length() - 1);
        }

        return new String[]{prefix, combinedSuffix};
    }

    public void toggleTitleFlash() {
        titleAlternate = !titleAlternate;
    }

    public void updatePlayer(Player player) {
        if (player == null) {
            return;
        }
        Scoreboard board = getOrCreateBoard(player);
        if (board == null) {
            return;
        }
        Objective objective = board.getObjective(OBJECTIVE_NAME);
        if (objective == null) {
            return;
        }

        objective.setDisplayName(titleAlternate ? TITLE_WHITE : TITLE_YELLOW);

        List<String> lines = buildLinesForPlayer(player);
        int lineCount = Math.min(lines.size(), MAX_LINES);
        Integer prevCountObj = playerLineCounts.get(player.getUniqueId());
        int prevCount = prevCountObj != null ? prevCountObj.intValue() : 0;

        // Clear any leftover scores above lineCount when switching from 15 lines -> 8 lines
        if (prevCount > lineCount) {
            for (int score = lineCount + 1; score <= prevCount; score++) {
                board.resetScores(LINE_ENTRIES[score - 1]);
            }
        }

        // lines.get(0) is the top line (highest score = lineCount); lines.get(lineCount - 1) is score 1
        for (int i = 0; i < lineCount; i++) {
            int score = lineCount - i;
            String entry = LINE_ENTRIES[score - 1];
            Team team = board.getTeam("team_" + score);
            if (team == null) {
                team = board.registerNewTeam("team_" + score);
                team.addEntry(entry);
            }
            String[] split = splitLine(lines.get(i));
            if (!split[0].equals(team.getPrefix())) {
                team.setPrefix(split[0]);
            }
            if (!split[1].equals(team.getSuffix())) {
                team.setSuffix(split[1]);
            }
            objective.getScore(entry).setScore(score);
        }

        playerLineCounts.put(player.getUniqueId(), lineCount);
    }

    public void updateAll() {
        GameSession session = context.getSession();
        if (session == null) {
            return;
        }
        for (Player player : session.getOnlinePlayers()) {
            updatePlayer(player);
        }
    }

    public void removePlayer(Player player) {
        if (player == null) {
            return;
        }
        playerScoreboards.remove(player.getUniqueId());
        playerLineCounts.remove(player.getUniqueId());
        if (Bukkit.getServer() == null) {
            return;
        }
        org.bukkit.scoreboard.ScoreboardManager bukkitMgr = Bukkit.getScoreboardManager();
        if (bukkitMgr != null) {
            Scoreboard main = bukkitMgr.getMainScoreboard();
            if (main != null) {
                player.setScoreboard(main);
            }
        }
    }

    public void clearAll() {
        playerScoreboards.clear();
        playerLineCounts.clear();
    }

    /**
     * Builds the ordered top-to-bottom sidebar lines for the given player based on current GameState.
     * Package-private/public for direct verification in unit tests.
     */
    public List<String> buildLinesForPlayer(Player player) {
        GameSession session = context.getSession();
        GameState state = session != null ? session.getState() : GameState.LOBBY;
        if (state == GameState.LOBBY || state == GameState.COUNTDOWN || state == GameState.RESETTING) {
            return buildPreScoreboardLines(session);
        }
        return buildInGameScoreboardLines(session, player);
    }

    private List<String> buildPreScoreboardLines(GameSession session) {
        List<String> lines = new ArrayList<String>(8);
        String dateHeader = "\u00a77" + formatShortDate() + "  \u00a78m73AC";
        int playerCount = session != null ? session.getPlayers().size() : 0;
        int maxPlayers = session != null ? session.getMaxPlayers() : 4;
        GameState state = session != null ? session.getState() : GameState.LOBBY;

        String statusLine;
        if (state == GameState.COUNTDOWN && session != null) {
            statusLine = "Starting in \u00a7a" + session.getCountdownSecondsRemaining() + "s";
        } else {
            statusLine = "Waiting...";
        }

        lines.add(dateHeader);                                        // 8
        lines.add("");                                                // 7
        lines.add("Map: \u00a7aDead End");                            // 6
        lines.add("Players: \u00a7a" + playerCount + "/" + maxPlayers); // 5
        lines.add("");                                                // 4
        lines.add(statusLine);                                        // 3
        lines.add("");                                                // 2
        lines.add("\u00a7e" + safeServerDomain());                    // 1
        return lines;
    }

    private List<String> buildInGameScoreboardLines(GameSession session, Player viewer) {
        List<String> lines = new ArrayList<String>(15);
        String dateHeader = "\u00a77" + formatShortDate() + "  \u00a78m73AC";
        int round = session != null ? Math.max(1, session.getCurrentRound()) : 1;

        int zombiesLeft = 0;
        EnemyService enemies = context.getEnemies();
        if (enemies != null) {
            zombiesLeft += enemies.getAliveEnemyCount();
        }
        WaveService waves = context.getWaves();
        if (waves != null) {
            zombiesLeft += Math.max(0, waves.getRemainingToSpawn());
        }

        List<PlayerSession> players = new ArrayList<PlayerSession>();
        if (session != null) {
            Collection<PlayerSession> all = session.getPlayers();
            if (all != null) {
                players.addAll(all);
            }
        }

        int totalKills = 0;
        for (PlayerSession ps : players) {
            totalKills += ps.getKills();
        }

        PlayerSession viewerSession = (session != null && viewer != null)
                ? session.getPlayerSession(viewer.getUniqueId())
                : null;
        String areaName = (viewerSession != null && viewerSession.getCurrentArea() != null)
                ? viewerSession.getCurrentArea().getDisplayName()
                : "Alley";

        Difficulty difficulty = (session != null && session.getDifficulty() != null)
                ? session.getDifficulty()
                : Difficulty.NORMAL;
        int elapsed = session != null ? session.getElapsedSeconds() : 0;

        lines.add(dateHeader);                                        // 15
        lines.add("");                                                // 14
        lines.add("\u00a7c\u00a7lRound " + round);                    // 13
        lines.add("Zombies Left: \u00a7a" + zombiesLeft);             // 12
        lines.add("");                                                // 11

        for (int i = 0; i < 4; i++) {                                 // 10..7
            if (i < players.size()) {
                lines.add(formatPlayerRow(players.get(i)));
            } else {
                lines.add("");
            }
        }

        lines.add("");                                                // 6
        lines.add("Difficulty: " + difficulty.getColoredName());      // 5
        lines.add("Time: \u00a7a" + UiMessages.formatTime(elapsed) + " \u00a7fKills: \u00a7a" + totalKills); // 4
        lines.add("Area: \u00a7a" + areaName);                        // 3
        lines.add("");                                                // 2
        lines.add("\u00a7e" + safeServerDomain());                    // 1
        return lines;
    }

    private String formatPlayerRow(PlayerSession ps) {
        String name = ps.getPlayerName();
        if (name.length() > 14) {
            name = name.substring(0, 14);
        }
        PlayerLifeState life = ps.getLifeState();
        if (life == PlayerLifeState.DOWNED) {
            return "\u00a77" + name + "\u00a7f: \u00a7cREVIVE";
        }
        if (life == PlayerLifeState.DEAD || life == PlayerLifeState.SPECTATOR) {
            return "\u00a77" + name + "\u00a7f: \u00a7cDEAD";
        }
        String formattedGold = NumberFormat.getIntegerInstance(Locale.US).format(ps.getGold());
        return "\u00a77" + name + "\u00a7f: \u00a76" + formattedGold;
    }

    private Scoreboard getOrCreateBoard(Player player) {
        Scoreboard existing = playerScoreboards.get(player.getUniqueId());
        if (existing != null) {
            return existing;
        }
        if (Bukkit.getServer() == null) {
            return null;
        }
        org.bukkit.scoreboard.ScoreboardManager bukkitMgr = Bukkit.getScoreboardManager();
        if (bukkitMgr == null) {
            return null;
        }
        Scoreboard board = bukkitMgr.getNewScoreboard();
        if (board == null) {
            return null;
        }
        Objective objective = board.registerNewObjective(OBJECTIVE_NAME, "dummy");
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        objective.setDisplayName(TITLE_YELLOW);

        for (int i = 1; i <= MAX_LINES; i++) {
            Team team = board.registerNewTeam("team_" + i);
            team.addEntry(LINE_ENTRIES[i - 1]);
        }

        playerScoreboards.put(player.getUniqueId(), board);
        player.setScoreboard(board);
        return board;
    }

    private String formatShortDate() {
        return new SimpleDateFormat("MM/dd/yy", Locale.US).format(new Date());
    }

    private String safeServerDomain() {
        String domain = context.getServerDomain();
        return (domain != null && !domain.isEmpty()) ? domain : "play.zombies.local";
    }
}
