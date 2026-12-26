package com.zombies.enemy;

import com.zombies.model.Difficulty;
import com.zombies.model.EnemyType;
import com.zombies.nms.NmsBridge;
import com.zombies.wave.DifficultyScaler;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.LivingEntity;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;

/**
 * Builds and applies exact replay Dead End enemy armor hex colors, T1-T9 zombie progression,
 * enchanted weapons/armor, TNT helmets (46), and Base64 skull heads via NmsBridge.
 */
public final class EnemyEquipmentBuilder {

    // Exact replay leather armor hex colors (docs/replay/gameplay_log.md)
    public static final int COLOR_BLACK = 0x000000;
    public static final int COLOR_RED = 0xFF5555;
    public static final int COLOR_ORANGE = 0xFFAA00;
    public static final int COLOR_GRAY = 0xAAAAAA;
    public static final int COLOR_CYAN = 0x01AAAA;
    public static final int COLOR_DARK_PURPLE = 0x382447;
    public static final int COLOR_DARK_RED = 0xAA0000;

    // Base64 Minecraft skin texture payloads for custom mob skulls
    public static final String SKULL_MAGMA_ZOMBIE = encodeSkinUrl(
            "http://textures.minecraft.net/texture/38957d5023c937c4c41aa2412d43410bda23cf79a9f6ab36b76fef2d7c429");
    public static final String SKULL_SKELEFISH = encodeSkinUrl(
            "http://textures.minecraft.net/texture/c2ec5a516617ff1573cd2f9d5f3969f56d5575c4ff4efefabd2a18dc7ab98cd");
    public static final String SKULL_GUARDIAN = encodeSkinUrl(
            "http://textures.minecraft.net/texture/a0bf34a71e7715b6ba52d5dd1bae5cb85f773dc9b0d457b4bfc5f9dd3cc7c94");
    public static final String SKULL_ENDER = encodeSkinUrl(
            "http://textures.minecraft.net/texture/7a59bb0a7a32965b3d90d8eafa899d1835f424509eadd4e6b709ada50b9cf");
    public static final String SKULL_INFERNO = encodeSkinUrl(
            "http://textures.minecraft.net/texture/b78ef2e4cf2c41a2d14bfde9caff10219f5b1bf5b35a49eb51c6467882cb5f0");
    public static final String SKULL_BROODMOTHER = encodeSkinUrl(
            "http://textures.minecraft.net/texture/1c797482a14bfcb8d72591591645516c496f5b9c4308338909872721970793");

    private EnemyEquipmentBuilder() {
    }

    private static String encodeSkinUrl(String url) {
        String json = "{\"textures\":{\"SKIN\":{\"url\":\"" + url + "\"}}}";
        return Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Pure headless-inspectable description of an enemy's full equipment loadout.
     */
    public static final class EquipmentLoadout {
        private final Material weapon;
        private final boolean weaponEnchanted;
        private final Material helmet;
        private final String skullTextureBase64;
        private final Material chestplate;
        private final Integer chestColorRgb;
        private final boolean chestEnchanted;
        private final Material leggings;
        private final Integer legsColorRgb;
        private final boolean legsEnchanted;
        private final Material boots;
        private final Integer bootsColorRgb;
        private final boolean bootsEnchanted;

        public EquipmentLoadout(
                Material weapon, boolean weaponEnchanted,
                Material helmet, String skullTextureBase64,
                Material chestplate, Integer chestColorRgb, boolean chestEnchanted,
                Material leggings, Integer legsColorRgb, boolean legsEnchanted,
                Material boots, Integer bootsColorRgb, boolean bootsEnchanted) {
            this.weapon = weapon;
            this.weaponEnchanted = weaponEnchanted;
            this.helmet = helmet;
            this.skullTextureBase64 = skullTextureBase64;
            this.chestplate = chestplate;
            this.chestColorRgb = chestColorRgb;
            this.chestEnchanted = chestEnchanted;
            this.leggings = leggings;
            this.legsColorRgb = legsColorRgb;
            this.legsEnchanted = legsEnchanted;
            this.boots = boots;
            this.bootsColorRgb = bootsColorRgb;
            this.bootsEnchanted = bootsEnchanted;
        }

        public Material getWeapon() {
            return weapon;
        }

        public boolean isWeaponEnchanted() {
            return weaponEnchanted;
        }

        public Material getHelmet() {
            return helmet;
        }

        public String getSkullTextureBase64() {
            return skullTextureBase64;
        }

        public Material getChestplate() {
            return chestplate;
        }

        public Integer getChestColorRgb() {
            return chestColorRgb;
        }

        public boolean isChestEnchanted() {
            return chestEnchanted;
        }

        public Material getLeggings() {
            return leggings;
        }

        public Integer getLegsColorRgb() {
            return legsColorRgb;
        }

        public boolean isLegsEnchanted() {
            return legsEnchanted;
        }

        public Material getBoots() {
            return boots;
        }

        public Integer getBootsColorRgb() {
            return bootsColorRgb;
        }

        public boolean isBootsEnchanted() {
            return bootsEnchanted;
        }
    }

    public static EquipmentLoadout resolveLoadout(EnemyType type, int round, Difficulty difficulty) {
        boolean diamondUpgrade = DifficultyScaler.usesDiamondSwordUpgrade(difficulty, round);

        switch (type) {
            case NORMAL_ZOMBIE:
                return resolveNormalZombieLoadout(EnemyRegistry.getNormalZombieTier(round));

            case PIG_ZOMBIE:
                return new EquipmentLoadout(
                        Material.GOLD_SWORD, false,
                        null, null,
                        Material.GOLD_CHESTPLATE, null, false,
                        Material.GOLD_LEGGINGS, null, false,
                        Material.GOLD_BOOTS, null, false);

            case LIL_BOMBIE:
            case BOMBIE_BOSS:
                return new EquipmentLoadout(
                        null, false,
                        Material.TNT, null,
                        Material.LEATHER_CHESTPLATE, COLOR_BLACK, false,
                        Material.LEATHER_LEGGINGS, COLOR_BLACK, false,
                        Material.LEATHER_BOOTS, COLOR_BLACK, true);

            case EMPOWERED_ZOMBIE:
                return new EquipmentLoadout(
                        diamondUpgrade ? Material.DIAMOND_SWORD : Material.DIAMOND_AXE, false,
                        null, null,
                        Material.LEATHER_CHESTPLATE, COLOR_RED, false,
                        Material.LEATHER_LEGGINGS, COLOR_RED, false,
                        Material.LEATHER_BOOTS, COLOR_RED, false);

            case FIRE_ZOMBIE:
                return new EquipmentLoadout(
                        Material.BLAZE_ROD, true,
                        null, null,
                        Material.LEATHER_CHESTPLATE, COLOR_ORANGE, true,
                        Material.LEATHER_LEGGINGS, COLOR_ORANGE, true,
                        Material.LEATHER_BOOTS, COLOR_ORANGE, true);

            case MAGMA_ZOMBIE:
                return new EquipmentLoadout(
                        diamondUpgrade ? Material.DIAMOND_SWORD : Material.GOLD_SWORD, false,
                        Material.SKULL_ITEM, SKULL_MAGMA_ZOMBIE,
                        Material.LEATHER_CHESTPLATE, COLOR_ORANGE, false,
                        Material.LEATHER_LEGGINGS, COLOR_ORANGE, false,
                        Material.LEATHER_BOOTS, COLOR_ORANGE, false);

            case SKELEFISH:
                return new EquipmentLoadout(
                        Material.BOW, true,
                        Material.SKULL_ITEM, SKULL_SKELEFISH,
                        Material.LEATHER_CHESTPLATE, COLOR_GRAY, false,
                        Material.LEATHER_LEGGINGS, COLOR_GRAY, false,
                        Material.LEATHER_BOOTS, COLOR_GRAY, false);

            case GUARDIAN_ZOMBIE:
                return new EquipmentLoadout(
                        null, false,
                        Material.SKULL_ITEM, SKULL_GUARDIAN,
                        Material.LEATHER_CHESTPLATE, COLOR_CYAN, false,
                        Material.LEATHER_LEGGINGS, COLOR_CYAN, false,
                        Material.LEATHER_BOOTS, COLOR_CYAN, false);

            case ENDER_ZOMBIE:
                return new EquipmentLoadout(
                        null, false,
                        Material.SKULL_ITEM, SKULL_ENDER,
                        Material.LEATHER_CHESTPLATE, COLOR_DARK_PURPLE, false,
                        Material.LEATHER_LEGGINGS, COLOR_DARK_PURPLE, false,
                        Material.LEATHER_BOOTS, COLOR_DARK_PURPLE, false);

            case INFERNO_BOSS:
                return new EquipmentLoadout(
                        Material.GOLD_SWORD, true,
                        Material.SKULL_ITEM, SKULL_INFERNO,
                        Material.LEATHER_CHESTPLATE, COLOR_ORANGE, false,
                        Material.LEATHER_LEGGINGS, COLOR_RED, false,
                        Material.LEATHER_BOOTS, COLOR_DARK_RED, false);

            case BROODMOTHER_BOSS:
                return new EquipmentLoadout(
                        null, false,
                        Material.SKULL_ITEM, SKULL_BROODMOTHER,
                        Material.LEATHER_CHESTPLATE, COLOR_CYAN, true,
                        Material.LEATHER_LEGGINGS, COLOR_CYAN, true,
                        Material.LEATHER_BOOTS, COLOR_CYAN, true);

            case ZOMBIE_WOLF:
            case BLAZE:
            case MAGMA_CUBE_SPLIT:
            case SILVERFISH_SPLIT:
            case GUARDIAN_SPLIT:
            case ENDERMITE_SPLIT:
            default:
                return new EquipmentLoadout(
                        null, false,
                        null, null,
                        null, null, false,
                        null, null, false,
                        null, null, false);
        }
    }

    private static EquipmentLoadout resolveNormalZombieLoadout(int tier) {
        switch (tier) {
            case 1:
                return new EquipmentLoadout(
                        Material.WOOD_AXE, false, null, null,
                        null, null, false,
                        Material.LEATHER_LEGGINGS, COLOR_BLACK, false,
                        null, null, false);
            case 2:
                return new EquipmentLoadout(
                        Material.WOOD_AXE, false, null, null,
                        Material.LEATHER_CHESTPLATE, COLOR_BLACK, false,
                        Material.LEATHER_LEGGINGS, COLOR_BLACK, false,
                        null, null, false);
            case 3:
                return new EquipmentLoadout(
                        Material.WOOD_AXE, false, null, null,
                        Material.LEATHER_CHESTPLATE, COLOR_BLACK, false,
                        Material.LEATHER_LEGGINGS, COLOR_BLACK, false,
                        Material.LEATHER_BOOTS, COLOR_BLACK, false);
            case 4:
                return new EquipmentLoadout(
                        Material.STONE_AXE, false, null, null,
                        Material.LEATHER_CHESTPLATE, COLOR_BLACK, false,
                        Material.LEATHER_LEGGINGS, COLOR_BLACK, false,
                        Material.LEATHER_BOOTS, COLOR_BLACK, false);
            case 5:
                return new EquipmentLoadout(
                        Material.STONE_AXE, false, null, null,
                        Material.CHAINMAIL_CHESTPLATE, null, false,
                        Material.LEATHER_LEGGINGS, COLOR_BLACK, false,
                        Material.LEATHER_BOOTS, COLOR_BLACK, false);
            case 6:
                return new EquipmentLoadout(
                        Material.IRON_AXE, false, null, null,
                        Material.CHAINMAIL_CHESTPLATE, null, false,
                        Material.LEATHER_LEGGINGS, COLOR_BLACK, false,
                        Material.LEATHER_BOOTS, COLOR_BLACK, false);
            case 7:
                return new EquipmentLoadout(
                        Material.IRON_AXE, false, null, null,
                        Material.CHAINMAIL_CHESTPLATE, null, false,
                        Material.CHAINMAIL_LEGGINGS, null, false,
                        Material.CHAINMAIL_BOOTS, null, false);
            case 8:
                return new EquipmentLoadout(
                        Material.IRON_AXE, false, null, null,
                        Material.IRON_CHESTPLATE, null, false,
                        Material.CHAINMAIL_LEGGINGS, null, false,
                        Material.CHAINMAIL_BOOTS, null, false);
            case 9:
            default:
                return new EquipmentLoadout(
                        Material.IRON_AXE, false, null, null,
                        Material.IRON_CHESTPLATE, null, false,
                        Material.IRON_LEGGINGS, null, false,
                        Material.IRON_BOOTS, null, false);
        }
    }

    public static void applyEquipment(
            LivingEntity entity, EnemyType type, int round, Difficulty difficulty, NmsBridge nms) {
        if (entity == null) {
            return;
        }
        EntityEquipment equipment = entity.getEquipment();
        if (equipment == null) {
            return;
        }

        EquipmentLoadout loadout = resolveLoadout(type, round, difficulty);

        equipment.setItemInHand(buildWeapon(loadout.getWeapon(), loadout.isWeaponEnchanted()));
        equipment.setHelmet(buildHelmet(loadout.getHelmet(), loadout.getSkullTextureBase64(), type, nms));
        equipment.setChestplate(buildArmorPiece(loadout.getChestplate(), loadout.getChestColorRgb(), loadout.isChestEnchanted()));
        equipment.setLeggings(buildArmorPiece(loadout.getLeggings(), loadout.getLegsColorRgb(), loadout.isLegsEnchanted()));
        equipment.setBoots(buildArmorPiece(loadout.getBoots(), loadout.getBootsColorRgb(), loadout.isBootsEnchanted()));

        // Never drop mob gear on death
        equipment.setItemInHandDropChance(0.0f);
        equipment.setHelmetDropChance(0.0f);
        equipment.setChestplateDropChance(0.0f);
        equipment.setLeggingsDropChance(0.0f);
        equipment.setBootsDropChance(0.0f);
    }

    private static ItemStack buildWeapon(Material material, boolean enchanted) {
        if (material == null) {
            return null;
        }
        ItemStack stack = new ItemStack(material, 1);
        if (enchanted && hasItemFactory()) {
            Enchantment ench = material == Material.BOW
                    ? Enchantment.ARROW_DAMAGE
                    : Enchantment.FIRE_ASPECT;
            applySafeEnchant(stack, ench, 1);
        }
        return stack;
    }

    private static ItemStack buildHelmet(
            Material material, String skullTexture, EnemyType type, NmsBridge nms) {
        if (material == null) {
            return null;
        }
        if (material == Material.SKULL_ITEM && skullTexture != null) {
            ItemStack skull = new ItemStack(Material.SKULL_ITEM, 1, (short) 3);
            if (nms != null) {
                UUID profileId = UUID.nameUUIDFromBytes(("zombies-skull-" + type.name()).getBytes(StandardCharsets.UTF_8));
                ItemStack textured = nms.applySkullTexture(skull, skullTexture, profileId);
                return textured != null ? textured : skull;
            }
            return skull;
        }
        return new ItemStack(material, 1);
    }

    private static ItemStack buildArmorPiece(Material material, Integer colorRgb, boolean enchanted) {
        if (material == null) {
            return null;
        }
        ItemStack stack = new ItemStack(material, 1);
        if (hasItemFactory()) {
            ItemMeta meta = stack.getItemMeta();
            if (meta != null) {
                if (colorRgb != null && meta instanceof LeatherArmorMeta) {
                    ((LeatherArmorMeta) meta).setColor(Color.fromRGB(colorRgb.intValue()));
                }
                if (enchanted) {
                    meta.addEnchant(Enchantment.PROTECTION_ENVIRONMENTAL, 1, true);
                }
                stack.setItemMeta(meta);
            }
        }
        return stack;
    }

    private static void applySafeEnchant(ItemStack stack, Enchantment enchantment, int level) {
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.addEnchant(enchantment, level, true);
            stack.setItemMeta(meta);
        }
    }

    private static boolean hasItemFactory() {
        return Bukkit.getServer() != null && Bukkit.getItemFactory() != null;
    }
}
