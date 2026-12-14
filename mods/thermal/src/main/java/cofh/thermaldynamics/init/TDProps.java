package cofh.thermaldynamics.init;

/**
 * Constants and settings of Thermal Dynamics 1.12's {@code TDProps}. The 1.12 config file entries
 * ({@code ShowDebugInfo}, {@code InnerModelScaling}, {@code LargeInnerModelScaling}, cover tab and JEI options) keep
 * their defaults; see PARITY.md.
 */
public class TDProps {

    private TDProps() {

    }

    /* GENERAL */
    public static final int MAX_ITEMS_TRANSMITTED = 6;
    public static final int FLUID_EMPTY_UPDATE_DELAY = 96;
    public static final byte FLUID_UPDATE_DELAY = 4;
    public static final int ENDER_TRANSMIT_COST = 50;
    public static final int MAX_STUFFED_ITEMSTACKS_DROP = 30;

    public static boolean showDebugInfo = false;

    /* TEXTURES */
    public static final String PATH_GFX = "thermaldynamics:textures/";

    /* RENDER */
    public static float smallInnerModelScaling = 0.99F;
    public static float largeInnerModelScaling = 0.99F;

    /* MISC */
    public static boolean enableCoverCreativeTab = true;
    /** 1.12's {@code CoversInJEI}: list a cover of every block in EMI (otherwise only the stone cover). */
    public static boolean showCoversInEmi = false;

}
