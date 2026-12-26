package com.zombies.model;

/**
 * Dead End power-up types.
 */
public enum PowerUpType {
    INSTA_KILL("\u00a7c\u00a7lINSTA KILL", "\u00a7cInsta Kill", "\u00a7c\u00a7lInsta Kill", 10),
    DOUBLE_GOLD("\u00a76\u00a7lDOUBLE GOLD", "\u00a76Double Gold", "\u00a76\u00a7lDouble Gold", 30),
    MAX_AMMO("\u00a79\u00a7lMAX AMMO", "\u00a79Max Ammo", "\u00a79\u00a7lMax Ammo", 0);

    private final String hologramLabel;
    private final String subtitleLabel;
    private final String chatLabel;
    private final int durationSeconds;

    PowerUpType(String hologramLabel, String subtitleLabel, String chatLabel, int durationSeconds) {
        this.hologramLabel = hologramLabel;
        this.subtitleLabel = subtitleLabel;
        this.chatLabel = chatLabel;
        this.durationSeconds = durationSeconds;
    }

    public String getHologramLabel() {
        return hologramLabel;
    }

    public String getSubtitleLabel() {
        return subtitleLabel;
    }

    public String getChatLabel() {
        return chatLabel;
    }

    public int getDurationSeconds() {
        return durationSeconds;
    }

    public boolean isTimed() {
        return durationSeconds > 0;
    }
}
