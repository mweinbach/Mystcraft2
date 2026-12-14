package mekanism.client.key;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import mekanism.api.annotations.ParametersAreNotNullByDefault;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * Port note: upstream relied on Forge's key modifiers and conflict contexts, which let several mappings share a key
 * (boost and sprint on left control, details and sneak on left shift). Vanilla delivers a key to one mapping only, so
 * Mekanism's bindings stay out of vanilla's key lookup ({@link #keepVanillaOwners}) and poll their own key once per
 * client tick instead, applying their context and modifier themselves. A press counts only when vanilla routed it to
 * the key mappings, as on Forge. Vanilla's own mappings are untouched.
 */
@ParametersAreNotNullByDefault
public class MekKeyBinding extends KeyMapping {

    private static final List<MekKeyBinding> ALL = new ArrayList<>();
    private static boolean polling;

    private final MekKeyConflictContext keyConflictContext;
    private final MekKeyModifier keyModifier;
    @Nullable
    private final BiConsumer<KeyMapping, Boolean> onKeyDown;
    @Nullable
    private final Consumer<KeyMapping> onKeyUp;
    @Nullable
    private final BooleanSupplier toggleable;
    private final boolean repeating;
    private boolean lastState;
    private boolean down;
    private boolean physicallyDown;
    private boolean pendingPress;
    private boolean eventDown;

    MekKeyBinding(String description, MekKeyConflictContext keyConflictContext, MekKeyModifier keyModifier, InputConstants.Key key, String category,
          @Nullable BiConsumer<KeyMapping, Boolean> onKeyDown, @Nullable Consumer<KeyMapping> onKeyUp, @Nullable BooleanSupplier toggleable, boolean repeating) {
        super(description, key.getType(), key.getValue(), category);
        this.keyConflictContext = keyConflictContext;
        this.keyModifier = keyModifier;
        this.onKeyDown = onKeyDown;
        this.onKeyUp = onKeyUp;
        this.toggleable = toggleable;
        this.repeating = repeating;
        ALL.add(this);
        if (!polling) {
            polling = true;
            ClientTickEvents.START_CLIENT_TICK.register(client -> ALL.forEach(MekKeyBinding::poll));
        }
    }

    /**
     * Called by the port's key mapping mixin whenever vanilla rebuilds its key lookup: a key held by one of Mekanism's
     * bindings goes back to a vanilla (or other mod's) mapping on the same key, or to no mapping.
     */
    public static void keepVanillaOwners(Map<InputConstants.Key, KeyMapping> byKey, Iterable<KeyMapping> all) {
        byKey.entrySet().removeIf(entry -> entry.getValue() instanceof MekKeyBinding);
        for (KeyMapping mapping : all) {
            if (!(mapping instanceof MekKeyBinding)) {
                byKey.putIfAbsent(KeyBindingHelper.getBoundKeyOf(mapping), mapping);
            }
        }
    }

    public MekKeyConflictContext getMekConflictContext() {
        return keyConflictContext;
    }

    public MekKeyModifier getMekModifier() {
        return keyModifier;
    }

    public InputConstants.Key getBoundKey() {
        return KeyBindingHelper.getBoundKeyOf(this);
    }

    public boolean isConflictContextAndModifierActive() {
        return keyConflictContext.isActive() && keyModifier.isActive(keyConflictContext);
    }

    boolean isPhysicallyDown() {
        InputConstants.Key key = getBoundKey();
        int keyCode = key.getValue();
        if (keyCode == InputConstants.UNKNOWN.getValue()) {
            return false;
        }
        long windowHandle = Minecraft.getInstance().getWindow().getWindow();
        return switch (key.getType()) {
            case KEYSYM -> InputConstants.isKeyDown(windowHandle, keyCode);
            case MOUSE -> GLFW.glfwGetMouseButton(windowHandle, keyCode) == GLFW.GLFW_PRESS;
            case SCANCODE -> false;
        };
    }

    private boolean isToggleable() {
        return toggleable != null && toggleable.getAsBoolean();
    }

    /**
     * Called by the port's key mapping mixin for every key vanilla presses or releases through {@link KeyMapping#set}.
     * Vanilla only routes keys there when no screen takes keyboard input, so typing in chat never reaches a binding, as
     * on Forge. A press is also remembered until the next poll, so a tap that starts and ends between two client ticks
     * still runs the binding once.
     */
    public static void onKeyEvent(InputConstants.Key key, boolean held) {
        for (MekKeyBinding binding : ALL) {
            if (key.equals(binding.getBoundKey())) {
                binding.eventDown = held;
                if (held) {
                    binding.pendingPress = true;
                }
            }
        }
    }

    private void poll() {
        //Down while vanilla reported the press and the key is still physically held, which also covers a missed release
        boolean held = eventDown && isPhysicallyDown();
        if (pendingPress && !held && !physicallyDown) {
            //Pressed and released since the last poll: run the press, then the release
            update(true);
        }
        pendingPress = false;
        update(held);
    }

    private void update(boolean held) {
        boolean pressed = held && !physicallyDown;
        physicallyDown = held;
        if (isToggleable()) {
            //If it is a toggleable keybinding mimic the behavior of vanilla's toggleable keybinding
            if (pressed && isConflictContextAndModifierActive()) {
                down = !down;
            }
        } else {
            down = held;
        }
        //Note: We check the state based on isDown instead of value, as the value may be wrong depending on the conflict context
        boolean state = isDown();
        if (state != lastState || (state && repeating)) {
            if (state) {
                if (onKeyDown != null) {
                    onKeyDown.accept(this, lastState);
                }
            } else if (onKeyUp != null) {
                onKeyUp.accept(this);
            }
            lastState = state;
        }
    }

    /**
     * Vanilla calls this when it releases every mapping at once (opening a screen, losing focus). Presses come from
     * {@link #onKeyEvent} instead.
     */
    @Override
    public void setDown(boolean value) {
        if (!value) {
            eventDown = false;
        }
    }

    @Override
    public boolean isDown() {
        return down && (isConflictContextAndModifierActive() || isToggleable());
    }

    @Override
    public boolean consumeClick() {
        return false;
    }

    @Override
    public Component getTranslatedKeyMessage() {
        return keyModifier.getCombinedName(super.getTranslatedKeyMessage());
    }

    /**
     * The controls screen marks mappings that share a key. Contexts and modifiers decide it the way Forge did; a mapping
     * that is not Mekanism's counts as unmodified and active everywhere.
     */
    @Override
    public boolean same(KeyMapping other) {
        MekKeyConflictContext otherContext = other instanceof MekKeyBinding mek ? mek.keyConflictContext : MekKeyConflictContext.UNIVERSAL;
        MekKeyModifier otherModifier = other instanceof MekKeyBinding mek ? mek.keyModifier : MekKeyModifier.NONE;
        if (!keyConflictContext.conflicts(otherContext) && !otherContext.conflicts(keyConflictContext)) {
            return false;
        }
        InputConstants.Key key = getBoundKey();
        InputConstants.Key otherKey = KeyBindingHelper.getBoundKeyOf(other);
        if (keyModifier.matches(otherKey) || otherModifier.matches(key)) {
            return true;
        } else if (key.equals(otherKey)) {
            return keyModifier == otherModifier || (keyConflictContext.conflicts(MekKeyConflictContext.IN_GAME)
                                                    && (keyModifier == MekKeyModifier.NONE || otherModifier == MekKeyModifier.NONE));
        }
        return false;
    }
}
