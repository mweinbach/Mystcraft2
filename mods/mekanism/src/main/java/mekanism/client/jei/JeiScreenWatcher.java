package mekanism.client.jei;

import mekanism.client.gui.GuiMekanism;
import mezz.jei.api.runtime.IRecipesGui;
import net.minecraft.client.gui.screens.Screen;
import org.jetbrains.annotations.Nullable;

/**
 * Marks a Mekanism screen that JEI is about to replace, so closing it does not drop the open container.
 * Only registered when JEI is loaded, so this class is not initialized otherwise.
 */
public final class JeiScreenWatcher {

    private JeiScreenWatcher() {
    }

    public static void onScreenOpening(@Nullable Screen currentScreen, @Nullable Screen newScreen) {
        if (currentScreen instanceof GuiMekanism<?> screen && newScreen instanceof IRecipesGui) {
            screen.switchingToJEI = true;
        }
    }
}
