package com.zombies.command;

import com.zombies.api.EconomyService;
import com.zombies.api.EnemyService;
import com.zombies.api.GameContext;
import com.zombies.api.GameSession;
import com.zombies.api.UiService;
import com.zombies.model.AreaId;
import com.zombies.model.Difficulty;
import com.zombies.model.GameState;
import com.zombies.model.GoldReason;
import com.zombies.model.PlayerSession;
import com.zombies.ui.UiMessages;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Handles /zombies (aliases /z, /zombie) player and admin commands with permission checks and tab completion.
 */
public class ZombiesCommand implements CommandExecutor, TabCompleter {

    public static final String PERM_PLAY = "zombies.play";
    public static final String PERM_ADMIN = "zombies.admin";

    private static final String MSG_NO_PERMISSION = "\u00a7cYou don't have permission to use this command.";
    private static final String MSG_PLAYERS_ONLY = "\u00a7cOnly players can use this subcommand.";

    private static final List<String> PLAY_SUBCOMMANDS = Arrays.asList("join", "leave");
    private static final List<String> ADMIN_SUBCOMMANDS = Arrays.asList("start", "stop", "reset", "setup", "round", "gold", "guns", "status");
    private static final List<String> DIFFICULTY_OPTIONS = Arrays.asList("normal", "hard", "rip");
    private static final List<String> ROUND_SUGGESTIONS = Arrays.asList("1", "5", "10", "15", "20", "25", "30");
    private static final List<String> GOLD_SUGGESTIONS = Arrays.asList("500", "1000", "5000", "10000");
    private static final List<String> GUNS_SUGGESTIONS = Arrays.asList("1", "2", "3", "4", "5");

    private final GameContext context;

    public ZombiesCommand(GameContext context) {
        this.context = Objects.requireNonNull(context, "context");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args == null || args.length == 0) {
            sendHelp(sender, label != null ? label : "zombies");
            return true;
        }

        String sub = args[0].toLowerCase(Locale.US);
        if ("join".equals(sub)) {
            return handleJoin(sender);
        }
        if ("leave".equals(sub)) {
            return handleLeave(sender);
        }
        if ("start".equals(sub)) {
            return handleStart(sender, args);
        }
        if ("stop".equals(sub)) {
            return handleStop(sender);
        }
        if ("reset".equals(sub)) {
            return handleReset(sender);
        }
        if ("setup".equals(sub)) {
            return handleSetup(sender);
        }
        if ("round".equals(sub)) {
            return handleRound(sender, args);
        }
        if ("gold".equals(sub)) {
            return handleGold(sender, args);
        }
        if ("guns".equals(sub) || "maxguns".equals(sub)) {
            return handleGuns(sender, args);
        }
        if ("status".equals(sub)) {
            return handleStatus(sender);
        }

        sender.sendMessage("\u00a7cUnknown subcommand: " + args[0]);
        sendHelp(sender, label != null ? label : "zombies");
        return true;
    }

    private boolean handleJoin(CommandSender sender) {
        if (!sender.hasPermission(PERM_PLAY)) {
            sender.sendMessage(MSG_NO_PERMISSION);
            return true;
        }
        if (!(sender instanceof Player)) {
            sender.sendMessage(MSG_PLAYERS_ONLY);
            return true;
        }
        GameSession session = context.getSession();
        if (session == null) {
            sender.sendMessage("\u00a7cGame session is not initialized.");
            return true;
        }
        Player player = (Player) sender;
        if (!session.joinPlayer(player)) {
            sender.sendMessage("\u00a7cUnable to join the Dead End match right now.");
        }
        return true;
    }

    private boolean handleLeave(CommandSender sender) {
        if (!sender.hasPermission(PERM_PLAY)) {
            sender.sendMessage(MSG_NO_PERMISSION);
            return true;
        }
        if (!(sender instanceof Player)) {
            sender.sendMessage(MSG_PLAYERS_ONLY);
            return true;
        }
        GameSession session = context.getSession();
        if (session == null) {
            sender.sendMessage("\u00a7cGame session is not initialized.");
            return true;
        }
        Player player = (Player) sender;
        if (!session.leavePlayer(player)) {
            sender.sendMessage("\u00a7cYou are not currently in a Zombies match.");
        }
        return true;
    }

    private boolean handleStart(CommandSender sender, String[] args) {
        if (!sender.hasPermission(PERM_ADMIN)) {
            sender.sendMessage(MSG_NO_PERMISSION);
            return true;
        }
        GameSession session = context.getSession();
        if (session == null) {
            sender.sendMessage("\u00a7cGame session is not initialized.");
            return true;
        }

        Difficulty difficulty = session.getDifficulty() != null ? session.getDifficulty() : Difficulty.NORMAL;
        if (args.length >= 2) {
            Difficulty parsed = Difficulty.fromString(args[1]);
            if (parsed == null) {
                sender.sendMessage("\u00a7cInvalid difficulty '" + args[1] + "'. Use: normal, hard, or rip.");
                return true;
            }
            difficulty = parsed;
        }

        if (session.forceStart(difficulty)) {
            sender.sendMessage("\u00a7aForce-started Dead End on " + difficulty.getColoredName() + " \u00a7adifficulty!");
        } else {
            sender.sendMessage("\u00a7cCannot start match right now (ensure at least 1 player is in lobby and match is not already running).");
        }
        return true;
    }

    private boolean handleStop(CommandSender sender) {
        if (!sender.hasPermission(PERM_ADMIN)) {
            sender.sendMessage(MSG_NO_PERMISSION);
            return true;
        }
        GameSession session = context.getSession();
        if (session == null) {
            sender.sendMessage("\u00a7cGame session is not initialized.");
            return true;
        }
        session.stopMatch();
        sender.sendMessage("\u00a7eStopped the active Dead End match.");
        return true;
    }

    private boolean handleReset(CommandSender sender) {
        if (!sender.hasPermission(PERM_ADMIN)) {
            sender.sendMessage(MSG_NO_PERMISSION);
            return true;
        }
        GameSession session = context.getSession();
        if (session == null) {
            sender.sendMessage("\u00a7cGame session is not initialized.");
            return true;
        }
        session.resetArena();
        sender.sendMessage("\u00a7aDead End arena has been reset.");
        return true;
    }

    private boolean handleSetup(CommandSender sender) {
        if (!sender.hasPermission(PERM_ADMIN)) {
            sender.sendMessage(MSG_NO_PERMISSION);
            return true;
        }
        GameSession session = context.getSession();
        if (session == null) {
            sender.sendMessage("\u00a7cGame session is not initialized.");
            return true;
        }
        session.regenerateArenaWorld();
        sender.sendMessage("\u00a7aVerified and regenerated the Dead End arena world.");
        return true;
    }

    private boolean handleRound(CommandSender sender, String[] args) {
        if (!sender.hasPermission(PERM_ADMIN)) {
            sender.sendMessage(MSG_NO_PERMISSION);
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage("\u00a7cUsage: /zombies round <1-30>");
            return true;
        }
        int round;
        try {
            round = Integer.parseInt(args[1]);
        } catch (NumberFormatException e) {
            sender.sendMessage("\u00a7cInvalid round number '" + args[1] + "'. Must be an integer from 1 to 30.");
            return true;
        }
        if (round < 1 || round > 30) {
            sender.sendMessage("\u00a7cRound must be between 1 and 30.");
            return true;
        }
        GameSession session = context.getSession();
        if (session == null) {
            sender.sendMessage("\u00a7cGame session is not initialized.");
            return true;
        }
        if (session.getState() != GameState.IN_GAME) {
            sender.sendMessage("\u00a7cCannot jump rounds when no match is in progress.");
            return true;
        }
        session.jumpToRound(round);
        sender.sendMessage("\u00a7aJumped match to \u00a7cRound " + round + "\u00a7a.");
        return true;
    }

    private boolean handleGold(CommandSender sender, String[] args) {
        if (!sender.hasPermission(PERM_ADMIN)) {
            sender.sendMessage(MSG_NO_PERMISSION);
            return true;
        }
        if (args.length < 3) {
            sender.sendMessage("\u00a7cUsage: /zombies gold <player> <amount>");
            return true;
        }
        int amount;
        try {
            amount = Integer.parseInt(args[2]);
        } catch (NumberFormatException e) {
            sender.sendMessage("\u00a7cInvalid gold amount '" + args[2] + "'. Must be a non-negative integer.");
            return true;
        }
        if (amount < 0) {
            sender.sendMessage("\u00a7cGold amount must be non-negative.");
            return true;
        }

        GameSession session = context.getSession();
        EconomyService economy = context.getEconomy();
        if (session == null || economy == null) {
            sender.sendMessage("\u00a7cEconomy service is not initialized.");
            return true;
        }

        String targetName = args[1];
        UUID targetId = resolveTargetPlayerId(session, targetName);
        if (targetId == null) {
            sender.sendMessage("\u00a7cPlayer '" + targetName + "' is not in the match.");
            return true;
        }

        PlayerSession ps = session.getPlayerSession(targetId);
        String resolvedName = ps != null ? ps.getPlayerName() : targetName;
        if (amount == 0) {
            economy.setGold(targetId, 0);
            sender.sendMessage("\u00a7aSet \u00a7e" + resolvedName + "\u00a7a's Gold to \u00a760 Gold\u00a7a.");
        } else {
            int added = economy.addGold(targetId, amount, GoldReason.ADMIN, false);
            int total = economy.getGold(targetId);
            sender.sendMessage("\u00a7aGave \u00a76" + added + " Gold \u00a7ato \u00a7e" + resolvedName
                    + " \u00a77(Total: \u00a76" + total + " Gold\u00a77).");
        }
        UiService ui = context.getUi();
        if (ui != null) {
            ui.updateAllScoreboards();
        }
        return true;
    }

    private boolean handleGuns(CommandSender sender, String[] args) {
        if (!sender.hasPermission(PERM_ADMIN)) {
            sender.sendMessage(MSG_NO_PERMISSION);
            return true;
        }
        GameSession session = context.getSession();
        if (session == null) {
            sender.sendMessage("\u00a7cGame session is not initialized.");
            return true;
        }
        if (args.length < 2) {
            int current = session.getBaseGunSlots();
            int withPerk = Math.min(PlayerSession.MAX_GUN_SLOTS, current + 1);
            sender.sendMessage("\u00a7eCurrent base gun slots: \u00a7a" + current
                    + " \u00a77(with Extra Weapon: \u00a7a" + withPerk
                    + "\u00a77, max \u00a7a" + PlayerSession.MAX_GUN_SLOTS + "\u00a77)");
            sender.sendMessage("\u00a77Usage: \u00a76/zombies guns <1-" + PlayerSession.MAX_GUN_SLOTS + ">");
            return true;
        }
        int count;
        try {
            count = Integer.parseInt(args[1]);
        } catch (NumberFormatException e) {
            sender.sendMessage("\u00a7cInvalid gun count '" + args[1] + "'. Must be an integer from 1 to " + PlayerSession.MAX_GUN_SLOTS + ".");
            return true;
        }
        if (count < 1 || count > PlayerSession.MAX_GUN_SLOTS) {
            sender.sendMessage("\u00a7cGun count must be between 1 and " + PlayerSession.MAX_GUN_SLOTS + ".");
            return true;
        }
        session.setBaseGunSlots(count);
        int withPerk = Math.min(PlayerSession.MAX_GUN_SLOTS, count + 1);
        sender.sendMessage("\u00a7aSet base gun slots to \u00a7e" + count
                + " \u00a77(with Extra Weapon perk: \u00a7e" + withPerk + "\u00a77).");
        return true;
    }

    private boolean handleStatus(CommandSender sender) {
        if (!sender.hasPermission(PERM_ADMIN)) {
            sender.sendMessage(MSG_NO_PERMISSION);
            return true;
        }
        GameSession session = context.getSession();
        if (session == null) {
            sender.sendMessage("\u00a7cGame session is not initialized.");
            return true;
        }

        EnemyService enemies = context.getEnemies();
        int aliveEnemies = enemies != null ? enemies.getAliveEnemyCount() : 0;
        Set<AreaId> areas = session.getUnlockedAreas();
        StringBuilder areaNames = new StringBuilder();
        if (areas != null) {
            boolean first = true;
            for (AreaId area : areas) {
                if (!first) {
                    areaNames.append(", ");
                }
                areaNames.append(area.getDisplayName());
                first = false;
            }
        }

        sender.sendMessage("\u00a7e\u00a7lDead End Status:");
        sender.sendMessage("\u00a77State: \u00a7a" + session.getState()
                + " \u00a77| Difficulty: " + (session.getDifficulty() != null ? session.getDifficulty().getColoredName() : "\u00a7aNormal"));
        sender.sendMessage("\u00a77Round: \u00a7c" + session.getCurrentRound()
                + " \u00a77| Time: \u00a7a" + UiMessages.formatTime(session.getElapsedSeconds())
                + " \u00a77| Power: " + (session.isPowerActive() ? "\u00a7aON" : "\u00a7cOFF"));
        sender.sendMessage("\u00a77Players: \u00a7a" + session.getPlayers().size() + "/" + session.getMaxPlayers()
                + " \u00a77| Alive Enemies: \u00a7c" + aliveEnemies
                + " \u00a77| Gun Slots: \u00a7e" + session.getBaseGunSlots());
        sender.sendMessage("\u00a77Unlocked Areas: \u00a7a" + areaNames);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args == null || args.length == 0) {
            return Collections.emptyList();
        }
        if (args.length == 1) {
            List<String> candidates = new ArrayList<String>();
            if (sender.hasPermission(PERM_PLAY)) {
                candidates.addAll(PLAY_SUBCOMMANDS);
            }
            if (sender.hasPermission(PERM_ADMIN)) {
                candidates.addAll(ADMIN_SUBCOMMANDS);
            }
            return filterPrefix(candidates, args[0]);
        }

        String sub = args[0].toLowerCase(Locale.US);
        if (args.length == 2) {
            if ("start".equals(sub) && sender.hasPermission(PERM_ADMIN)) {
                return filterPrefix(DIFFICULTY_OPTIONS, args[1]);
            }
            if ("round".equals(sub) && sender.hasPermission(PERM_ADMIN)) {
                return filterPrefix(ROUND_SUGGESTIONS, args[1]);
            }
            if (("guns".equals(sub) || "maxguns".equals(sub)) && sender.hasPermission(PERM_ADMIN)) {
                return filterPrefix(GUNS_SUGGESTIONS, args[1]);
            }
            if ("gold".equals(sub) && sender.hasPermission(PERM_ADMIN)) {
                List<String> names = new ArrayList<String>();
                GameSession session = context.getSession();
                if (session != null) {
                    for (PlayerSession ps : session.getPlayers()) {
                        names.add(ps.getPlayerName());
                    }
                }
                return filterPrefix(names, args[1]);
            }
        }
        if (args.length == 3 && "gold".equals(sub) && sender.hasPermission(PERM_ADMIN)) {
            return filterPrefix(GOLD_SUGGESTIONS, args[2]);
        }
        return Collections.emptyList();
    }

    private UUID resolveTargetPlayerId(GameSession session, String name) {
        for (PlayerSession ps : session.getPlayers()) {
            if (ps.getPlayerName().equalsIgnoreCase(name)) {
                return ps.getPlayerId();
            }
        }
        if (Bukkit.getServer() != null) {
            Player online = Bukkit.getPlayerExact(name);
            if (online != null && session.isInMatch(online.getUniqueId())) {
                return online.getUniqueId();
            }
        }
        return null;
    }

    private List<String> filterPrefix(List<String> candidates, String prefix) {
        String lower = prefix != null ? prefix.toLowerCase(Locale.US) : "";
        List<String> out = new ArrayList<String>();
        for (String c : candidates) {
            if (c.toLowerCase(Locale.US).startsWith(lower)) {
                out.add(c);
            }
        }
        return out;
    }

    private void sendHelp(CommandSender sender, String label) {
        sender.sendMessage("\u00a7e\u00a7lZombies Commands:");
        if (sender.hasPermission(PERM_PLAY)) {
            sender.sendMessage("\u00a76/" + label + " join \u00a77- Join Dead End lobby");
            sender.sendMessage("\u00a76/" + label + " leave \u00a77- Leave the match");
        }
        if (sender.hasPermission(PERM_ADMIN)) {
            sender.sendMessage("\u00a76/" + label + " start [normal|hard|rip] \u00a77- Force start match");
            sender.sendMessage("\u00a76/" + label + " stop \u00a77- Stop active match");
            sender.sendMessage("\u00a76/" + label + " reset \u00a77- Reset arena state");
            sender.sendMessage("\u00a76/" + label + " setup \u00a77- Verify/regenerate Dead End world");
            sender.sendMessage("\u00a76/" + label + " round <1-30> \u00a77- Jump to round");
            sender.sendMessage("\u00a76/" + label + " gold <player> <amount> \u00a77- Grant or set player gold");
            sender.sendMessage("\u00a76/" + label + " guns <1-" + PlayerSession.MAX_GUN_SLOTS + "> \u00a77- Set allowed base gun slots");
            sender.sendMessage("\u00a76/" + label + " status \u00a77- Show match status");
        }
    }
}
