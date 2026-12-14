/*
 * ProjectE 1.19.2 port, adapted from the Mekanism 1.19.2 port - Fabric mixins applying the port's Forge API shapes to vanilla classes.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.projecte.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import moze_intel.projecte.gameObjs.registries.PEAttributes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import ports.projecte.lib.common.extensions.IForgeEntity;

/**
 * Gives entities the methods Forge adds to them, and ProjectE's step-height attribute.
 */
@Mixin(Entity.class)
public abstract class EntityMixin implements IForgeEntity {

    /**
     * Entities step up by {@code maxUpStep} plus ProjectE's step-height attribute, which the step assist writes;
     * vanilla only reads the field. This must not be a {@code @Redirect}: other mods (Tekxit's Step Height
     * Entity Attribute) redirect the same read, and two redirects of one instruction crash the game at startup.
     */
    @ModifyExpressionValue(method = "collide", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/Entity;maxUpStep:F", opcode = Opcodes.GETFIELD))
    private float projecte$stepHeight(float step) {
        Entity entity = (Entity) (Object) this;
        if (entity instanceof LivingEntity living) {
            AttributeInstance attribute = living.getAttribute(PEAttributes.stepHeightAddition());
            if (attribute != null) {
                step += (float) attribute.getValue();
            }
        }
        return step;
    }
}
