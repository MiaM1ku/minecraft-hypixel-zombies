package com.zombies.api;

import com.zombies.model.AreaId;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

/**
 * Wall-buys, armor shops, perk machines, Lucky Chest, Ultimate Machine, and Team Machine service.
 */
public interface ShopService extends ZombiesModule {

    void initArenaShops();

    void resetArenaShops();

    void onPowerActivated();

    void tickShops();

    boolean handleInteract(Player player, Location clickLoc, Block clickedBlock);

    void openTeamMachineGui(Player player);

    void updateShopHologramsForPlayer(Player player);

    void applyArmorToPlayer(Player player);

    AreaId getActiveLuckyChestArea();
}
