package com.zombies.mechanics;

import com.zombies.api.GameContext;
import com.zombies.api.GameSession;
import com.zombies.api.UiService;
import com.zombies.api.WeaponService;
import com.zombies.model.GameState;
import com.zombies.model.PerkId;
import com.zombies.model.PlayerLifeState;
import com.zombies.model.PlayerSession;
import com.zombies.model.Vec3;
import com.zombies.model.map.DeadEndMapData;
import com.zombies.nms.NmsBridge;
import com.zombies.ui.UiMessages;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Manages the Downed / 25s Bleedout / Sneak-to-Revive (1.5s base, 0.3s Fast Revive) /
 * Bleedout Death (perk + Gun #3 loss) / Full Revive / Next-Round Respawn lifecycle.
 */
public class DownedReviveManagerImpl {

    public static final double BLEEDOUT_SECONDS = 25.0;
    public static final double BASE_REVIVE_SECONDS = 1.5;
    public static final double FAST_REVIVE_SECONDS = 0.3;
    public static final double REVIVE_RANGE = 2.5;
    public static final int PROGRESS_BAR_SEGMENTS = 15;
    private static final double TICK_SECONDS = 0.05;
    private static final int BASE_DOWNED_ENTITY_ID = 300000;

    private final GameContext context;
    private final Map<UUID, String> killerNames = new HashMap<UUID, String>();
    private int nextDownedEntityId = BASE_DOWNED_ENTITY_ID;
    private long tickCounter;

    public DownedReviveManagerImpl(GameContext context) {
        this.context = context;
    }

    public void reset() {
        GameSession session = context.getSession();
        if (session != null) {
            for (PlayerSession ps : session.getPlayers()) {
                cleanupDownedVisuals(ps);
            }
        }
        killerNames.clear();
        tickCounter = 0;
    }

    public void onPlayerFatalDamage(Player player, String killerColoredName) {
        if (player == null) {
            return;
        }
        GameSession session = context.getSession();
        if (session == null) {
            return;
        }
        PlayerSession ps = session.getPlayerSession(player.getUniqueId());
        if (ps == null || ps.getLifeState() != PlayerLifeState.ALIVE) {
            return;
        }

        Location loc = player.getLocation();
        if (loc == null && context.getArenaWorld() != null) {
            loc = new Location(context.getArenaWorld(), 13.5, 68.0, 19.5);
        }

        ps.setLifeState(PlayerLifeState.DOWNED);
        ps.incrementTimesDowned();
        ps.setBleedoutRemainingSeconds(BLEEDOUT_SECONDS);
        ps.setReviveProgressSeconds(0.0);
        ps.setCurrentReviver(null);

        int fakeEntityId = nextDownedEntityId++;
        ps.setDownedNpcEntityId(fakeEntityId);
        if (loc != null) {
            ps.setDownedPosition(new Vec3(loc.getX(), loc.getY(), loc.getZ()));
        }

        String killer = (killerColoredName != null && !killerColoredName.isEmpty()) ? killerColoredName : "\u00a72Zombie";
        killerNames.put(player.getUniqueId(), killer);

        // Spawn sleeping-bed corpse for all viewers BEFORE adding INVISIBILITY so DataWatcher is visible
        NmsBridge nms = context.getNms();
        if (nms != null && loc != null) {
            for (Player viewer : session.getOnlinePlayers()) {
                if (viewer != null) {
                    nms.spawnDownedCorpse(viewer, player, loc, fakeEntityId);
                }
            }
        }

        // Immobilize and hide real player while keeping them alive at downed spot
        double safeHealth = Math.min(Math.max(1.0, player.getMaxHealth()), 2.0);
        player.setHealth(safeHealth);
        player.setWalkSpeed(0.0f);
        player.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, 600, 0, false, false), true);
        player.addPotionEffect(new PotionEffect(PotionEffectType.SLOW, 600, 10, false, false), true);

        // Spawn 3-line hologram above downed corpse
        UiService ui = context.getUi();
        if (ui != null) {
            if (loc != null) {
                Location holoTop = loc.clone().add(0.0, 1.5, 0.0);
                ui.createHologram(hologramId(player.getUniqueId()), holoTop, buildDownedHologramLines(ps, false, 0.0));
            }
            ui.broadcastChat(UiMessages.formatDownedChat(player.getName(), killer, ps.getCurrentArea()));
            ui.broadcastTitle("", UiMessages.formatDownedSubtitle(player.getName(), ps.getCurrentArea()), 20, 60, 20);
            ui.updateAllScoreboards();
        }

        // Check whether all players are now downed/dead
        session.checkGameOver();
    }

    public void tickDownedPlayers() {
        tickCounter++;
        GameSession session = context.getSession();
        if (session == null || session.getState() != GameState.IN_GAME) {
            return;
        }

        List<Player> alivePlayers = session.getAlivePlayers();
        UiService ui = context.getUi();

        for (PlayerSession ps : session.getPlayers()) {
            if (ps.getLifeState() != PlayerLifeState.DOWNED) {
                continue;
            }

            // Advance bleedout timer
            double nextBleedout = Math.max(0.0, ps.getBleedoutRemainingSeconds() - TICK_SECONDS);
            ps.setBleedoutRemainingSeconds(nextBleedout);

            // Check for an ALIVE sneaking teammate within 2.5 blocks
            Player reviver = findSneakingReviver(ps, alivePlayers);
            boolean reviving = false;
            double reviveRatio = 0.0;

            if (reviver != null) {
                reviving = true;
                PlayerSession reviverSession = session.getPlayerSession(reviver.getUniqueId());
                double requiredSeconds = (reviverSession != null && reviverSession.hasPerk(PerkId.FAST_REVIVE))
                        ? FAST_REVIVE_SECONDS
                        : BASE_REVIVE_SECONDS;

                if (!reviver.getUniqueId().equals(ps.getCurrentReviver())) {
                    ps.setCurrentReviver(reviver.getUniqueId());
                }

                double progress = ps.getReviveProgressSeconds() + TICK_SECONDS;
                ps.setReviveProgressSeconds(progress);
                double remaining = Math.max(0.0, requiredSeconds - progress);
                reviveRatio = Math.min(1.0, progress / requiredSeconds);

                if (ui != null) {
                    ui.sendActionBar(reviver, UiMessages.formatRevivingActionBar(ps.getPlayerName(), remaining));
                }

                if (progress + 1e-6 >= requiredSeconds) {
                    completeRevive(ps, reviver, reviverSession);
                    continue;
                }
            } else {
                ps.setCurrentReviver(null);
                ps.setReviveProgressSeconds(0.0);
            }

            // Check bleedout expiry -> DEAD
            if (ps.getBleedoutRemainingSeconds() <= 1e-6) {
                handleBleedoutDeath(ps);
                continue;
            }

            // Update 3-line hologram every 2 ticks (0.1s)
            if (tickCounter % 2 == 0 && ui != null) {
                ui.updateHologram(
                        hologramId(ps.getPlayerId()),
                        buildDownedHologramLines(ps, reviving, reviveRatio));
            }
        }
    }

    public int fullReviveAll(Player activator) {
        GameSession session = context.getSession();
        if (session == null) {
            return 0;
        }
        World world = context.getArenaWorld();
        Location respawnLoc = getSpawnLocation(world);
        int revivedCount = 0;

        for (PlayerSession ps : session.getPlayers()) {
            Player player = findOnlinePlayer(session, ps.getPlayerId());
            if (ps.getLifeState() == PlayerLifeState.DOWNED || ps.getLifeState() == PlayerLifeState.DEAD) {
                boolean wasDead = ps.getLifeState() == PlayerLifeState.DEAD;
                cleanupDownedVisuals(ps);
                restoreToAlive(ps, player);
                if (wasDead && player != null && respawnLoc != null) {
                    player.teleport(respawnLoc);
                }
                revivedCount++;
            } else if (ps.getLifeState() == PlayerLifeState.ALIVE && player != null) {
                player.setHealth(player.getMaxHealth());
            }
        }

        UiService ui = context.getUi();
        if (ui != null) {
            ui.updateAllScoreboards();
        }
        return revivedCount;
    }

    public void respawnDeadPlayersForNextRound() {
        GameSession session = context.getSession();
        if (session == null) {
            return;
        }
        World world = context.getArenaWorld();
        Location spawnLoc = getSpawnLocation(world);

        for (PlayerSession ps : session.getPlayers()) {
            if (ps.getLifeState() == PlayerLifeState.DOWNED || ps.getLifeState() == PlayerLifeState.DEAD) {
                Player player = findOnlinePlayer(session, ps.getPlayerId());
                cleanupDownedVisuals(ps);
                restoreToAlive(ps, player);
                if (player != null && spawnLoc != null) {
                    player.teleport(spawnLoc);
                }
            }
        }

        UiService ui = context.getUi();
        if (ui != null) {
            ui.updateAllScoreboards();
        }
    }

    public void onPlayerQuit(UUID playerId) {
        GameSession session = context.getSession();
        if (session != null) {
            PlayerSession ps = session.getPlayerSession(playerId);
            if (ps != null) {
                cleanupDownedVisuals(ps);
            }
        }
        killerNames.remove(playerId);
    }

    private void completeRevive(PlayerSession downedSession, Player reviver, PlayerSession reviverSession) {
        GameSession session = context.getSession();
        Player downedPlayer = findOnlinePlayer(session, downedSession.getPlayerId());
        cleanupDownedVisuals(downedSession);
        restoreToAlive(downedSession, downedPlayer);

        if (reviverSession != null) {
            reviverSession.incrementRevives();
        }

        UiService ui = context.getUi();
        if (ui != null) {
            ui.broadcastChat(UiMessages.formatRevivedChat(reviver.getName(), downedSession.getPlayerName()));
            if (reviver.getLocation() != null) {
                ui.playSound(reviver.getLocation(), "random.levelup", 1.0f, 1.492f);
            }
            ui.updateAllScoreboards();
        }
    }

    private void handleBleedoutDeath(PlayerSession ps) {
        GameSession session = context.getSession();
        Player player = findOnlinePlayer(session, ps.getPlayerId());
        cleanupDownedVisuals(ps);

        ps.setLifeState(PlayerLifeState.DEAD);
        ps.incrementDeaths();
        ps.clearPerks();

        WeaponService weapons = context.getWeapons();
        if (weapons != null && player != null) {
            weapons.clearThirdGunSlot(player);
            weapons.applyPerkLoadoutChange(player);
        } else {
            // Ensure 3rd gun slot state is cleared even if offline or weapon service absent
            ps.setGunSlot(2, null);
        }

        if (player != null) {
            player.removePotionEffect(PotionEffectType.INVISIBILITY);
            player.removePotionEffect(PotionEffectType.SLOW);
            player.setWalkSpeed(0.2f);
            player.setMaxHealth(20.0);
            player.setHealth(20.0);
            player.setGameMode(GameMode.SPECTATOR);
        }

        String killer = killerNames.remove(ps.getPlayerId());
        UiService ui = context.getUi();
        if (ui != null) {
            ui.broadcastChat(UiMessages.formatKilledByChat(ps.getPlayerName(), killer));
            ui.updateAllScoreboards();
        }

        if (session != null) {
            session.checkGameOver();
        }
    }

    private void restoreToAlive(PlayerSession ps, Player player) {
        ps.setLifeState(PlayerLifeState.ALIVE);
        ps.setBleedoutRemainingSeconds(0.0);
        ps.setReviveProgressSeconds(0.0);
        ps.setCurrentReviver(null);
        ps.setDownedPosition(null);
        ps.setDownedNpcEntityId(-1);
        killerNames.remove(ps.getPlayerId());

        if (player != null) {
            player.setGameMode(GameMode.SURVIVAL);
            player.removePotionEffect(PotionEffectType.INVISIBILITY);
            player.removePotionEffect(PotionEffectType.SLOW);
            player.setWalkSpeed(0.2f);
            double maxHp = ps.hasPerk(PerkId.EXTRA_HEALTH) ? 30.0 : 20.0;
            player.setMaxHealth(maxHp);
            player.setHealth(maxHp);
        }
    }

    private void cleanupDownedVisuals(PlayerSession ps) {
        if (ps == null) {
            return;
        }
        int entityId = ps.getDownedNpcEntityId();
        if (entityId > 0) {
            NmsBridge nms = context.getNms();
            GameSession session = context.getSession();
            if (nms != null && session != null) {
                for (Player viewer : session.getOnlinePlayers()) {
                    if (viewer != null) {
                        nms.destroyFakeEntities(viewer, entityId);
                    }
                }
            }
            ps.setDownedNpcEntityId(-1);
        }
        UiService ui = context.getUi();
        if (ui != null) {
            ui.removeHologram(hologramId(ps.getPlayerId()));
        }
    }

    private Player findSneakingReviver(PlayerSession downedSession, List<Player> alivePlayers) {
        Vec3 downedPos = downedSession.getDownedPosition();
        if (downedPos == null || alivePlayers == null) {
            return null;
        }
        double maxDistSq = REVIVE_RANGE * REVIVE_RANGE;
        for (Player candidate : alivePlayers) {
            if (candidate == null || candidate.getUniqueId().equals(downedSession.getPlayerId())) {
                continue;
            }
            if (!candidate.isSneaking() || candidate.getLocation() == null) {
                continue;
            }
            if (downedPos.distanceSquared(candidate.getLocation()) <= maxDistSq) {
                return candidate;
            }
        }
        return null;
    }

    private Player findOnlinePlayer(GameSession session, UUID playerId) {
        if (session == null || playerId == null) {
            return null;
        }
        for (Player p : session.getOnlinePlayers()) {
            if (p != null && playerId.equals(p.getUniqueId())) {
                return p;
            }
        }
        return null;
    }

    private Location getSpawnLocation(World world) {
        if (world == null) {
            return null;
        }
        DeadEndMapData mapData = context.getMapData();
        if (mapData != null && mapData.getPlayerSpawn() != null) {
            return mapData.getPlayerSpawn().toLocation(world);
        }
        return new Location(world, 13.5, 68.0, 19.5, -45.0f, 0.0f);
    }

    public static List<String> buildDownedHologramLines(PlayerSession ps, boolean reviving, double reviveRatio) {
        String header = reviving ? UiMessages.HOLO_REVIVING : UiMessages.HOLO_HOLD_SNEAK_REVIVE;
        String bar = buildProgressBar(reviving, reviveRatio, ps.getBleedoutRemainingSeconds() / BLEEDOUT_SECONDS);
        String timer = String.format(Locale.US, "\u00a7c%.1fs", Math.max(0.0, ps.getBleedoutRemainingSeconds()));
        return Arrays.asList(header, bar, timer);
    }

    public static String buildProgressBar(boolean reviving, double reviveRatio, double bleedoutRatio) {
        StringBuilder sb = new StringBuilder(PROGRESS_BAR_SEGMENTS * 3);
        if (reviving) {
            int filled = (int) Math.round(Math.max(0.0, Math.min(1.0, reviveRatio)) * PROGRESS_BAR_SEGMENTS);
            for (int i = 0; i < PROGRESS_BAR_SEGMENTS; i++) {
                sb.append(i < filled ? "\u00a7a\u25a0" : "\u00a77\u25a0");
            }
        } else {
            int remaining = (int) Math.ceil(Math.max(0.0, Math.min(1.0, bleedoutRatio)) * PROGRESS_BAR_SEGMENTS);
            for (int i = 0; i < PROGRESS_BAR_SEGMENTS; i++) {
                sb.append(i < remaining ? "\u00a7e\u25a0" : "\u00a77\u25a0");
            }
        }
        return sb.toString();
    }

    public static String hologramId(UUID playerId) {
        return "downed_" + playerId;
    }
}
