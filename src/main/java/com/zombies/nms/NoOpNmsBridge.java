package com.zombies.nms;

import com.zombies.model.BlockPos;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.UUID;

/**
 * Safe no-op implementation used in headless JUnit tests and non-v1_8_R3 servers.
 */
public class NoOpNmsBridge implements NmsBridge {

    @Override
    public boolean isAvailable() {
        return false;
    }

    @Override
    public void sendTitle(Player player, String title, String subtitle, int fadeInTicks, int stayTicks, int fadeOutTicks) {
    }

    @Override
    public void sendActionBar(Player player, String message) {
    }

    @Override
    public void sendTablistHeaderFooter(Player player, String header, String footer) {
    }

    @Override
    public void playNamedSound(Player player, Location location, String soundName, float volume, float pitch) {
    }

    @Override
    public void spawnParticle(
            Player player,
            Location location,
            String particleName,
            float offsetX,
            float offsetY,
            float offsetZ,
            float speed,
            int count,
            int... data) {
    }

    @Override
    public void setMobAttributes(LivingEntity entity, double followRange, double movementSpeed, double knockbackResistance) {
    }

    @Override
    public void navigateMobTo(LivingEntity entity, Location target, double speedMultiplier) {
    }

    @Override
    public void setEntityNoAiAndSilent(Entity entity, boolean noAi, boolean silent) {
    }

    @Override
    public void sendChestLidAnimation(Player player, BlockPos pos, boolean open) {
    }

    @Override
    public void spawnDownedCorpse(Player viewer, Player downedPlayer, Location location, int entityId) {
    }

    @Override
    public void destroyFakeEntities(Player viewer, int... entityIds) {
    }

    @Override
    public void spawnBossBarWither(Player viewer, int entityId, String text, float healthPercent, Location witherLocation) {
    }

    @Override
    public void updateBossBarWither(Player viewer, int entityId, String text, float healthPercent, Location witherLocation) {
    }

    @Override
    public void removeBossBarWither(Player viewer, int entityId) {
    }

    @Override
    public ItemStack applySkullTexture(ItemStack skullItem, String base64Texture, UUID profileId) {
        return skullItem;
    }

    @Override
    public void applySkullBlockTexture(Block block, String base64Texture, UUID profileId, int rotation) {
    }
}
