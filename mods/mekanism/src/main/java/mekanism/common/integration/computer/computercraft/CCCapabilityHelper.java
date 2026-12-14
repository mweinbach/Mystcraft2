package mekanism.common.integration.computer.computercraft;

import dan200.computercraft.api.ComputerCraftAPI;
import dan200.computercraft.api.peripheral.IPeripheral;
import mekanism.common.capabilities.resolver.BasicCapabilityResolver;
import mekanism.common.capabilities.resolver.ICapabilityResolver;
import mekanism.common.integration.computer.IComputerTile;
import net.minecraft.world.level.block.entity.BlockEntity;
import mekanism.api.capabilities.Capability;
import net.minecraft.resources.ResourceLocation;

public class CCCapabilityHelper {

    //Fabric: the key Mekanism's resolvers cache the peripheral under; FabricPeripheralProvider hands it to CC: Restitched
    public static final Capability<IPeripheral> CAPABILITY = Capability.create(new ResourceLocation("computercraft", "peripheral"), IPeripheral.class);

    public static <TILE extends BlockEntity & IComputerTile> ICapabilityResolver getComputerCraftCapability(TILE tile) {
        if (tile.isComputerCapabilityPersistent()) {
            return BasicCapabilityResolver.persistent(CAPABILITY, () -> MekanismPeripheral.create(tile));
        }
        return BasicCapabilityResolver.create(CAPABILITY, () -> MekanismPeripheral.create(tile));
    }

    public static void registerCCMathHelper() {
        ComputerCraftAPI.registerAPIFactory(CCEnergyHelper::create);
    }
}