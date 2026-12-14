package mekanism.client.key;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import org.lwjgl.glfw.GLFW;

public class MekKeyHandler {

    private MekKeyHandler() {
    }

    public static boolean isKeyPressed(KeyMapping keyBinding) {
        if (keyBinding.isDown()) {
            return true;
        }
        if (!(keyBinding instanceof MekKeyBinding mekKey)) {
            //Port note: only Mekanism's own bindings have a context and modifier on Fabric
            return isKeyDown(keyBinding);
        }
        if (mekKey.isConflictContextAndModifierActive()) {
            //Manually check in case keyBinding#pressed just never got a chance to be updated
            return isKeyDown(keyBinding);
        }
        //If we failed, due to us being a key modifier as our key, check the old way
        return MekKeyModifier.isKeyCodeModifier(mekKey.getBoundKey()) && isKeyDown(keyBinding);
    }

    private static boolean isKeyDown(KeyMapping keyBinding) {
        InputConstants.Key key = KeyBindingHelper.getBoundKeyOf(keyBinding);
        int keyCode = key.getValue();
        if (keyCode != InputConstants.UNKNOWN.getValue()) {
            long windowHandle = Minecraft.getInstance().getWindow().getWindow();
            try {
                if (key.getType() == InputConstants.Type.KEYSYM) {
                    return InputConstants.isKeyDown(windowHandle, keyCode);
                } else if (key.getType() == InputConstants.Type.MOUSE) {
                    return GLFW.glfwGetMouseButton(windowHandle, keyCode) == GLFW.GLFW_PRESS;
                }
            } catch (Exception ignored) {
            }
        }
        return false;
    }

    public static boolean isRadialPressed() {
        MekKeyBinding keyBinding = (MekKeyBinding) MekanismKeyHandler.handModeSwitchKey;
        if (keyBinding.isDown()) {
            return true;
        }
        MekKeyConflictContext conflictContext = keyBinding.getMekConflictContext();
        if (!conflictContext.isActive()) {
            //If the conflict context (game) isn't active try it as being a gui but without it normally actually conflicting with gui keybindings
            conflictContext = MekKeyConflictContext.GUI;
        }
        //If we have no modifier set on the radial key allow it to be "active" even if another modifier is pressed, as we only
        // check the radial menu at specific times, so we don't want to close it if the player hits shift or something
        if (conflictContext.isActive() && (keyBinding.getMekModifier() == MekKeyModifier.NONE || keyBinding.getMekModifier().isActive(conflictContext))) {
            //Manually check in case keyBinding#pressed just never got a chance to be updated
            return isKeyDown(keyBinding);
        }
        //If we failed, due to us being a key modifier as our key, check the old way
        return MekKeyModifier.isKeyCodeModifier(keyBinding.getBoundKey()) && isKeyDown(keyBinding);
    }
}