package cofh.thermalfoundation.init;

import cofh.core.item.ArmorItemCoFH;
import cofh.core.item.ExcavatorItem;
import cofh.core.item.HammerItem;
import cofh.core.item.SickleItem;
import cofh.lib.api.item.ICoFHItem;
import cofh.lib.item.ArmorMaterialCoFH;
import cofh.lib.item.AxeItemCoFH;
import cofh.lib.item.HoeItemCoFH;
import cofh.lib.item.HorseArmorItemCoFH;
import cofh.lib.item.ItemTierCoFH;
import cofh.lib.item.PickaxeItemCoFH;
import cofh.lib.item.ShovelItemCoFH;
import cofh.lib.item.SwordItemCoFH;
import cofh.lib.util.helpers.MathHelper;
import cofh.thermalfoundation.ThermalFoundationLegacy;
import cofh.thermalfoundation.item.equipment.ItemBowLegacy;
import cofh.thermalfoundation.item.equipment.ItemFishingRodLegacy;
import cofh.thermalfoundation.item.equipment.ItemShearsLegacy;
import cofh.thermalfoundation.item.equipment.ItemShieldLegacy;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.fabricmc.fabric.api.client.itemgroup.FabricItemGroupBuilder;
import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

import static cofh.thermalfoundation.ThermalFoundationLegacy.ITEMS;

/**
 * Thermal Foundation 1.12's {@code TFEquipment}, limited to what nothing in the jar already provides: Tools Complement
 * has the tool and armor sets of copper, tin, silver, lead, nickel, bronze, electrum, invar and constantan (and the
 * vanilla-material sickles, hammers and excavators), so this registers
 * <ul>
 * <li>the full 1.12 tool and armor sets (sword, shovel, pickaxe, axe, hoe, sickle, hammer, excavator, helmet,
 * chestplate, leggings, boots) of aluminum, platinum, iridium, mithril and steel;</li>
 * <li>for all twelve 1.12 metals and iridium and mithril: reinforced bows, fishing rods, shears, shields and horse
 * armor;</li>
 * <li>1.12's {@code ToolSetVanilla} extras enabled by default: iron, gold and diamond bows, fishing rods and shields, and
 * gold and diamond shears.</li>
 * </ul>
 * Every item keeps 1.12's material numbers (EnumHelper materials of TFEquipment), durability formulas, attack values
 * and translation key. 1.12 left iridium and mithril (Mana Infused Metal) as {@code // IRIDIUM} / {@code // MITHRIL}
 * comments in every set; the port finishes them with designed materials, textures derived from the platinum ones and
 * new translation keys. Aluminum, platinum, iridium and mithril have no ingot in the Thermal jar; their items use
 * {@code forge:ingots/*} (bridged to {@code c:*_ingots}), and their recipes load and their items show only when a mod
 * provides that ingot.
 */
public final class TFEquipment {

    public static final String[] METALS = {"copper", "tin", "silver", "lead", "aluminum", "nickel", "platinum", "iridium", "mithril", "steel", "electrum", "invar", "bronze", "constantan"};
    /** Metals whose full tool and armor sets Tools Complement lacks. */
    public static final String[] FULL_SETS = {"aluminum", "platinum", "iridium", "mithril", "steel"};
    /** Metals no Thermal module provides an ingot for. */
    public static final String[] OPTIONAL_METALS = {"aluminum", "platinum", "iridium", "mithril"};
    public static final String[] VANILLA = {"iron", "gold", "diamond"};
    public static final String[] TOOLS = {"sword", "shovel", "pickaxe", "axe", "hoe", "sickle", "hammer", "excavator"};
    public static final String[] ARMOR = {"helmet", "chestplate", "leggings", "boots"};

    public static final CreativeModeTab TAB_TOOLS = FabricItemGroupBuilder.create(new ResourceLocation(ThermalFoundationLegacy.MOD_ID, "tools"))
            .icon(() -> new ItemStack(ITEMS.get("steel_pickaxe")))
            .build();
    public static final CreativeModeTab TAB_ARMOR = FabricItemGroupBuilder.create(new ResourceLocation(ThermalFoundationLegacy.MOD_ID, "armor"))
            .icon(() -> new ItemStack(ITEMS.get("steel_chestplate")))
            .build();

    /** Every item this part registers, in registration order. */
    public static final List<String> IDS = new ArrayList<>();

    private TFEquipment() {

    }

    // region MATERIALS
    /** 1.12 {@code Item.ToolMaterial}s: harvest level, max uses, efficiency, damage, enchantability. */
    public static Tier tier(String metal) {

        return switch (metal) {
            case "copper" -> tier(metal, 1, 175, 4.0F, 1.0F, 7);
            case "tin" -> tier(metal, 1, 150, 4.5F, 1.0F, 7);
            case "silver" -> tier(metal, 1, 75, 6.0F, 1.0F, 25);
            case "lead" -> tier(metal, 1, 100, 5.0F, 1.0F, 9);
            case "aluminum" -> tier(metal, 1, 225, 10.0F, 1.0F, 14);
            case "nickel" -> tier(metal, 2, 300, 6.5F, 2.5F, 18);
            case "platinum" -> tier(metal, 4, 1400, 9.0F, 3.5F, 16);
            // Finished by the port: 1.12 left IRIDIUM and MITHRIL as comments. Iridium is the hardest, densest metal
            // (above platinum: more uses and damage, slower, little enchantability); Mana Infused Metal is
            // enchanted silver (diamond level, light and fast, electrum-like enchantability).
            case "iridium" -> tier(metal, 4, 1800, 8.0F, 4.0F, 10);
            case "mithril" -> tier(metal, 3, 1000, 12.0F, 3.0F, 28);
            case "steel" -> tier(metal, 2, 400, 6.5F, 2.5F, 10);
            case "electrum" -> tier(metal, 0, 100, 14.0F, 0.5F, 30);
            case "invar" -> tier(metal, 2, 425, 6.5F, 2.5F, 12);
            case "bronze" -> tier(metal, 2, 325, 6.0F, 2.0F, 10);
            case "constantan" -> tier(metal, 2, 275, 6.0F, 1.5F, 12);
            case "iron" -> Tiers.IRON;
            case "gold" -> Tiers.GOLD;
            case "diamond" -> Tiers.DIAMOND;
            default -> throw new IllegalArgumentException(metal);
        };
    }

    private static Tier tier(String metal, int level, int uses, float speed, float damage, int enchantability) {

        TagKey<Item> ingot = ingot(metal);
        return new ItemTierCoFH(level, uses, speed, damage, enchantability, () -> Ingredient.of(ingot));
    }

    /** 1.12 {@code ItemArmor.ArmorMaterial}s of the full sets: durability factor, reduction, enchantability, sound, toughness. */
    public static ArmorMaterialCoFH armorMaterial(String metal) {

        return switch (metal) {
            case "aluminum" -> armorMaterial(metal, 12, new int[]{1, 3, 4, 2}, 14, SoundEvents.ARMOR_EQUIP_GOLD, 0.0F);
            case "platinum" -> armorMaterial(metal, 35, new int[]{3, 6, 8, 3}, 16, SoundEvents.ARMOR_EQUIP_DIAMOND, 2.0F);
            // Finished by the port (see tier).
            case "iridium" -> armorMaterial(metal, 40, new int[]{3, 6, 8, 3}, 10, SoundEvents.ARMOR_EQUIP_DIAMOND, 3.0F);
            case "mithril" -> armorMaterial(metal, 30, new int[]{3, 5, 7, 3}, 28, SoundEvents.ARMOR_EQUIP_GOLD, 1.5F);
            case "steel" -> armorMaterial(metal, 22, new int[]{2, 5, 7, 2}, 10, SoundEvents.ARMOR_EQUIP_IRON, 1.0F);
            default -> throw new IllegalArgumentException(metal);
        };
    }

    private static ArmorMaterialCoFH armorMaterial(String metal, int durability, int[] reduction, int enchantability, SoundEvent sound, float toughness) {

        TagKey<Item> ingot = ingot(metal);
        return new ArmorMaterialCoFH(ThermalFoundationLegacy.MOD_ID + ":" + metal, durability, reduction, enchantability, sound, toughness, 0.0F, () -> Ingredient.of(ingot));
    }

    /** 1.12 {@code HorseArmorType} protection. */
    public static int horseArmorProtection(String metal) {

        return switch (metal) {
            case "copper", "tin" -> 4;
            case "lead", "aluminum" -> 5;
            case "silver", "electrum", "bronze", "constantan" -> 8;
            case "nickel", "steel", "invar" -> 9;
            case "platinum" -> 12;
            case "mithril" -> 11; // finished by the port
            case "iridium" -> 13; // finished by the port
            default -> throw new IllegalArgumentException(metal);
        };
    }

    public static TagKey<Item> ingot(String metal) {

        String path = metal.equals("diamond") ? "gems/diamond" : "ingots/" + metal;
        return TagKey.create(Registry.ITEM_REGISTRY, new ResourceLocation("forge", path));
    }

    /** Whether any item fills the metal's ingot tag (aluminum and platinum need another mod). */
    public static boolean hasIngot(String metal) {

        return Registry.ITEM.getTag(ingot(metal)).map(tag -> tag.size() > 0).orElse(false);
    }

    public static boolean isOptional(String metal) {

        return java.util.Arrays.asList(OPTIONAL_METALS).contains(metal);
    }

    /** The 1.12 metal an item of this part is made of. */
    public static String metalOf(String id) {

        return id.substring(0, id.indexOf('_'));
    }
    // endregion

    public static void register() {

        for (String metal : FULL_SETS) {
            registerTools(metal);
            registerArmor(metal);
        }
        for (String metal : METALS) {
            registerExtras(metal, true);
        }
        for (String metal : VANILLA) {
            registerExtras(metal, false);
        }
        for (String metal : METALS) {
            registerHorseArmor(metal);
        }
    }

    // region REGISTRATION
    private static String toolKey(String metal, String kind) {

        return "item.thermalfoundation.tool." + metal + kind + ".name";
    }

    private static void register(String id, Supplier<Boolean> shown, Supplier<? extends Item> item) {

        IDS.add(id);
        ITEMS.register(id, () -> {
            Item registered = item.get();
            ((ICoFHItem) registered).setShowInGroups(shown);
            return registered;
        });
    }

    private static Supplier<Boolean> shown(String metal) {

        return isOptional(metal) ? () -> hasIngot(metal) : () -> true;
    }

    private static void registerTools(String metal) {

        Tier tier = tier(metal);
        float bonus = tier.getAttackDamageBonus();
        int level = tier.getLevel();
        float speed = tier.getSpeed();
        Supplier<Boolean> shown = shown(metal);

        // ItemSwordCore (vanilla ItemSword): 3 + damage, -2.4.
        register(metal + "_sword", shown, () -> new SwordItemCoFH(tier, 3, -2.4F, new Item.Properties().tab(TAB_TOOLS)) {

            @Override
            public String getDescriptionId() {

                return toolKey(metal, "Sword");
            }
        });
        // ItemShovelCore: 1 + damage, -3.0.
        register(metal + "_shovel", shown, () -> new ShovelItemCoFH(tier, 1.0F, -3.0F, new Item.Properties().tab(TAB_TOOLS)) {

            @Override
            public String getDescriptionId() {

                return toolKey(metal, "Shovel");
            }
        });
        // ItemPickaxeCore: 2 + damage, -2.8.
        register(metal + "_pickaxe", shown, () -> new PickaxeItemCoFH(tier, 2, -2.8F, new Item.Properties().tab(TAB_TOOLS)) {

            @Override
            public String getDescriptionId() {

                return toolKey(metal, "Pickaxe");
            }
        });
        // ItemAxeCore: 8 (harvest level > 0) or 6 in total; -3.3 + 0.1 level or -3.2 + 0.1 (efficiency / 5).
        float axeDamage = level > 0 ? 8.0F : 6.0F;
        float axeSpeed = level > 0 ? -3.3F + 0.1F * level : -3.2F + 0.1F * (int) (speed / 5);
        register(metal + "_axe", shown, () -> new AxeItemCoFH(tier, axeDamage - bonus, axeSpeed, new Item.Properties().tab(TAB_TOOLS)) {

            @Override
            public String getDescriptionId() {

                return toolKey(metal, "Axe");
            }
        });
        // ItemHoeCore (vanilla ItemHoe): no attack damage, attack speed damage - 3.
        Multimap<Attribute, AttributeModifier> hoe = attributes(0.0D, bonus - 3.0D);
        register(metal + "_hoe", shown, () -> new HoeItemCoFH(tier, 0, bonus - 3.0F, new Item.Properties().tab(TAB_TOOLS)) {

            @Override
            public String getDescriptionId() {

                return toolKey(metal, "Hoe");
            }

            @Override
            public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {

                return slot == EquipmentSlot.MAINHAND ? hoe : super.getDefaultAttributeModifiers(slot);
            }
        });
        // ItemSickleCore: 2.5 + damage, -2.6, 4x durability, radius 3.
        register(metal + "_sickle", shown, () -> new SickleItem(tier, 2.5F, -2.6F, 3, 0, new Item.Properties().tab(TAB_TOOLS)) {

            @Override
            public String getDescriptionId() {

                return toolKey(metal, "Sickle");
            }
        });
        // ItemHammerCore: 10 (harvest level > 0) or 7 in total; -3.5 + 0.1 level or -3.4 + 0.1 (efficiency / 5); 2x durability; 3x3.
        double hammerDamage = level > 0 ? 10.0D : 7.0D;
        double hammerSpeed = level > 0 ? -3.5F + 0.1F * level : -3.4F + 0.1F * (int) (speed / 5);
        Multimap<Attribute, AttributeModifier> hammer = attributes(hammerDamage, hammerSpeed);
        register(metal + "_hammer", shown, () -> new HammerItem(tier, 4.0F, -3.4F, 1, fixedDurability(tier.getUses() * 2).tab(TAB_TOOLS)) {

            @Override
            public String getDescriptionId() {

                return toolKey(metal, "Hammer");
            }

            @Override
            public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {

                return slot == EquipmentSlot.MAINHAND ? hammer : super.getDefaultAttributeModifiers(slot);
            }
        });
        // ItemExcavatorCore: 1 + damage, -3.0, 2x durability, 3x3.
        register(metal + "_excavator", shown, () -> new ExcavatorItem(tier, 1.0F, -3.0F, 1, fixedDurability(tier.getUses() * 2).tab(TAB_TOOLS)) {

            @Override
            public String getDescriptionId() {

                return toolKey(metal, "Excavator");
            }
        });
    }

    private static void registerArmor(String metal) {

        ArmorMaterialCoFH material = armorMaterial(metal);
        Supplier<Boolean> shown = shown(metal);
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        String[] keys = {"Helmet", "Chestplate", "Legs", "Boots"};
        for (int i = 0; i < 4; i++) {
            EquipmentSlot slot = slots[i];
            String key = "item.thermalfoundation.armor." + metal + keys[i] + ".name";
            register(metal + "_" + ARMOR[i], shown, () -> new ArmorItemCoFH(material, slot, new Item.Properties().tab(TAB_ARMOR)) {

                @Override
                public String getDescriptionId() {

                    return key;
                }
            });
        }
    }

    /** Bow, fishing rod, shears (not for iron: vanilla's) and shield of a 1.12 TF metal or vanilla material. */
    private static void registerExtras(String metal, boolean thermal) {

        Tier tier = tier(metal);
        TagKey<Item> repair = ingot(metal);
        Supplier<Boolean> shown = shown(metal);
        // TFEquipment.ToolSet / ToolSetVanilla bow numbers.
        float arrowDamage = tier.getAttackDamageBonus() / 4;
        float arrowSpeed = tier.getSpeed() / 20;
        float zoom = MathHelper.clamp(tier.getSpeed() / 30, thermal ? 0.15F : 0.0F, 0.15F * 2);

        register(metal + "_bow", shown, () -> new ItemBowLegacy(tier, new Item.Properties().tab(TAB_TOOLS), arrowDamage, arrowSpeed, zoom, toolKey(metal, "Bow"), repair));
        register(metal + "_fishing_rod", shown, () -> new ItemFishingRodLegacy(tier, new Item.Properties().tab(TAB_TOOLS), toolKey(metal, "FishingRod"), repair));
        if (!metal.equals("iron")) {
            register(metal + "_shears", shown, () -> new ItemShearsLegacy(tier, new Item.Properties().tab(TAB_TOOLS), toolKey(metal, "Shears"), repair));
        }
        register(metal + "_shield", shown, () -> new ItemShieldLegacy(tier, new FabricItemSettings().equipmentSlot(stack -> EquipmentSlot.OFFHAND).tab(TAB_TOOLS), toolKey(metal, "Shield"), repair));
    }

    private static void registerHorseArmor(String metal) {

        String key = "item.thermalfoundation.horseArmor." + metal + ".name";
        ResourceLocation texture = new ResourceLocation(ThermalFoundationLegacy.MOD_ID, "textures/entity/horse/armor/" + metal + ".png");
        register(metal + "_horse_armor", shown(metal), () -> new HorseArmorItemCoFH(horseArmorProtection(metal), texture, new Item.Properties().stacksTo(1).tab(TAB_ARMOR)) {

            @Override
            public String getDescriptionId() {

                return key;
            }
        }.setEnchantability(0));
    }
    // endregion

    // region HELPERS
    private static final UUID ATTACK_DAMAGE_UUID = UUID.fromString("CB3F55D3-645C-4F38-A497-9C13A33DB5CF");
    private static final UUID ATTACK_SPEED_UUID = UUID.fromString("FA233E1C-4180-4865-B01B-BCCE9785ACA3");

    /** Main hand attack modifiers with 1.12's exact (fractional) values. */
    static Multimap<Attribute, AttributeModifier> attributes(double damage, double speed) {

        return ImmutableMultimap.of(
                Attributes.ATTACK_DAMAGE, new AttributeModifier(ATTACK_DAMAGE_UUID, "Tool modifier", damage, AttributeModifier.Operation.ADDITION),
                Attributes.ATTACK_SPEED, new AttributeModifier(ATTACK_SPEED_UUID, "Tool modifier", speed, AttributeModifier.Operation.ADDITION));
    }

    /**
     * Properties that keep {@code durability} whatever the item asks for: CoFH's hammer and excavator take 4x their
     * tier's uses, 1.12's took 2x.
     */
    static Item.Properties fixedDurability(int durability) {

        return new Item.Properties() {

            @Override
            public Item.Properties durability(int ignored) {

                return super.durability(durability);
            }
        }.durability(durability);
    }

    public static List<String> ids() {

        return Collections.unmodifiableList(IDS);
    }
    // endregion

}
