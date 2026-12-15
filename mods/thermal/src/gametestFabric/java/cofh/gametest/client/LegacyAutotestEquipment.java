package cofh.gametest.client;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import static cofh.gametest.client.LegacyAutotest.Y;
import static cofh.gametest.client.LegacyAutotest.serverPlayer;

/**
 * Thermal Foundation 1.12 equipment: armor stands in the aluminum, platinum and steel sets with their tools and shields,
 * horses in metal horse armor, the items in the hotbar and the creative tab, a drawn bow, a raised shield and a cast
 * fishing rod in first and third person, and (with EMI) the equipment recipes.
 */
public class LegacyAutotestEquipment implements LegacyAutotest.Section {

    static final String[] SETS = {"aluminum", "platinum", "iridium", "mithril", "steel"};
    static final String[] HORSES = {"copper", "electrum", "platinum", "iridium", "mithril", "steel"};

    static ItemStack stack(String path) {

        Item item = Registry.ITEM.get(new ResourceLocation("thermalfoundation", path));
        return new ItemStack(item);
    }

    @Override
    public void build(ServerLevel level, int z) {

        String[] mainHand = {"sword", "pickaxe", "axe", "sickle", "hammer"};
        for (int i = 0; i < SETS.length; i++) {
            String metal = SETS[i];
            ArmorStand stand = EntityType.ARMOR_STAND.create(level);
            stand.moveTo(1.5 + i * 2.5, Y, z + 3.5, 0.0F, 0.0F);
            CompoundTag tag = new CompoundTag();
            stand.saveWithoutId(tag);
            tag.putBoolean("ShowArms", true);
            tag.putBoolean("NoBasePlate", true);
            stand.load(tag);
            stand.setItemSlot(EquipmentSlot.HEAD, stack(metal + "_helmet"));
            stand.setItemSlot(EquipmentSlot.CHEST, stack(metal + "_chestplate"));
            stand.setItemSlot(EquipmentSlot.LEGS, stack(metal + "_leggings"));
            stand.setItemSlot(EquipmentSlot.FEET, stack(metal + "_boots"));
            stand.setItemSlot(EquipmentSlot.MAINHAND, stack(metal + "_" + mainHand[i]));
            stand.setItemSlot(EquipmentSlot.OFFHAND, stack(metal + "_shield"));
            level.addFreshEntity(stand);
        }
        for (int i = 0; i < HORSES.length; i++) {
            Horse horse = EntityType.HORSE.create(level);
            horse.moveTo(16.5 + i * 3, Y, z + 4.5, 0.0F, 0.0F);
            horse.setNoAi(true);
            horse.setTamed(true);
            horse.setPersistenceRequired();
            horse.getSlot(401).set(stack(HORSES[i] + "_horse_armor"));
            level.addFreshEntity(horse);
        }
    }

    static void hotbar(Inventory inv, String... items) {

        for (int i = 0; i < 9; i++) {
            inv.setItem(i, i < items.length ? stack(items[i]) : ItemStack.EMPTY);
        }
    }

    static void wear(net.minecraft.world.entity.player.Player player, String metal) {

        player.setItemSlot(EquipmentSlot.HEAD, stack(metal + "_helmet"));
        player.setItemSlot(EquipmentSlot.CHEST, stack(metal + "_chestplate"));
        player.setItemSlot(EquipmentSlot.LEGS, stack(metal + "_leggings"));
        player.setItemSlot(EquipmentSlot.FEET, stack(metal + "_boots"));
    }

    static void select(Minecraft mc, int slot) {

        mc.player.getInventory().selected = slot;
    }

    /** Selects a creative tab, turning Fabric's creative tab pages until the tab is on the shown page. */
    static void selectTab(LegacyAutotest test, Minecraft mc, net.minecraft.world.item.CreativeModeTab tab) {

        try {
            var screen = mc.screen;
            var select = net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen.class.getDeclaredMethod("selectTab", net.minecraft.world.item.CreativeModeTab.class);
            select.setAccessible(true);
            var nextPage = screen.getClass().getMethod("fabric_nextPage");
            var previousPage = screen.getClass().getMethod("fabric_previousPage");
            for (int i = 0; i < 20; i++) {
                previousPage.invoke(screen);
            }
            for (int i = 0; i < 20 && ((net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen) screen).getSelectedTab() != tab.getId(); i++) {
                select.invoke(screen, tab);
                if (((net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen) screen).getSelectedTab() != tab.getId()) {
                    nextPage.invoke(screen);
                }
            }
            if (((net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen) screen).getSelectedTab() != tab.getId()) {
                test.report.add("FAIL: could not select creative tab " + tab.getRecipeFolderName());
            }
        } catch (ReflectiveOperationException e) {
            test.error("selecting a creative tab", e);
        }
    }

    @Override
    public void steps(LegacyAutotest test, int z) {

        test.cam("equipment_armor_stands", l -> {
        }, 6.5, Y + 2, z + 9, 6.5, Y + 1, z + 3.5, 40);
        test.cam("equipment_horses", l -> {
        }, 24, Y + 3.5, z + 13, 24, Y + 1, z + 4.5, 20);
        // Hotbar: the Tools Complement-less full sets, the extras of every metal and the vanilla-material extras.
        test.step(new LegacyAutotest.Step("hotbar_equipment", l -> {
            var player = serverPlayer(l);
            hotbar(player.getInventory(), "steel_bow", "platinum_shield", "invar_fishing_rod", "bronze_shears", "steel_pickaxe", "platinum_hammer", "aluminum_sickle", "copper_horse_armor", "diamond_bow");
            player.getInventory().setItem(9, new ItemStack(net.minecraft.world.item.Items.ARROW, 64));
        }, mc -> select(mc, 4), 4, Y, z + 8.5, 180, 10, 15, true));
        test.gui("gui_creative_equipment_tab", l -> {
        }, mc -> {
            mc.setScreen(new net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen(mc.player));
            selectTab(test, mc, cofh.thermalfoundation.init.TFEquipment.TAB_TOOLS);
        }, 4, Y, z + 8.5, 20);
        test.gui("gui_creative_armor_tab", l -> {
        }, mc -> selectTab(test, mc, cofh.thermalfoundation.init.TFEquipment.TAB_ARMOR), 4, Y, z + 8.5, 15);
        // Drawn bow: hold the use key with the steel bow selected (creative: no arrow needed).
        test.step(new LegacyAutotest.Step("hand_bow_drawn", l -> {
        }, mc -> {
            // Close the creative screen as a player does, so the client's open menu is the inventory again.
            mc.player.closeContainer();
            select(mc, 0);
            mc.options.keyUse.setDown(true);
        }, 4, Y, z + 8.5, 0, 0, 30, true));
        test.step(new LegacyAutotest.Step("third_person_bow_drawn", l -> wear(serverPlayer(l), "platinum"), mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT), 4, Y, z + 8.5, 0, 0, 20, true));
        test.step(new LegacyAutotest.Step("hand_shield_blocking", l -> {
        }, mc -> {
            mc.options.keyUse.setDown(false);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            select(mc, 1);
        }, 4, Y, z + 8.5, 0, 0, 5, true));
        test.step(new LegacyAutotest.Step("hand_shield_blocking", l -> {
        }, mc -> mc.options.keyUse.setDown(true), 4, Y, z + 8.5, 0, 0, 20, true));
        test.step(new LegacyAutotest.Step("third_person_shield_blocking", l -> wear(serverPlayer(l), "steel"), mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT), 4, Y, z + 8.5, 0, 0, 20, true));
        test.step(new LegacyAutotest.Step("hand_fishing_rod", l -> {
        }, mc -> {
            mc.options.keyUse.setDown(false);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            select(mc, 2);
        }, 4, Y, z + 8.5, 0, 0, 5, true));
        test.step(new LegacyAutotest.Step("hand_fishing_rod_cast", l -> {
        }, mc -> mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND), 4, Y, z + 8.5, 0, 0, 25, true));
        test.step(new LegacyAutotest.Step("third_person_fishing_rod_cast", l -> wear(serverPlayer(l), "aluminum"), mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT), 4, Y, z + 8.5, 0, 0, 10, true));
        test.step(new LegacyAutotest.Step("hotbar_vanilla_material_extras", l -> {
            hotbar(serverPlayer(l).getInventory(), "iron_bow", "gold_bow", "diamond_bow", "iron_fishing_rod", "gold_fishing_rod", "gold_shears", "diamond_shears", "iron_shield", "diamond_shield");
        }, mc -> {
            mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            select(mc, 8);
        }, 4, Y, z + 8.5, 0, 10, 15, true));
        if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("emi")) {
            EmiSteps.add(test, z);
        }
    }

    /** EMI types are touched only here. */
    static final class EmiSteps {

        static void add(LegacyAutotest test, int z) {

            test.gui("gui_emi_equipment_bow_recipe", l -> {
            }, mc -> dev.emi.emi.api.EmiApi.displayRecipes(dev.emi.emi.api.stack.EmiStack.of(stack("steel_bow"))), 4, Y, z + 8.5, 15);
            test.gui("gui_emi_equipment_shield_recipe", l -> {
            }, mc -> dev.emi.emi.api.EmiApi.displayRecipes(dev.emi.emi.api.stack.EmiStack.of(stack("copper_shield"))), 4, Y, z + 8.5, 15);
            test.step(new LegacyAutotest.Step("equipment_emi_done", l -> {
            }, mc -> mc.setScreen(null), 4, Y, z + 8.5, 180, 10, 5, true));
        }

    }

}
