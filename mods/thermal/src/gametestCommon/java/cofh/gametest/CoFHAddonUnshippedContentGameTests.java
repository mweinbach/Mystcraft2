package cofh.gametest;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.SoulSpeedEnchantment;

import java.util.List;

/**
 * Content the CoFH add-ons carry in their sources but upstream never registers stays unregistered on Fabric (see the
 * notes in PARITY.md: Archer's Paradox's Quiver, Ensorcellation's {@code nyi} enchantments, Redstone Arsenal's Flux
 * Hoe). Registering any of them would add items or enchantments upstream does not ship.
 */
public class CoFHAddonUnshippedContentGameTests implements FabricGameTest {

    @GameTest (template = EMPTY_STRUCTURE)
    public void addonUnshippedContentStaysUnregistered(GameTestHelper helper) {

        for (String item : List.of("archers_paradox:quiver", "redstone_arsenal:flux_hoe")) {
            assertTrue(!Registry.ITEM.containsKey(new ResourceLocation(item)), item + " is registered, but upstream never registers it");
        }
        for (String enchantment : List.of("ensorcellation:smashing", "ensorcellation:smelting", "ensorcellation:prospecting", "ensorcellation:mob_capture")) {
            assertTrue(!Registry.ENCHANTMENT.containsKey(new ResourceLocation(enchantment)), enchantment + " is registered, but upstream never registers it");
        }
        // Ensorcellation's SoulSpeedEnchantmentImp (horse armor) is not one of upstream's overrides: Soul Speed stays vanilla.
        assertTrue(Enchantments.SOUL_SPEED.getClass() == SoulSpeedEnchantment.class, "Soul Speed is not vanilla's");
        assertTrue(!Enchantments.SOUL_SPEED.canEnchant(new ItemStack(Items.DIAMOND_HORSE_ARMOR)), "Soul Speed applies to horse armor");
        helper.succeed();
    }

    private static void assertTrue(boolean condition, String message) {

        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

}
