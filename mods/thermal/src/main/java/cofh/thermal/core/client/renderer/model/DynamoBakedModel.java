package cofh.thermal.core.client.renderer.model;

import cofh.core.client.renderer.model.ModelUtils;
import cofh.lib.client.model.IDynamicBakedModel;
import cofh.lib.client.model.ModelData;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

// TODO: Adjust this when Dynamos have more model needs
public class DynamoBakedModel extends UnderlayBakedModel implements IDynamicBakedModel {

    private static final Int2ObjectMap<BakedQuad[]> COIL_QUAD_CACHE = new Int2ObjectOpenHashMap<>();

    private static final Int2ObjectMap<BakedQuad[]> ITEM_QUAD_CACHE = new Int2ObjectOpenHashMap<>();
    private static final Map<List<Object>, BakedModel> MODEL_CACHE = new Object2ObjectOpenHashMap<>();

    public static void clearCache() {

        COIL_QUAD_CACHE.clear();

        ITEM_QUAD_CACHE.clear();
        MODEL_CACHE.clear();
    }

    public DynamoBakedModel(BakedModel originalModel) {

        super(originalModel);
    }

    @Override
    protected boolean stretchTierOverlay() {

        return true;
    }

    /** Port: the base's top face is not culled, so its level overlay is added with the unculled quads. */
    @Override
    @Nonnull
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, @Nonnull RandomSource rand, @Nonnull ModelData extraData, @Nullable RenderType renderType) {

        List<BakedQuad> quads = super.getQuads(state, side, rand, extraData, renderType);
        Integer tier = extraData.get(ModelUtils.TIER);
        if (side == null && tier != null && tier > 0) {
            List<BakedQuad> ret = new LinkedList<>(quads);
            for (BakedQuad quad : quads) {
                if (TierOverlays.isFullFace(quad)) {
                    ret.add(TierOverlays.quad(quad, tier, true));
                }
            }
            return ret;
        }
        return quads;
    }

    @Override
    public ItemOverrides getOverrides() {

        return overrideList;
    }

    /** Port: dynamo items show their level overlay too. */
    private final ItemOverrides overrideList = new ItemOverrides() {

        @Nullable
        @Override
        public BakedModel resolve(BakedModel model, ItemStack stack, @Nullable ClientLevel worldIn, @Nullable LivingEntity entityIn, int seed) {

            int tier = TierOverlays.index(stack);
            if (tier <= 0) {
                return model;
            }
            return MODEL_CACHE.computeIfAbsent(List.of(model, tier), k -> {
                ModelUtils.WrappedBakedModelBuilder builder = new ModelUtils.WrappedBakedModelBuilder(model);
                for (Direction dir : Direction.values()) {
                    List<BakedQuad> faceQuads = new ArrayList<>(builder.getQuads(dir));
                    for (BakedQuad quad : faceQuads) {
                        builder.addFaceQuad(dir, TierOverlays.quad(quad, tier, true));
                    }
                }
                for (BakedQuad quad : new ArrayList<>(builder.getQuads(null))) {
                    if (TierOverlays.isFullFace(quad)) {
                        builder.addGeneralQuad(TierOverlays.quad(quad, tier, true));
                    }
                }
                return builder.build();
            });
        }
    };

    // TODO: More coil types; block and item quad creation.
}
