package cofh.archersparadox.init;

import cofh.archersparadox.entity.projectile.*;
import cofh.archersparadox.inventory.container.QuiverContainer;
import cofh.archersparadox.item.QuiverItem;
import cofh.core.util.ProxyUtils;
import cofh.lib.item.ArrowItemCoFH;
import cofh.lib.util.helpers.MenuHelper;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import cofh.lib.util.RegistryObject;

import static cofh.archersparadox.ArchersParadox.AP_GROUP;
import static cofh.archersparadox.ArchersParadox.CONTAINERS;
import static cofh.archersparadox.ArchersParadox.ITEMS;
import static cofh.archersparadox.init.APIDs.*;

public class APItems {

    private APItems() {

    }

    public static void register() {

    }

    // Port: upstream's commented-out Quiver, finished by the port (QuiverItem).
    public static final RegistryObject<Item> QUIVER_ITEM = ITEMS.register(ID_QUIVER, () -> new QuiverItem(new Item.Properties().stacksTo(1).tab(AP_GROUP), 5));
    public static final RegistryObject<MenuType<QuiverContainer>> QUIVER_CONTAINER = CONTAINERS.register(ID_QUIVER, () -> MenuHelper.create((windowId, inv, data) -> new QuiverContainer(windowId, inv, ProxyUtils.getClientPlayer())));

    public static final RegistryObject<Item> EXPLOSIVE_ARROW_ITEM = ITEMS.register(ID_EXPLOSIVE_ARROW, () -> new ArrowItemCoFH(ExplosiveArrow.FACTORY, new Item.Properties().tab(AP_GROUP)));
    public static final RegistryObject<Item> QUARTZ_ARROW_ITEM = ITEMS.register(ID_QUARTZ_ARROW, () -> new ArrowItemCoFH(QuartzArrow.FACTORY, new Item.Properties().tab(AP_GROUP)));
    public static final RegistryObject<Item> DIAMOND_ARROW_ITEM = ITEMS.register(ID_DIAMOND_ARROW, () -> new ArrowItemCoFH(DiamondArrow.FACTORY, new Item.Properties().tab(AP_GROUP)));
    public static final RegistryObject<Item> PRISMARINE_ARROW_ITEM = ITEMS.register(ID_PRISMARINE_ARROW, () -> new ArrowItemCoFH(PrismarineArrow.FACTORY, new Item.Properties().tab(AP_GROUP)));
    public static final RegistryObject<Item> SLIME_ARROW_ITEM = ITEMS.register(ID_SLIME_ARROW, () -> new ArrowItemCoFH(SlimeArrow.FACTORY, new Item.Properties().tab(AP_GROUP)));
    public static final RegistryObject<Item> ENDER_ARROW_ITEM = ITEMS.register(ID_ENDER_ARROW, () -> new ArrowItemCoFH(EnderArrow.FACTORY, new Item.Properties().tab(AP_GROUP)));
    public static final RegistryObject<Item> TRAINING_ARROW_ITEM = ITEMS.register(ID_TRAINING_ARROW, () -> new ArrowItemCoFH(TrainingArrow.FACTORY, new Item.Properties().tab(AP_GROUP)));
    public static final RegistryObject<Item> CHALLENGE_ARROW_ITEM = ITEMS.register(ID_CHALLENGE_ARROW, () -> new ArrowItemCoFH(ChallengeArrow.FACTORY, new Item.Properties().tab(AP_GROUP).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> PHANTASMAL_ARROW_ITEM = ITEMS.register(ID_PHANTASMAL_ARROW, () -> new ArrowItemCoFH(PhantasmalArrow.FACTORY, new Item.Properties().tab(AP_GROUP).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> SHULKER_ARROW_ITEM = ITEMS.register(ID_SHULKER_ARROW, () -> new ArrowItemCoFH(ShulkerArrow.FACTORY, new Item.Properties().tab(AP_GROUP).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> BLAZE_ARROW_ITEM = ITEMS.register(ID_BLAZE_ARROW, () -> new ArrowItemCoFH(BlazeArrow.FACTORY, new Item.Properties().tab(AP_GROUP)));
    public static final RegistryObject<Item> FROST_ARROW_ITEM = ITEMS.register(ID_FROST_ARROW, () -> new ArrowItemCoFH(FrostArrow.FACTORY, new Item.Properties().tab(AP_GROUP)));
    public static final RegistryObject<Item> LIGHTNING_ARROW_ITEM = ITEMS.register(ID_LIGHTNING_ARROW, () -> new ArrowItemCoFH(LightningArrow.FACTORY, new Item.Properties().tab(AP_GROUP)));
    public static final RegistryObject<Item> VERDANT_ARROW_ITEM = ITEMS.register(ID_VERDANT_ARROW, () -> new ArrowItemCoFH(VerdantArrow.FACTORY, new Item.Properties().tab(AP_GROUP)));
    public static final RegistryObject<Item> SPORE_ARROW_ITEM = ITEMS.register(ID_SPORE_ARROW, () -> new ArrowItemCoFH(SporeArrow.FACTORY, new Item.Properties().tab(AP_GROUP)));

}
