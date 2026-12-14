package moze_intel.projecte.events;

import moze_intel.projecte.gameObjs.entity.EntitySWRGProjectile;
import moze_intel.projecte.gameObjs.sound.MovingSoundSWRG;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;

public class ClientEvents {

	public static void register() {
		ClientEntityEvents.ENTITY_LOAD.register(ClientEvents::onEntityJoinWorld);
	}

	public static void onEntityJoinWorld(Entity entity, ClientLevel level) {
		Minecraft mc = Minecraft.getInstance();
		if (entity instanceof EntitySWRGProjectile projectile && mc.mouseHandler.isMouseGrabbed()) {
			mc.getSoundManager().play(new MovingSoundSWRG(projectile, level.getRandom()));
		}
	}
}