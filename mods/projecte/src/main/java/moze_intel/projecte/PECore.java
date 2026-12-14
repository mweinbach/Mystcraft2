package moze_intel.projecte;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import moze_intel.projecte.api.ProjectEAPI;
import moze_intel.projecte.api.capabilities.IAlchBagProvider;
import moze_intel.projecte.api.capabilities.IKnowledgeProvider;
import moze_intel.projecte.api.capabilities.block_entity.IEmcStorage;
import moze_intel.projecte.api.capabilities.item.IAlchBagItem;
import moze_intel.projecte.api.capabilities.item.IAlchChestItem;
import moze_intel.projecte.api.capabilities.item.IExtraFunction;
import moze_intel.projecte.api.capabilities.item.IItemCharge;
import moze_intel.projecte.api.capabilities.item.IItemEmcHolder;
import moze_intel.projecte.api.capabilities.item.IModeChanger;
import moze_intel.projecte.api.capabilities.item.IPedestalItem;
import moze_intel.projecte.api.capabilities.item.IProjectileShooter;
import moze_intel.projecte.api.imc.ProjectEIMC;
import moze_intel.projecte.api.nss.AbstractNSSTag;
import moze_intel.projecte.config.CustomEMCParser;
import moze_intel.projecte.config.ProjectEConfig;
import moze_intel.projecte.emc.EMCMappingHandler;
import moze_intel.projecte.emc.json.NSSSerializer;
import moze_intel.projecte.emc.mappers.recipe.CraftingMapper;
import moze_intel.projecte.emc.nbt.NBTManager;
import moze_intel.projecte.events.PEEvents;
import moze_intel.projecte.events.PlayerEvents;
import moze_intel.projecte.events.TickEvents;
import moze_intel.projecte.gameObjs.PETags;
import moze_intel.projecte.gameObjs.customRecipes.FullKleinStarsCondition;
import moze_intel.projecte.gameObjs.customRecipes.TomeEnabledCondition;
import moze_intel.projecte.gameObjs.items.ItemPE;
import moze_intel.projecte.gameObjs.items.rings.Arcana;
import moze_intel.projecte.gameObjs.registries.PEArgumentTypes;
import moze_intel.projecte.gameObjs.registries.PEBlockEntityTypes;
import moze_intel.projecte.gameObjs.registries.PEBlocks;
import moze_intel.projecte.gameObjs.registries.PEContainerTypes;
import moze_intel.projecte.gameObjs.registries.PEEntityTypes;
import moze_intel.projecte.gameObjs.registries.PEItems;
import moze_intel.projecte.gameObjs.registries.PERecipeSerializers;
import moze_intel.projecte.gameObjs.registries.PESoundEvents;
import moze_intel.projecte.handlers.CommonInternalAbilities;
import moze_intel.projecte.handlers.InternalAbilities;
import moze_intel.projecte.handlers.InternalTimers;
import moze_intel.projecte.impl.IMCHandler;
import moze_intel.projecte.impl.TransmutationOffline;
import moze_intel.projecte.integration.IntegrationHelper;
import moze_intel.projecte.network.PacketHandler;
import moze_intel.projecte.network.ThreadCheckUUID;
import moze_intel.projecte.network.commands.ClearKnowledgeCMD;
import moze_intel.projecte.network.commands.DumpMissingEmc;
import moze_intel.projecte.network.commands.EMCCMD;
import moze_intel.projecte.network.commands.KnowledgeCMD;
import moze_intel.projecte.network.commands.RemoveEmcCMD;
import moze_intel.projecte.network.commands.ResetEmcCMD;
import moze_intel.projecte.network.commands.SetEmcCMD;
import moze_intel.projecte.network.commands.ShowBagCMD;
import moze_intel.projecte.utils.WorldHelper;
import moze_intel.projecte.utils.WorldTransmutations;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockSource;
import net.minecraft.core.Direction;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.core.dispenser.OptionalDispenseItemBehavior;
import net.minecraft.core.dispenser.ShearsDispenseItemBehavior;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

public class PECore {

	public static final String MODID = ProjectEAPI.PROJECTE_MODID;
	public static final String MODNAME = "ProjectE";
	public static final GameProfile FAKEPLAYER_GAMEPROFILE = new GameProfile(UUID.fromString("590e39c7-9fb6-471b-a4c2-c0e539b2423d"), "[" + MODNAME + "]");
	public static final Logger LOGGER = LogUtils.getLogger();

	public static final List<String> uuids = new ArrayList<>();

	public static void debugLog(String msg, Object... args) {
		if (FabricLoader.getInstance().isDevelopmentEnvironment() || ProjectEConfig.common.debugLogging.get()) {
			LOGGER.info(msg, args);
		} else {
			LOGGER.debug(msg, args);
		}
	}

	public static ResourceLocation rl(String path) {
		return new ResourceLocation(MODID, path);
	}

	@Nullable
	private static EmcUpdateData emcUpdateResourceManager;

	/**
	 * Registers ProjectE's content and listeners. Called once from the Fabric entrypoint, followed by {@link #registerCapabilities},
	 * config loading, {@link #commonSetup} and {@link #processIMC}.
	 */
	public static void init() {
		//Register our content: blocks before the items that place them, and before the block entity types that use them
		PESoundEvents.SOUND_EVENTS.register();
		PEBlocks.BLOCKS.register();
		PEItems.ITEMS.register();
		PEEntityTypes.ENTITY_TYPES.register();
		PEBlockEntityTypes.BLOCK_ENTITY_TYPES.register();
		PEContainerTypes.CONTAINER_TYPES.register();
		PERecipeSerializers.RECIPE_SERIALIZERS.register();
		PEArgumentTypes.ARGUMENT_TYPES.register();
		//Add our recipe condition serializers
		CraftingHelper.register(TomeEnabledCondition.SERIALIZER);
		CraftingHelper.register(FullKleinStarsCondition.SERIALIZER);
		PlayerEvents.register();
		TickEvents.register();
		PEEvents.ADD_RELOAD_LISTENERS.register(PECore::addReloadListeners);
		CommonLifecycleEvents.TAGS_LOADED.register((registries, client) -> tagsUpdated());
		CommandRegistrationCallback.EVENT.register((dispatcher, context, environment) -> registerCommands(dispatcher, context));
		ServerLifecycleEvents.SERVER_STARTING.register(server -> serverStarting());
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> serverQuit());

		//Register our config files
		ProjectEConfig.register();
	}

	public static void registerCapabilities(RegisterCapabilitiesEvent event) {
		event.register(IAlchBagProvider.class);
		event.register(IKnowledgeProvider.class);
		event.register(InternalTimers.class);
		event.register(InternalAbilities.class);
		event.register(CommonInternalAbilities.class);
		event.register(IAlchBagItem.class);
		event.register(IAlchChestItem.class);
		event.register(IExtraFunction.class);
		event.register(IItemCharge.class);
		event.register(IItemEmcHolder.class);
		event.register(IModeChanger.class);
		event.register(IPedestalItem.class);
		event.register(IProjectileShooter.class);
		event.register(IEmcStorage.class);
	}

	public static void commonSetup() {
		EMCMappingHandler.loadMappers();
		CraftingMapper.loadMappers();
		NBTManager.loadProcessors();

		//Ensure our tags are all initialized
		PETags.init();
		PacketHandler.register();
		//Dispenser Behavior
		registerDispenseBehavior(new ShearsDispenseItemBehavior(), PEItems.DARK_MATTER_SHEARS, PEItems.RED_MATTER_SHEARS, PEItems.RED_MATTER_KATAR);
		DispenserBlock.registerBehavior(PEBlocks.NOVA_CATALYST, PEBlocks.NOVA_CATALYST.getBlock().createDispenseItemBehavior());
		DispenserBlock.registerBehavior(PEBlocks.NOVA_CATACLYSM, PEBlocks.NOVA_CATACLYSM.getBlock().createDispenseItemBehavior());
		registerDispenseBehavior(new OptionalDispenseItemBehavior() {
			@NotNull
			@Override
			protected ItemStack execute(@NotNull BlockSource source, @NotNull ItemStack stack) {
				//Based off the flint and steel dispense behavior
				if (stack.getItem() instanceof Arcana item) {
					if (item.getMode(stack) != 1) {
						//Only allow using the arcana ring to ignite things when on ignition mode
						setSuccess(false);
						return super.execute(source, stack);
					}
				}
				Level level = source.getLevel();
				setSuccess(true);
				Direction direction = source.getBlockState().getValue(DispenserBlock.FACING);
				BlockPos pos = source.getPos().relative(direction);
				BlockState state = level.getBlockState(pos);
				if (BaseFireBlock.canBePlacedAt(level, pos, direction)) {
					level.setBlockAndUpdate(pos, BaseFireBlock.getState(level, pos));
				} else if (CampfireBlock.canLight(state)) {
					level.setBlockAndUpdate(pos, state.setValue(BlockStateProperties.LIT, true));
				} else if (state.isFlammable(level, pos, direction.getOpposite())) {
					state.onCaughtFire(level, pos, direction.getOpposite(), null);
					if (state.getBlock() instanceof TntBlock) {
						level.removeBlock(pos, false);
					}
				} else {
					setSuccess(false);
				}
				return stack;
			}
		}, PEItems.IGNITION_RING, PEItems.ARCANA_RING);
		DispenserBlock.registerBehavior(PEItems.EVERTIDE_AMULET, new DefaultDispenseItemBehavior() {
			@NotNull
			@Override
			public ItemStack execute(@NotNull BlockSource source, @NotNull ItemStack stack) {
				//Based off of vanilla's bucket dispense behaviors
				// Note: We only do evertide, not volcanite, as placing lava requires EMC
				Level level = source.getLevel();
				Direction direction = source.getBlockState().getValue(DispenserBlock.FACING);
				BlockPos pos = source.getPos().relative(direction);
				BlockEntity blockEntity = WorldHelper.getBlockEntity(level, pos);
				Direction sideHit = direction.getOpposite();
				if (blockEntity != null) {
					Optional<IFluidHandler> capability = blockEntity.getCapability(ForgeCapabilities.FLUID_HANDLER, sideHit).resolve();
					if (capability.isPresent()) {
						capability.get().fill(new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME), IFluidHandler.FluidAction.EXECUTE);
						return stack;
					}
				}
				BlockState state = level.getBlockState(pos);
				if (state.getBlock() == Blocks.CAULDRON) {
					level.setBlockAndUpdate(pos, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 1));
					return stack;
				} else if (state.getBlock() == Blocks.WATER_CAULDRON) {
					if (!((LayeredCauldronBlock) state.getBlock()).isFull(state)) {
						level.setBlockAndUpdate(pos, state.setValue(LayeredCauldronBlock.LEVEL, state.getValue(LayeredCauldronBlock.LEVEL) + 1));
						return stack;
					}
				} else {
					WorldHelper.placeFluid(null, level, pos, Fluids.WATER, !ProjectEConfig.server.items.opEvertide.get());
					level.playSound(null, pos.getX(), pos.getY(), pos.getZ(), PESoundEvents.WATER_MAGIC.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
					return stack;
				}
				return super.execute(source, stack);
			}
		});
		CauldronInteraction.EMPTY.put(PEItems.EVERTIDE_AMULET.get(), (state, level, pos, player, hand, stack) -> {
			//Raise the fill level
			if (!level.isClientSide) {
				level.setBlockAndUpdate(pos, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 1));
			}
			return InteractionResult.sidedSuccess(level.isClientSide);
		});
		CauldronInteraction.WATER.put(PEItems.EVERTIDE_AMULET.get(), (state, level, pos, player, hand, stack) -> {
			if (((LayeredCauldronBlock) state.getBlock()).isFull(state)) {
				return InteractionResult.PASS;
			} else if (!level.isClientSide) {
				//Raise the fill level
				level.setBlockAndUpdate(pos, state.setValue(LayeredCauldronBlock.LEVEL, state.getValue(LayeredCauldronBlock.LEVEL) + 1));
			}
			return InteractionResult.sidedSuccess(level.isClientSide);
		});
		CauldronInteraction.EMPTY.put(PEItems.VOLCANITE_AMULET.get(), (state, level, pos, player, hand, stack) -> {
			if (!level.isClientSide && ItemPE.consumeFuel(player, stack, 32, true)) {
				level.setBlockAndUpdate(pos, Blocks.LAVA_CAULDRON.defaultBlockState());
			}
			return InteractionResult.sidedSuccess(level.isClientSide);
		});
	}

	private static void registerDispenseBehavior(DispenseItemBehavior behavior, ItemLike... items) {
		for (ItemLike item : items) {
			DispenserBlock.registerBehavior(item, behavior);
		}
	}

	/**
	 * Sends ProjectE's own messages and every other mod's {@code projecte:imc} entrypoint's, then processes them.
	 */
	public static void processIMC() {
		WorldTransmutations.init();
		NSSSerializer.init();
		IntegrationHelper.sendIMCMessages();
		for (EntrypointContainer<ProjectEIMC.Sender> sender : FabricLoader.getInstance().getEntrypointContainers(ProjectEIMC.ENTRYPOINT, ProjectEIMC.Sender.class)) {
			try {
				sender.getEntrypoint().sendIMC();
			} catch (Throwable t) {
				LOGGER.error("Mod: '{}' failed to send IMC messages to ProjectE", sender.getProvider().getMetadata().getId(), t);
			}
		}
		IMCHandler.handleMessages(ProjectEIMC.drain());
	}

	private static void tagsUpdated() {
		if (emcUpdateResourceManager != null) {
			long start = System.currentTimeMillis();
			//Clear the cached created tags
			AbstractNSSTag.clearCreatedTags();
			CustomEMCParser.init();
			try {
				EMCMappingHandler.map(emcUpdateResourceManager.serverResources(), emcUpdateResourceManager.resourceManager());
				PECore.LOGGER.info("Registered {} EMC values. (took {} ms)", EMCMappingHandler.getEmcMapSize(), System.currentTimeMillis() - start);
				PacketHandler.sendFragmentedEmcPacketToAll();
			} catch (Throwable t) {
				PECore.LOGGER.error("Error calculating EMC values", t);
			}
			emcUpdateResourceManager = null;
		}
	}

	private static void addReloadListeners(ReloadableServerResources serverResources, Consumer<PreparableReloadListener> add) {
		add.accept((ResourceManagerReloadListener) manager -> emcUpdateResourceManager = new EmcUpdateData(serverResources, manager));
	}

	private static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext context) {
		dispatcher.register(Commands.literal("projecte")
				.requires(PEPermissions.COMMAND)
				.then(ClearKnowledgeCMD.register(context))
				.then(DumpMissingEmc.register(context))
				.then(RemoveEmcCMD.register(context))
				.then(ResetEmcCMD.register(context))
				.then(SetEmcCMD.register(context))
				.then(ShowBagCMD.register(context))
				.then(EMCCMD.register(context))
				.then(KnowledgeCMD.register(context))
		);
	}

	private static void serverStarting() {
		if (!ThreadCheckUUID.hasRunServer()) {
			new ThreadCheckUUID(true).start();
		}
	}

	private static void serverQuit() {
		//Ensure we save any changes to the custom emc file
		CustomEMCParser.flush();
		TransmutationOffline.cleanAll();
		EMCMappingHandler.clearEmcMap();
	}

	private record EmcUpdateData(ReloadableServerResources serverResources, ResourceManager resourceManager) {
	}
}