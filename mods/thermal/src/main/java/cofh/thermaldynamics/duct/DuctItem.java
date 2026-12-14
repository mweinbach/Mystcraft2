package cofh.thermaldynamics.duct;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

public class DuctItem extends Duct {

    public static final String PATHWEIGHT_NBT = "DenseType";

    public static final byte PATHWEIGHT_DENSE = 1;
    public static final byte PATHWEIGHT_VACUUM = 2;

    public DuctItem(int id, String name, boolean opaque, int pathWeight, int type, String unlocalizedName, Type ductType, IDuctFactory factory, String baseTexture, String connectionTexture, String fluidTexture, int fluidTransparency, String frameTexture, String frameFluidTexture, int frameFluidTransparency) {

        super(id, name, opaque, pathWeight, type, unlocalizedName, ductType, factory, baseTexture, connectionTexture, fluidTexture, fluidTransparency, frameTexture, frameFluidTexture, frameFluidTransparency);
    }

    public static byte getPathWeightType(ItemStack stack) {

        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : tag.getByte(PATHWEIGHT_NBT);
    }

    public ItemStack getDenseItemStack() {

        ItemStack item = getItemStack();
        item.getOrCreateTag().putByte(PATHWEIGHT_NBT, PATHWEIGHT_DENSE);
        return item;
    }

    public ItemStack getVacuumItemStack() {

        ItemStack item = getItemStack();
        item.getOrCreateTag().putByte(PATHWEIGHT_NBT, PATHWEIGHT_VACUUM);
        return item;
    }

}
