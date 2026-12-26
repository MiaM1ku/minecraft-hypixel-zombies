package com.zombies.core;

import com.zombies.api.EconomyService;
import com.zombies.api.GameContext;
import com.zombies.model.GoldReason;
import com.zombies.model.PlayerSession;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Objects;
import java.util.UUID;

/**
 * Authoritative gold accounting service with Double Gold scaling and exact chat feedback.
 */
public class EconomyServiceImpl implements EconomyService {

    private final GameContext context;

    public EconomyServiceImpl(GameContext context) {
        this.context = Objects.requireNonNull(context, "context");
    }

    @Override
    public int getGold(UUID playerId) {
        PlayerSession session = getPlayerSession(playerId);
        return session != null ? session.getGold() : 0;
    }

    @Override
    public int addGold(UUID playerId, int baseAmount, GoldReason reason, boolean applyDoubleGold) {
        if (baseAmount <= 0) {
            return 0;
        }
        PlayerSession session = getPlayerSession(playerId);
        if (session == null) {
            return 0;
        }

        boolean doubleGold = applyDoubleGold
                && context.getMechanics() != null
                && context.getMechanics().isDoubleGoldActive();
        int finalAmount = doubleGold ? baseAmount * 2 : baseAmount;
        session.setGold(session.getGold() + finalAmount);

        Player player = resolveOnlinePlayer(playerId);
        if (player != null && context.getUi() != null) {
            if (reason == GoldReason.CRITICAL_HIT) {
                context.getUi().sendChat(player, "\u00a76+" + finalAmount + " Gold (Critical Hit)");
            } else if (reason != GoldReason.OTHER) {
                context.getUi().sendChat(player, "\u00a76+" + finalAmount + " Gold");
            }
            context.getUi().updateScoreboard(player);
        }

        return finalAmount;
    }

    @Override
    public boolean spendGold(UUID playerId, int cost) {
        if (cost < 0) {
            return false;
        }
        PlayerSession session = getPlayerSession(playerId);
        if (session == null || session.getGold() < cost) {
            return false;
        }
        session.setGold(session.getGold() - cost);

        Player player = resolveOnlinePlayer(playerId);
        if (player != null && context.getUi() != null) {
            context.getUi().updateScoreboard(player);
        }
        return true;
    }

    @Override
    public boolean canAfford(UUID playerId, int cost) {
        if (cost < 0) {
            return false;
        }
        PlayerSession session = getPlayerSession(playerId);
        return session != null && session.getGold() >= cost;
    }

    @Override
    public void setGold(UUID playerId, int amount) {
        PlayerSession session = getPlayerSession(playerId);
        if (session == null) {
            return;
        }
        session.setGold(Math.max(0, amount));
        Player player = resolveOnlinePlayer(playerId);
        if (player != null && context.getUi() != null) {
            context.getUi().updateScoreboard(player);
        }
    }

    private PlayerSession getPlayerSession(UUID playerId) {
        if (playerId == null || context.getSession() == null) {
            return null;
        }
        return context.getSession().getPlayerSession(playerId);
    }

    private Player resolveOnlinePlayer(UUID playerId) {
        if (playerId == null || context.getSession() == null) {
            return null;
        }
        for (Player p : context.getSession().getOnlinePlayers()) {
            if (p != null && playerId.equals(p.getUniqueId())) {
                return p;
            }
        }
        if (Bukkit.getServer() != null) {
            return Bukkit.getPlayer(playerId);
        }
        return null;
    }
}
