package mekanism.common.tags;

import java.util.Iterator;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.NotNull;

/**
 * Port: Mekanism-owned replacement for Forge's {@code ITag}. A live view of one tag of a vanilla {@link Registry}: it reads the registry's
 * current contents on every call, so it stays valid across datapack reloads.
 */
public record RegistryTag<TYPE>(Registry<TYPE> registry, TagKey<TYPE> key) implements Iterable<TYPE> {

    @NotNull
    public TagKey<TYPE> getKey() {
        return key;
    }

    /**
     * @return {@code true} if the tag is loaded in the registry.
     */
    public boolean isBound() {
        return registry.getTag(key).isPresent();
    }

    public boolean isEmpty() {
        return registry.getTag(key).map(set -> set.size() == 0).orElse(true);
    }

    public int size() {
        return registry.getTag(key).map(HolderSet::size).orElse(0);
    }

    public boolean contains(@NotNull TYPE value) {
        return registry.getResourceKey(value).flatMap(registry::getHolder).map(holder -> holder.is(key)).orElse(false);
    }

    @NotNull
    public Stream<TYPE> stream() {
        return registry.getTag(key).stream().flatMap(HolderSet::stream).map(Holder::value);
    }

    @NotNull
    @Override
    public Iterator<TYPE> iterator() {
        return stream().iterator();
    }

    @NotNull
    public Optional<TYPE> getRandomElement(@NotNull RandomSource random) {
        return registry.getTag(key).flatMap(set -> set.getRandomElement(random)).map(Holder::value);
    }
}
