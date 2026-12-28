package com.zombies.mechanics;

import com.zombies.api.EconomyService;
import com.zombies.api.GameContext;
import com.zombies.api.GameSession;
import com.zombies.api.ShopService;
import com.zombies.api.UiService;
import com.zombies.model.BlockPos;
import com.zombies.model.map.DeadEndMapData;
import com.zombies.model.map.PowerSwitchDef;
import com.zombies.ui.UiMessages;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.List;

/**
 * Manages the Power Station Power Switch lever (6, 83, 43): toggles 69:2 -> 69:10 for 1,000 Gold,
 * activates map power, notifies ShopService, plays the 3-sound activation chord, and broadcasts title.
 */
public class PowerSwitchManagerImpl {

    public static final String HOLOGRAM_ID = "power_switch_holo";
    private static final double INTERACT_RADIUS_SQUARED = 2.5 * 2.5;

    private final GameContext context;

    public PowerSwitchManagerImpl(GameContext context) {
        this.context = context;
    }

    public void initPowerSwitch() {
        resetPowerSwitch();
    }

    @SuppressWarnings("deprecation")
    public void resetPowerSwitch() {
        PowerSwitchDef def = getDef();
        if (def == null) {
            return;
        }
        World world = context.getArenaWorld();
        if (world != null) {
            BlockPos pos = def.getLeverPos();
            Block block = world.getBlockAt(pos.getX(), pos.getY(), pos.getZ());
            if (block != null) {
                block.setTypeIdAndData(def.getLeverOffBlockId(), def.getLeverOffData(), false);
            }
            UiService ui = context.getUi();
            if (ui != null) {
                ui.createHologram(
                        HOLOGRAM_ID,
                        def.getHologramPos().toLocation(world).add(0.0, com.zombies.ui.HologramManager.STATIC_HOLOGRAM_Y_OFFSET, 0.0),
                        def.getLinesRaw());
            }
        }
    }

    public boolean isPowerSwitchTarget(Block clickedBlock, Location clickLoc) {
        PowerSwitchDef def = getDef();
        if (def == null) {
            return false;
        }
        if (clickedBlock != null) {
            BlockPos lever = def.getLeverPos();
            if (clickedBlock.getX() == lever.getX()
                    && clickedBlock.getY() == lever.getY()
                    && clickedBlock.getZ() == lever.getZ()) {
                return true;
            }
        }
        if (clickLoc != null) {
            if (def.getLeverPos().distanceSquared(clickLoc) <= INTERACT_RADIUS_SQUARED) {
                return true;
            }
            if (def.getHologramPos().distanceSquared(clickLoc) <= INTERACT_RADIUS_SQUARED) {
                return true;
            }
            com.zombies.model.Vec3 hp = def.getHologramPos();
            com.zombies.model.Vec3 visualHp = new com.zombies.model.Vec3(
                    hp.getX(), hp.getY() + com.zombies.ui.HologramManager.STATIC_HOLOGRAM_Y_OFFSET, hp.getZ());
            if (visualHp.distanceSquared(clickLoc) <= INTERACT_RADIUS_SQUARED) {
                return true;
            }
        }
        return false;
    }

    @SuppressWarnings("deprecation")
    public boolean handleInteract(Player player, Block clickedBlock, Location clickLoc) {
        if (player == null || !isPowerSwitchTarget(clickedBlock, clickLoc)) {
            return false;
        }

        PowerSwitchDef def = getDef();
        GameSession session = context.getSession();
        EconomyService economy = context.getEconomy();
        UiService ui = context.getUi();

        if (session != null && session.isPowerActive()) {
            if (ui != null) {
                ui.sendChat(player, UiMessages.CHAT_POWER_ALREADY_ACTIVE);
            }
            return true;
        }

        if (economy != null && !economy.canAfford(player.getUniqueId(), def.getCost())) {
            if (ui != null) {
                ui.sendChat(player, UiMessages.CHAT_NOT_ENOUGH_GOLD);
                ui.playSoundForPlayer(player, "mob.villager.no", 1.0f, 1.0f);
            }
            return true;
        }

        if (economy != null && !economy.spendGold(player.getUniqueId(), def.getCost())) {
            if (ui != null) {
                ui.sendChat(player, UiMessages.CHAT_NOT_ENOUGH_GOLD);
            }
            return true;
        }

        // Flip lever block 69:2 -> 69:10
        World world = context.getArenaWorld();
        if (world != null) {
            BlockPos pos = def.getLeverPos();
            Block block = world.getBlockAt(pos.getX(), pos.getY(), pos.getZ());
            if (block != null) {
                block.setTypeIdAndData(def.getLeverOnBlockId(), def.getLeverOnData(), false);
            }
        }

        if (session != null) {
            session.setPowerActive(true);
        }

        ShopService shops = context.getShops();
        if (shops != null) {
            shops.onPowerActivated();
        }

        if (ui != null) {
            String titleLine = !def.getLinesRaw().isEmpty() ? def.getLinesRaw().get(0) : "\u00a76\u00a7lPower Switch";
            String activeLine = def.getActiveLineRaw() != null ? def.getActiveLineRaw() : "\u00a7aACTIVE";
            List<String> updatedLines = Arrays.asList(titleLine, activeLine);
            ui.updateHologram(HOLOGRAM_ID, updatedLines);

            Location soundLoc = world != null ? def.getLeverPos().toCenterLocation(world) : player.getLocation();
            ui.playSound(soundLoc, "mob.blaze.death", 1.0f, 0.492f);
            ui.playSound(soundLoc, "note.pling", 5.0f, 4.0f);
            ui.playSound(soundLoc, "mob.endermen.portal", 8.0f, 0.0f);

            ui.broadcastTitle(
                    UiMessages.formatPowerActivatedTitle(player.getName()),
                    UiMessages.SUBTITLE_POWER_ACTIVATED,
                    20, 60, 20);
            ui.updateAllScoreboards();
        }

        return true;
    }

    private PowerSwitchDef getDef() {
        DeadEndMapData mapData = context.getMapData();
        return mapData != null ? mapData.getPowerSwitch() : null;
    }
}
