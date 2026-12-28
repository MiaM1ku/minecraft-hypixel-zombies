package com.zombies.shop;

import com.zombies.api.EconomyService;
import com.zombies.api.EnemyService;
import com.zombies.api.GameContext;
import com.zombies.api.GameSession;
import com.zombies.api.MechanicsService;
import com.zombies.api.UiService;
import com.zombies.api.WeaponService;
import com.zombies.model.map.DeadEndMapData;
import com.zombies.model.map.TeamMachineDef;
import com.zombies.model.map.TeamMachineItemDef;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Handles the Roof Top Team Machine (power-gated 27-slot GUI):
 * - Slot 11: Ammo Supply (1,000g)
 * - Slot 13: Full Revive (2,000g)
 * - Slot 15: Dragon's Wrath (3,000g + 1,000g per use; 2.0s lightning buildup killing enemies within 15 blocks)
 * - Slot 22: Close
 */
public class TeamMachineManager {

    public static final String HOLOGRAM_ID = "shop_team_machine";
    public static final String REQUIRES_POWER_LINE = "\u00a77\u00a7oRequires Power!";

    public static final int SLOT_AMMO_SUPPLY = 11;
    public static final int SLOT_FULL_REVIVE = 13;
    public static final int SLOT_DRAGONS_WRATH = 15;
    public static final int SLOT_CLOSE = 22;

    public static final int DEFAULT_AMMO_SUPPLY_COST = 1000;
    public static final int DEFAULT_FULL_REVIVE_COST = 2000;
    public static final int DEFAULT_DRAGONS_WRATH_BASE_COST = 3000;
    public static final int DRAGONS_WRATH_COST_INCREMENT = 1000;
    public static final int DRAGONS_WRATH_BUILDUP_TICKS = 40; // 2.0s
    public static final double DRAGONS_WRATH_RADIUS = 15.0;

    private final GameContext context;
    private int dragonsWrathUses;
    private final List<PendingDragonsWrath> pendingWraths = new ArrayList<PendingDragonsWrath>();

    public TeamMachineManager(GameContext context) {
        this.context = context;
    }

    public void initHologram() {
        TeamMachineDef def = getDef();
        UiService ui = context.getUi();
        World world = context.getArenaWorld();
        GameSession gameSession = context.getSession();
        if (def == null || ui == null) {
            return;
        }
        boolean powerActive = gameSession != null && gameSession.isPowerActive();
        ui.createHologram(
                HOLOGRAM_ID,
                def.getHologramPos().toLocation(world).add(0.0, com.zombies.ui.HologramManager.STATIC_HOLOGRAM_Y_OFFSET, 0.0),
                buildLines(def, powerActive));
    }

    public void removeHologram() {
        UiService ui = context.getUi();
        if (ui != null) {
            ui.removeHologram(HOLOGRAM_ID);
        }
    }

    public void reset() {
        dragonsWrathUses = 0;
        pendingWraths.clear();
        removeHologram();
    }

    public void onPowerActivated() {
        TeamMachineDef def = getDef();
        UiService ui = context.getUi();
        if (def == null || ui == null) {
            return;
        }
        ui.updateHologram(HOLOGRAM_ID, buildLines(def, true));
    }

    public int getDragonsWrathUses() {
        return dragonsWrathUses;
    }

    public int getCurrentDragonsWrathCost() {
        int base = findItemCost(SLOT_DRAGONS_WRATH, DEFAULT_DRAGONS_WRATH_BASE_COST);
        return base + (dragonsWrathUses * DRAGONS_WRATH_COST_INCREMENT);
    }

    public int getAmmoSupplyCost() {
        return findItemCost(SLOT_AMMO_SUPPLY, DEFAULT_AMMO_SUPPLY_COST);
    }

    public int getFullReviveCost() {
        return findItemCost(SLOT_FULL_REVIVE, DEFAULT_FULL_REVIVE_COST);
    }

    public boolean handleInteract(Player player) {
        TeamMachineDef def = getDef();
        GameSession gameSession = context.getSession();
        UiService ui = context.getUi();
        if (def == null || gameSession == null) {
            return false;
        }
        if (def.isRequiresPower() && !gameSession.isPowerActive()) {
            if (ui != null) {
                ui.sendChat(player, REQUIRES_POWER_LINE);
            }
            return true;
        }
        openGui(player);
        return true;
    }

    public void openGui(Player player) {
        TeamMachineDef def = getDef();
        GameSession gameSession = context.getSession();
        UiService ui = context.getUi();
        if (player == null || def == null) {
            return;
        }
        if (def.isRequiresPower() && gameSession != null && !gameSession.isPowerActive()) {
            if (ui != null) {
                ui.sendChat(player, REQUIRES_POWER_LINE);
            }
            return;
        }
        if (Bukkit.getServer() == null) {
            return;
        }

        int slots = def.getGuiSlots() > 0 ? def.getGuiSlots() : 27;
        String title = def.getGuiTitle() != null ? def.getGuiTitle() : "Team Machine";
        Inventory gui = Bukkit.createInventory(null, slots, title);

        EconomyService economy = context.getEconomy();
        int ammoCost = getAmmoSupplyCost();
        int reviveCost = getFullReviveCost();
        int wrathCost = getCurrentDragonsWrathCost();

        boolean canAmmo = economy != null && economy.canAfford(player.getUniqueId(), ammoCost);
        boolean canRevive = economy != null && economy.canAfford(player.getUniqueId(), reviveCost);
        boolean canWrath = economy != null && economy.canAfford(player.getUniqueId(), wrathCost);

        gui.setItem(SLOT_AMMO_SUPPLY, createGuiItem(
                Material.ARROW,
                (canAmmo ? "\u00a7a" : "\u00a7c") + "Ammo Supply",
                Arrays.asList(
                        "\u00a77Refills all weapons for every player.",
                        "",
                        "\u00a77Cost: \u00a76" + formatGold(ammoCost) + " Gold"
                )));

        gui.setItem(SLOT_FULL_REVIVE, createGuiItem(
                Material.GOLDEN_APPLE,
                (canRevive ? "\u00a7a" : "\u00a7c") + "Full Revive",
                Arrays.asList(
                        "\u00a77Instantly revives all downed and dead teammates.",
                        "",
                        "\u00a77Cost: \u00a76" + formatGold(reviveCost) + " Gold"
                )));

        gui.setItem(SLOT_DRAGONS_WRATH, createGuiItem(
                Material.DRAGON_EGG,
                (canWrath ? "\u00a7a" : "\u00a7c") + "Dragon's Wrath",
                Arrays.asList(
                        "\u00a77Strikes lightning around all players after 2s,",
                        "\u00a77eliminating enemies within 15 blocks.",
                        "",
                        "\u00a77Cost: \u00a76" + formatGold(wrathCost) + " Gold"
                )));

        gui.setItem(SLOT_CLOSE, createGuiItem(
                Material.BARRIER,
                "\u00a7cClose",
                Arrays.asList("\u00a77Click to close this menu.")));

        player.openInventory(gui);
    }

    public boolean handleGuiClick(Player player, int slot) {
        TeamMachineDef def = getDef();
        GameSession gameSession = context.getSession();
        EconomyService economy = context.getEconomy();
        UiService ui = context.getUi();
        if (player == null || def == null || gameSession == null) {
            return false;
        }

        if (slot == SLOT_CLOSE) {
            player.closeInventory();
            return true;
        }

        if (def.isRequiresPower() && !gameSession.isPowerActive()) {
            if (ui != null) {
                ui.sendChat(player, REQUIRES_POWER_LINE);
            }
            player.closeInventory();
            return true;
        }

        if (economy == null) {
            return false;
        }

        if (slot == SLOT_AMMO_SUPPLY) {
            int cost = getAmmoSupplyCost();
            if (!economy.canAfford(player.getUniqueId(), cost)) {
                if (ui != null) {
                    ui.sendChat(player, "\u00a7cYou don't have enough Gold!");
                }
                return true;
            }
            if (economy.spendGold(player.getUniqueId(), cost)) {
                WeaponService weapons = context.getWeapons();
                if (weapons != null) {
                    weapons.refillAllPlayersAmmo();
                }
                if (ui != null) {
                    ui.playSound(player.getLocation(), "random.levelup", 1.0F, 1.0F);
                    ui.broadcastChat("\u00a77" + player.getName()
                            + " \u00a77activated \u00a7a\u00a7lAmmo Supply\u00a77 from the \u00a7aTeam Machine\u00a77!");
                    ui.updateAllScoreboards();
                }
                player.closeInventory();
            }
            return true;
        }

        if (slot == SLOT_FULL_REVIVE) {
            int cost = getFullReviveCost();
            if (!economy.canAfford(player.getUniqueId(), cost)) {
                if (ui != null) {
                    ui.sendChat(player, "\u00a7cYou don't have enough Gold!");
                }
                return true;
            }
            if (economy.spendGold(player.getUniqueId(), cost)) {
                MechanicsService mechanics = context.getMechanics();
                int revived = mechanics != null ? mechanics.fullReviveAll(player) : 0;
                if (ui != null) {
                    ui.playSound(player.getLocation(), "random.levelup", 1.0F, 1.0F);
                    ui.broadcastChat("\u00a77" + player.getName()
                            + " \u00a77activated \u00a7a\u00a7lFull Revive\u00a77 from the \u00a7aTeam Machine\u00a77!");
                    ui.sendChat(player, "\u00a7eYou revived \u00a7a" + revived + " \u00a7eplayers!");
                    ui.updateAllScoreboards();
                }
                player.closeInventory();
            }
            return true;
        }

        if (slot == SLOT_DRAGONS_WRATH) {
            int cost = getCurrentDragonsWrathCost();
            if (!economy.canAfford(player.getUniqueId(), cost)) {
                if (ui != null) {
                    ui.sendChat(player, "\u00a7cYou don't have enough Gold!");
                }
                return true;
            }
            if (economy.spendGold(player.getUniqueId(), cost)) {
                dragonsWrathUses++;
                pendingWraths.add(new PendingDragonsWrath(player.getUniqueId(), DRAGONS_WRATH_BUILDUP_TICKS));
                if (ui != null) {
                    ui.playSound(player.getLocation(), "ambient.weather.thunder", 2.0F, 2.0F);
                    ui.broadcastChat("\u00a77" + player.getName()
                            + " \u00a77activated \u00a75\u00a7lDragon's Wrath\u00a77 from the \u00a7aTeam Machine\u00a77!");
                    ui.updateAllScoreboards();
                }
                player.closeInventory();
            }
            return true;
        }

        return false;
    }

    public void tick() {
        if (pendingWraths.isEmpty()) {
            return;
        }
        Iterator<PendingDragonsWrath> it = pendingWraths.iterator();
        while (it.hasNext()) {
            PendingDragonsWrath wrath = it.next();
            wrath.remainingTicks--;
            if (wrath.remainingTicks <= 0) {
                executeDragonsWrathStrike(wrath.activatorId);
                it.remove();
            }
        }
    }

    private void executeDragonsWrathStrike(UUID activatorId) {
        GameSession gameSession = context.getSession();
        EnemyService enemies = context.getEnemies();
        UiService ui = context.getUi();
        World world = context.getArenaWorld();
        if (gameSession == null) {
            return;
        }

        Player activator = null;
        for (Player p : gameSession.getOnlinePlayers()) {
            if (p != null && p.getUniqueId().equals(activatorId)) {
                activator = p;
                break;
            }
        }

        List<Player> targets = gameSession.getAlivePlayers();
        if (targets == null || targets.isEmpty()) {
            targets = gameSession.getOnlinePlayers();
        }
        for (Player player : targets) {
            if (player == null || player.getLocation() == null) {
                continue;
            }
            Location loc = player.getLocation();
            if (world != null) {
                world.strikeLightningEffect(loc);
            }
            if (ui != null) {
                ui.playSound(loc, "ambient.weather.thunder", 2.0F, 2.0F);
                ui.spawnParticle(loc, "EXPLOSION_HUGE", 0.5F, 0.5F, 0.5F, 0.0F, 1);
            }
            if (enemies != null) {
                enemies.killAllEnemiesInRadius(loc, DRAGONS_WRATH_RADIUS, activator);
            }
        }
    }

    private int findItemCost(int slot, int fallback) {
        TeamMachineDef def = getDef();
        if (def != null) {
            for (TeamMachineItemDef item : def.getItems()) {
                if (item.getSlot() == slot && item.getCost() > 0) {
                    return item.getCost();
                }
            }
        }
        return fallback;
    }

    private List<String> buildLines(TeamMachineDef def, boolean powerActive) {
        String title = def.getLinesRaw().isEmpty()
                ? "\u00a7a\u00a7l" + def.getName()
                : def.getLinesRaw().get(0);
        if (def.isRequiresPower() && !powerActive) {
            return Arrays.asList(title, REQUIRES_POWER_LINE);
        }
        return def.getLinesRaw();
    }

    private static ItemStack createGuiItem(Material material, String name, List<String> lore) {
        ItemStack stack = new ItemStack(material, 1);
        if (Bukkit.getServer() != null && Bukkit.getItemFactory() != null) {
            ItemMeta meta = stack.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(name);
                meta.setLore(lore);
                stack.setItemMeta(meta);
            }
        }
        return stack;
    }

    private TeamMachineDef getDef() {
        DeadEndMapData mapData = context.getMapData();
        return mapData != null ? mapData.getTeamMachine() : null;
    }

    public String getGuiTitle() {
        TeamMachineDef def = getDef();
        return def != null && def.getGuiTitle() != null ? def.getGuiTitle() : "Team Machine";
    }

    private static String formatGold(int amount) {
        return NumberFormat.getIntegerInstance(Locale.US).format(amount);
    }

    private static final class PendingDragonsWrath {
        private final UUID activatorId;
        private int remainingTicks;

        private PendingDragonsWrath(UUID activatorId, int remainingTicks) {
            this.activatorId = activatorId;
            this.remainingTicks = remainingTicks;
        }
    }
}
