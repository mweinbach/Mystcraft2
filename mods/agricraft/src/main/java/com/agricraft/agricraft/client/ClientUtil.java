package com.agricraft.agricraft.client;

import net.minecraft.client.searchtree.SearchRegistry;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import com.agricraft.agricraft.AgriCraft;
import com.agricraft.agricraft.client.gui.JournalScreen;
import com.agricraft.agricraft.compat.RecipeViewers;
import com.agricraft.agricraft.common.block.CropStickVariant;
import com.agricraft.agricraft.common.item.JournalItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ClientUtil {

	public static String getModelForSticks(CropStickVariant variant) {
		return switch (variant) {
			case WOODEN -> "agricraft:block/wooden_crop_sticks";
			case IRON -> "agricraft:block/iron_crop_sticks";
			case OBSIDIAN -> "agricraft:block/obsidian_crop_sticks";
		};
	}

	public static void spawnParticlesForPlant(String plantModelId, LevelAccessor level, BlockState state, BlockPos pos, VoxelShape voxelShape) {
		ResourceLocation location = ResourceLocation.tryParse(plantModelId);
		BakedModel model = location == null ? null : Minecraft.getInstance().getModelManager().bakedRegistry.get(location);
		spawnParticlesForShape(model, level, state, pos, voxelShape);
	}

	public static void spawnParticlesForSticks(CropStickVariant variant, LevelAccessor level, BlockState state, BlockPos pos, VoxelShape voxelShape) {
		String modelId = getModelForSticks(variant);
		BakedModel model = Minecraft.getInstance().getModelManager().bakedRegistry.get(new ResourceLocation(modelId));
		spawnParticlesForShape(model, level, state, pos, voxelShape);
	}

	public static void spawnParticlesForShape(BakedModel model, LevelAccessor level, BlockState state, BlockPos pos, VoxelShape voxelShape) {
		if (model == null) {
			return;
		}
		TextureAtlasSprite particleIcon = model.getParticleIcon();

		voxelShape.forAllBoxes((startX, startY, startZ, endX, endY, endZ) -> {
			double xBoxes = Math.min(1.0, endX - startX);
			double yBoxes = Math.min(1.0, endY - startY);
			double zBoxes = Math.min(1.0, endZ - startZ);
			int maxX = Math.max(2, Mth.ceil(xBoxes / 0.25));
			int maxY = Math.max(2, Mth.ceil(yBoxes / 0.25));
			int maxZ = Math.max(2, Mth.ceil(zBoxes / 0.25));
			for (int p = 0; p < maxX; ++p) {
				for (int q = 0; q < maxY; ++q) {
					for (int r = 0; r < maxZ; ++r) {
						double dx = (p + 0.5D) / maxX;
						double dy = (q + 0.5D) / maxY;
						double dz = (r + 0.5D) / maxZ;
						double ox = dx * xBoxes + startX;
						double oy = dy * yBoxes + startY;
						double oz = dz * zBoxes + startZ;
						TerrainParticle particle = new TerrainParticle((ClientLevel) level, pos.getX() + ox,
								pos.getY() + oy, pos.getZ() + oz, dx - 0.5, dy - 0.5, dz - 0.5, state, pos);
						particle.setSprite(particleIcon);
						Minecraft.getInstance().particleEngine.add(particle);
					}
				}
			}
		});
	}

	public static void openJournalScreen(Player player, InteractionHand hand) {
		Minecraft.getInstance().setScreen(new JournalScreen(JournalItem.getJournalData(player.getItemInHand(hand))));
	}

	/**
	 * Called on the client thread once a remote server's AgriCraft data registries were applied: rebuilds the
	 * creative search and refreshes the installed recipe viewers, which built their lists before the data arrived.
	 */
	public static void onRemoteDataApplied() {
		try {
			refreshCreativeSearch();
		} catch (RuntimeException e) {
			AgriCraft.LOGGER.warn("Could not rebuild the creative search after the server's AgriCraft data arrived", e);
		}
		RecipeViewers.reloadAfterRemoteData();
	}

	/**
	 * Rebuilds the creative search lists once a remote server's plants arrive. 1.19.2 builds them when tags arrive,
	 * which is before AgriCraft's data registries reach the client, so the seeds would otherwise be missing.
	 * <p>
	 * The name list reads every item's tooltip, so it runs other mods' tooltip code, and one item that throws would
	 * leave the old list without seeds. Items that fail are dropped from the rebuilt lists and logged.
	 */
	public static void refreshCreativeSearch() {
		NonNullList<ItemStack> stacks = NonNullList.create();
		for (Item item : Registry.ITEM) {
			try {
				item.fillItemCategory(CreativeModeTab.TAB_SEARCH, stacks);
			} catch (RuntimeException e) {
				AgriCraft.LOGGER.warn("Leaving {} out of the creative search: listing it failed", Registry.ITEM.getKey(item), e);
			}
		}
		try {
			Minecraft.getInstance().populateSearchTree(SearchRegistry.CREATIVE_NAMES, stacks);
		} catch (RuntimeException e) {
			stacks.removeIf(ClientUtil::tooltipFails);
			Minecraft.getInstance().populateSearchTree(SearchRegistry.CREATIVE_NAMES, stacks);
		}
		Minecraft.getInstance().populateSearchTree(SearchRegistry.CREATIVE_TAGS, stacks);
	}

	private static boolean tooltipFails(ItemStack stack) {
		try {
			stack.getTooltipLines(null, TooltipFlag.Default.NORMAL);
			return false;
		} catch (RuntimeException e) {
			AgriCraft.LOGGER.warn("Leaving {} out of the creative search: its tooltip failed", Registry.ITEM.getKey(stack.getItem()), e);
			return true;
		}
	}

}
