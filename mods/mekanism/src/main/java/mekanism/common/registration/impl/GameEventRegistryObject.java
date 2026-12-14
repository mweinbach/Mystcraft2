package mekanism.common.registration.impl;

import mekanism.common.registration.MekanismRegistryEntry;
import mekanism.common.registration.WrappedRegistryObject;
import net.minecraft.world.level.gameevent.GameEvent;

public class GameEventRegistryObject<GAME_EVENT extends GameEvent> extends WrappedRegistryObject<GAME_EVENT> {

    public GameEventRegistryObject(MekanismRegistryEntry<GAME_EVENT> registryObject) {
        super(registryObject);
    }
}