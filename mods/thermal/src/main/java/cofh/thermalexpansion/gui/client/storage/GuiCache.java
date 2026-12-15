package cofh.thermalexpansion.gui.client.storage;

import cofh.core.client.gui.ContainerScreenCoFH;
import cofh.core.client.gui.element.ElementBase;
import cofh.core.client.gui.element.panel.SecurityPanel;
import cofh.core.network.packet.server.TileConfigPacket;
import cofh.core.util.helpers.GuiHelper;
import cofh.lib.util.helpers.SecurityHelper;
import cofh.lib.util.helpers.StringHelper;
import cofh.thermalexpansion.block.storage.TileCache;
import cofh.thermalexpansion.gui.client.ElementSheetButton;
import cofh.thermalexpansion.gui.container.storage.ContainerCache;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.List;

import static cofh.lib.util.helpers.SoundHelper.playClickSound;

/**
 * Thermal Expansion 1.12's unused {@code GuiCache}, finished by the port: the 1.12 background
 * ({@code textures/gui/storage/cache.png}) with the stored item in the frame at (44, 24) and its count below, the Lock
 * button at (44, 54) and the limit's -/+ buttons at (109, 56) and (125, 56) (1.12 "DecMax"/"IncMax"; shift and ctrl
 * change the step as on the Energy Cell) under the limit, plus the security and information panels.
 */
@Environment (EnvType.CLIENT)
public class GuiCache extends ContainerScreenCoFH<ContainerCache> {

    public static final ResourceLocation TEXTURE = new ResourceLocation("thermalexpansion:textures/gui/storage/cache.png");

    protected final TileCache cache;

    public GuiCache(ContainerCache container, Inventory inv, Component titleIn) {

        super(container, inv, titleIn);
        cache = container.tile;
        texture = TEXTURE;
        info = GuiHelper.generatePanelInfo("tab.thermalexpansion.storage.cache");
    }

    @Override
    public void init() {

        super.init();
        if (TileCache.enableSecurity) {
            addPanel(new SecurityPanel(this, cache, SecurityHelper.getID(player)));
        }
        addElement(new ElementSheetButton(this, 44, 54, 16, 16, TEXTURE, () -> cache.isLocked() ? 176 : 192, 48, 64, 80, () -> {
            boolean lock = !cache.isLocked();
            playClickSound(lock ? 0.8F : 0.4F);
            send(lock, cache.getLimit());
        }).setTooltipFactory((element, mouseX, mouseY) -> List.of(Component.translatable(cache.isLocked() ? "info.cofh.locked" : "info.cofh.unlocked")))
                .setEnabled(() -> !cache.getStoredInstance().isEmpty()));
        addElement(limitButton(109, 56, false));
        addElement(limitButton(125, 56, true));
    }

    protected ElementBase limitButton(int x, int y, boolean increase) {

        return new ElementSheetButton(this, x, y, 14, 14, TEXTURE, () -> increase ? 190 : 176, 0, 14, 28, () -> {
        }) {

            @Override
            public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {

                if (!enabled()) {
                    return false;
                }
                int change = GuiHelper.getChangeAmount(mouseButton);
                playClickSound(GuiHelper.getPitch(mouseButton) + (increase ? 0.1F : -0.1F));
                send(cache.isLocked(), Math.max(0, Math.min(cache.getCapacity(), cache.getLimit() + (increase ? change : -change))));
                return true;
            }
        }.setTooltipFactory(increase ? GuiHelper::createIncControlTooltip : GuiHelper::createDecControlTooltip)
                .setEnabled(() -> increase ? cache.getLimit() < cache.getCapacity() : cache.getLimit() > 0);
    }

    protected void send(boolean lock, int limit) {

        boolean prevLock = cache.isLocked();
        int prevLimit = cache.getLimit();
        cache.setClientConfig(lock, limit >= cache.getCapacity() ? -1 : limit);
        TileConfigPacket.sendToServer(cache);
        cache.setClientConfig(prevLock, prevLimit >= cache.getCapacity() ? -1 : prevLimit);
    }

    @Override
    protected void renderBg(PoseStack matrixStack, float partialTicks, int mouseX, int mouseY) {

        super.renderBg(matrixStack, partialTicks, mouseX, mouseY);
        ItemStack stored = cache.getStoredInstance();
        if (!stored.isEmpty()) {
            itemRenderer.renderAndDecorateItem(stored, leftPos + 44, topPos + 24);
        }
    }

    @Override
    protected void renderLabels(PoseStack matrixStack, int mouseX, int mouseY) {

        String count = cache.isCreativeTier() ? StringHelper.localize("info.cofh.infinite") : StringHelper.format(cache.getStoredCount());
        fontRenderer().draw(matrixStack, count, getCenteredOffset(count, 52), 43, 0x404040);
        String limit = StringHelper.format(cache.getLimit());
        fontRenderer().draw(matrixStack, limit, getCenteredOffset(limit, 124), 43, 0x404040);
        super.renderLabels(matrixStack, mouseX, mouseY);
    }

}
