package com.zombies.nms;

import com.zombies.model.BlockPos;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.SkullType;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Skull;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Pure reflection-based Spigot 1.8.8 (v1_8_R3) NMS bridge with zero compile-time NMS imports
 * and safe per-method degradation.
 */
public class ReflectionNmsBridge implements NmsBridge {

    private final Logger logger;
    private final Set<String> loggedWarnings = new HashSet<String>();
    private boolean available;

    private String nmsPackage;
    private String cbPackage;

    // Core packet transport
    private Method craftPlayerGetHandle;
    private Field entityPlayerConnection;
    private Method playerConnectionSendPacket;
    private Method chatSerializerA;

    // Title
    private Class<?> enumTitleActionClass;
    private Object titleActionTimes;
    private Object titleActionTitle;
    private Object titleActionSubtitle;
    private Constructor<?> packetTitleTimesCtor;
    private Constructor<?> packetTitleTextCtor;

    // Actionbar & Tablist
    private Constructor<?> packetChatCtor;
    private Constructor<?> packetTablistCtor;
    private Field packetTablistFooterField;

    // Sound & Particles
    private Constructor<?> packetSoundCtor;
    private Class<?> enumParticleClass;
    private Constructor<?> packetParticlesCtor;

    // Mob attributes & navigation & NBT
    private Method craftEntityGetHandle;
    private Method craftLivingGetHandle;
    private Class<?> entityInsentientClass;
    private Method getAttributeInstanceMethod;
    private Method attributeSetValueMethod;
    private Object attrFollowRange;
    private Object attrMovementSpeed;
    private Object attrKnockbackResistance;
    private Method insentientGetNavigation;
    private Method navigationMoveTo;
    private Class<?> nbtTagCompoundClass;
    private Constructor<?> nbtTagCompoundCtor;
    private Method entitySaveNbt;
    private Method entityLoadNbt;
    private Method nbtSetInt;
    private Method entitySetSilent;

    // BlockAction (Chest lid)
    private Constructor<?> blockPositionCtor;
    private Object nmsChestBlock;
    private Constructor<?> packetBlockActionCtor;

    // Downed corpse & fake entities
    private Constructor<?> packetNamedEntitySpawnCtor;
    private Field namedEntitySpawnIdField;
    private Field namedEntitySpawnXField;
    private Field namedEntitySpawnYField;
    private Field namedEntitySpawnZField;
    private Constructor<?> packetBedNoArgCtor;
    private Field packetBedEntityIdField;
    private Field packetBedPosField;
    private Constructor<?> packetTeleportNoArgCtor;
    private Field teleportIdField;
    private Field teleportXField;
    private Field teleportYField;
    private Field teleportZField;
    private Field teleportYawField;
    private Field teleportPitchField;
    private Field teleportOnGroundField;
    private Constructor<?> packetDestroyCtor;

    // Wither Bossbar
    private Constructor<?> dataWatcherCtor;
    private Method dataWatcherAddMethod;
    private Constructor<?> packetSpawnLivingNoArgCtor;
    private Field spawnLivingIdField;
    private Field spawnLivingTypeField;
    private Field spawnLivingXField;
    private Field spawnLivingYField;
    private Field spawnLivingZField;
    private Field spawnLivingWatcherField;
    private Constructor<?> packetMetadataCtor;

    // Authlib / Skulls
    private Constructor<?> gameProfileCtor;
    private Method gameProfileGetProperties;
    private Constructor<?> propertyCtor;
    private Method propertyMapPut;
    private Method craftWorldGetTileEntityAt;
    private Method tileSkullSetGameProfile;
    private Method tileSkullSetRotation;

    public ReflectionNmsBridge(Logger logger) {
        this.logger = logger != null ? logger : Logger.getLogger(ReflectionNmsBridge.class.getName());
        initialize();
    }

    private void initialize() {
        try {
            if (Bukkit.getServer() == null) {
                this.available = false;
                return;
            }
            String serverPkg = Bukkit.getServer().getClass().getPackage().getName();
            if (!serverPkg.contains("craftbukkit")) {
                this.available = false;
                return;
            }
            String version = serverPkg.substring(serverPkg.lastIndexOf('.') + 1);
            this.cbPackage = "org.bukkit.craftbukkit." + version;
            this.nmsPackage = "net.minecraft.server." + version;

            initCorePacketHandles();
            initTitleAndChatHandles();
            initSoundAndParticleHandles();
            initEntityHandles();
            initBlockAndFakeEntityHandles();
            initSkullHandles();

            this.available = craftPlayerGetHandle != null && playerConnectionSendPacket != null;
            if (this.available) {
                logger.info("Initialized ReflectionNmsBridge for " + version);
            }
        } catch (Throwable t) {
            this.available = false;
            logger.log(Level.WARNING, "ReflectionNmsBridge initialization failed; degrading safely.", t);
        }
    }

    private Class<?> nms(String name) throws ClassNotFoundException {
        return Class.forName(nmsPackage + "." + name);
    }

    private Class<?> cb(String name) throws ClassNotFoundException {
        return Class.forName(cbPackage + "." + name);
    }

    private void initCorePacketHandles() {
        try {
            Class<?> craftPlayer = cb("entity.CraftPlayer");
            Class<?> entityPlayer = nms("EntityPlayer");
            Class<?> playerConnection = nms("PlayerConnection");
            Class<?> packetClass = nms("Packet");
            Class<?> chatSerializer = nms("IChatBaseComponent$ChatSerializer");

            craftPlayerGetHandle = craftPlayer.getMethod("getHandle");
            entityPlayerConnection = entityPlayer.getField("playerConnection");
            playerConnectionSendPacket = playerConnection.getMethod("sendPacket", packetClass);
            chatSerializerA = chatSerializer.getMethod("a", String.class);
        } catch (Throwable t) {
            warnOnce("core", "Failed to bind core packet handles", t);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void initTitleAndChatHandles() {
        try {
            Class<?> iChat = nms("IChatBaseComponent");
            Class<?> packetTitle = nms("PacketPlayOutTitle");
            enumTitleActionClass = nms("PacketPlayOutTitle$EnumTitleAction");
            Class<? extends Enum> titleEnum = enumTitleActionClass.asSubclass(Enum.class);
            titleActionTimes = Enum.valueOf(titleEnum, "TIMES");
            titleActionTitle = Enum.valueOf(titleEnum, "TITLE");
            titleActionSubtitle = Enum.valueOf(titleEnum, "SUBTITLE");
            packetTitleTimesCtor = packetTitle.getConstructor(enumTitleActionClass, iChat, int.class, int.class, int.class);
            packetTitleTextCtor = packetTitle.getConstructor(enumTitleActionClass, iChat);

            Class<?> packetChat = nms("PacketPlayOutChat");
            packetChatCtor = packetChat.getConstructor(iChat, byte.class);

            Class<?> packetTablist = nms("PacketPlayOutPlayerListHeaderFooter");
            packetTablistCtor = packetTablist.getConstructor(iChat);
            packetTablistFooterField = getDeclaredField(packetTablist, "b");
        } catch (Throwable t) {
            warnOnce("title_chat", "Failed to bind Title/ActionBar/Tablist handles", t);
        }
    }

    private void initSoundAndParticleHandles() {
        try {
            Class<?> packetSound = nms("PacketPlayOutNamedSoundEffect");
            packetSoundCtor = packetSound.getConstructor(
                    String.class, double.class, double.class, double.class, float.class, float.class);
        } catch (Throwable t) {
            warnOnce("sound", "Failed to bind PacketPlayOutNamedSoundEffect", t);
        }

        try {
            enumParticleClass = nms("EnumParticle");
            Class<?> packetParticles = nms("PacketPlayOutWorldParticles");
            packetParticlesCtor = packetParticles.getConstructor(
                    enumParticleClass, boolean.class,
                    float.class, float.class, float.class,
                    float.class, float.class, float.class,
                    float.class, int.class, int[].class);
        } catch (Throwable t) {
            warnOnce("particles", "Failed to bind PacketPlayOutWorldParticles", t);
        }
    }

    private void initEntityHandles() {
        try {
            Class<?> craftEntity = cb("entity.CraftEntity");
            Class<?> craftLiving = cb("entity.CraftLivingEntity");
            Class<?> nmsEntity = nms("Entity");
            Class<?> entityLiving = nms("EntityLiving");
            entityInsentientClass = nms("EntityInsentient");
            Class<?> iAttribute = nms("IAttribute");
            Class<?> attributeInstance = nms("AttributeInstance");
            Class<?> genericAttributes = nms("GenericAttributes");
            Class<?> navigationAbstract = nms("NavigationAbstract");
            nbtTagCompoundClass = nms("NBTTagCompound");

            craftEntityGetHandle = craftEntity.getMethod("getHandle");
            craftLivingGetHandle = craftLiving.getMethod("getHandle");
            getAttributeInstanceMethod = entityLiving.getMethod("getAttributeInstance", iAttribute);
            attributeSetValueMethod = attributeInstance.getMethod("setValue", double.class);

            Method getAttrName = iAttribute.getMethod("getName");
            for (Field field : genericAttributes.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()) && iAttribute.isAssignableFrom(field.getType())) {
                    field.setAccessible(true);
                    Object attr = field.get(null);
                    if (attr != null) {
                        String name = String.valueOf(getAttrName.invoke(attr));
                        if ("generic.followRange".equals(name)) {
                            attrFollowRange = attr;
                        } else if ("generic.movementSpeed".equals(name)) {
                            attrMovementSpeed = attr;
                        } else if ("generic.knockbackResistance".equals(name)) {
                            attrKnockbackResistance = attr;
                        }
                    }
                }
            }

            insentientGetNavigation = entityInsentientClass.getMethod("getNavigation");
            navigationMoveTo = navigationAbstract.getMethod("a", double.class, double.class, double.class, double.class);

            nbtTagCompoundCtor = nbtTagCompoundClass.getConstructor();
            entitySaveNbt = nmsEntity.getMethod("c", nbtTagCompoundClass);
            entityLoadNbt = nmsEntity.getMethod("f", nbtTagCompoundClass);
            nbtSetInt = nbtTagCompoundClass.getMethod("setInt", String.class, int.class);
            try {
                entitySetSilent = nmsEntity.getMethod("b", boolean.class);
            } catch (NoSuchMethodException ignored) {
                entitySetSilent = null;
            }
        } catch (Throwable t) {
            warnOnce("entity", "Failed to bind mob attribute/navigation/NBT handles", t);
        }
    }

    private void initBlockAndFakeEntityHandles() {
        try {
            Class<?> blockPosition = nms("BlockPosition");
            blockPositionCtor = blockPosition.getConstructor(int.class, int.class, int.class);

            Class<?> nmsBlock = nms("Block");
            Class<?> blocks = nms("Blocks");
            nmsChestBlock = blocks.getField("CHEST").get(null);
            Class<?> packetBlockAction = nms("PacketPlayOutBlockAction");
            packetBlockActionCtor = packetBlockAction.getConstructor(blockPosition, nmsBlock, int.class, int.class);
        } catch (Throwable t) {
            warnOnce("block_action", "Failed to bind PacketPlayOutBlockAction", t);
        }

        try {
            Class<?> entityHuman = nms("EntityHuman");
            Class<?> packetNamedSpawn = nms("PacketPlayOutNamedEntitySpawn");
            packetNamedEntitySpawnCtor = packetNamedSpawn.getConstructor(entityHuman);
            namedEntitySpawnIdField = getDeclaredField(packetNamedSpawn, "a");
            namedEntitySpawnXField = getDeclaredField(packetNamedSpawn, "c");
            namedEntitySpawnYField = getDeclaredField(packetNamedSpawn, "d");
            namedEntitySpawnZField = getDeclaredField(packetNamedSpawn, "e");

            Class<?> packetBed = nms("PacketPlayOutBed");
            packetBedNoArgCtor = packetBed.getConstructor();
            packetBedEntityIdField = getDeclaredField(packetBed, "a");
            packetBedPosField = getDeclaredField(packetBed, "b");

            Class<?> packetTeleport = nms("PacketPlayOutEntityTeleport");
            packetTeleportNoArgCtor = packetTeleport.getConstructor();
            teleportIdField = getDeclaredField(packetTeleport, "a");
            teleportXField = getDeclaredField(packetTeleport, "b");
            teleportYField = getDeclaredField(packetTeleport, "c");
            teleportZField = getDeclaredField(packetTeleport, "d");
            teleportYawField = getDeclaredField(packetTeleport, "e");
            teleportPitchField = getDeclaredField(packetTeleport, "f");
            teleportOnGroundField = getDeclaredField(packetTeleport, "g");

            Class<?> packetDestroy = nms("PacketPlayOutEntityDestroy");
            packetDestroyCtor = packetDestroy.getConstructor(int[].class);
        } catch (Throwable t) {
            warnOnce("fake_entities", "Failed to bind downed corpse / teleport / destroy handles", t);
        }

        try {
            Class<?> nmsEntity = nms("Entity");
            Class<?> dataWatcher = nms("DataWatcher");
            dataWatcherCtor = dataWatcher.getConstructor(nmsEntity);
            dataWatcherAddMethod = dataWatcher.getMethod("a", int.class, Object.class);

            Class<?> packetSpawnLiving = nms("PacketPlayOutSpawnEntityLiving");
            packetSpawnLivingNoArgCtor = packetSpawnLiving.getConstructor();
            spawnLivingIdField = getDeclaredField(packetSpawnLiving, "a");
            spawnLivingTypeField = getDeclaredField(packetSpawnLiving, "b");
            spawnLivingXField = getDeclaredField(packetSpawnLiving, "c");
            spawnLivingYField = getDeclaredField(packetSpawnLiving, "d");
            spawnLivingZField = getDeclaredField(packetSpawnLiving, "e");
            for (Field field : packetSpawnLiving.getDeclaredFields()) {
                if (dataWatcher.isAssignableFrom(field.getType())) {
                    field.setAccessible(true);
                    spawnLivingWatcherField = field;
                    break;
                }
            }

            Class<?> packetMetadata = nms("PacketPlayOutEntityMetadata");
            packetMetadataCtor = packetMetadata.getConstructor(int.class, dataWatcher, boolean.class);
        } catch (Throwable t) {
            warnOnce("bossbar", "Failed to bind Wither bossbar packet handles", t);
        }
    }

    private void initSkullHandles() {
        try {
            Class<?> gameProfileClass = Class.forName("com.mojang.authlib.GameProfile");
            Class<?> propertyClass = Class.forName("com.mojang.authlib.properties.Property");
            gameProfileCtor = gameProfileClass.getConstructor(UUID.class, String.class);
            gameProfileGetProperties = gameProfileClass.getMethod("getProperties");
            propertyCtor = propertyClass.getConstructor(String.class, String.class);
            Class<?> propertyMapClass = gameProfileGetProperties.getReturnType();
            propertyMapPut = propertyMapClass.getMethod("put", Object.class, Object.class);

            Class<?> craftWorld = cb("CraftWorld");
            craftWorldGetTileEntityAt = craftWorld.getMethod("getTileEntityAt", int.class, int.class, int.class);
            Class<?> tileEntitySkull = nms("TileEntitySkull");
            tileSkullSetGameProfile = tileEntitySkull.getMethod("setGameProfile", gameProfileClass);
            tileSkullSetRotation = tileEntitySkull.getMethod("setRotation", int.class);
        } catch (Throwable t) {
            warnOnce("skulls", "Failed to bind Base64 skull handles", t);
        }
    }

    @Override
    public boolean isAvailable() {
        return available;
    }

    @Override
    public void sendTitle(Player player, String title, String subtitle, int fadeInTicks, int stayTicks, int fadeOutTicks) {
        if (!available || player == null || packetTitleTimesCtor == null || packetTitleTextCtor == null) {
            return;
        }
        try {
            Object timesPacket = packetTitleTimesCtor.newInstance(
                    titleActionTimes, null, fadeInTicks, stayTicks, fadeOutTicks);
            sendPacket(player, timesPacket);

            Object titleComp = toChatComponent(title != null ? title : "");
            Object titlePacket = packetTitleTextCtor.newInstance(titleActionTitle, titleComp);
            sendPacket(player, titlePacket);

            Object subtitleComp = toChatComponent(subtitle != null ? subtitle : "");
            Object subtitlePacket = packetTitleTextCtor.newInstance(titleActionSubtitle, subtitleComp);
            sendPacket(player, subtitlePacket);
        } catch (Throwable t) {
            warnOnce("sendTitle", "Failed to send title packet", t);
        }
    }

    @Override
    public void sendActionBar(Player player, String message) {
        if (!available || player == null || packetChatCtor == null) {
            return;
        }
        try {
            Object comp = toChatComponent(message != null ? message : "");
            Object packet = packetChatCtor.newInstance(comp, (byte) 2);
            sendPacket(player, packet);
        } catch (Throwable t) {
            warnOnce("sendActionBar", "Failed to send actionbar packet", t);
        }
    }

    @Override
    public void sendTablistHeaderFooter(Player player, String header, String footer) {
        if (!available || player == null || packetTablistCtor == null || packetTablistFooterField == null) {
            return;
        }
        try {
            Object headerComp = toChatComponent(header != null ? header : "");
            Object footerComp = toChatComponent(footer != null ? footer : "");
            Object packet = packetTablistCtor.newInstance(headerComp);
            packetTablistFooterField.set(packet, footerComp);
            sendPacket(player, packet);
        } catch (Throwable t) {
            warnOnce("sendTablist", "Failed to send tablist header/footer packet", t);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void playNamedSound(Player player, Location location, String soundName, float volume, float pitch) {
        if (player == null || location == null || soundName == null || soundName.isEmpty()) {
            return;
        }
        if (available && packetSoundCtor != null) {
            try {
                Object packet = packetSoundCtor.newInstance(
                        soundName, location.getX(), location.getY(), location.getZ(), volume, pitch);
                sendPacket(player, packet);
                return;
            } catch (Throwable t) {
                warnOnce("playNamedSound", "Failed to send PacketPlayOutNamedSoundEffect; falling back to Bukkit", t);
            }
        }
        try {
            float clamped = Math.max(0.5f, Math.min(2.0f, pitch));
            player.playSound(location, soundName, volume, clamped);
        } catch (Throwable ignored) {
        }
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
        if (!available || player == null || location == null || particleName == null
                || enumParticleClass == null || packetParticlesCtor == null) {
            return;
        }
        try {
            Object particle = resolveEnumParticle(particleName);
            if (particle == null) {
                return;
            }
            int[] extra = data != null ? data : new int[0];
            Object packet = packetParticlesCtor.newInstance(
                    particle,
                    true,
                    (float) location.getX(),
                    (float) location.getY(),
                    (float) location.getZ(),
                    offsetX,
                    offsetY,
                    offsetZ,
                    speed,
                    count,
                    extra);
            sendPacket(player, packet);
        } catch (Throwable t) {
            warnOnce("spawnParticle:" + particleName, "Failed to send particle " + particleName, t);
        }
    }

    @Override
    public void setMobAttributes(LivingEntity entity, double followRange, double movementSpeed, double knockbackResistance) {
        if (!available || entity == null || craftLivingGetHandle == null
                || getAttributeInstanceMethod == null || attributeSetValueMethod == null) {
            return;
        }
        try {
            Object handle = craftLivingGetHandle.invoke(entity);
            if (followRange > 0 && attrFollowRange != null) {
                Object inst = getAttributeInstanceMethod.invoke(handle, attrFollowRange);
                if (inst != null) {
                    attributeSetValueMethod.invoke(inst, followRange);
                }
            }
            if (movementSpeed > 0 && attrMovementSpeed != null) {
                Object inst = getAttributeInstanceMethod.invoke(handle, attrMovementSpeed);
                if (inst != null) {
                    attributeSetValueMethod.invoke(inst, movementSpeed);
                }
            }
            if (knockbackResistance >= 0 && attrKnockbackResistance != null) {
                Object inst = getAttributeInstanceMethod.invoke(handle, attrKnockbackResistance);
                if (inst != null) {
                    attributeSetValueMethod.invoke(inst, knockbackResistance);
                }
            }
        } catch (Throwable t) {
            warnOnce("setMobAttributes", "Failed to apply NMS mob attributes", t);
        }
    }

    @Override
    public void navigateMobTo(LivingEntity entity, Location target, double speedMultiplier) {
        if (!available || entity == null || target == null
                || craftLivingGetHandle == null || insentientGetNavigation == null || navigationMoveTo == null) {
            return;
        }
        try {
            Object handle = craftLivingGetHandle.invoke(entity);
            if (!entityInsentientClass.isInstance(handle)) {
                return;
            }
            Object nav = insentientGetNavigation.invoke(handle);
            if (nav != null) {
                navigationMoveTo.invoke(nav, target.getX(), target.getY(), target.getZ(), speedMultiplier);
            }
        } catch (Throwable t) {
            warnOnce("navigateMobTo", "Failed to invoke NMS mob navigation", t);
        }
    }

    @Override
    public void setEntityNoAiAndSilent(Entity entity, boolean noAi, boolean silent) {
        if (!available || entity == null || craftEntityGetHandle == null
                || nbtTagCompoundCtor == null || entitySaveNbt == null || entityLoadNbt == null) {
            return;
        }
        try {
            Object handle = craftEntityGetHandle.invoke(entity);
            Object tag = nbtTagCompoundCtor.newInstance();
            entitySaveNbt.invoke(handle, tag);
            nbtSetInt.invoke(tag, "NoAI", noAi ? 1 : 0);
            nbtSetInt.invoke(tag, "Silent", silent ? 1 : 0);
            entityLoadNbt.invoke(handle, tag);
            if (entitySetSilent != null) {
                entitySetSilent.invoke(handle, silent);
            }
        } catch (Throwable t) {
            warnOnce("setEntityNoAiAndSilent", "Failed to set NoAI/Silent NBT", t);
        }
    }

    @Override
    public void sendChestLidAnimation(Player player, BlockPos pos, boolean open) {
        if (!available || player == null || pos == null
                || blockPositionCtor == null || packetBlockActionCtor == null || nmsChestBlock == null) {
            return;
        }
        try {
            Object blockPos = blockPositionCtor.newInstance(pos.getX(), pos.getY(), pos.getZ());
            Object packet = packetBlockActionCtor.newInstance(blockPos, nmsChestBlock, 1, open ? 1 : 0);
            sendPacket(player, packet);
        } catch (Throwable t) {
            warnOnce("sendChestLidAnimation", "Failed to send chest lid PacketPlayOutBlockAction", t);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void spawnDownedCorpse(Player viewer, Player downedPlayer, Location location, int entityId) {
        if (!available || viewer == null || downedPlayer == null || location == null
                || packetNamedEntitySpawnCtor == null || packetBedNoArgCtor == null || blockPositionCtor == null) {
            return;
        }
        try {
            Object downedHandle = craftPlayerGetHandle.invoke(downedPlayer);
            Object spawnPacket = packetNamedEntitySpawnCtor.newInstance(downedHandle);
            namedEntitySpawnIdField.setInt(spawnPacket, entityId);
            namedEntitySpawnXField.setInt(spawnPacket, (int) Math.floor(location.getX() * 32.0));
            namedEntitySpawnYField.setInt(spawnPacket, (int) Math.floor(location.getY() * 32.0));
            namedEntitySpawnZField.setInt(spawnPacket, (int) Math.floor(location.getZ() * 32.0));

            int bx = location.getBlockX();
            int bz = location.getBlockZ();
            Location fakeBedLoc = new Location(location.getWorld(), bx, 1, bz);
            viewer.sendBlockChange(fakeBedLoc, Material.BED_BLOCK, (byte) 0);

            Object bedPacket = packetBedNoArgCtor.newInstance();
            packetBedEntityIdField.setInt(bedPacket, entityId);
            packetBedPosField.set(bedPacket, blockPositionCtor.newInstance(bx, 1, bz));

            sendPacket(viewer, spawnPacket);
            sendPacket(viewer, bedPacket);

            if (packetTeleportNoArgCtor != null) {
                Object teleportPacket = createTeleportPacket(entityId, location.getX(), location.getY() + 0.1, location.getZ());
                sendPacket(viewer, teleportPacket);
            }
        } catch (Throwable t) {
            warnOnce("spawnDownedCorpse", "Failed to spawn downed sleeping-bed NPC", t);
        }
    }

    @Override
    public void destroyFakeEntities(Player viewer, int... entityIds) {
        if (!available || viewer == null || entityIds == null || entityIds.length == 0 || packetDestroyCtor == null) {
            return;
        }
        try {
            Object packet = packetDestroyCtor.newInstance((Object) entityIds);
            sendPacket(viewer, packet);
        } catch (Throwable t) {
            warnOnce("destroyFakeEntities", "Failed to send PacketPlayOutEntityDestroy", t);
        }
    }

    @Override
    public void spawnBossBarWither(Player viewer, int entityId, String text, float healthPercent, Location witherLocation) {
        if (!available || viewer == null || witherLocation == null
                || packetSpawnLivingNoArgCtor == null || spawnLivingWatcherField == null) {
            return;
        }
        try {
            Object watcher = createWitherDataWatcher(text, healthPercent);
            Object packet = packetSpawnLivingNoArgCtor.newInstance();
            spawnLivingIdField.setInt(packet, entityId);
            spawnLivingTypeField.setByte(packet, (byte) 64);
            spawnLivingXField.setInt(packet, (int) Math.floor(witherLocation.getX() * 32.0));
            spawnLivingYField.setInt(packet, (int) Math.floor(witherLocation.getY() * 32.0));
            spawnLivingZField.setInt(packet, (int) Math.floor(witherLocation.getZ() * 32.0));
            spawnLivingWatcherField.set(packet, watcher);
            sendPacket(viewer, packet);
        } catch (Throwable t) {
            warnOnce("spawnBossBarWither", "Failed to spawn client-side BossBar Wither", t);
        }
    }

    @Override
    public void updateBossBarWither(Player viewer, int entityId, String text, float healthPercent, Location witherLocation) {
        if (!available || viewer == null || witherLocation == null || packetMetadataCtor == null) {
            return;
        }
        try {
            Object watcher = createWitherDataWatcher(text, healthPercent);
            Object metaPacket = packetMetadataCtor.newInstance(entityId, watcher, true);
            sendPacket(viewer, metaPacket);

            if (packetTeleportNoArgCtor != null) {
                Object teleportPacket = createTeleportPacket(
                        entityId, witherLocation.getX(), witherLocation.getY(), witherLocation.getZ());
                sendPacket(viewer, teleportPacket);
            }
        } catch (Throwable t) {
            warnOnce("updateBossBarWither", "Failed to update client-side BossBar Wither", t);
        }
    }

    @Override
    public void removeBossBarWither(Player viewer, int entityId) {
        destroyFakeEntities(viewer, entityId);
    }

    @Override
    public ItemStack applySkullTexture(ItemStack skullItem, String base64Texture, UUID profileId) {
        if (skullItem == null || base64Texture == null || base64Texture.isEmpty() || gameProfileCtor == null) {
            return skullItem;
        }
        try {
            ItemMeta meta = skullItem.getItemMeta();
            if (meta == null) {
                return skullItem;
            }
            Object profile = createTexturedGameProfile(base64Texture, profileId);
            Field profileField = findFieldInHierarchy(meta.getClass(), "profile");
            if (profileField != null) {
                profileField.setAccessible(true);
                profileField.set(meta, profile);
                skullItem.setItemMeta(meta);
            }
        } catch (Throwable t) {
            warnOnce("applySkullTexture", "Failed to apply Base64 skull texture to ItemStack", t);
        }
        return skullItem;
    }

    @Override
    public void applySkullBlockTexture(Block block, String base64Texture, UUID profileId, int rotation) {
        if (block == null || base64Texture == null || base64Texture.isEmpty() || gameProfileCtor == null) {
            return;
        }
        try {
            BlockState state = block.getState();
            if (state instanceof Skull) {
                Skull skull = (Skull) state;
                skull.setSkullType(SkullType.PLAYER);
                skull.update(true, false);
            }
            if (craftWorldGetTileEntityAt != null && tileSkullSetGameProfile != null) {
                Object tileEntity = craftWorldGetTileEntityAt.invoke(
                        block.getWorld(), block.getX(), block.getY(), block.getZ());
                if (tileEntity != null) {
                    Object profile = createTexturedGameProfile(base64Texture, profileId);
                    tileSkullSetGameProfile.invoke(tileEntity, profile);
                    if (tileSkullSetRotation != null) {
                        tileSkullSetRotation.invoke(tileEntity, rotation & 0x0F);
                    }
                    BlockState refreshed = block.getState();
                    if (refreshed != null) {
                        refreshed.update(true, false);
                    }
                }
            }
        } catch (Throwable t) {
            warnOnce("applySkullBlockTexture", "Failed to apply Base64 skull texture to Block", t);
        }
    }

    private Object createTexturedGameProfile(String base64Texture, UUID profileId) throws Exception {
        UUID uuid = profileId != null ? profileId : UUID.randomUUID();
        Object profile = gameProfileCtor.newInstance(uuid, null);
        Object properties = gameProfileGetProperties.invoke(profile);
        Object property = propertyCtor.newInstance("textures", base64Texture);
        propertyMapPut.invoke(properties, "textures", property);
        return profile;
    }

    private Object createWitherDataWatcher(String text, float healthPercent) throws Exception {
        Object watcher = dataWatcherCtor.newInstance((Object) null);
        float clampedHealth = Math.max(0.1f, Math.min(300.0f, healthPercent * 300.0f));
        dataWatcherAddMethod.invoke(watcher, 0, (byte) 0x20);
        dataWatcherAddMethod.invoke(watcher, 2, text != null ? text : "");
        dataWatcherAddMethod.invoke(watcher, 3, (byte) 1);
        dataWatcherAddMethod.invoke(watcher, 6, clampedHealth);
        dataWatcherAddMethod.invoke(watcher, 20, 880);
        return watcher;
    }

    private Object createTeleportPacket(int entityId, double x, double y, double z) throws Exception {
        Object packet = packetTeleportNoArgCtor.newInstance();
        teleportIdField.setInt(packet, entityId);
        teleportXField.setInt(packet, (int) Math.floor(x * 32.0));
        teleportYField.setInt(packet, (int) Math.floor(y * 32.0));
        teleportZField.setInt(packet, (int) Math.floor(z * 32.0));
        teleportYawField.setByte(packet, (byte) 0);
        teleportPitchField.setByte(packet, (byte) 0);
        teleportOnGroundField.setBoolean(packet, false);
        return packet;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private Object resolveEnumParticle(String particleName) {
        try {
            return Enum.valueOf((Class<? extends Enum>) enumParticleClass, particleName.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private Object toChatComponent(String text) throws Exception {
        String json = "{\"text\":\"" + escapeJson(text) + "\"}";
        return chatSerializerA.invoke(null, json);
    }

    private static String escapeJson(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder(input.length() + 16);
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            switch (c) {
                case '\\':
                    sb.append("\\\\");
                    break;
                case '"':
                    sb.append("\\\"");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    sb.append(c);
                    break;
            }
        }
        return sb.toString();
    }

    private void sendPacket(Player player, Object packet) throws Exception {
        Object handle = craftPlayerGetHandle.invoke(player);
        Object connection = entityPlayerConnection.get(handle);
        if (connection != null) {
            playerConnectionSendPacket.invoke(connection, packet);
        }
    }

    private static Field getDeclaredField(Class<?> clazz, String name) throws NoSuchFieldException {
        Field field = clazz.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static Field findFieldInHierarchy(Class<?> clazz, String name) {
        Class<?> current = clazz;
        while (current != null) {
            try {
                return current.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
                current = current.getSuperclass();
            }
        }
        return null;
    }

    private void warnOnce(String key, String message, Throwable t) {
        if (loggedWarnings.add(key)) {
            logger.log(Level.WARNING, message + ": " + t.getMessage());
        }
    }
}
