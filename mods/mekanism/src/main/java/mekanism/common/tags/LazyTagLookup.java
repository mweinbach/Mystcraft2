package mekanism.common.tags;

import mekanism.api.chemical.Chemical;
import mekanism.api.chemical.ChemicalTags;
import net.minecraft.core.Registry;
import net.minecraft.tags.TagKey;
import ports.mekanism.fabric.common.util.Lazy;

public record LazyTagLookup<TYPE>(TagKey<TYPE> key, Lazy<RegistryTag<TYPE>> lazyTag) {

    public static <TYPE> LazyTagLookup<TYPE> create(Registry<TYPE> registry, TagKey<TYPE> key) {
        return new LazyTagLookup<>(key, Lazy.of(() -> TagUtils.tag(registry, key)));
    }

    public static <CHEMICAL extends Chemical<CHEMICAL>> LazyTagLookup<CHEMICAL> create(ChemicalTags<CHEMICAL> registry, TagKey<CHEMICAL> key) {
        return new LazyTagLookup<>(key, Lazy.of(() -> TagUtils.tag(registry.getRegistry().orElseThrow(), key)));
    }

    public RegistryTag<TYPE> tag() {
        return lazyTag.get();
    }

    public boolean contains(TYPE element) {
        return tag().contains(element);
    }

    public boolean isEmpty() {
        return tag().isEmpty();
    }
}
