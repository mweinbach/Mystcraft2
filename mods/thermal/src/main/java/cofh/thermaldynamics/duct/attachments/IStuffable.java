package cofh.thermaldynamics.duct.attachments;

import net.minecraft.world.item.ItemStack;

public interface IStuffable {

    void stuffItem(ItemStack item);

    boolean canStuff();

    boolean isStuffed();

}
