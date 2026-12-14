package moze_intel.projecte.utils;

import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;

/**
 * Looks up a tag's current contents in its vanilla registry. Upstream (after Mekanism) cached Forge's {@code ITag}; the
 * vanilla registry keeps one {@link HolderSet.Named} per tag and rebinds it when tags reload, so nothing is cached here.
 */
public record LazyTagLookup<TYPE>(Registry<TYPE> registry, TagKey<TYPE> key) {

	public static <TYPE> LazyTagLookup<TYPE> create(Registry<TYPE> registry, TagKey<TYPE> key) {
		return new LazyTagLookup<>(registry, key);
	}

	/**
	 * @return The tag's elements, empty if the tag does not exist.
	 */
	public List<TYPE> tag() {
		return elements(registry, key);
	}

	public boolean contains(TYPE element) {
		return registry.getResourceKey(element).flatMap(registry::getHolder).filter(holder -> holder.is(key)).isPresent();
	}

	public boolean isEmpty() {
		return registry.getTag(key).map(set -> set.size() == 0).orElse(true);
	}

	/**
	 * @return The elements of the given tag, empty if the tag does not exist.
	 */
	public static <TYPE> List<TYPE> elements(Registry<TYPE> registry, TagKey<TYPE> key) {
		return registry.getTag(key).map(set -> set.stream().map(Holder::value).toList()).orElse(List.of());
	}

	/**
	 * @return A random element of the given tag, empty if the tag is empty or does not exist.
	 */
	public static <TYPE> Optional<TYPE> randomElement(Registry<TYPE> registry, TagKey<TYPE> key, RandomSource random) {
		return registry.getTag(key).flatMap(set -> set.getRandomElement(random)).map(Holder::value);
	}
}
