package cofh.thermalexpansion.client;

import cofh.thermalexpansion.block.device.BlockDevice;
import cofh.thermalexpansion.block.device.TileHeatSink;
import cofh.thermalexpansion.gui.client.device.GuiFactorizer;
import cofh.thermalexpansion.gui.client.device.GuiFluidBuffer;
import cofh.thermalexpansion.gui.client.device.GuiHeatSink;
import cofh.thermalexpansion.gui.client.device.GuiItemBuffer;
import cofh.thermalexpansion.gui.client.device.GuiLexicon;
import cofh.thermalexpansion.gui.client.device.GuiMobCatcher;
import cofh.thermalexpansion.init.TEDevices;
import cofh.thermalexpansion.item.ItemMorb;
import cofh.thermalexpansion.render.DeviceModel;
import cofh.thermalexpansion.render.FrameDeviceModel;
import cofh.thermalexpansion.render.LegacyModels;
import cofh.lib.util.RegistryObject;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.object.builder.v1.client.model.FabricModelPredicateProviderRegistry;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.Block;

/**
 * Client setup of the Thermal Expansion 1.12 devices, Florbs and Morbs: screens, the code-built device and frame
 * models, thrown Florbs and Morbs drawn as their items (1.12 {@code RenderEntityFlorb}/{@code RenderEntityMorb}), and
 * Morbs tinted with their mob's spawn egg colours (1.12 {@code ItemMorb#colorMultiplier}).
 */
@Environment (EnvType.CLIENT)
public final class TEDevicesClient {

    private TEDevicesClient() {

    }

    public static void setup() {

        MenuScreens.register(TEDevices.HEAT_SINK_CONTAINER.get(), GuiHeatSink::new);
        MenuScreens.register(TEDevices.ITEM_BUFFER_CONTAINER.get(), GuiItemBuffer::new);
        MenuScreens.register(TEDevices.FLUID_BUFFER_CONTAINER.get(), GuiFluidBuffer::new);
        MenuScreens.register(TEDevices.LEXICON_CONTAINER.get(), GuiLexicon::new);
        MenuScreens.register(TEDevices.FACTORIZER_CONTAINER.get(), GuiFactorizer::new);
        MenuScreens.register(TEDevices.MOB_CATCHER_CONTAINER.get(), GuiMobCatcher::new);

        for (RegistryObject<Block> device : TEDevices.devices()) {
            String type = ((BlockDevice) device.get()).getType();
            LegacyModels.register(device.getId(), DeviceModel.sprites(type), DeviceModel.factory(type, TileHeatSink.TYPE.equals(type)));
        }
        LegacyModels.register(TEDevices.FRAME_DEVICE.getId(), FrameDeviceModel.sprites(), FrameDeviceModel::new);
        cofh.thermalexpansion.render.FlorbModel.register("florb", "florb_magmatic");

        EntityRendererRegistry.register(TEDevices.FLORB_ENTITY.get(), ThrownItemRenderer::new);
        EntityRendererRegistry.register(TEDevices.MORB_ENTITY.get(), ThrownItemRenderer::new);

        ColorProviderRegistry.ITEM.register((stack, tintIndex) -> {
            EntityType<?> type = ItemMorb.getEntityType(stack);
            SpawnEggItem egg = type == null ? null : SpawnEggItem.byId(type);
            if (egg != null && tintIndex > 0) {
                return egg.getColor(tintIndex - 1);
            }
            return 0xFFFFFF;
        }, TEDevices.MORB.get(), TEDevices.MORB_REUSABLE.get(), TEDevices.MORB_STASIS.get());
        ResourceLocation full = new ResourceLocation("thermalexpansion", "full");
        FabricModelPredicateProviderRegistry.register(TEDevices.MORB.get(), full, (stack, level, entity, seed) -> ItemMorb.hasEntity(stack) ? 1.0F : 0.0F);
        FabricModelPredicateProviderRegistry.register(TEDevices.MORB_REUSABLE.get(), full, (stack, level, entity, seed) -> ItemMorb.hasEntity(stack) ? 1.0F : 0.0F);
        FabricModelPredicateProviderRegistry.register(TEDevices.MORB_STASIS.get(), full, (stack, level, entity, seed) -> ItemMorb.hasEntity(stack) ? 1.0F : 0.0F);
    }

}
