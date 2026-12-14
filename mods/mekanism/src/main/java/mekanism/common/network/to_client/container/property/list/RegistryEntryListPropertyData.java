package mekanism.common.network.to_client.container.property.list;

import java.util.List;
import mekanism.common.util.RegistryUtils;
import net.minecraft.core.Registry;
import net.minecraft.network.FriendlyByteBuf;
import org.jetbrains.annotations.NotNull;

public class RegistryEntryListPropertyData<V> extends ListPropertyData<V> {

    private final Registry<V> registry;

    public RegistryEntryListPropertyData(short property, Registry<V> registry, @NotNull List<V> values) {
        super(property, ListType.REGISTRY_ENTRY, values);
        this.registry = registry;
    }

    static <V> RegistryEntryListPropertyData<V> read(short property, FriendlyByteBuf buffer) {
        //The registry's name once for the entire list, then each entry's numeric id in it
        Registry<V> registry = RegistryUtils.registryByName(buffer.readResourceLocation());
        return new RegistryEntryListPropertyData<>(property, registry, buffer.readList(r -> r.readById(registry)));
    }

    @Override
    protected void writeList(FriendlyByteBuf buffer) {
        buffer.writeResourceLocation(registry.key().location());
        super.writeList(buffer);
    }

    @Override
    protected void writeListElement(FriendlyByteBuf buffer, V value) {
        buffer.writeId(registry, value);
    }
}