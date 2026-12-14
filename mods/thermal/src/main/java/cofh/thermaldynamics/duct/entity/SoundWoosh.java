package cofh.thermaldynamics.duct.entity;

import cofh.thermaldynamics.init.TDSounds;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

/**
 * The looping woosh following a Viaduct traveller; fades out while charging and when the trip ends. Ported from
 * Thermal Dynamics 1.12.
 */
@Environment (EnvType.CLIENT)
public class SoundWoosh extends AbstractTickableSoundInstance {

    private final EntityTransport transport;

    public SoundWoosh(EntityTransport transport) {

        super(TDSounds.ductTransportWoosh, SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());

        this.transport = transport;
        this.looping = true;
        this.delay = 0;
        this.volume = 0.0001F;
        this.x = transport.getX();
        this.y = transport.getY();
        this.z = transport.getZ();
    }

    @Override
    public boolean canStartSilent() {

        return true;
    }

    @Override
    public void tick() {

        if (transport == null || this.transport.isRemoved()) {
            if (this.volume > 0) {
                this.volume -= 0.25F;
            } else {
                this.stop();
            }
        } else {
            if (this.transport.pause > 0) {
                if (this.volume > 0) {
                    this.volume -= 0.25F;
                } else {
                    this.volume = 0;
                }
            } else {
                if (this.volume < 0.5F) {
                    this.volume += 0.0625F;
                } else {
                    this.volume = 0.5F;
                }
            }
            this.x = (float) this.transport.getX();
            this.y = (float) this.transport.getY();
            this.z = (float) this.transport.getZ();
        }
    }

}
