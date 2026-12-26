package com.zombies.api;

import com.zombies.model.Difficulty;

/**
 * Round table and timed wave spawning service.
 */
public interface WaveService extends ZombiesModule {

    void startRound(int round, Difficulty difficulty);

    void tickWaves();

    boolean isRoundSpawningComplete();

    int getTotalPlannedForRound();

    int getRemainingToSpawn();

    void reset();
}
