package com.zombies.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Mutable per-player state for the duration of a Dead End match.
 */
public class PlayerSession {
    public static final int MAX_PERKS = 3;
    public static final int BASE_GUN_SLOTS = 2;
    public static final int MAX_GUN_SLOTS = 5;

    private final UUID playerId;
    private final String playerName;

    private PlayerLifeState lifeState = PlayerLifeState.ALIVE;
    private int gold;
    private AreaId currentArea = AreaId.ALLEY;
    private ArmorTier upperArmor = ArmorTier.NONE;
    private ArmorTier lowerArmor = ArmorTier.NONE;

    private int baseGunSlots = BASE_GUN_SLOTS;
    private WeaponSlotState meleeSlot;
    private final WeaponSlotState[] gunSlots = new WeaponSlotState[MAX_GUN_SLOTS];
    private final List<PerkId> activePerks = new ArrayList<PerkId>(MAX_PERKS);

    private double bleedoutRemainingSeconds;
    private double reviveProgressSeconds;
    private UUID currentReviver;
    private int downedNpcEntityId = -1;
    private Vec3 downedPosition;

    private int kills;
    private int shotsFired;
    private int shotsHit;
    private int headshots;
    private int revives;
    private int doorsOpened;
    private int timesDowned;
    private int deaths;

    public PlayerSession(UUID playerId, String playerName) {
        this.playerId = Objects.requireNonNull(playerId, "playerId");
        this.playerName = Objects.requireNonNull(playerName, "playerName");
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public String getPlayerName() {
        return playerName;
    }

    public PlayerLifeState getLifeState() {
        return lifeState;
    }

    public void setLifeState(PlayerLifeState lifeState) {
        this.lifeState = Objects.requireNonNull(lifeState, "lifeState");
    }

    public int getGold() {
        return gold;
    }

    public void setGold(int gold) {
        this.gold = Math.max(0, gold);
    }

    public AreaId getCurrentArea() {
        return currentArea;
    }

    public void setCurrentArea(AreaId currentArea) {
        this.currentArea = currentArea != null ? currentArea : AreaId.ALLEY;
    }

    public ArmorTier getUpperArmor() {
        return upperArmor;
    }

    public void setUpperArmor(ArmorTier upperArmor) {
        this.upperArmor = upperArmor != null ? upperArmor : ArmorTier.NONE;
    }

    public ArmorTier getLowerArmor() {
        return lowerArmor;
    }

    public void setLowerArmor(ArmorTier lowerArmor) {
        this.lowerArmor = lowerArmor != null ? lowerArmor : ArmorTier.NONE;
    }

    public WeaponSlotState getMeleeSlot() {
        return meleeSlot;
    }

    public void setMeleeSlot(WeaponSlotState meleeSlot) {
        this.meleeSlot = meleeSlot;
    }

    public WeaponSlotState[] getGunSlots() {
        return gunSlots;
    }

    public WeaponSlotState getGunSlot(int gunIndex) {
        if (gunIndex < 0 || gunIndex >= gunSlots.length) {
            return null;
        }
        return gunSlots[gunIndex];
    }

    public void setGunSlot(int gunIndex, WeaponSlotState state) {
        if (gunIndex >= 0 && gunIndex < gunSlots.length) {
            gunSlots[gunIndex] = state;
        }
    }

    public int getBaseGunSlots() {
        return baseGunSlots;
    }

    public void setBaseGunSlots(int baseGunSlots) {
        this.baseGunSlots = Math.max(1, Math.min(MAX_GUN_SLOTS, baseGunSlots));
    }

    public int getAvailableGunSlotCount() {
        return Math.min(MAX_GUN_SLOTS, baseGunSlots + (hasPerk(PerkId.EXTRA_WEAPON) ? 1 : 0));
    }

    public WeaponSlotState getWeaponAtHotbarSlot(int hotbarSlot) {
        if (hotbarSlot == 0) {
            return meleeSlot;
        }
        if (hotbarSlot >= 1 && hotbarSlot <= MAX_GUN_SLOTS) {
            return gunSlots[hotbarSlot - 1];
        }
        return null;
    }

    public void setWeaponAtHotbarSlot(int hotbarSlot, WeaponSlotState state) {
        if (hotbarSlot == 0) {
            meleeSlot = state;
        } else if (hotbarSlot >= 1 && hotbarSlot <= MAX_GUN_SLOTS) {
            gunSlots[hotbarSlot - 1] = state;
        }
    }

    public int findGunSlotIndex(WeaponId weaponId) {
        if (weaponId == null) {
            return -1;
        }
        int limit = getAvailableGunSlotCount();
        for (int i = 0; i < limit; i++) {
            if (gunSlots[i] != null && gunSlots[i].getWeaponId() == weaponId) {
                return i;
            }
        }
        return -1;
    }

    public int findEmptyGunSlotIndex() {
        int limit = getAvailableGunSlotCount();
        for (int i = 0; i < limit; i++) {
            if (gunSlots[i] == null) {
                return i;
            }
        }
        return -1;
    }

    public List<PerkId> getActivePerks() {
        return Collections.unmodifiableList(activePerks);
    }

    public boolean hasPerk(PerkId perk) {
        return perk != null && activePerks.contains(perk);
    }

    public boolean addPerk(PerkId perk) {
        if (perk == null || activePerks.contains(perk) || activePerks.size() >= MAX_PERKS) {
            return false;
        }
        return activePerks.add(perk);
    }

    public boolean removePerk(PerkId perk) {
        return perk != null && activePerks.remove(perk);
    }

    public void clearPerks() {
        activePerks.clear();
    }

    public double getBleedoutRemainingSeconds() {
        return bleedoutRemainingSeconds;
    }

    public void setBleedoutRemainingSeconds(double bleedoutRemainingSeconds) {
        this.bleedoutRemainingSeconds = Math.max(0.0, bleedoutRemainingSeconds);
    }

    public double getReviveProgressSeconds() {
        return reviveProgressSeconds;
    }

    public void setReviveProgressSeconds(double reviveProgressSeconds) {
        this.reviveProgressSeconds = Math.max(0.0, reviveProgressSeconds);
    }

    public UUID getCurrentReviver() {
        return currentReviver;
    }

    public void setCurrentReviver(UUID currentReviver) {
        this.currentReviver = currentReviver;
    }

    public int getDownedNpcEntityId() {
        return downedNpcEntityId;
    }

    public void setDownedNpcEntityId(int downedNpcEntityId) {
        this.downedNpcEntityId = downedNpcEntityId;
    }

    public Vec3 getDownedPosition() {
        return downedPosition;
    }

    public void setDownedPosition(Vec3 downedPosition) {
        this.downedPosition = downedPosition;
    }

    public int getKills() {
        return kills;
    }

    public void incrementKills() {
        kills++;
    }

    public int getShotsFired() {
        return shotsFired;
    }

    public void incrementShotsFired() {
        shotsFired++;
    }

    public int getShotsHit() {
        return shotsHit;
    }

    public void incrementShotsHit() {
        shotsHit++;
    }

    public int getHeadshots() {
        return headshots;
    }

    public void incrementHeadshots() {
        headshots++;
    }

    public int getRevives() {
        return revives;
    }

    public void incrementRevives() {
        revives++;
    }

    public int getDoorsOpened() {
        return doorsOpened;
    }

    public void incrementDoorsOpened() {
        doorsOpened++;
    }

    public int getTimesDowned() {
        return timesDowned;
    }

    public void incrementTimesDowned() {
        timesDowned++;
    }

    public int getDeaths() {
        return deaths;
    }

    public void incrementDeaths() {
        deaths++;
    }

    public int getGunAccuracyPercent() {
        if (shotsFired <= 0) {
            return 0;
        }
        return (int) Math.round((shotsHit * 100.0) / shotsFired);
    }

    public int getHeadshotAccuracyPercent() {
        if (shotsHit <= 0) {
            return 0;
        }
        return (int) Math.round((headshots * 100.0) / shotsHit);
    }

    public void resetForNewMatch() {
        lifeState = PlayerLifeState.ALIVE;
        gold = 0;
        currentArea = AreaId.ALLEY;
        upperArmor = ArmorTier.NONE;
        lowerArmor = ArmorTier.NONE;
        meleeSlot = null;
        for (int i = 0; i < gunSlots.length; i++) {
            gunSlots[i] = null;
        }
        activePerks.clear();
        bleedoutRemainingSeconds = 0.0;
        reviveProgressSeconds = 0.0;
        currentReviver = null;
        downedNpcEntityId = -1;
        downedPosition = null;
        kills = 0;
        shotsFired = 0;
        shotsHit = 0;
        headshots = 0;
        revives = 0;
        doorsOpened = 0;
        timesDowned = 0;
        deaths = 0;
    }
}
