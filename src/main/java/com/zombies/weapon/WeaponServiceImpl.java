package com.zombies.weapon;

import com.zombies.api.EnemyService;
import com.zombies.api.GameContext;
import com.zombies.api.GameSession;
import com.zombies.api.UiService;
import com.zombies.api.WeaponService;
import com.zombies.model.EnemyType;
import com.zombies.model.GameState;
import com.zombies.model.PerkId;
import com.zombies.model.PlayerLifeState;
import com.zombies.model.PlayerSession;
import com.zombies.model.WeaponId;
import com.zombies.model.WeaponSlotState;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Core implementation of WeaponService managing Dead End loadouts, hitscan firing,
 * melee attacks, independent per-slot fire cooldowns, reloads, perk hotbar sync, and gun HUD.
 */
public class WeaponServiceImpl implements WeaponService {

    public static final int MELEE_HOTBAR_SLOT = 0;
    public static final int GUN_1_HOTBAR_SLOT = 1;
    public static final int GUN_2_HOTBAR_SLOT = 2;
    public static final int GUN_3_HOTBAR_SLOT = 3;
    public static final int GUN_MAX_HOTBAR_SLOT = GUN_1_HOTBAR_SLOT + PlayerSession.MAX_GUN_SLOTS - 1;
    public static final int PERK_1_HOTBAR_SLOT = 6;
    public static final int PERK_2_HOTBAR_SLOT = 7;
    public static final int PERK_3_HOTBAR_SLOT = 8;

    private static final double BASE_MAX_HEALTH = 20.0;
    private static final double EXTRA_HEALTH_BONUS = 10.0; // +5 hearts (+10 HP)
    private static final int OUT_OF_AMMO_CHAT_COOLDOWN_TICKS = 60;

    private final GameContext context;
    private final HitscanRaycaster raycaster;
    private final Map<UUID, Integer> practiceCooldownTicks = new HashMap<UUID, Integer>();
    private final Map<UUID, Integer> outOfAmmoChatCooldowns = new HashMap<UUID, Integer>();

    public WeaponServiceImpl(GameContext context) {
        this(context, new HitscanRaycaster(context));
    }

    public WeaponServiceImpl(GameContext context, HitscanRaycaster raycaster) {
        this.context = Objects.requireNonNull(context, "context");
        this.raycaster = Objects.requireNonNull(raycaster, "raycaster");
    }

    public HitscanRaycaster getRaycaster() {
        return raycaster;
    }

    @Override
    public void registerListeners(JavaPlugin plugin) {
        if (plugin != null && Bukkit.getPluginManager() != null) {
            Bukkit.getPluginManager().registerEvents(new WeaponListener(context, this), plugin);
        }
    }

    @Override
    public void giveStarterLoadout(Player player) {
        if (player == null) {
            return;
        }
        PlayerSession session = getPlayerSession(player);
        WeaponSlotState knife = new WeaponSlotState(WeaponId.KNIFE, 0, 0, 0);
        WeaponStats pistolStats = WeaponRegistry.getBaseStats(WeaponId.PISTOL);
        WeaponSlotState pistol = new WeaponSlotState(
                WeaponId.PISTOL,
                0,
                pistolStats.getClipSize(),
                pistolStats.getMaxAmmo() - pistolStats.getClipSize());

        if (session != null) {
            session.setMeleeSlot(knife);
            session.setGunSlot(0, pistol);
            for (int i = 1; i < PlayerSession.MAX_GUN_SLOTS; i++) {
                session.setGunSlot(i, null);
            }
        }

        PlayerInventory inv = player.getInventory();
        if (inv != null) {
            inv.clear();
            inv.setArmorContents(new ItemStack[4]);
            inv.setItem(MELEE_HOTBAR_SLOT, WeaponItemFactory.createWeaponItem(knife));
            inv.setItem(GUN_1_HOTBAR_SLOT, WeaponItemFactory.createWeaponItem(pistol));
            int avail = session != null ? session.getAvailableGunSlotCount() : PlayerSession.BASE_GUN_SLOTS;
            for (int i = 1; i < PlayerSession.MAX_GUN_SLOTS; i++) {
                if (i < avail) {
                    inv.setItem(GUN_1_HOTBAR_SLOT + i, WeaponItemFactory.createEmptyGunSlotPlaceholder(i + 1));
                } else {
                    inv.setItem(GUN_1_HOTBAR_SLOT + i, null);
                }
            }
            inv.setHeldItemSlot(GUN_1_HOTBAR_SLOT);
        }

        applyPerkLoadoutChange(player);
        refreshPlayerHud(player);
    }

    @Override
    public void givePracticeLoadout(Player player) {
        if (player == null) {
            return;
        }
        WeaponSlotState knife = new WeaponSlotState(WeaponId.KNIFE, 0, 0, 0);
        PlayerInventory inv = player.getInventory();
        if (inv != null) {
            inv.clear();
            inv.setArmorContents(new ItemStack[4]);
            inv.setItem(MELEE_HOTBAR_SLOT, WeaponItemFactory.createWeaponItem(knife));
            inv.setItem(GUN_1_HOTBAR_SLOT, WeaponItemFactory.createPracticeGunItem());
            inv.setItem(8, WeaponItemFactory.createReturnLobbyBed());
            inv.setHeldItemSlot(GUN_1_HOTBAR_SLOT);
        }
        player.setLevel(0);
        player.setExp(0.0F);
    }

    @Override
    public boolean grantWeapon(Player player, WeaponId weaponId, int preferredSlot) {
        if (player == null || weaponId == null) {
            return false;
        }
        PlayerSession session = getPlayerSession(player);
        if (session == null) {
            return false;
        }

        if (weaponId.isMelee()) {
            WeaponSlotState melee = new WeaponSlotState(weaponId, 0, 0, 0);
            session.setMeleeSlot(melee);
            setHotbarItem(player, MELEE_HOTBAR_SLOT, WeaponItemFactory.createWeaponItem(melee));
            refreshPlayerHud(player);
            return true;
        }

        // If already owned, refill ammo while preserving Ultimate tier
        int existingGunIdx = session.findGunSlotIndex(weaponId);
        if (existingGunIdx >= 0) {
            return refillWeaponAmmo(player, weaponId);
        }

        int availableSlots = session.getAvailableGunSlotCount();
        int targetGunIndex = resolveTargetGunIndex(player, session, preferredSlot, availableSlots);

        WeaponStats stats = WeaponRegistry.getBaseStats(weaponId);
        WeaponSlotState newState = new WeaponSlotState(
                weaponId,
                0,
                stats.getClipSize(),
                stats.getMaxAmmo() - stats.getClipSize());
        session.setGunSlot(targetGunIndex, newState);

        int hotbarSlot = GUN_1_HOTBAR_SLOT + targetGunIndex;
        setHotbarItem(player, hotbarSlot, WeaponItemFactory.createWeaponItem(newState));
        refreshPlayerHud(player);
        return true;
    }

    private int resolveTargetGunIndex(Player player, PlayerSession session, int preferredSlot, int availableSlots) {
        // Explicit preferred slot (hotbar 1..3) if empty
        if (preferredSlot >= GUN_1_HOTBAR_SLOT && preferredSlot < GUN_1_HOTBAR_SLOT + availableSlots) {
            int idx = preferredSlot - GUN_1_HOTBAR_SLOT;
            if (session.getGunSlot(idx) == null) {
                return idx;
            }
        }
        // Any empty active gun slot
        int emptyIdx = session.findEmptyGunSlotIndex();
        if (emptyIdx >= 0) {
            return emptyIdx;
        }
        // Explicit preferred slot replacement
        if (preferredSlot >= GUN_1_HOTBAR_SLOT && preferredSlot < GUN_1_HOTBAR_SLOT + availableSlots) {
            return preferredSlot - GUN_1_HOTBAR_SLOT;
        }
        // Replace currently held gun slot if holding a valid gun slot
        PlayerInventory inv = player.getInventory();
        if (inv != null) {
            int held = inv.getHeldItemSlot();
            if (held >= GUN_1_HOTBAR_SLOT && held < GUN_1_HOTBAR_SLOT + availableSlots) {
                return held - GUN_1_HOTBAR_SLOT;
            }
        }
        return 0;
    }

    @Override
    public boolean refillWeaponAmmo(Player player, WeaponId weaponId) {
        if (player == null || weaponId == null || weaponId.isMelee()) {
            return false;
        }
        PlayerSession session = getPlayerSession(player);
        if (session == null) {
            return false;
        }
        int gunIdx = session.findGunSlotIndex(weaponId);
        if (gunIdx < 0) {
            return false;
        }
        WeaponSlotState state = session.getGunSlot(gunIdx);
        if (state == null) {
            return false;
        }
        refillSlotState(state);
        setHotbarItem(player, GUN_1_HOTBAR_SLOT + gunIdx, WeaponItemFactory.createWeaponItem(state));
        refreshPlayerHud(player);
        return true;
    }

    @Override
    public void refillAllAmmo(Player player) {
        if (player == null) {
            return;
        }
        PlayerSession session = getPlayerSession(player);
        if (session == null) {
            return;
        }
        int limit = session.getAvailableGunSlotCount();
        for (int i = 0; i < limit; i++) {
            WeaponSlotState state = session.getGunSlot(i);
            if (state != null) {
                refillSlotState(state);
                setHotbarItem(player, GUN_1_HOTBAR_SLOT + i, WeaponItemFactory.createWeaponItem(state));
            }
        }
        refreshPlayerHud(player);
    }

    @Override
    public void refillAllPlayersAmmo() {
        GameSession gameSession = context.getSession();
        if (gameSession == null) {
            return;
        }
        for (Player player : gameSession.getOnlinePlayers()) {
            refillAllAmmo(player);
        }
    }

    @Override
    public boolean canUpgradeHeldWeapon(Player player) {
        WeaponSlotState held = getHeldWeaponState(player);
        return held != null && held.canUpgrade();
    }

    @Override
    public boolean upgradeHeldWeapon(Player player) {
        if (player == null || player.getInventory() == null) {
            return false;
        }
        int heldSlot = player.getInventory().getHeldItemSlot();
        PlayerSession session = getPlayerSession(player);
        if (session == null) {
            return false;
        }
        WeaponSlotState state = session.getWeaponAtHotbarSlot(heldSlot);
        if (state == null || !state.canUpgrade()) {
            return false;
        }
        state.setUpgradeTier(state.getUpgradeTier() + 1);
        if (!state.getWeaponId().isMelee()) {
            refillSlotState(state);
        }
        setHotbarItem(player, heldSlot, WeaponItemFactory.createWeaponItem(state));
        refreshPlayerHud(player);
        return true;
    }

    @Override
    public void clearThirdGunSlot(Player player) {
        if (player == null) {
            return;
        }
        PlayerSession session = getPlayerSession(player);
        int keepCount = session != null ? session.getAvailableGunSlotCount() : PlayerSession.BASE_GUN_SLOTS;
        for (int i = keepCount; i < PlayerSession.MAX_GUN_SLOTS; i++) {
            if (session != null) {
                session.setGunSlot(i, null);
            }
            setHotbarItem(player, GUN_1_HOTBAR_SLOT + i, null);
        }
        refreshPlayerHud(player);
    }

    @Override
    public void applyPerkLoadoutChange(Player player) {
        if (player == null) {
            return;
        }
        PlayerSession session = getPlayerSession(player);
        if (session == null) {
            return;
        }

        // Update hotbar slots 6, 7, 8 with active perks or placeholders
        List<PerkId> perks = session.getActivePerks();
        for (int i = 0; i < PlayerSession.MAX_PERKS; i++) {
            int slot = PERK_1_HOTBAR_SLOT + i;
            if (i < perks.size()) {
                setHotbarItem(player, slot, WeaponItemFactory.createPerkItem(perks.get(i)));
            } else {
                setHotbarItem(player, slot, WeaponItemFactory.createEmptyPerkSlotPlaceholder(i + 1));
            }
        }

        // Sync active gun slot placeholders (slots 1..MAX_GUN_SLOTS) and trim excess slots if lowered
        int availableGunSlots = session.getAvailableGunSlotCount();
        for (int i = 0; i < PlayerSession.MAX_GUN_SLOTS; i++) {
            int hotbarSlot = GUN_1_HOTBAR_SLOT + i;
            if (i < availableGunSlots) {
                if (session.getGunSlot(i) == null) {
                    setHotbarItem(player, hotbarSlot, WeaponItemFactory.createEmptyGunSlotPlaceholder(i + 1));
                }
            } else {
                if (session.getGunSlot(i) != null) {
                    session.setGunSlot(i, null);
                }
                setHotbarItem(player, hotbarSlot, null);
            }
        }

        // Speed perk -> Speed I
        if (session.hasPerk(PerkId.SPEED)) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 1000000, 0, true, false), true);
        } else {
            player.removePotionEffect(PotionEffectType.SPEED);
        }

        // Extra Health perk -> +10 HP (+5 hearts, 30 HP total)
        double targetMaxHealth = session.hasPerk(PerkId.EXTRA_HEALTH)
                ? BASE_MAX_HEALTH + EXTRA_HEALTH_BONUS
                : BASE_MAX_HEALTH;
        if (Math.abs(player.getMaxHealth() - targetMaxHealth) > 0.01) {
            double oldMax = player.getMaxHealth();
            player.setMaxHealth(targetMaxHealth);
            if (targetMaxHealth > oldMax) {
                player.setHealth(Math.min(targetMaxHealth, player.getHealth() + (targetMaxHealth - oldMax)));
            } else if (player.getHealth() > targetMaxHealth) {
                player.setHealth(targetMaxHealth);
            }
        }
    }

    @Override
    public void tickWeapons() {
        GameSession gameSession = context.getSession();
        if (gameSession == null) {
            return;
        }

        // Decrement lobby practice gun cooldowns
        for (Map.Entry<UUID, Integer> entry : new HashMap<UUID, Integer>(practiceCooldownTicks).entrySet()) {
            int next = entry.getValue() - 1;
            if (next <= 0) {
                practiceCooldownTicks.remove(entry.getKey());
            } else {
                practiceCooldownTicks.put(entry.getKey(), next);
            }
        }
        for (Map.Entry<UUID, Integer> entry : new HashMap<UUID, Integer>(outOfAmmoChatCooldowns).entrySet()) {
            int next = entry.getValue() - 1;
            if (next <= 0) {
                outOfAmmoChatCooldowns.remove(entry.getKey());
            } else {
                outOfAmmoChatCooldowns.put(entry.getKey(), next);
            }
        }

        if (gameSession.getState() != GameState.IN_GAME) {
            return;
        }

        UiService ui = context.getUi();
        for (Player player : gameSession.getOnlinePlayers()) {
            if (player == null) {
                continue;
            }
            PlayerSession session = gameSession.getPlayerSession(player.getUniqueId());
            if (session == null || session.getLifeState() != PlayerLifeState.ALIVE) {
                continue;
            }

            // Tick melee slot cooldowns independently
            WeaponSlotState melee = session.getMeleeSlot();
            if (melee != null) {
                tickSlotCooldowns(melee);
            }

            int heldSlot = player.getInventory() != null ? player.getInventory().getHeldItemSlot() : -1;

            // Tick all gun slots independently (enabling weapon-swapping)
            for (int i = 0; i < PlayerSession.MAX_GUN_SLOTS; i++) {
                WeaponSlotState gun = session.getGunSlot(i);
                if (gun == null) {
                    continue;
                }
                tickSlotCooldowns(gun);

                int hotbarSlot = GUN_1_HOTBAR_SLOT + i;
                if (gun.isReloading()) {
                    if (heldSlot != hotbarSlot) {
                        // Safety guard: reload cancels if slot is no longer held
                        gun.cancelReload();
                        setHotbarItem(player, hotbarSlot, WeaponItemFactory.createWeaponItem(gun));
                        continue;
                    }
                    int rem = gun.getReloadRemainingTicks() - 1;
                    gun.setReloadRemainingTicks(rem);
                    if (rem <= 0) {
                        completeReload(player, gun, hotbarSlot);
                    } else {
                        setHotbarItem(player, hotbarSlot, WeaponItemFactory.createWeaponItem(gun));
                        if (ui != null) {
                            ui.sendActionBar(player, "\u00a7c\u00a7lRELOADING");
                        }
                    }
                }
            }

            refreshPlayerHud(player);
        }
    }

    @Override
    public void onPlayerShoot(Player player) {
        if (player == null || player.getInventory() == null) {
            return;
        }
        GameSession gameSession = context.getSession();
        if (gameSession == null) {
            return;
        }

        GameState state = gameSession.getState();
        int heldSlot = player.getInventory().getHeldItemSlot();

        // Lobby Practice Gun handling
        if (state == GameState.LOBBY || state == GameState.COUNTDOWN) {
            if (heldSlot == GUN_1_HOTBAR_SLOT) {
                handlePracticeShot(player);
            }
            return;
        }

        if (state != GameState.IN_GAME) {
            return;
        }

        PlayerSession session = gameSession.getPlayerSession(player.getUniqueId());
        if (session == null || session.getLifeState() != PlayerLifeState.ALIVE) {
            return;
        }

        if (heldSlot < GUN_1_HOTBAR_SLOT || heldSlot >= GUN_1_HOTBAR_SLOT + session.getAvailableGunSlotCount()) {
            return;
        }

        WeaponSlotState gun = session.getWeaponAtHotbarSlot(heldSlot);
        if (gun == null || gun.getWeaponId().isMelee()) {
            return;
        }
        if (gun.isReloading() || gun.getFireCooldownTicks() > 0) {
            return;
        }

        WeaponStats stats = WeaponRegistry.getStats(gun.getWeaponId(), gun.getUpgradeTier());
        if (gun.getClipAmmo() <= 0) {
            if (gun.getReserveAmmo() > 0) {
                startReload(player, gun, stats, heldSlot);
            } else {
                notifyOutOfAmmo(player);
            }
            return;
        }

        int shotsInBurst = Math.min(gun.getClipAmmo(), Math.max(1, stats.getBulletsPerBurst()));
        gun.setClipAmmo(gun.getClipAmmo() - shotsInBurst);

        int cooldown = WeaponRegistry.computeEffectiveCooldownTicks(stats, session.hasPerk(PerkId.QUICK_FIRE));
        gun.setFireCooldownTicks(cooldown);
        gun.setMaxFireCooldownTicks(cooldown);

        session.incrementShotsFired();

        UiService ui = context.getUi();
        if (ui != null && stats.getFireSound() != null) {
            ui.playSound(player.getLocation(), stats.getFireSound(), stats.getFireSoundVolume(), stats.getFireSoundPitch());
        }

        raycaster.fireWeapon(player, session, stats, shotsInBurst, false);

        // Auto-trigger reload when clip empties and reserve ammo remains
        if (gun.getClipAmmo() <= 0 && gun.getReserveAmmo() > 0) {
            startReload(player, gun, stats, heldSlot);
        } else {
            setHotbarItem(player, heldSlot, WeaponItemFactory.createWeaponItem(gun));
        }

        refreshPlayerHud(player);
    }

    /**
     * Resolves melee attack for Knife (incl. Ultimate Smite II) and The Puncher (AoE + knockback cooldown).
     */
    public void onPlayerMelee(Player player, LivingEntity directTarget) {
        if (player == null) {
            return;
        }
        GameSession gameSession = context.getSession();
        if (gameSession == null) {
            return;
        }
        // Lobby Practice Dummy melee feedback
        if (gameSession.getState() == GameState.LOBBY || gameSession.getState() == GameState.COUNTDOWN) {
            UiService ui = context.getUi();
            if (ui != null && directTarget != null && ui.isPracticeDummy(directTarget)) {
                ui.playSoundForPlayer(player, "random.successful_hit", 1.0F, 1.492F);
                ui.playSound(directTarget.getLocation(), "mob.zombie.hurt", 1.0F, 1.0F);
                ui.spawnParticle(directTarget.getLocation().clone().add(0.0, 1.2, 0.0), "CRIT", 0.25F, 0.25F, 0.25F, 0.1F, 8);
                ui.sendActionBar(player, "\u00a7cPractice Dummy \u00a77- \u00a7aMelee Hit!");
            }
            return;
        }
        if (gameSession.getState() != GameState.IN_GAME) {
            return;
        }
        PlayerSession session = gameSession.getPlayerSession(player.getUniqueId());
        if (session == null || session.getLifeState() != PlayerLifeState.ALIVE) {
            return;
        }
        WeaponSlotState melee = session.getMeleeSlot();
        if (melee == null || melee.getFireCooldownTicks() > 0) {
            return;
        }

        WeaponStats stats = WeaponRegistry.getStats(melee.getWeaponId(), melee.getUpgradeTier());
        melee.setFireCooldownTicks(stats.getFireCooldownTicks());
        melee.setMaxFireCooldownTicks(stats.getFireCooldownTicks());

        EnemyService enemies = context.getEnemies();
        UiService ui = context.getUi();
        if (enemies == null) {
            return;
        }

        if (melee.getWeaponId() == WeaponId.THE_PUNCHER) {
            Location center = directTarget != null && directTarget.getLocation() != null
                    ? directTarget.getLocation()
                    : player.getLocation();
            Vector dir = player.getLocation() != null && player.getLocation().getDirection() != null
                    ? player.getLocation().getDirection().clone().normalize()
                    : new Vector(0, 0, 1);

            boolean knockbackReady = melee.getSpecialCooldownTicks() <= 0;
            Vector kb = knockbackReady
                    ? new Vector(dir.getX() * 1.4, 0.45, dir.getZ() * 1.4)
                    : new Vector(0, 0, 0);

            enemies.knockbackEnemiesInRadius(
                    center,
                    3.5,
                    kb,
                    player,
                    stats.getDamage(),
                    stats.getMeleeAoeMaxTargets());

            if (knockbackReady) {
                melee.setSpecialCooldownTicks(stats.getMeleeSpecialCooldownTicks());
                if (ui != null && center != null) {
                    ui.playSound(center, stats.getFireSound(), stats.getFireSoundVolume(), stats.getFireSoundPitch());
                    ui.spawnParticle(center, "EXPLOSION_NORMAL", 0.5F, 0.5F, 0.5F, 0.1F, 8);
                }
            }
            return;
        }

        // Standard / Ultimate Knife
        if (directTarget != null && enemies.isGameEnemy(directTarget)) {
            UUID targetId = directTarget.getUniqueId();
            EnemyType type = enemies.getEnemyType(targetId);
            double damage = WeaponRegistry.computeEffectiveDamage(stats, type);
            if (enemies.damageEnemy(targetId, player, damage, false, melee.getWeaponId(), false)) {
                if (ui != null) {
                    ui.playSoundForPlayer(player, "random.successful_hit", 1.0F, 1.492F);
                }
            }
        }
    }

    @Override
    public void onPlayerReload(Player player) {
        if (player == null || player.getInventory() == null) {
            return;
        }
        GameSession gameSession = context.getSession();
        if (gameSession == null || gameSession.getState() != GameState.IN_GAME) {
            return;
        }
        PlayerSession session = gameSession.getPlayerSession(player.getUniqueId());
        if (session == null || session.getLifeState() != PlayerLifeState.ALIVE) {
            return;
        }

        int heldSlot = player.getInventory().getHeldItemSlot();
        WeaponSlotState gun = session.getWeaponAtHotbarSlot(heldSlot);
        if (gun == null || gun.getWeaponId().isMelee() || gun.isReloading()) {
            return;
        }

        WeaponStats stats = WeaponRegistry.getStats(gun.getWeaponId(), gun.getUpgradeTier());
        if (gun.getClipAmmo() >= stats.getClipSize()) {
            return;
        }
        if (gun.getReserveAmmo() <= 0) {
            if (gun.getClipAmmo() <= 0) {
                notifyOutOfAmmo(player);
            }
            return;
        }

        startReload(player, gun, stats, heldSlot);
    }

    @Override
    public void onPlayerSlotChange(Player player, int newSlot) {
        if (player == null) {
            return;
        }
        PlayerSession session = getPlayerSession(player);
        if (session == null) {
            return;
        }

        // Cancel any active reload when switching hotbar slots
        for (int i = 0; i < PlayerSession.MAX_GUN_SLOTS; i++) {
            WeaponSlotState gun = session.getGunSlot(i);
            if (gun != null && gun.isReloading()) {
                gun.cancelReload();
                setHotbarItem(player, GUN_1_HOTBAR_SLOT + i, WeaponItemFactory.createWeaponItem(gun));
            }
        }

        refreshPlayerHudForSlot(player, session, newSlot);
    }

    @Override
    public void refreshPlayerHud(Player player) {
        if (player == null || player.getInventory() == null) {
            return;
        }
        PlayerSession session = getPlayerSession(player);
        if (session == null) {
            return;
        }
        refreshPlayerHudForSlot(player, session, player.getInventory().getHeldItemSlot());
    }

    private void refreshPlayerHudForSlot(Player player, PlayerSession session, int hotbarSlot) {
        WeaponSlotState state = session.getWeaponAtHotbarSlot(hotbarSlot);
        if (state == null || state.getWeaponId().isMelee()) {
            player.setLevel(0);
            player.setExp(0.0F);
            return;
        }

        player.setLevel(Math.max(0, state.getTotalAmmo()));

        float progress;
        if (state.getFireCooldownTicks() <= 0 || state.getMaxFireCooldownTicks() <= 0) {
            progress = 0.99F;
        } else {
            float ratio = 1.0F - (state.getFireCooldownTicks() / (float) state.getMaxFireCooldownTicks());
            progress = Math.max(0.0F, Math.min(0.99F, ratio));
        }
        player.setExp(progress);
    }

    @Override
    public void resetWeapons() {
        practiceCooldownTicks.clear();
        outOfAmmoChatCooldowns.clear();
    }

    private void handlePracticeShot(Player player) {
        UUID id = player.getUniqueId();
        if (practiceCooldownTicks.containsKey(id)) {
            return;
        }
        WeaponStats pistolStats = WeaponRegistry.getBaseStats(WeaponId.PISTOL);
        practiceCooldownTicks.put(id, pistolStats.getFireCooldownTicks());
        UiService ui = context.getUi();
        if (ui != null) {
            ui.playSound(player.getLocation(), pistolStats.getFireSound(),
                    pistolStats.getFireSoundVolume(), pistolStats.getFireSoundPitch());
        }
        raycaster.fireWeapon(player, null, pistolStats, 1, true);
    }

    private void startReload(Player player, WeaponSlotState gun, WeaponStats stats, int hotbarSlot) {
        int reloadTicks = Math.max(1, stats.getReloadTicks());
        gun.setReloading(true);
        gun.setReloadTotalTicks(reloadTicks);
        gun.setReloadRemainingTicks(reloadTicks);
        setHotbarItem(player, hotbarSlot, WeaponItemFactory.createWeaponItem(gun));
        UiService ui = context.getUi();
        if (ui != null) {
            ui.sendActionBar(player, "\u00a7c\u00a7lRELOADING");
        }
    }

    private void completeReload(Player player, WeaponSlotState gun, int hotbarSlot) {
        WeaponStats stats = WeaponRegistry.getStats(gun.getWeaponId(), gun.getUpgradeTier());
        int needed = Math.max(0, stats.getClipSize() - gun.getClipAmmo());
        int loaded = Math.min(needed, gun.getReserveAmmo());
        gun.setClipAmmo(gun.getClipAmmo() + loaded);
        gun.setReserveAmmo(gun.getReserveAmmo() - loaded);
        gun.cancelReload();

        setHotbarItem(player, hotbarSlot, WeaponItemFactory.createWeaponItem(gun));
        UiService ui = context.getUi();
        if (ui != null) {
            ui.playSoundForPlayer(player, "mob.horse.gallop", 1.0F, 0.492F);
        }
        refreshPlayerHud(player);
    }

    private void notifyOutOfAmmo(Player player) {
        UiService ui = context.getUi();
        if (ui == null) {
            return;
        }
        ui.sendActionBar(player, "\u00a7c\u00a7lOUT OF AMMO");
        UUID id = player.getUniqueId();
        if (!outOfAmmoChatCooldowns.containsKey(id)) {
            outOfAmmoChatCooldowns.put(id, OUT_OF_AMMO_CHAT_COOLDOWN_TICKS);
            ui.sendChat(player,
                    "\u00a7c\u00a7lThis weapon is out of ammo! You can refill ammo at the place that you purchased the weapon or through collecting the \u00a79\u00a7lMax Ammo Power Up\u00a7c\u00a7l.");
        }
    }

    private void refillSlotState(WeaponSlotState state) {
        WeaponStats stats = WeaponRegistry.getStats(state.getWeaponId(), state.getUpgradeTier());
        state.setClipAmmo(stats.getClipSize());
        state.setReserveAmmo(Math.max(0, stats.getMaxAmmo() - stats.getClipSize()));
        state.cancelReload();
    }

    private void tickSlotCooldowns(WeaponSlotState state) {
        if (state.getFireCooldownTicks() > 0) {
            state.setFireCooldownTicks(state.getFireCooldownTicks() - 1);
        }
        if (state.getSpecialCooldownTicks() > 0) {
            state.setSpecialCooldownTicks(state.getSpecialCooldownTicks() - 1);
        }
    }

    private WeaponSlotState getHeldWeaponState(Player player) {
        if (player == null || player.getInventory() == null) {
            return null;
        }
        PlayerSession session = getPlayerSession(player);
        if (session == null) {
            return null;
        }
        return session.getWeaponAtHotbarSlot(player.getInventory().getHeldItemSlot());
    }

    private PlayerSession getPlayerSession(Player player) {
        GameSession gameSession = context.getSession();
        return gameSession != null ? gameSession.getPlayerSession(player.getUniqueId()) : null;
    }

    private void setHotbarItem(Player player, int slot, org.bukkit.inventory.ItemStack item) {
        PlayerInventory inv = player.getInventory();
        if (inv != null && slot >= 0 && slot < 9) {
            inv.setItem(slot, item);
        }
    }
}
