package mekanism.additions.client;

import java.util.Map;
import mekanism.additions.client.model.AdditionsModelCache;
import mekanism.additions.client.model.ModelBabyCreeper;
import mekanism.additions.client.render.entity.RenderBabyCreeper;
import mekanism.additions.client.render.entity.RenderBabyEnderman;
import mekanism.additions.client.render.entity.RenderBalloon;
import mekanism.additions.client.render.entity.RenderObsidianTNTPrimed;
import mekanism.additions.common.MekanismAdditions;
import mekanism.additions.common.item.ItemBalloon;
import mekanism.additions.common.item.ItemWalkieTalkie;
import mekanism.additions.common.registries.AdditionsBlocks;
import mekanism.additions.common.registries.AdditionsEntityTypes;
import mekanism.additions.common.registries.AdditionsItems;
import mekanism.api.text.EnumColor;
import mekanism.client.ClientRegistrationUtil;
import mekanism.client.render.MekanismRenderer;
import mekanism.common.registration.impl.BlockRegistryObject;
import mekanism.common.registration.impl.ItemRegistryObject;
import net.minecraft.client.color.item.ItemColor;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.renderer.entity.SkeletonRenderer;
import net.minecraft.client.renderer.entity.StrayRenderer;
import net.minecraft.client.renderer.entity.WitherSkeletonRenderer;
import ports.mekanism.fabric.client.MekanismClientEvents;
import ports.mekanism.fabric.client.model.ModelEvent.BakingCompleted;
import ports.mekanism.fabric.client.model.ModelEvent.RegisterAdditional;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class AdditionsClientRegistration {

    private AdditionsClientRegistration() {
    }

    /**
     * Client setup, called from the module's {@link mekanism.common.base.IModLifecycle#clientSetup()}.
     */
    public static void init() {
        ClientRegistrationUtil.setPropertyOverride(AdditionsItems.WALKIE_TALKIE, MekanismAdditions.rl("channel"), (stack, world, entity, seed) -> {
            ItemWalkieTalkie item = (ItemWalkieTalkie) stack.getItem();
            return item.getOn(stack) ? item.getChannel(stack) : 0;
        });
    }

    /**
     * Port note: upstream received these registrations as Forge mod bus events. On Fabric the module's client entrypoint
     * calls this once, and each registration goes straight to the Fabric API registry.
     */
    public static void registerClientHooks() {
        AdditionsKeyHandler.registerKeybindings();
        registerRenderers();
        registerLayer();
        registerBlockColorHandlers();
        registerItemColorHandlers();
        MekanismClientEvents.REGISTER_ADDITIONAL_MODELS.register(AdditionsClientRegistration::registerAdditionalModels);
        MekanismClientEvents.MODELS_BAKED.register(AdditionsClientRegistration::onModelBake);
    }

    private static void registerRenderers() {
        EntityRendererRegistry.register(AdditionsEntityTypes.OBSIDIAN_TNT.get(), RenderObsidianTNTPrimed::new);
        EntityRendererRegistry.register(AdditionsEntityTypes.BALLOON.get(), RenderBalloon::new);
        EntityRendererRegistry.register(AdditionsEntityTypes.BABY_CREEPER.get(), RenderBabyCreeper::new);
        EntityRendererRegistry.register(AdditionsEntityTypes.BABY_ENDERMAN.get(), RenderBabyEnderman::new);
        EntityRendererRegistry.register(AdditionsEntityTypes.BABY_SKELETON.get(), SkeletonRenderer::new);
        EntityRendererRegistry.register(AdditionsEntityTypes.BABY_STRAY.get(), StrayRenderer::new);
        EntityRendererRegistry.register(AdditionsEntityTypes.BABY_WITHER_SKELETON.get(), WitherSkeletonRenderer::new);
    }

    private static void registerLayer() {
        EntityModelLayerRegistry.registerModelLayer(ModelBabyCreeper.CREEPER_LAYER, () -> ModelBabyCreeper.createBodyLayer(CubeDeformation.NONE));
        //Note: Use 1 instead of 2 for size
        EntityModelLayerRegistry.registerModelLayer(ModelBabyCreeper.ARMOR_LAYER, () -> ModelBabyCreeper.createBodyLayer(new CubeDeformation(1)));
    }

    private static void registerAdditionalModels(RegisterAdditional event) {
        AdditionsModelCache.INSTANCE.setup(event);
    }

    private static void onModelBake(BakingCompleted event) {
        AdditionsModelCache.INSTANCE.onBake(event);
    }

    private static void registerBlockColorHandlers() {
        //Port note: registers the block and the item color for these blocks
        registerIColoredBlocks();
    }

    private static void registerItemColorHandlers() {
        ItemColor balloonColorHandler = (stack, tintIndex) -> stack.getItem() instanceof ItemBalloon balloon ? MekanismRenderer.getColorARGB(balloon.getColor(), 1) : -1;
        for (ItemRegistryObject<ItemBalloon> balloon : AdditionsItems.BALLOONS.values()) {
            ClientRegistrationUtil.registerItemColorHandler(balloonColorHandler, balloon);
        }
    }

    private static void registerIColoredBlocks() {
        registerBlockColorHandles(AdditionsBlocks.GLOW_PANELS, AdditionsBlocks.PLASTIC_BLOCKS,
              AdditionsBlocks.SLICK_PLASTIC_BLOCKS, AdditionsBlocks.PLASTIC_GLOW_BLOCKS, AdditionsBlocks.REINFORCED_PLASTIC_BLOCKS, AdditionsBlocks.PLASTIC_ROADS,
              AdditionsBlocks.TRANSPARENT_PLASTIC_BLOCKS, AdditionsBlocks.PLASTIC_STAIRS, AdditionsBlocks.PLASTIC_SLABS, AdditionsBlocks.PLASTIC_FENCES,
              AdditionsBlocks.PLASTIC_FENCE_GATES, AdditionsBlocks.PLASTIC_GLOW_STAIRS, AdditionsBlocks.PLASTIC_GLOW_SLABS, AdditionsBlocks.TRANSPARENT_PLASTIC_STAIRS,
              AdditionsBlocks.TRANSPARENT_PLASTIC_SLABS);
    }

    @SafeVarargs
    private static void registerBlockColorHandles(Map<EnumColor, ? extends BlockRegistryObject<?, ?>>... blocks) {
        for (Map<EnumColor, ? extends BlockRegistryObject<?, ?>> blockMap : blocks) {
            for (BlockRegistryObject<?, ?> block : blockMap.values()) {
                ClientRegistrationUtil.registerIColoredBlockHandler(block);
            }
        }
    }
}
