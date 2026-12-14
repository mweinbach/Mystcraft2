package moze_intel.projecte.utils;

import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import moze_intel.projecte.PECore;
import moze_intel.projecte.api.mapper.EMCMapper;
import moze_intel.projecte.api.mapper.IEMCMapper;
import moze_intel.projecte.api.mapper.recipe.IRecipeTypeMapper;
import moze_intel.projecte.api.mapper.recipe.RecipeTypeMapper;
import moze_intel.projecte.api.nbt.INBTProcessor;
import moze_intel.projecte.api.nbt.NBTProcessor;
import moze_intel.projecte.api.nss.NormalizedSimpleStack;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import org.jetbrains.annotations.Nullable;

/**
 * Finds ProjectE's mappers and NBT processors. Upstream found them through the annotations Forge collects while scanning
 * mod files; on Fabric each one is declared in its mod's {@code fabric.mod.json} under the entrypoint
 * {@value #EMC_MAPPER_ENTRYPOINT}, {@value #RECIPE_TYPE_MAPPER_ENTRYPOINT} or {@value #NBT_PROCESSOR_ENTRYPOINT}, and
 * still carries its annotation for the priority, the required mods and the {@code Instance} field.
 */
public class AnnotationHelper {

	public static final String EMC_MAPPER_ENTRYPOINT = "projecte:emc_mapper";
	public static final String RECIPE_TYPE_MAPPER_ENTRYPOINT = "projecte:recipe_type_mapper";
	public static final String NBT_PROCESSOR_ENTRYPOINT = "projecte:nbt_processor";

	public static List<INBTProcessor> getNBTProcessors() {
		return load(NBT_PROCESSOR_ENTRYPOINT, NBTProcessor.class, NBTProcessor::requiredMods, NBTProcessor::priority, AnnotationHelper::getNBTProcessor,
				(processor, priority) -> PECore.LOGGER.info("Found and loaded NBT Processor: {}, with priority {}", processor.getName(), priority));
	}

	public static List<IRecipeTypeMapper> getRecipeTypeMappers() {
		return load(RECIPE_TYPE_MAPPER_ENTRYPOINT, RecipeTypeMapper.class, RecipeTypeMapper::requiredMods, RecipeTypeMapper::priority,
				AnnotationHelper::getRecipeTypeMapper,
				(mapper, priority) -> PECore.LOGGER.info("Found and loaded RecipeType Mapper: {}, with priority {}", mapper.getName(), priority));
	}

	//Note: We don't bother caching this value because EMCMappingHandler#loadMappers caches our processed result
	public static List<IEMCMapper<NormalizedSimpleStack, Long>> getEMCMappers() {
		return load(EMC_MAPPER_ENTRYPOINT, EMCMapper.class, EMCMapper::requiredMods, EMCMapper::priority, className -> {
			IEMCMapper<?, ?> mapper = getEMCMapper(className);
			if (mapper == null) {
				return null;
			}
			try {
				return (IEMCMapper<NormalizedSimpleStack, Long>) mapper;
			} catch (ClassCastException e) {
				PECore.LOGGER.error("{}: Is not a mapper for {}, to {}", mapper.getClass(), NormalizedSimpleStack.class, Long.class, e);
				return null;
			}
		}, (mapper, priority) -> PECore.LOGGER.info("Found and loaded EMC mapper: {}, with priority {}", mapper.getName(), priority));
	}

	private static <T, A extends Annotation> List<T> load(String entrypoint, Class<A> annotationType, Function<A, String[]> requiredMods,
			ToIntFunction<A> priority, Function<String, T> create, BiConsumer<T, Integer> loaded) {
		List<T> instances = new ArrayList<>();
		Map<T, Integer> priorities = new HashMap<>();
		for (EntrypointContainer<Object> container : FabricLoader.getInstance().getEntrypointContainers(entrypoint, Object.class)) {
			String className = container.getDefinition();
			A annotation = getAnnotation(className, annotationType);
			if (annotation == null) {
				PECore.LOGGER.error("{} is declared as a {} entrypoint but is not annotated with @{}", className, entrypoint, annotationType.getSimpleName());
				continue;
			}
			if (checkRequiredMods(className, requiredMods.apply(annotation))) {
				//If all the mods were loaded then attempt to get the instance
				T instance = create.apply(className);
				if (instance != null) {
					int instancePriority = priority.applyAsInt(annotation);
					instances.add(instance);
					priorities.put(instance, instancePriority);
					loaded.accept(instance, instancePriority);
				}
			}
		}
		instances.sort(Collections.reverseOrder(Comparator.comparing(priorities::get)));
		return instances;
	}

	@Nullable
	private static <A extends Annotation> A getAnnotation(String className, Class<A> annotationType) {
		try {
			//Don't initialize the class: one whose required mods are missing must not run its static initializer
			return Class.forName(className, false, AnnotationHelper.class.getClassLoader()).getAnnotation(annotationType);
		} catch (ClassNotFoundException | LinkageError e) {
			PECore.LOGGER.error("Failed to load: {}", className, e);
			return null;
		}
	}

	@Nullable
	private static IEMCMapper<?, ?> getEMCMapper(String className) {
		return createOrGetInstance(className, IEMCMapper.class, EMCMapper.Instance.class, IEMCMapper::getName);
	}

	@Nullable
	private static IRecipeTypeMapper getRecipeTypeMapper(String className) {
		return createOrGetInstance(className, IRecipeTypeMapper.class, RecipeTypeMapper.Instance.class, IRecipeTypeMapper::getName);
	}

	@Nullable
	private static INBTProcessor getNBTProcessor(String className) {
		return createOrGetInstance(className, INBTProcessor.class, NBTProcessor.Instance.class, INBTProcessor::getName);
	}

	@Nullable
	private static <T> T createOrGetInstance(String className, Class<T> baseClass, Class<? extends Annotation> instanceAnnotation, Function<T, String> nameFunction) {
		//Try to create an instance of the class
		try {
			Class<? extends T> subClass = Class.forName(className).asSubclass(baseClass);
			//First try looking at the fields of the class to see if one of them is specified as the instance
			Field[] fields = subClass.getDeclaredFields();
			for (Field field : fields) {
				if (field.isAnnotationPresent(instanceAnnotation)) {
					if (Modifier.isStatic(field.getModifiers())) {
						try {
							Object fieldValue = field.get(null);
							if (baseClass.isInstance(fieldValue)) {
								T instance = (T) fieldValue;
								PECore.debugLog("Found specified {} instance for: {}. Using it rather than creating a new instance.", baseClass.getSimpleName(),
										nameFunction.apply(instance));
								return instance;
							} else {
								PECore.LOGGER.error("{} annotation found on non {} field: {}", instanceAnnotation.getSimpleName(), baseClass.getSimpleName(), field);
								return null;
							}
						} catch (IllegalAccessException e) {
							PECore.LOGGER.error("{} annotation found on inaccessible field: {}", instanceAnnotation.getSimpleName(), field);
							return null;
						}
					} else {
						PECore.LOGGER.error("{} annotation found on non static field: {}", instanceAnnotation.getSimpleName(), field);
						return null;
					}
				}
			}
			//If we don't have any fields that have the Instance annotation, then try to create a new instance of the class
			return subClass.getDeclaredConstructor().newInstance();
		} catch (ClassNotFoundException | InstantiationException | IllegalAccessException | LinkageError | InvocationTargetException | NoSuchMethodException e) {
			PECore.LOGGER.error("Failed to load: {}", className, e);
		}
		return null;
	}

	private static boolean checkRequiredMods(String className, String[] requiredMods) {
		//Check if all the mods the mapper wants to be loaded are loaded; an empty string means no dependency
		if (Arrays.stream(requiredMods).anyMatch(modid -> !modid.isEmpty() && !FabricLoader.getInstance().isModLoaded(modid))) {
			PECore.debugLog("Skipped checking class {}, as its required mods ({}) are not loaded.", className, Arrays.toString(requiredMods));
			return false;
		}
		return true;
	}
}
