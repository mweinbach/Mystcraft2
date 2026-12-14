package cofh.thermaldynamics.gui;

import cofh.thermaldynamics.duct.entity.DuctUnitTransport;
import com.google.common.base.Strings;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * One destination of a Viaduct network as listed by the Viaduct directory GUI: the end point's name, position and
 * icon. Ported from Thermal Dynamics 1.12's {@code gui.client.DirectoryEntry}.
 */
public final class DirectoryEntry {

    public final String name;
    public final int x, y, z;
    public final ItemStack icon;

    public DirectoryEntry(String name, int x, int y, int z, ItemStack icon) {

        this.name = name;
        this.x = x;
        this.y = y;
        this.z = z;
        this.icon = icon;
    }

    public DirectoryEntry(FriendlyByteBuf buffer) {

        this(buffer.readUtf(), buffer.readInt(), buffer.readInt(), buffer.readInt(), buffer.readItem());
    }

    public static DirectoryEntry of(DuctUnitTransport endPoint) {

        return new DirectoryEntry(endPoint.data.name, endPoint.x(), endPoint.y(), endPoint.z(), endPoint.data.item);
    }

    public void write(FriendlyByteBuf buffer) {

        buffer.writeUtf(name);
        buffer.writeInt(x);
        buffer.writeInt(y);
        buffer.writeInt(z);
        buffer.writeItem(icon);
    }

    public Component getName() {

        if (Strings.isNullOrEmpty(name)) {
            return Component.translatable("gui.thermaldynamics.transport.unnamed");
        }
        return Component.literal(name);
    }

    @Override
    public String toString() {

        return "DirectoryEntry{" + "name='" + name + '\'' + ", x=" + x + ", y=" + y + ", z=" + z + ", icon=" + icon + '}';
    }

}
