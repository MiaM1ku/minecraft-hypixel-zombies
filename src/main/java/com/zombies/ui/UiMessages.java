package com.zombies.ui;

import com.zombies.model.AreaId;
import com.zombies.model.Difficulty;
import com.zombies.model.PowerUpType;

import java.util.Locale;

/**
 * Exact Minecraft 1.8.8 Hypixel Zombies (Dead End) chat, title, actionbar, and bossbar formatting templates.
 */
public final class UiMessages {

    public static final String SEPARATOR =
            "\u00a7e\u00a7a\u00a7l\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac";

    // Titles & Subtitles
    public static final String TITLE_LOBBY_JOIN = "\u00a7cZombies";
    public static final String SUBTITLE_LOBBY_JOIN = "\u00a77Be afraid.";
    public static final String TITLE_GAME_OVER = "\u00a7cGame Over!";
    public static final String TITLE_VICTORY = "\u00a76\u00a7lVICTORY!";
    public static final String SUBTITLE_POWER_ACTIVATED = "\u00a77You can now use machines!";

    // Actionbars
    public static final String ACTIONBAR_HOLD_SNEAK_REPAIR = "\u00a7eHold SNEAK to repair.";
    public static final String ACTIONBAR_RELOADING = "\u00a7c\u00a7lRELOADING";
    public static final String ACTIONBAR_OUT_OF_AMMO = "\u00a7c\u00a7lOUT OF AMMO";
    public static final String ACTIONBAR_OPEN_DOOR = "\u00a7eRIGHT-CLICK to open door.";
    public static final String ACTIONBAR_PURCHASE = "\u00a7eRIGHT-CLICK to purchase.";
    public static final String ACTIONBAR_REFILL = "\u00a7eRIGHT-CLICK to refill.";

    // Chat messages
    public static final String CHAT_NOT_ENOUGH_GOLD = "\u00a7cYou don't have enough Gold!";
    public static final String CHAT_POWER_ALREADY_ACTIVE = "\u00a7cThe Power has already been activated!";
    public static final String CHAT_REPAIR_START = "\u00a7aRepairing windows. Keep holding SNEAK to continue repairing.";
    public static final String CHAT_REPAIR_COMPLETE = "\u00a7aYou have fully repaired this window!";
    public static final String CHAT_REPAIR_STOPPED = "\u00a7cStopped repairing. Hold SNEAK to continue repairing!";
    public static final String CHAT_REPAIR_INTERRUPTED_ENEMY = "\u00a7cStopped repairing. There are enemies nearby!";
    public static final String CHAT_REPAIR_BLOCKED_ENEMY = "\u00a7cYou can't repair windows while enemies are nearby!";

    // Downed hologram lines
    public static final String HOLO_HOLD_SNEAK_REVIVE = "\u00a7e\u00a7lHOLD SNEAK TO REVIVE!";
    public static final String HOLO_REVIVING = "\u00a7e\u00a7lREVIVING...";

    private UiMessages() {
    }

    public static String formatTime(int totalSeconds) {
        int clamped = Math.max(0, totalSeconds);
        int minutes = clamped / 60;
        int seconds = clamped % 60;
        return String.format(Locale.US, "%d:%02d", minutes, seconds);
    }

    public static String formatTabHeader(String serverDomain) {
        return "\u00a7bYou are playing on \u00a7e\u00a7l" + safeDomain(serverDomain, "play.zombies.local");
    }

    public static String formatTabFooter(String shopDomain) {
        return "\u00a7aRanks, Boosters & MORE! \u00a7c\u00a7l" + safeDomain(shopDomain, "store.zombies.local");
    }

    public static String formatBossBarIdle(String serverDomain) {
        return "\u00a7e\u00a7lPlaying \u00a7f\u00a7lZOMBIES \u00a7e\u00a7lon \u00a7b\u00a7l" + safeDomain(serverDomain, "play.zombies.local");
    }

    public static String formatBossBarInstaKill(double remainingSeconds) {
        return String.format(Locale.US, "\u00a7c\u00a7lInsta Kill\u00a77 - \u00a7a\u00a7l%.1fs", Math.max(0.0, remainingSeconds));
    }

    public static String formatBossBarDoubleGold(double remainingSeconds) {
        return String.format(Locale.US, "\u00a76\u00a7lDouble Gold\u00a77 - \u00a7a\u00a7l%.1fs", Math.max(0.0, remainingSeconds));
    }

    public static String formatDoorOpened(String playerName, AreaId area) {
        String areaName = area != null ? area.getDisplayName() : "Unknown";
        return "\u00a77" + playerName + " \u00a77opened \u00a7a\u00a7l" + areaName + "\u00a77!";
    }

    public static String formatPowerActivatedTitle(String playerName) {
        return "\u00a77" + playerName + " \u00a77activated the Power!";
    }

    public static String formatPowerUpChat(String playerName, PowerUpType type) {
        if (type == PowerUpType.MAX_AMMO) {
            return "\u00a77" + playerName + " \u00a7eactivated \u00a79\u00a7lMax Ammo\u00a7e!";
        }
        if (type == PowerUpType.INSTA_KILL) {
            return "\u00a77" + playerName + " \u00a7eactivated \u00a7c\u00a7lInsta Kill\u00a7e for \u00a7c10s\u00a7e!";
        }
        return "\u00a77" + playerName + " \u00a7eactivated \u00a76\u00a7lDouble Gold\u00a7e for \u00a7c30s\u00a7e!";
    }

    public static String formatDownedChat(String playerName, String killerColoredName, AreaId area) {
        String killer = (killerColoredName != null && !killerColoredName.isEmpty()) ? killerColoredName : "\u00a72Zombie";
        String areaName = area != null ? area.getDisplayName() : AreaId.ALLEY.getDisplayName();
        return "\u00a77" + playerName + " \u00a7ewas knocked down by " + killer
                + " \u00a7ein \u00a7a\u00a7l" + areaName + "\u00a7e! You have \u00a7c25s \u00a7eto revive them!";
    }

    public static String formatDownedSubtitle(String playerName, AreaId area) {
        String areaName = area != null ? area.getDisplayName() : AreaId.ALLEY.getDisplayName();
        return "\u00a77" + playerName + " \u00a77is down in \u00a7a\u00a7l" + areaName + "\u00a77!";
    }

    public static String formatRevivingActionBar(String targetName, double remainingSeconds) {
        return String.format(Locale.US, "\u00a7aReviving \u00a77%s \u00a77- \u00a7c%.1fs",
                targetName, Math.max(0.0, remainingSeconds));
    }

    public static String formatRevivedChat(String reviverName, String targetName) {
        return "\u00a77" + reviverName + " \u00a7erevived \u00a77" + targetName + "\u00a7e!";
    }

    public static String formatKilledByChat(String playerName, String killerColoredName) {
        String killer = (killerColoredName != null && !killerColoredName.isEmpty()) ? killerColoredName : "\u00a72Zombie";
        return "\u00a77" + playerName + " \u00a77was killed by " + killer + "\u00a77!";
    }

    public static String formatRoundTitle(int round) {
        return "\u00a7cRound " + round;
    }

    public static String formatDifficultyBannerLine(Difficulty difficulty) {
        if (difficulty == Difficulty.HARD) {
            return "\u00a7f                             \u00a7c\u00a7lHard Difficulty";
        }
        if (difficulty == Difficulty.RIP) {
            return "\u00a7f                              \u00a74\u00a7lRIP Difficulty";
        }
        return null;
    }

    private static String safeDomain(String domain, String fallback) {
        return (domain != null && !domain.trim().isEmpty()) ? domain : fallback;
    }
}
