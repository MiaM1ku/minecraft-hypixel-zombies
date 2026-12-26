package com.zombies.mechanics;

import com.zombies.api.EnemyService;
import com.zombies.api.GameContext;
import com.zombies.api.GameSession;
import com.zombies.api.UiService;
import com.zombies.api.WaveService;
import com.zombies.api.WeaponService;
import com.zombies.model.Difficulty;
import com.zombies.model.EnemyType;
import com.zombies.model.PowerUpType;
import com.zombies.ui.UiMessages;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * Manages Dead End power-up scheduling, ground drops (1200-tick lifetime, last-10s white flash,
 * floating item + hologram + NOTE particles), pickup firework FX, boss-round suppression,
 * and active Insta-Kill (10s) / Double Gold (30s) timers.
 */
public class PowerUpManagerImpl {

    public static final int GROUND_LIFETIME_TICKS = 1200; // 60 seconds
    public static final int FLASH_WARNING_TICKS = 200;    // last 10 seconds
    public static final int INSTA_KILL_DURATION_TICKS = 200;  // 10 seconds
    public static final int DOUBLE_GOLD_DURATION_TICKS = 600; // 30 seconds
    public static final double PICKUP_RADIUS_SQUARED = 1.75 * 1.75;
    private static final double DOUBLE_GOLD_DROP_CHANCE = 0.06;

    public static final class ActiveDrop {
        final String hologramId;
        final PowerUpType type;
        final Location location;
        final Item itemEntity;
        int remainingTicks;
        boolean flashedWhite;

        ActiveDrop(String hologramId, PowerUpType type, Location location, Item itemEntity) {
            this.hologramId = hologramId;
            this.type = type;
            this.location = location.clone();
            this.itemEntity = itemEntity;
            this.remainingTicks = GROUND_LIFETIME_TICKS;
        }

        public PowerUpType getType() {
            return type;
        }

        public int getRemainingTicks() {
            return remainingTicks;
        }

        public boolean isFlashedWhite() {
            return flashedWhite;
        }
    }

    private final GameContext context;
    private final PowerUpPatternScheduler scheduler;
    private final Random random;

    private final List<ActiveDrop> groundDrops = new ArrayList<ActiveDrop>();
    private final Set<UUID> dropItemIds = new HashSet<UUID>();
    private final Set<PowerUpType> droppedThisRound = EnumSet.noneOf(PowerUpType.class);

    private int currentRound;
    private Difficulty currentDifficulty = Difficulty.NORMAL;
    private int instaKillTicks;
    private int doubleGoldTicks;
    private long tickCounter;
    private int nextDropSeq;

    public PowerUpManagerImpl(GameContext context) {
        this(context, new PowerUpPatternScheduler(), new Random());
    }

    public PowerUpManagerImpl(GameContext context, PowerUpPatternScheduler scheduler, Random random) {
        this.context = context;
        this.scheduler = scheduler != null ? scheduler : new PowerUpPatternScheduler();
        this.random = random != null ? random : new Random();
    }

    public PowerUpPatternScheduler getScheduler() {
        return scheduler;
    }

    public void onGameStart() {
        reset();
        scheduler.selectPatterns(random);
    }

    public void onRoundStart(int round, Difficulty difficulty) {
        this.currentRound = round;
        this.currentDifficulty = difficulty != null ? difficulty : Difficulty.NORMAL;
        this.droppedThisRound.clear();
        if (this.currentDifficulty.isBossRound(round)) {
            despawnAllDrops();
        }
    }

    public void reset() {
        despawnAllDrops();
        droppedThisRound.clear();
        instaKillTicks = 0;
        doubleGoldTicks = 0;
        currentRound = 0;
        tickCounter = 0;
    }

    public void onEnemyKilled(EnemyType type, Location location, Player killer) {
        if (type == null || location == null || type.isBoss() || type.isSplitSpawn()) {
            return;
        }
        GameSession session = context.getSession();
        int round = currentRound > 0 ? currentRound : (session != null ? session.getCurrentRound() : 1);
        Difficulty difficulty = (session != null && session.getDifficulty() != null)
                ? session.getDifficulty()
                : currentDifficulty;

        if (difficulty.isBossRound(round)) {
            return;
        }

        boolean nearEndOfRound = isNearEndOfRound();

        // Check scheduled Insta-Kill
        if (!droppedThisRound.contains(PowerUpType.INSTA_KILL)
                && scheduler.isScheduledOnRound(PowerUpType.INSTA_KILL, round, difficulty)) {
            if (nearEndOfRound || random.nextDouble() < 0.25) {
                droppedThisRound.add(PowerUpType.INSTA_KILL);
                spawnPowerUpDrop(PowerUpType.INSTA_KILL, location);
                return;
            }
        }

        // Check scheduled Max Ammo
        if (!droppedThisRound.contains(PowerUpType.MAX_AMMO)
                && scheduler.isScheduledOnRound(PowerUpType.MAX_AMMO, round, difficulty)) {
            if (nearEndOfRound || random.nextDouble() < 0.25) {
                droppedThisRound.add(PowerUpType.MAX_AMMO);
                spawnPowerUpDrop(PowerUpType.MAX_AMMO, location);
                return;
            }
        }

        // Random Double Gold drop on non-boss rounds (round >= 2, at most 1 per round)
        if (round >= 2 && !droppedThisRound.contains(PowerUpType.DOUBLE_GOLD)) {
            if (random.nextDouble() < DOUBLE_GOLD_DROP_CHANCE) {
                droppedThisRound.add(PowerUpType.DOUBLE_GOLD);
                spawnPowerUpDrop(PowerUpType.DOUBLE_GOLD, location);
            }
        }
    }

    public ActiveDrop spawnPowerUpDrop(PowerUpType type, Location location) {
        if (type == null || location == null) {
            return null;
        }
        World world = location.getWorld() != null ? location.getWorld() : context.getArenaWorld();
        Location dropLoc = new Location(world, location.getX(), location.getY() + 0.5, location.getZ());

        Item itemEntity = null;
        if (world != null) {
            ItemStack stack = createDropItemStack(type);
            itemEntity = world.dropItem(dropLoc, stack);
            if (itemEntity != null) {
                itemEntity.setPickupDelay(Integer.MAX_VALUE);
                itemEntity.setVelocity(new Vector(0.0, 0.0, 0.0));
                if (itemEntity.getUniqueId() != null) {
                    dropItemIds.add(itemEntity.getUniqueId());
                }
            }
        }

        String holoId = "powerup_" + (nextDropSeq++);
        UiService ui = context.getUi();
        if (ui != null && world != null) {
            Location holoLoc = dropLoc.clone().add(0.0, 0.85, 0.0);
            ui.createHologram(holoId, holoLoc, Collections.singletonList(type.getHologramLabel()));
            ui.playSound(dropLoc, "fireworks.twinkle", 1.0f, 1.0f);
        }

        ActiveDrop drop = new ActiveDrop(holoId, type, dropLoc, itemEntity);
        groundDrops.add(drop);
        return drop;
    }

    public void tickPowerUps() {
        tickCounter++;
        if (instaKillTicks > 0) {
            instaKillTicks--;
        }
        if (doubleGoldTicks > 0) {
            doubleGoldTicks--;
        }

        if (groundDrops.isEmpty()) {
            return;
        }

        GameSession session = context.getSession();
        List<Player> alivePlayers = session != null ? session.getAlivePlayers() : Collections.<Player>emptyList();
        UiService ui = context.getUi();

        Iterator<ActiveDrop> it = groundDrops.iterator();
        while (it.hasNext()) {
            ActiveDrop drop = it.next();
            drop.remainingTicks--;

            // Expired after 1200 ticks (60s)
            if (drop.remainingTicks <= 0) {
                cleanupDropEntities(drop);
                it.remove();
                continue;
            }

            // Flash white during last 200 ticks (10s)
            if (drop.remainingTicks <= FLASH_WARNING_TICKS && drop.remainingTicks % 5 == 0 && ui != null) {
                drop.flashedWhite = !drop.flashedWhite;
                String label = drop.flashedWhite ? whiteFlashLabel(drop.type) : drop.type.getHologramLabel();
                ui.updateHologram(drop.hologramId, Collections.singletonList(label));
            }

            // Ambient NOTE particles every 5 ticks
            if (tickCounter % 5 == 0 && ui != null) {
                ui.spawnParticle(drop.location, "NOTE", 0.3f, 0.3f, 0.3f, 1.0f, 2);
            }

            // Check player proximity pickup
            Player picker = findPicker(drop.location, alivePlayers);
            if (picker != null) {
                cleanupDropEntities(drop);
                it.remove();
                triggerPowerUp(drop.type, picker);
            }
        }
    }

    public void triggerPowerUp(PowerUpType type, Player activator) {
        if (type == null) {
            return;
        }
        String activatorName = activator != null ? activator.getName() : "Team";
        Location fxLoc = activator != null && activator.getLocation() != null
                ? activator.getLocation()
                : (context.getArenaWorld() != null ? new Location(context.getArenaWorld(), 13.5, 68.0, 19.5) : null);

        if (type == PowerUpType.INSTA_KILL) {
            instaKillTicks = INSTA_KILL_DURATION_TICKS;
        } else if (type == PowerUpType.DOUBLE_GOLD) {
            doubleGoldTicks = DOUBLE_GOLD_DURATION_TICKS;
        } else if (type == PowerUpType.MAX_AMMO) {
            WeaponService weapons = context.getWeapons();
            if (weapons != null) {
                weapons.refillAllPlayersAmmo();
            }
        }

        spawnPickupFirework(type, fxLoc);

        UiService ui = context.getUi();
        if (ui != null) {
            if (fxLoc != null) {
                ui.playSound(fxLoc, "fireworks.twinkle", 1.0f, 1.0f);
            }
            ui.broadcastChat(UiMessages.formatPowerUpChat(activatorName, type));
            ui.broadcastTitle("", type.getSubtitleLabel(), 20, 60, 20);
        }
    }

    public void despawnAllDrops() {
        for (ActiveDrop drop : groundDrops) {
            cleanupDropEntities(drop);
        }
        groundDrops.clear();
        dropItemIds.clear();
    }

    public boolean isPowerUpItem(Entity entity) {
        return entity != null && entity.getUniqueId() != null && dropItemIds.contains(entity.getUniqueId());
    }

    public List<ActiveDrop> getGroundDrops() {
        return Collections.unmodifiableList(groundDrops);
    }

    public boolean isInstaKillActive() {
        return instaKillTicks > 0;
    }

    public boolean isDoubleGoldActive() {
        return doubleGoldTicks > 0;
    }

    public double getInstaKillRemaining() {
        return instaKillTicks / 20.0;
    }

    public double getDoubleGoldRemaining() {
        return doubleGoldTicks / 20.0;
    }

    private void cleanupDropEntities(ActiveDrop drop) {
        if (drop.itemEntity != null) {
            if (drop.itemEntity.getUniqueId() != null) {
                dropItemIds.remove(drop.itemEntity.getUniqueId());
            }
            drop.itemEntity.remove();
        }
        UiService ui = context.getUi();
        if (ui != null) {
            ui.removeHologram(drop.hologramId);
        }
    }

    private Player findPicker(Location dropLoc, List<Player> alivePlayers) {
        if (alivePlayers == null || dropLoc == null) {
            return null;
        }
        for (Player player : alivePlayers) {
            if (player == null || player.getLocation() == null) {
                continue;
            }
            Location pLoc = player.getLocation();
            if (pLoc.getWorld() != null && dropLoc.getWorld() != null && !pLoc.getWorld().equals(dropLoc.getWorld())) {
                continue;
            }
            double dx = pLoc.getX() - dropLoc.getX();
            double dy = (pLoc.getY() + 0.5) - dropLoc.getY();
            double dz = pLoc.getZ() - dropLoc.getZ();
            if (dx * dx + dy * dy + dz * dz <= PICKUP_RADIUS_SQUARED) {
                return player;
            }
        }
        return null;
    }

    private boolean isNearEndOfRound() {
        WaveService waves = context.getWaves();
        EnemyService enemies = context.getEnemies();
        if (waves == null || enemies == null) {
            return true;
        }
        return waves.isRoundSpawningComplete() && enemies.getAliveEnemyCount() <= 2;
    }

    private ItemStack createDropItemStack(PowerUpType type) {
        if (type == PowerUpType.INSTA_KILL) {
            return new ItemStack(Material.DIAMOND_SWORD, 1);
        }
        if (type == PowerUpType.DOUBLE_GOLD) {
            return new ItemStack(Material.GOLD_INGOT, 1);
        }
        return new ItemStack(Material.CHEST, 1);
    }

    private String whiteFlashLabel(PowerUpType type) {
        if (type == PowerUpType.INSTA_KILL) {
            return "\u00a7f\u00a7lINSTA KILL";
        }
        if (type == PowerUpType.DOUBLE_GOLD) {
            return "\u00a7f\u00a7lDOUBLE GOLD";
        }
        return "\u00a7f\u00a7lMAX AMMO";
    }

    private void spawnPickupFirework(PowerUpType type, Location loc) {
        if (loc == null || loc.getWorld() == null) {
            return;
        }
        try {
            Entity entity = loc.getWorld().spawnEntity(loc, EntityType.FIREWORK);
            if (entity instanceof Firework) {
                Firework firework = (Firework) entity;
                FireworkMeta meta = firework.getFireworkMeta();
                if (meta != null) {
                    Color color = type == PowerUpType.INSTA_KILL
                            ? Color.RED
                            : (type == PowerUpType.DOUBLE_GOLD ? Color.YELLOW : Color.BLUE);
                    meta.addEffect(FireworkEffect.builder()
                            .with(FireworkEffect.Type.BALL)
                            .withColor(color)
                            .withFlicker()
                            .build());
                    meta.setPower(0);
                    firework.setFireworkMeta(meta);
                }
            }
        } catch (Throwable ignored) {
            // Safe fallback in headless tests without CraftFireworkMeta
        }
    }
}
