package cofh.thermaldynamics.duct.attachments.cover;

import cofh.thermaldynamics.ThermalDynamics;
import cofh.thermaldynamics.init.TDItems;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Cover items and validity (1.12's {@code CoverHelper}). A cover item stores the covering block's id under
 * {@code "Block"}; 1.12 also stored {@code "Meta"}, which 1.19's flattened blocks no longer need. 1.12's
 * {@code cover_blacklist.json} config is the block tag {@code thermaldynamics:cover_blacklist}.
 */
public class CoverHelper {

    public static final TagKey<Block> BLACKLIST = TagKey.create(Registry.BLOCK_REGISTRY, new ResourceLocation(ThermalDynamics.MOD_ID, "cover_blacklist"));
    public static final String NBT_BLOCK = "Block";

    private static List<ItemStack> coverList;

    private CoverHelper() {

    }

    /** As 1.12: any block with an item form and no block entity, unless blacklisted. */
    public static boolean isValid(@Nullable Block block) {

        if (block == null || block == Blocks.AIR || block instanceof EntityBlock || block.asItem() == net.minecraft.world.item.Items.AIR) {
            return false;
        }
        BlockState state = block.defaultBlockState();
        return state.getRenderShape() == RenderShape.MODEL && !state.is(BLACKLIST);
    }

    public static boolean isValid(ItemStack stack) {

        return stack.getItem() instanceof BlockItem blockItem && isValid(blockItem.getBlock());
    }

    public static ItemStack getCoverStack(@Nullable BlockState state) {

        return state == null ? ItemStack.EMPTY : getCoverStack(state.getBlock());
    }

    /** The cover of the block {@code stack} places, or empty. */
    public static ItemStack getCoverStack(ItemStack stack) {

        return stack.getItem() instanceof BlockItem blockItem ? getCoverStack(blockItem.getBlock()) : ItemStack.EMPTY;
    }

    public static ItemStack getCoverStack(Block block) {

        if (TDItems.itemCover == null || block == Blocks.AIR) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = new ItemStack(TDItems.itemCover);
        stack.getOrCreateTag().putString(NBT_BLOCK, Registry.BLOCK.getKey(block).toString());
        return stack;
    }

    /** The covering block of a cover item, or null if missing or no longer valid. */
    @Nullable
    public static BlockState getCoverState(ItemStack cover) {

        CompoundTag tag = cover.getTag();
        if (tag == null || !tag.contains(NBT_BLOCK, 8)) {
            return null;
        }
        ResourceLocation id = ResourceLocation.tryParse(tag.getString(NBT_BLOCK));
        Block block = id == null ? null : Registry.BLOCK.getOptional(id).orElse(null);
        return isValid(block) ? block.defaultBlockState() : null;
    }

    /** The block item a cover is made of (1.12's {@code getCoverItemStack}), or empty. */
    public static ItemStack getCoverItemStack(ItemStack cover) {

        BlockState state = getCoverState(cover);
        return state == null ? ItemStack.EMPTY : new ItemStack(state.getBlock());
    }

    /** Every valid cover in item registry order, for the covers creative tab. */
    public static List<ItemStack> getCoverList() {

        if (coverList == null) {
            List<ItemStack> list = new ArrayList<>();
            for (Item item : Registry.ITEM) {
                if (item instanceof BlockItem blockItem && isValid(blockItem.getBlock())) {
                    list.add(getCoverStack(blockItem.getBlock()));
                }
            }
            coverList = list;
        }
        return coverList;
    }

}
