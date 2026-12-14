package cofh.thermal.foundation.event;

import cofh.thermal.core.config.ThermalCoreConfig;
import net.minecraft.world.item.Items;

import net.fabricmc.fabric.api.object.builder.v1.trade.TradeOfferHelper;
import net.minecraft.world.item.trading.MerchantOffer;

import static cofh.core.util.helpers.ItemHelper.cloneStack;
import static cofh.lib.util.constants.ModIds.ID_THERMAL_FOUNDATION;
import static cofh.thermal.core.ThermalCore.ITEMS;
import static cofh.thermal.foundation.init.TFndIDs.ID_RUBBERWOOD_SAPLING;

public class TFndCommonSetupEvents {

    //    @SubscribeEvent
    //    public static void setupVillagerTrades(final VillagerTradesEvent event) {
    //
    //        if (!ThermalConfig.enableVillagerTrades.get()) {
    //            return;
    //        }
    //    }

    public static void register() {

        // Rare wandering trader offers are level 2 (Forge: WandererTradesEvent#getRareTrades).
        TradeOfferHelper.registerWanderingTraderOffers(2, trades -> trades.add((trader, random) -> {
            if (!ThermalCoreConfig.enableWandererTrades.get()) {
                return null;
            }
            return new MerchantOffer(cloneStack(Items.EMERALD, 8), cloneStack(ITEMS.get(ID_RUBBERWOOD_SAPLING)), 8, 1, 0.05F);
        }));
    }

}
