package com.zombies.model;

/**
 * Reason for awarding gold to a player (used for formatting chat feedback).
 */
public enum GoldReason {
    BODY_HIT,
    CRITICAL_HIT,
    MELEE_HIT,
    WINDOW_REPAIR,
    INSTA_KILL,
    ROUND_BONUS,
    ADMIN,
    OTHER
}
