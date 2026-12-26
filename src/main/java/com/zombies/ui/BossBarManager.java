package com.zombies.ui;

import com.zombies.api.GameContext;
import com.zombies.api.GameSession;
import com.zombies.api.MechanicsService;
import com.zombies.model.GameState;
import com.zombies.nms.NmsBridge;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Drives client-side invisible Wither Bossbars via NmsBridge every 2 ticks
 * for timed power-up countdowns (Insta-Kill, Double Gold) and idle branding.
 */
public class BossBarManager {

    private static final int BASE_WITHER_ENTITY_ID = 200000;
    private static final double WITHER_DISTANCE_BLOCKS = 32.0;

    private final GameContext context;
    private final Map<UUID, Integer> spawnedWitherIds = new HashMap<UUID, Integer>();
    private int nextEntityId = BASE_WITHER_ENTITY_ID;

    public BossBarManager(GameContext context) {
        this.context = context;
    }

    /**
     * Called every 2 ticks (0.1s) from UiServiceImpl.tickUi().
     */
    public void tickBossBars() {
        GameSession session = context.getSession();
        NmsBridge nms = context.getNms();
        if (session == null || nms == null) {
            return;
        }

        MechanicsService mechanics = context.getMechanics();
        String text;
        float healthPercent;
        boolean showBar;

        if (mechanics != null && mechanics.isInstaKillActive()) {
            double remaining = mechanics.getInstaKillRemaining();
            text = UiMessages.formatBossBarInstaKill(remaining);
            healthPercent = (float) Math.max(0.01, Math.min(1.0, remaining / 10.0));
            showBar = true;
        } else if (mechanics != null && mechanics.isDoubleGoldActive()) {
            double remaining = mechanics.getDoubleGoldRemaining();
            text = UiMessages.formatBossBarDoubleGold(remaining);
            healthPercent = (float) Math.max(0.01, Math.min(1.0, remaining / 30.0));
            showBar = true;
        } else if (session.getState() == GameState.IN_GAME) {
            text = UiMessages.formatBossBarIdle(context.getServerDomain());
            healthPercent = 1.0f;
            showBar = true;
        } else {
            text = null;
            healthPercent = 0.0f;
            showBar = false;
        }

        for (Player player : session.getOnlinePlayers()) {
            if (player == null) {
                continue;
            }
            if (!showBar) {
                removeForPlayer(player);
                continue;
            }
            Location witherLoc = computeWitherLocation(player);
            if (witherLoc == null) {
                continue;
            }
            Integer existingId = spawnedWitherIds.get(player.getUniqueId());
            if (existingId == null) {
                int entityId = nextEntityId++;
                spawnedWitherIds.put(player.getUniqueId(), entityId);
                nms.spawnBossBarWither(player, entityId, text, healthPercent, witherLoc);
            } else {
                nms.updateBossBarWither(player, existingId.intValue(), text, healthPercent, witherLoc);
            }
        }
    }

    public void removeForPlayer(Player player) {
        if (player == null) {
            return;
        }
        Integer id = spawnedWitherIds.remove(player.getUniqueId());
        if (id != null && context.getNms() != null) {
            context.getNms().removeBossBarWither(player, id.intValue());
        }
    }

    public void removeAll() {
        GameSession session = context.getSession();
        NmsBridge nms = context.getNms();
        if (session != null && nms != null) {
            for (Player player : session.getOnlinePlayers()) {
                if (player != null) {
                    Integer id = spawnedWitherIds.remove(player.getUniqueId());
                    if (id != null) {
                        nms.removeBossBarWither(player, id.intValue());
                    }
                }
            }
        }
        spawnedWitherIds.clear();
    }

    private Location computeWitherLocation(Player player) {
        Location eye = player.getEyeLocation();
        if (eye == null) {
            eye = player.getLocation();
        }
        if (eye == null) {
            return null;
        }
        Vector direction = eye.getDirection();
        if (direction == null) {
            direction = new Vector(0.0, 0.0, 1.0);
        }
        return eye.clone().add(direction.normalize().multiply(WITHER_DISTANCE_BLOCKS));
    }
}
