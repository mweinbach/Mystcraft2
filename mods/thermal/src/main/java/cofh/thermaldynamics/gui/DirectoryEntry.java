package cofh.thermaldynamics.gui;

import cofh.thermaldynamics.duct.entity.DuctUnitTransport;
import com.google.common.base.Strings;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * One destination of a Viaduct network as listed by the Viaduct directory GUI: the end point's name, position and
 * icon. Ported from Thermal Dynamics 1.12's {@code gui.client.DirectoryEntry}.
 */
public final class DirectoryEntry {

    public final String name;
    public final int x, y, z;
    public final ItemStack icon;
    /** The end point's dimension; other than the directory's own only through a dimensional link (not in 1.12). */
    public final ResourceLocation dimension;

    public DirectoryEntry(String name, int x, int y, int z, ItemStack icon, ResourceLocation dimension) {

        this.name = name;
        this.x = x;
        this.y = y;
        this.z = z;
        this.icon = icon;
        this.dimension = dimension;
    }

    public DirectoryEntry(FriendlyByteBuf buffer) {

        this(buffer.readUtf(), buffer.readInt(), buffer.readInt(), buffer.readInt(), buffer.readItem(), buffer.readResourceLocation());
    }

    public static DirectoryEntry of(DuctUnitTransport endPoint) {

        return new DirectoryEntry(endPoint.data.name, endPoint.x(), endPoint.y(), endPoint.z(), endPoint.data.item, endPoint.world().dimension().location());
    }

    public void write(FriendlyByteBuf buffer) {

        buffer.writeUtf(name);
        buffer.writeInt(x);
        buffer.writeInt(y);
        buffer.writeInt(z);
        buffer.writeItem(icon);
        buffer.writeResourceLocation(dimension);
    }

    public boolean sameAs(DirectoryEntry other) {

        return name.equals(other.name) && x == other.x && y == other.y && z == other.z && dimension.equals(other.dimension) && ItemStack.matches(icon, other.icon);
    }

    public Component getName() {

        if (Strings.isNullOrEmpty(name)) {
            return Component.translatable("gui.thermaldynamics.transport.unnamed");
        }
        return Component.literal(name);
    }

    @Override
    public String toString() {

        return "DirectoryEntry{" + "name='" + name + '\'' + ", x=" + x + ", y=" + y + ", z=" + z + ", dimension=" + dimension + ", icon=" + icon + '}';
    }

}
