package mekanism.common.network.to_client.container.property;

import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.util.RegistryUtils;
import net.minecraft.core.Registry;
import net.minecraft.network.FriendlyByteBuf;

public class RegistryEntryPropertyData<V> extends PropertyData {

    private final Registry<V> registry;
    private final V value;

    public RegistryEntryPropertyData(short property, Registry<V> registry, V value) {
        super(PropertyType.REGISTRY_ENTRY, property);
        this.registry = registry;
        this.value = value;
    }

    public static <V> RegistryEntryPropertyData<V> readRegistryEntry(short property, FriendlyByteBuf buffer) {
        //Port: the registry's name, then the entry's numeric id in it, as Forge's writeRegistryId wrote them
        Registry<V> registry = RegistryUtils.registryByName(buffer.readResourceLocation());
        return new RegistryEntryPropertyData<>(property, registry, buffer.readById(registry));
    }

    @Override
    public void handleWindowProperty(MekanismContainer container) {
        container.handleWindowProperty(getProperty(), value);
    }

    @Override
    public void writeToPacket(FriendlyByteBuf buffer) {
        super.writeToPacket(buffer);
        buffer.writeResourceLocation(registry.key().location());
        buffer.writeId(registry, value);
    }
}