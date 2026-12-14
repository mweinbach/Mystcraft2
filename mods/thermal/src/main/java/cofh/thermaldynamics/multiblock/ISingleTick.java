package cofh.thermaldynamics.multiblock;

import net.minecraft.world.level.Level;

public interface ISingleTick {

    boolean existsYet();

    void singleTick();

    Level world();

    boolean isOutdated();
}
