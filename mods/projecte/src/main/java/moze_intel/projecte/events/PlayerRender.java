package moze_intel.projecte.events;

import moze_intel.projecte.gameObjs.items.armor.GemFeet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.EquipmentSlot;

public class PlayerRender {

	public static void register() {
		PEClientEvents.COMPUTE_FOV.register(PlayerRender::onFOVUpdateEvent);
	}

	public static float onFOVUpdateEvent(AbstractClientPlayer player, float fov) {
		if (!player.getItemBySlot(EquipmentSlot.FEET).isEmpty() && player.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof GemFeet) {
			return fov - 0.5F * Minecraft.getInstance().options.fovEffectScale().get().floatValue();
		}
		return fov;
	}
}