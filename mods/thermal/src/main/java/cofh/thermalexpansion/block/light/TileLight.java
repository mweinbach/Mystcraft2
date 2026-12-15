package cofh.thermalexpansion.block.light;

import cofh.core.block.entity.TileCoFH;
import cofh.core.network.packet.client.TileStatePacket;
import cofh.lib.client.model.ModelData;
import cofh.lib.client.model.ModelProperty;
import cofh.thermalexpansion.gui.container.light.ContainerLight;
import cofh.thermalexpansion.init.TE1710Lights;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Thermal Expansion 1.7.10's {@code TileLight} (and 1.12's unfinished {@code TileLightBase}): a light whose
 * brightness follows one of six redstone modes (0 switched, off by default; 1 switched, on by default; 2 scaled; 3
 * scaled inverse; 4 always off; 5 always on), in any colour (a dye recolours it; the screen has RGB sliders and a
 * reset), and in one of nine styles. "Dim" lights render as lit but give off no light. Light levels are the block
 * state's {@code light} property.
 */
public class TileLight extends TileCoFH implements MenuProvider {

    public static final ModelProperty<Integer> STYLE = new ModelProperty<>();
    public static final ModelProperty<Integer> ALIGNMENT = new ModelProperty<>();
    public static final ModelProperty<Integer> COLOR = new ModelProperty<>();
    public static final ModelProperty<Integer> LIGHT = new ModelProperty<>();

    public static final int WHITE = 0xFFFFFF;

    public byte mode;
    public boolean modified;
    public int color = WHITE;
    public boolean isPowered;
    public byte inputPower;
    public boolean dim;
    public byte style;
    public byte alignment;
    /** Client copy of the internal light level. */
    protected int lightValue;

    public TileLight(BlockPos pos, BlockState state) {

        super(TE1710Lights.LIGHT_TILE.get(), pos, state);
    }

    public BlockLight.Type getLightType() {

        return getBlockState().getBlock() instanceof BlockLight light ? light.type : BlockLight.Type.ILLUMINATOR;
    }

    /** 1.7.10 {@code getInternalLight}: the brightness the light renders with. */
    public int getInternalLight() {

        if (level != null && level.isClientSide) {
            return lightValue;
        }
        return switch (mode) {
            case 0 -> isPowered ? 15 : 0;
            case 1 -> isPowered ? 0 : 15;
            case 2 -> inputPower;
            case 3 -> 15 - inputPower;
            case 5 -> 15;
            default -> 0;
        };
    }

    @Override
    public int getLightValue() {

        return dim ? 0 : getInternalLight();
    }

    /** Pushes the light level into the block state and the look to clients. */
    public void updateLighting() {

        if (level == null || level.isClientSide) {
            return;
        }
        lightValue = getInternalLight();
        BlockState state = getBlockState();
        int light = getLightValue();
        if (state.hasProperty(BlockLight.LIGHT) && state.getValue(BlockLight.LIGHT) != light) {
            level.setBlock(worldPosition, state.setValue(BlockLight.LIGHT, light), 2);
        }
        setChanged();
        TileStatePacket.sendToClient(this);
    }

    /** 1.7.10 {@code onNeighborBlockChange}. */
    @Override
    public void neighborChanged(net.minecraft.world.level.block.Block blockIn, BlockPos fromPos) {

        if (level == null || level.isClientSide) {
            return;
        }
        boolean wasPowered = isPowered;
        byte oldPower = inputPower;
        inputPower = (byte) level.getBestNeighborSignal(worldPosition);
        isPowered = inputPower > 0;
        if (wasPowered != isPowered || oldPower != inputPower) {
            updateLighting();
        }
    }

    @Override
    public void onPlacedBy(net.minecraft.world.level.Level worldIn, BlockPos pos, BlockState state, @Nullable net.minecraft.world.entity.LivingEntity placer, ItemStack stack) {

        CompoundTag tag = stack.getTag();
        if (tag != null) {
            if (tag.contains("Color")) {
                modified = true;
                color = tag.getInt("Color") & WHITE;
            }
            dim = tag.getBoolean("Dim");
            mode = tag.getByte("Mode");
            style = (byte) Math.floorMod(tag.getByte("Style"), LightShapes.STYLES);
        }
        neighborChanged(null, pos);
        updateLighting();
    }

    @Override
    public ItemStack createItemStackTag(ItemStack stack) {

        CompoundTag tag = stack.getOrCreateTag();
        if (modified) {
            tag.putInt("Color", color);
        }
        if (dim) {
            tag.putBoolean("Dim", true);
        }
        if (mode != 0) {
            tag.putByte("Mode", mode);
        }
        tag.putByte("Style", style);
        return stack;
    }

    public boolean setColor(int color) {

        color &= WHITE;
        if (modified && color == this.color) {
            return false;
        }
        this.modified = true;
        this.color = color;
        updateLighting();
        return true;
    }

    public boolean resetColor() {

        if (!modified) {
            return false;
        }
        modified = false;
        color = WHITE;
        updateLighting();
        return true;
    }

    public void setMode(int mode) {

        this.mode = (byte) Math.floorMod(mode, 6);
        updateLighting();
    }

    public void setDim(boolean dim) {

        this.dim = dim;
        updateLighting();
    }

    /** 1.7.10 {@code onWrench}: a full-block light cycles its mode; a wide light flips along the clicked axis. */
    @Override
    public boolean onWrench(Player player, Direction side) {

        if (style == 0) {
            setMode(mode + 1);
            player.displayClientMessage(Component.translatable("chat.thermalexpansion.light." + mode), true);
        } else if (style == 4 && (side.get3DDataValue() >> 1) == ((alignment & 7) >> 1)) {
            alignment ^= 8;
            updateLighting();
        }
        return true;
    }

    /** 1.7.10 {@code setRenderColor}: the colour dims a little when the light is off. */
    public static int renderColor(int color, int light) {

        int colorMod = 10 + light / 3;
        int red = (color >> 16 & 0xFF) * colorMod / 15;
        int green = (color >> 8 & 0xFF) * colorMod / 15;
        int blue = (color & 0xFF) * colorMod / 15;
        return 0xFF000000 | red << 16 | green << 8 | blue;
    }

    // region GUI
    @Override
    public Component getDisplayName() {

        return Component.translatable("tile.thermalexpansion.light.name");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int i, Inventory inventory, Player player) {

        return new ContainerLight(i, level, worldPosition, inventory, player);
    }

    /** Screen actions: 0 mode, 1 dim, 2 colour, 3 reset colour. */
    public void handleAction(int action, FriendlyByteBuf buffer) {

        switch (action) {
            case 0 -> setMode(buffer.readByte());
            case 1 -> setDim(buffer.readBoolean());
            case 2 -> setColor(buffer.readInt());
            case 3 -> resetColor();
            default -> {
            }
        }
    }
    // endregion

    // region NETWORK
    @Override
    public FriendlyByteBuf getStatePacket(FriendlyByteBuf buffer) {

        buffer.writeBoolean(modified);
        buffer.writeInt(color);
        buffer.writeByte(mode);
        buffer.writeBoolean(dim);
        buffer.writeByte(style);
        buffer.writeByte(alignment);
        buffer.writeByte(getInternalLight());
        return buffer;
    }

    @Override
    public void handleStatePacket(FriendlyByteBuf buffer) {

        modified = buffer.readBoolean();
        color = buffer.readInt();
        mode = buffer.readByte();
        dim = buffer.readBoolean();
        style = buffer.readByte();
        alignment = buffer.readByte();
        lightValue = buffer.readByte();
    }
    // endregion

    @Nonnull
    @Override
    public ModelData getModelData() {

        return ModelData.builder().with(STYLE, (int) style).with(ALIGNMENT, (int) alignment).with(COLOR, modified ? color : -1).with(LIGHT, getInternalLight()).build();
    }

    // region NBT
    @Override
    public void load(CompoundTag nbt) {

        super.load(nbt);
        modified = nbt.getBoolean("Modified");
        mode = nbt.getByte("Mode");
        color = nbt.contains("Color") ? nbt.getInt("Color") & WHITE : WHITE;
        isPowered = nbt.getBoolean("Powered");
        inputPower = nbt.getByte("Signal");
        dim = nbt.getBoolean("Dim");
        style = (byte) Math.floorMod(nbt.getByte("Style"), LightShapes.STYLES);
        alignment = nbt.getByte("Align");
        lightValue = nbt.getByte("Internal");
    }

    @Override
    public void saveAdditional(CompoundTag nbt) {

        super.saveAdditional(nbt);
        nbt.putBoolean("Modified", modified);
        nbt.putByte("Mode", mode);
        nbt.putInt("Color", color);
        nbt.putBoolean("Powered", isPowered);
        nbt.putByte("Signal", inputPower);
        nbt.putBoolean("Dim", dim);
        nbt.putByte("Style", style);
        nbt.putByte("Align", alignment);
        nbt.putByte("Internal", (byte) getInternalLight());
    }
    // endregion

}
