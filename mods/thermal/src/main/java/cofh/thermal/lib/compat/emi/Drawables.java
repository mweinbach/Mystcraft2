package cofh.thermal.lib.compat.emi;

import dev.emi.emi.api.render.EmiTexture;
import net.minecraft.resources.ResourceLocation;

import static cofh.lib.util.constants.ModIds.ID_THERMAL;

/**
 * EMI counterpart of upstream's JEI {@code Drawables}: the same regions of {@code thermal:textures/gui/jei_handler.png}.
 */
public final class Drawables {

    private Drawables() {

    }

    public static final int SLOT = 0;
    public static final int SLOT_OUTPUT = 1;
    public static final int SLOT_DOUBLE = 2;

    public static final int TANK_LARGE = 0;
    public static final int TANK_MEDIUM = 1;
    public static final int TANK_SMALL = 2;

    public static final int PROGRESS_ARROW = 0;
    public static final int PROGRESS_ARROW_FLUID = 1;
    public static final int PROGRESS_DROP = 2;

    public static final int SCALE_ALCHEMY = 0;
    public static final int SCALE_BUBBLE = 1;
    public static final int SCALE_COMPACT = 2;
    public static final int SCALE_CRUSH = 3;
    public static final int SCALE_FLAME = 4;
    public static final int SCALE_FLAME_GREEN = 5;
    public static final int SCALE_FLUX = 6;
    public static final int SCALE_SAW = 7;
    public static final int SCALE_SPIN = 8;
    public static final int SCALE_SUN = 9;
    public static final int SCALE_SNOWFLAKE = 10;
    public static final int SCALE_BOOK = 11;

    public static final ResourceLocation JEI_TEXTURE = new ResourceLocation(ID_THERMAL + ":textures/gui/jei_handler.png");

    private static EmiTexture region(int u, int v, int width, int height) {

        return new EmiTexture(JEI_TEXTURE, u, v, width, height);
    }

    public static EmiTexture getSlot(int type) {

        return switch (type) {
            case SLOT_OUTPUT -> region(32, 96, 26, 26);
            case SLOT_DOUBLE -> region(64, 96, 44, 26);
            default -> region(0, 96, 18, 18);
        };
    }

    public static EmiTexture getTank(int type) {

        return region(64 * type, 192, 18, 62);
    }

    public static EmiTexture getTankOverlay(int type) {

        return region(32 + 64 * type, 193, 16, 60);
    }

    public static EmiTexture getProgress(int type) {

        return region(176, 16 + 32 * type, 24, 16);
    }

    public static EmiTexture getProgressFill(int type) {

        return region(200, 16 + 32 * type, 24, 16);
    }

    public static EmiTexture getProgressLeft(int type) {

        return region(176, 32 * type, 24, 16);
    }

    public static EmiTexture getProgressLeftFill(int type) {

        return region(200, 32 * type, 24, 16);
    }

    public static EmiTexture getScale(int type) {

        return region(224, type * 16, 16, 16);
    }

    public static EmiTexture getScaleFill(int type) {

        return region(240, type * 16, 16, 16);
    }

    public static EmiTexture getEnergyEmpty() {

        return region(0, 144, 14, 42);
    }

    public static EmiTexture getEnergyFill() {

        return region(16, 144, 14, 42);
    }

    public static EmiTexture getCoolantEmpty() {

        return region(32, 144, 14, 42);
    }

    public static EmiTexture getCoolantFill() {

        return region(48, 144, 14, 42);
    }

}
