package com.zombies.api;

import com.zombies.model.GoldReason;

import java.util.UUID;

/**
 * Player gold economy service owned by com.zombies.core.
 */
public interface EconomyService {

    int getGold(UUID playerId);

    /**
     * Awards gold to a player, applying Double Gold multiplier when requested and active.
     *
     * @return the actual gold amount added after multipliers (0 if player not in match)
     */
    int addGold(UUID playerId, int baseAmount, GoldReason reason, boolean applyDoubleGold);

    boolean spendGold(UUID playerId, int cost);

    boolean canAfford(UUID playerId, int cost);

    void setGold(UUID playerId, int amount);
}
