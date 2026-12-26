package com.zombies.ui;

import com.zombies.api.GameContext;
import com.zombies.api.GameSession;
import com.zombies.model.Difficulty;
import com.zombies.model.PlayerSession;
import com.zombies.nms.NmsBridge;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Wraps NmsBridge for Titles/Subtitles, Actionbars, Tablist, NamedSoundEffect (including pitches > 2.0F),
 * 1.8 Particles, chat broadcasts, and match start/end banners.
 */
public class FxManager {

    private final GameContext context;

    public FxManager(GameContext context) {
        this.context = context;
    }

    public void sendTablist(Player player) {
        NmsBridge nms = context.getNms();
        if (player == null || nms == null) {
            return;
        }
        nms.sendTablistHeaderFooter(
                player,
                UiMessages.formatTabHeader(context.getServerDomain()),
                UiMessages.formatTabFooter(context.getShopDomain()));
    }

    public void sendTitle(Player player, String title, String subtitle, int fadeIn, int stay, int fadeOut) {
        NmsBridge nms = context.getNms();
        if (player == null || nms == null) {
            return;
        }
        nms.sendTitle(player, title != null ? title : "", subtitle != null ? subtitle : "", fadeIn, stay, fadeOut);
    }

    public void broadcastTitle(String title, String subtitle, int fadeIn, int stay, int fadeOut) {
        for (Player player : getRecipients()) {
            sendTitle(player, title, subtitle, fadeIn, stay, fadeOut);
        }
    }

    public void sendActionBar(Player player, String text) {
        NmsBridge nms = context.getNms();
        if (player == null || nms == null) {
            return;
        }
        nms.sendActionBar(player, text != null ? text : "");
    }

    public void sendChat(Player player, String rawMessage) {
        if (player == null || rawMessage == null) {
            return;
        }
        player.sendMessage(rawMessage);
    }

    public void broadcastChat(String rawMessage) {
        if (rawMessage == null) {
            return;
        }
        for (Player player : getRecipients()) {
            player.sendMessage(rawMessage);
        }
    }

    public void playSound(Location location, String soundName, float volume, float pitch) {
        NmsBridge nms = context.getNms();
        if (location == null || soundName == null || nms == null) {
            return;
        }
        for (Player player : getRecipients()) {
            nms.playNamedSound(player, location, soundName, volume, pitch);
        }
    }

    public void playSoundForPlayer(Player player, String soundName, float volume, float pitch) {
        NmsBridge nms = context.getNms();
        if (player == null || soundName == null || nms == null) {
            return;
        }
        Location loc = player.getLocation();
        if (loc != null) {
            nms.playNamedSound(player, loc, soundName, volume, pitch);
        }
    }

    public void spawnParticle(Location location, String particleName, float offsetX, float offsetY, float offsetZ, float speed, int count) {
        NmsBridge nms = context.getNms();
        if (location == null || particleName == null || nms == null) {
            return;
        }
        for (Player player : getRecipients()) {
            nms.spawnParticle(player, location, particleName, offsetX, offsetY, offsetZ, speed, count);
        }
    }

    public void spawnParticleForPlayer(Player player, Location location, String particleName, float offsetX, float offsetY, float offsetZ, float speed, int count) {
        NmsBridge nms = context.getNms();
        if (player == null || location == null || particleName == null || nms == null) {
            return;
        }
        nms.spawnParticle(player, location, particleName, offsetX, offsetY, offsetZ, speed, count);
    }

    public void sendGameStartBanner(Difficulty difficulty) {
        List<String> lines = buildGameStartBannerLines(difficulty);
        for (String line : lines) {
            broadcastChat(line);
        }
    }

    public List<String> buildGameStartBannerLines(Difficulty difficulty) {
        List<String> lines = new ArrayList<String>(10);
        lines.add(UiMessages.SEPARATOR);
        lines.add("\u00a7e\u00a7f                                   \u00a7f\u00a7lZombies");
        lines.add("\u00a7e\u00a7f        \u00a7e\u00a7lFight with your teammates against oncoming");
        lines.add("\u00a7e\u00a7f          \u00a7e\u00a7lhordes of Zombies and other dangerous");
        lines.add("\u00a7e\u00a7f           \u00a7e\u00a7lmobs. Progress through the map to buy");
        lines.add("\u00a7e\u00a7f            \u00a7e\u00a7lbetter weapons and armor in order to");
        lines.add("\u00a7e\u00a7f         \u00a7e\u00a7ldefend against upgraded enemies. Survive");
        lines.add("\u00a7e\u00a7f                   \u00a7e\u00a7las many rounds as possible!");
        String diffLine = UiMessages.formatDifficultyBannerLine(difficulty);
        if (diffLine != null) {
            lines.add(diffLine);
        }
        lines.add(UiMessages.SEPARATOR);
        return lines;
    }

    public void sendGameOverSummary(boolean victory) {
        GameSession session = context.getSession();
        String title = victory ? UiMessages.TITLE_VICTORY : UiMessages.TITLE_GAME_OVER;
        broadcastTitle(title, "", 20, 100, 20);

        for (Player player : getRecipients()) {
            playSoundForPlayer(player, "mob.enderdragon.end", 50.0f, 0.492f);
            PlayerSession ps = session != null ? session.getPlayerSession(player.getUniqueId()) : null;
            int elapsed = session != null ? session.getElapsedSeconds() : 0;
            int round = session != null ? Math.max(1, session.getCurrentRound()) : 1;
            Difficulty difficulty = session != null ? session.getDifficulty() : Difficulty.NORMAL;
            int teamKills = 0;
            if (session != null) {
                for (PlayerSession s : session.getPlayers()) {
                    teamKills += s.getKills();
                }
            }
            List<String> summaryLines = buildGameOverSummaryLines(victory, elapsed, round, difficulty, teamKills, ps);
            for (String line : summaryLines) {
                sendChat(player, line);
            }
        }
    }

    public List<String> buildGameOverSummaryLines(
            boolean victory,
            int elapsedSeconds,
            int round,
            Difficulty difficulty,
            int teamKills,
            PlayerSession ps) {
        int gunAccuracy = ps != null ? ps.getGunAccuracyPercent() : 0;
        int headshotAccuracy = ps != null ? ps.getHeadshotAccuracyPercent() : 0;
        int revives = ps != null ? ps.getRevives() : 0;
        int doorsOpened = ps != null ? ps.getDoorsOpened() : 0;
        int timesDowned = ps != null ? ps.getTimesDowned() : 0;
        int deaths = ps != null ? ps.getDeaths() : 0;

        String timeFormatted = UiMessages.formatTime(elapsedSeconds);
        String headerSuffix = victory
                ? "\u00a76\u00a7lVICTORY!"
                : "\u00a7c\u00a7lRound " + round;

        List<String> lines = new ArrayList<String>(12);
        lines.add(UiMessages.SEPARATOR);
        lines.add("\u00a7f                    \u00a7e\u00a7lZombies \u00a77- \u00a7f\u00a7l" + timeFormatted + " \u00a77(" + headerSuffix + "\u00a77)");
        String diffLine = UiMessages.formatDifficultyBannerLine(difficulty);
        if (diffLine != null) {
            lines.add(diffLine);
        }
        lines.add("\u00a7f                           \u00a7f\u00a7lZombie Kills\u00a77 - \u00a7a" + teamKills);
        lines.add("\u00a7f                          \u00a7f\u00a7lGun Accuracy\u00a77 - \u00a7a" + gunAccuracy + "%");
        lines.add("\u00a7f                      \u00a7f\u00a7lHeadshot Accuracy\u00a77 - \u00a7a" + headshotAccuracy + "%");
        lines.add("\u00a7f                         \u00a7f\u00a7lPlayers Revived\u00a77 - \u00a7a" + revives);
        lines.add("\u00a7f                            \u00a7f\u00a7lDoors Opened\u00a77 - \u00a7a" + doorsOpened);
        lines.add("\u00a7f                       \u00a7f\u00a7lTimes Knocked Down\u00a77 - \u00a7a" + timesDowned);
        lines.add("\u00a7f                                 \u00a7f\u00a7lDeaths\u00a77 - \u00a7a" + deaths);
        lines.add(UiMessages.SEPARATOR);
        return lines;
    }

    private List<Player> getRecipients() {
        GameSession session = context.getSession();
        if (session == null || session.getOnlinePlayers() == null) {
            return new ArrayList<Player>();
        }
        return session.getOnlinePlayers();
    }
}
