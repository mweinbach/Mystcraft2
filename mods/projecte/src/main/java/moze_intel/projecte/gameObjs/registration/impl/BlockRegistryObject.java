package moze_intel.projecte.gameObjs.registration.impl;

import moze_intel.projecte.gameObjs.registration.RegistryEntry;
import javax.annotation.ParametersAreNonnullByDefault;
import moze_intel.projecte.gameObjs.registration.DoubleWrappedRegistryObject;
import moze_intel.projecte.utils.text.IHasTranslationKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.NotNull;

@ParametersAreNonnullByDefault
public class BlockRegistryObject<BLOCK extends Block, ITEM extends Item> extends DoubleWrappedRegistryObject<BLOCK, ITEM> implements ItemLike, IHasTranslationKey {

	public BlockRegistryObject(RegistryEntry<BLOCK> blockRegistryObject, RegistryEntry<ITEM> itemRegistryObject) {
		super(blockRegistryObject, itemRegistryObject);
	}

	@NotNull
	public BLOCK getBlock() {
		return getPrimary();
	}

	@NotNull
	@Override
	public ITEM asItem() {
		return getSecondary();
	}

	@Override
	public String getTranslationKey() {
		return getBlock().getDescriptionId();
	}

	public static class WallOrFloorBlockRegistryObject<BLOCK extends Block, WALL_BLOCK extends Block, ITEM extends StandingAndWallBlockItem> extends BlockRegistryObject<BLOCK, ITEM> {

		@NotNull
		private final RegistryEntry<WALL_BLOCK> wallRO;

		public WallOrFloorBlockRegistryObject(RegistryEntry<BLOCK> blockRegistryObject, RegistryEntry<WALL_BLOCK> wallBlockRegistryObject,
				RegistryEntry<ITEM> itemRegistryObject) {
			super(blockRegistryObject, itemRegistryObject);
			this.wallRO = wallBlockRegistryObject;
		}

		@NotNull
		public WALL_BLOCK getWallBlock() {
			return wallRO.get();
		}
	}
}