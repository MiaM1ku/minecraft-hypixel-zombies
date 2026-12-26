package com.zombies.mechanics;

import com.zombies.api.EconomyService;
import com.zombies.api.GameContext;
import com.zombies.api.GameSession;
import com.zombies.api.UiService;
import com.zombies.model.AreaId;
import com.zombies.model.BlockPos;
import com.zombies.model.GoldReason;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Implements the 4 Dead End Easter Eggs from docs/wiki/map-spec.md using exact Dead End map coordinates:
 * 1. Alley Brown Mushroom (13, 68, 17): Grants Absorption II (+4 temporary hearts) once per player.
 * 2. Alley Red Car Button (24, 70, 37) / (21, 69, 31): Full heal + "There you go, sir! Fully healed." (once per match).
 * 3. Hotel Secret Room Levers (-4, 69, 21) / (-3, 69, 21): Teleports player into secret chest room under Office for 10s (once per match).
 * 4. Apartments Stone Buttons (-5, 76, 41), (-1, 76, 41), (-5, 76, 43), (-1, 76, 43): One grants +100 Gold (2x with Double Gold); wrong ones print "Not this one!".
 */
public class EasterEggManagerImpl {

    public static final BlockPos ALLEY_MUSHROOM_POS = new BlockPos(13, 68, 17);
    public static final List<BlockPos> RED_CAR_BUTTON_POSITIONS = Arrays.asList(
            new BlockPos(24, 70, 37),
            new BlockPos(21, 69, 31)
    );
    public static final BlockPos HOTEL_SECRET_LEVER_POS = new BlockPos(-4, 69, 21);
    public static final BlockPos HOTEL_DECOY_LEVER_POS = new BlockPos(-3, 69, 21);
    public static final List<BlockPos> APARTMENTS_BUTTON_POSITIONS = Arrays.asList(
            new BlockPos(-5, 76, 41),
            new BlockPos(-1, 76, 41),
            new BlockPos(-5, 76, 43),
            new BlockPos(-1, 76, 43)
    );

    private static final int SECRET_ROOM_DURATION_TICKS = 200; // 10 seconds
    private static final int APARTMENTS_GOLD_REWARD = 100;
    private static final int SECRET_CHEST_GOLD_REWARD = 50;

    private static final class SecretRoomVisit {
        final UUID playerId;
        final Location returnLocation;
        int remainingTicks;

        SecretRoomVisit(UUID playerId, Location returnLocation) {
            this.playerId = playerId;
            this.returnLocation = returnLocation.clone();
            this.remainingTicks = SECRET_ROOM_DURATION_TICKS;
        }
    }

    private final GameContext context;
    private final Set<UUID> mushroomClaimedPlayers = new HashSet<UUID>();
    private final Set<BlockPos> lootedSecretChests = new HashSet<BlockPos>();
    private final Map<UUID, SecretRoomVisit> activeSecretVisits = new HashMap<UUID, SecretRoomVisit>();

    private boolean redCarUsed;
    private boolean hotelSecretUsed;
    private boolean apartmentsButtonUsed;
    private BlockPos winningApartmentsButton = APARTMENTS_BUTTON_POSITIONS.get(0);

    public EasterEggManagerImpl(GameContext context) {
        this.context = context;
    }

    public void reset() {
        returnAllSecretRoomVisitors();
        mushroomClaimedPlayers.clear();
        lootedSecretChests.clear();
        activeSecretVisits.clear();
        redCarUsed = false;
        hotelSecretUsed = false;
        apartmentsButtonUsed = false;
        winningApartmentsButton = APARTMENTS_BUTTON_POSITIONS.get(0);
    }

    public boolean handleInteract(Player player, Block clickedBlock, Location clickLoc) {
        if (player == null || clickedBlock == null) {
            return false;
        }
        BlockPos pos = new BlockPos(clickedBlock.getX(), clickedBlock.getY(), clickedBlock.getZ());

        // 1. Alley Brown Mushroom -> Absorption II
        if (pos.equals(ALLEY_MUSHROOM_POS)) {
            return handleAlleyMushroom(player);
        }

        // 2. Alley Red Car Button -> Full heal (once per match)
        if (RED_CAR_BUTTON_POSITIONS.contains(pos)) {
            return handleRedCarButton(player);
        }

        // 3. Hotel Levers -> Secret chest room under Office (once per match)
        if (pos.equals(HOTEL_SECRET_LEVER_POS) || pos.equals(HOTEL_DECOY_LEVER_POS)) {
            return handleHotelLevers(player, pos);
        }

        // 3b. Clicking chests inside secret chest room while visiting
        if (activeSecretVisits.containsKey(player.getUniqueId()) && isSecretRoomChest(pos)) {
            return handleSecretRoomChest(player, pos);
        }

        // 4. Apartments Stone Buttons -> +100 Gold or "Not this one!"
        if (APARTMENTS_BUTTON_POSITIONS.contains(pos)) {
            return handleApartmentsButton(player, pos);
        }

        return false;
    }

    public void tickEasterEggs() {
        if (activeSecretVisits.isEmpty()) {
            return;
        }
        GameSession session = context.getSession();
        Iterator<Map.Entry<UUID, SecretRoomVisit>> it = activeSecretVisits.entrySet().iterator();
        while (it.hasNext()) {
            SecretRoomVisit visit = it.next().getValue();
            visit.remainingTicks--;
            if (visit.remainingTicks <= 0) {
                Player player = findOnlinePlayer(session, visit.playerId);
                if (player != null) {
                    player.teleport(visit.returnLocation);
                    UiService ui = context.getUi();
                    if (ui != null) {
                        ui.sendChat(player, "\u00a7eTime's up! Returned from the secret room.");
                    }
                }
                it.remove();
            }
        }
    }

    private boolean handleAlleyMushroom(Player player) {
        if (mushroomClaimedPlayers.contains(player.getUniqueId())) {
            return true;
        }
        mushroomClaimedPlayers.add(player.getUniqueId());
        player.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 600, 1, false, false), true);
        UiService ui = context.getUi();
        if (ui != null) {
            ui.playSoundForPlayer(player, "random.levelup", 1.0f, 1.492f);
            ui.sendChat(player, "\u00a7aYou found a secret mushroom! \u00a7e(+4 Absorption Hearts)");
        }
        return true;
    }

    private boolean handleRedCarButton(Player player) {
        if (redCarUsed) {
            return true;
        }
        redCarUsed = true;
        player.setHealth(player.getMaxHealth());
        UiService ui = context.getUi();
        if (ui != null) {
            ui.playSoundForPlayer(player, "random.levelup", 1.0f, 1.0f);
            ui.sendChat(player, "\u00a7aThere you go, sir! Fully healed.");
        }
        return true;
    }

    private boolean handleHotelLevers(Player player, BlockPos pos) {
        GameSession session = context.getSession();
        if (session != null && !session.isAreaUnlocked(AreaId.HOTEL)) {
            return false;
        }
        UiService ui = context.getUi();
        if (hotelSecretUsed) {
            return true;
        }
        if (pos.equals(HOTEL_DECOY_LEVER_POS)) {
            if (ui != null) {
                ui.sendChat(player, "\u00a7cNothing happened...");
            }
            return true;
        }
        hotelSecretUsed = true;
        World world = context.getArenaWorld();
        if (world != null && player.getLocation() != null) {
            activeSecretVisits.put(player.getUniqueId(), new SecretRoomVisit(player.getUniqueId(), player.getLocation()));
            player.teleport(new Location(world, 44.5, 68.0, 40.5, 0.0f, 0.0f));
        }
        if (ui != null) {
            ui.playSoundForPlayer(player, "mob.endermen.portal", 1.0f, 1.0f);
            ui.sendChat(player, "\u00a76You discovered the secret chest room! Loot quickly before you're teleported back!");
        }
        return true;
    }

    private boolean handleSecretRoomChest(Player player, BlockPos pos) {
        if (lootedSecretChests.contains(pos)) {
            return true;
        }
        lootedSecretChests.add(pos);
        EconomyService economy = context.getEconomy();
        if (economy != null) {
            economy.addGold(player.getUniqueId(), SECRET_CHEST_GOLD_REWARD, GoldReason.OTHER, true);
        }
        UiService ui = context.getUi();
        if (ui != null) {
            ui.playSoundForPlayer(player, "random.chestopen", 1.0f, 1.0f);
            ui.updateAllScoreboards();
        }
        return true;
    }

    private boolean handleApartmentsButton(Player player, BlockPos pos) {
        UiService ui = context.getUi();
        if (apartmentsButtonUsed) {
            return true;
        }
        if (!pos.equals(winningApartmentsButton)) {
            if (ui != null) {
                ui.sendChat(player, "\u00a7cNot this one!");
            }
            return true;
        }
        apartmentsButtonUsed = true;
        EconomyService economy = context.getEconomy();
        if (economy != null) {
            economy.addGold(player.getUniqueId(), APARTMENTS_GOLD_REWARD, GoldReason.OTHER, true);
        }
        if (ui != null) {
            ui.playSoundForPlayer(player, "random.levelup", 1.0f, 1.492f);
            ui.updateAllScoreboards();
        }
        return true;
    }

    private boolean isSecretRoomChest(BlockPos pos) {
        return pos.getX() >= 33 && pos.getX() <= 51
                && pos.getY() >= 68 && pos.getY() <= 71
                && pos.getZ() >= 33 && pos.getZ() <= 44;
    }

    private void returnAllSecretRoomVisitors() {
        GameSession session = context.getSession();
        for (SecretRoomVisit visit : activeSecretVisits.values()) {
            Player player = findOnlinePlayer(session, visit.playerId);
            if (player != null) {
                player.teleport(visit.returnLocation);
            }
        }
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
}
