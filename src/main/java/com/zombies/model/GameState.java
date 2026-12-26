package com.zombies.model;

/**
 * Lifecycle state of a Dead End match.
 */
public enum GameState {
    LOBBY,
    COUNTDOWN,
    IN_GAME,
    VICTORY,
    GAME_OVER,
    RESETTING
}
