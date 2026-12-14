package cofh.thermaldynamics.duct.attachments;

/**
 * Redstone control of servos and retrievers: CoFH Core 1.12's {@code IRedstoneControl.ControlMode}.
 */
public enum ControlMode {
    DISABLED(true), LOW(false), HIGH(true);

    private final boolean state;

    ControlMode(boolean state) {

        this.state = state;
    }

    public boolean isDisabled() {

        return this == DISABLED;
    }

    public boolean getState() {

        return state;
    }

    public static ControlMode fromOrdinal(int ordinal) {

        ControlMode[] values = values();
        return values[Math.floorMod(ordinal, values.length)];
    }

}
