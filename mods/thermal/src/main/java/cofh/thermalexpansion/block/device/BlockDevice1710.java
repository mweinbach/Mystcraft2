package cofh.thermalexpansion.block.device;

import cofh.core.block.TileBlockActive6Way;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntityType;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Supplier;

/**
 * Thermal Expansion 1.7.10's {@code BlockDevice} for its two devices that 1.10-1.12 dropped: the Autonomous Activator
 * and the Terrain Smasher. They face any of six directions (toward the player who places them; a wrench turns them),
 * and show their face texture, animated while active, on the front.
 */
public class BlockDevice1710 extends TileBlockActive6Way {

    public enum Type {
        ACTIVATOR("activator", TileActivator.class),
        BREAKER("breaker", TileBreaker.class);

        public final String id;
        public final Class<?> tileClass;

        Type(String id, Class<?> tileClass) {

            this.id = id;
            this.tileClass = tileClass;
        }
    }

    public final Type type;

    public BlockDevice1710(Properties builder, Type type, Supplier<BlockEntityType<?>> blockEntityType) {

        super(builder, type.tileClass, blockEntityType);
        this.type = type;
    }

    @Override
    public String getDescriptionId() {

        return "tile.thermalexpansion.device." + type.id + ".name";
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip, TooltipFlag flag) {

        tooltip.add(Component.translatable("info.thermalexpansion.device." + type.id).withStyle(ChatFormatting.GRAY));
    }

}
