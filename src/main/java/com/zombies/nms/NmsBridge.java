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
 * Abstraction over Minecraft 1.8.8 (v1_8_R3) NMS packets and entity internals.
 * Implementations must never throw unchecked reflection errors to callers.
 */
public interface NmsBridge {

    boolean isAvailable();

    void sendTitle(Player player, String title, String subtitle, int fadeInTicks, int stayTicks, int fadeOutTicks);

    void sendActionBar(Player player, String message);

    void sendTablistHeaderFooter(Player player, String header, String footer);

    void playNamedSound(Player player, Location location, String soundName, float volume, float pitch);

    void spawnParticle(
            Player player,
            Location location,
            String particleName,
            float offsetX,
            float offsetY,
            float offsetZ,
            float speed,
            int count,
            int... data);

    void setMobAttributes(LivingEntity entity, double followRange, double movementSpeed, double knockbackResistance);

    void navigateMobTo(LivingEntity entity, Location target, double speedMultiplier);

    void setEntityNoAiAndSilent(Entity entity, boolean noAi, boolean silent);

    void sendChestLidAnimation(Player player, BlockPos pos, boolean open);

    void spawnDownedCorpse(Player viewer, Player downedPlayer, Location location, int entityId);

    void destroyFakeEntities(Player viewer, int... entityIds);

    void spawnBossBarWither(Player viewer, int entityId, String text, float healthPercent, Location witherLocation);

    void updateBossBarWither(Player viewer, int entityId, String text, float healthPercent, Location witherLocation);

    void removeBossBarWither(Player viewer, int entityId);

    ItemStack applySkullTexture(ItemStack skullItem, String base64Texture, UUID profileId);

    void applySkullBlockTexture(Block block, String base64Texture, UUID profileId, int rotation);
}
