package cofh.thermal.cultivation.event;

import cofh.thermal.core.config.ThermalCoreConfig;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.Items;
import net.fabricmc.fabric.api.object.builder.v1.trade.TradeOfferHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static cofh.core.util.helpers.ItemHelper.cloneStack;
import static cofh.thermal.core.ThermalCore.ITEMS;
import static cofh.thermal.core.util.RegistrationHelper.seeds;
import static cofh.thermal.cultivation.init.TCulIDs.*;

public class TCulCommonSetupEvents {

    private TCulCommonSetupEvents() {

    }

    // Port: Forge VillagerTradesEvent + BasicItemListing -> Fabric TradeOfferHelper. The config is checked when an offer
    // is rolled, since Fabric collects trade factories before configs load.
    public static void register() {

        add(1, () -> cloneStack(ITEMS.get(ID_AMARANTH), 20), () -> cloneStack(Items.EMERALD), 16, 2, 0.05F);
        add(1, () -> cloneStack(ITEMS.get(ID_BARLEY), 20), () -> cloneStack(Items.EMERALD), 16, 2, 0.05F);
        add(1, () -> cloneStack(ITEMS.get(ID_CORN), 22), () -> cloneStack(Items.EMERALD), 16, 2, 0.05F);
        add(1, () -> cloneStack(ITEMS.get(ID_ONION), 24), () -> cloneStack(Items.EMERALD), 16, 2, 0.05F);
        add(1, () -> cloneStack(ITEMS.get(ID_RADISH), 22), () -> cloneStack(Items.EMERALD), 16, 2, 0.05F);
        add(1, () -> cloneStack(ITEMS.get(ID_RICE), 20), () -> cloneStack(Items.EMERALD), 16, 2, 0.05F);
        add(1, () -> cloneStack(ITEMS.get(ID_SADIROOT), 12), () -> cloneStack(Items.EMERALD), 16, 2, 0.05F);
        add(1, () -> cloneStack(ITEMS.get(ID_SPINACH), 15), () -> cloneStack(Items.EMERALD), 16, 2, 0.05F);

        add(1, () -> cloneStack(ITEMS.get(ID_BELL_PEPPER), 23), () -> cloneStack(Items.EMERALD), 16, 2, 0.05F);
        add(1, () -> cloneStack(ITEMS.get(ID_EGGPLANT), 20), () -> cloneStack(Items.EMERALD), 16, 2, 0.05F);
        add(1, () -> cloneStack(ITEMS.get(ID_GREEN_BEAN), 22), () -> cloneStack(Items.EMERALD), 16, 2, 0.05F);
        add(1, () -> cloneStack(ITEMS.get(ID_PEANUT), 18), () -> cloneStack(Items.EMERALD), 16, 2, 0.05F);
        add(1, () -> cloneStack(ITEMS.get(ID_STRAWBERRY), 24), () -> cloneStack(Items.EMERALD), 16, 2, 0.05F);
        add(1, () -> cloneStack(ITEMS.get(ID_TOMATO), 22), () -> cloneStack(Items.EMERALD), 16, 2, 0.05F);

        add(2, () -> cloneStack(Items.EMERALD), () -> cloneStack(ITEMS.get(seeds(ID_AMARANTH)), 2), 12, 5, 0.05F);
        add(2, () -> cloneStack(Items.EMERALD), () -> cloneStack(ITEMS.get(seeds(ID_BARLEY)), 2), 12, 5, 0.05F);
        add(2, () -> cloneStack(Items.EMERALD), () -> cloneStack(ITEMS.get(seeds(ID_CORN)), 2), 12, 5, 0.05F);
        add(2, () -> cloneStack(Items.EMERALD), () -> cloneStack(ITEMS.get(seeds(ID_FLAX)), 2), 12, 5, 0.05F);
        add(2, () -> cloneStack(Items.EMERALD), () -> cloneStack(ITEMS.get(seeds(ID_ONION)), 2), 12, 5, 0.05F);
        add(2, () -> cloneStack(Items.EMERALD), () -> cloneStack(ITEMS.get(seeds(ID_RADISH)), 2), 12, 5, 0.05F);
        add(2, () -> cloneStack(Items.EMERALD), () -> cloneStack(ITEMS.get(seeds(ID_RICE)), 2), 12, 5, 0.05F);
        add(2, () -> cloneStack(Items.EMERALD), () -> cloneStack(ITEMS.get(seeds(ID_SADIROOT)), 2), 12, 5, 0.05F);
        add(2, () -> cloneStack(Items.EMERALD), () -> cloneStack(ITEMS.get(seeds(ID_SPINACH)), 2), 12, 5, 0.05F);

        add(2, () -> cloneStack(Items.EMERALD), () -> cloneStack(ITEMS.get(seeds(ID_BELL_PEPPER)), 2), 12, 5, 0.05F);
        add(2, () -> cloneStack(Items.EMERALD), () -> cloneStack(ITEMS.get(seeds(ID_EGGPLANT)), 2), 12, 5, 0.05F);
        add(2, () -> cloneStack(Items.EMERALD), () -> cloneStack(ITEMS.get(seeds(ID_GREEN_BEAN)), 2), 12, 5, 0.05F);
        add(2, () -> cloneStack(Items.EMERALD), () -> cloneStack(ITEMS.get(seeds(ID_PEANUT)), 2), 12, 5, 0.05F);
        add(2, () -> cloneStack(Items.EMERALD), () -> cloneStack(ITEMS.get(seeds(ID_STRAWBERRY)), 2), 12, 5, 0.05F);
        add(2, () -> cloneStack(Items.EMERALD), () -> cloneStack(ITEMS.get(seeds(ID_TOMATO)), 2), 12, 5, 0.05F);

        add(3, () -> cloneStack(ITEMS.get(ID_FROST_MELON), 3), () -> cloneStack(Items.EMERALD, 1), 12, 20, 0.05F);

        add(4, () -> cloneStack(Items.MELON_SEEDS, 2), () -> cloneStack(Items.EMERALD, 4), () -> cloneStack(ITEMS.get(seeds(ID_FROST_MELON)), 2), 8, 15, 0.05F);
    }

    private static void add(int level, Supplier<ItemStack> cost, Supplier<ItemStack> result, int maxUses, int xp, float priceMult) {

        add(level, cost, () -> ItemStack.EMPTY, result, maxUses, xp, priceMult);
    }

    private static void add(int level, Supplier<ItemStack> costA, Supplier<ItemStack> costB, Supplier<ItemStack> result, int maxUses, int xp, float priceMult) {

        Consumer<List<VillagerTrades.ItemListing>> factories = trades -> trades.add((trader, random) -> {
            if (!ThermalCoreConfig.enableVillagerTrades.get()) {
                return null;
            }
            return new MerchantOffer(costA.get(), costB.get(), result.get(), maxUses, xp, priceMult);
        });
        TradeOfferHelper.registerVillagerOffers(VillagerProfession.FARMER, level, factories);
    }

    //    @SubscribeEvent
    //    public static void setupWandererTrades(final WandererTradesEvent event) {
    //
    //        if (!ThermalConfig.enableWandererTrades.get()) {
    //            return;
    //        }
    //        event.getRareTrades().add(new BasicTrade(cloneStack(Items.EMERALD, 8), cloneStack(ITEMS.get(ID_RUBBERWOOD_SAPLING)), 8, 1, 0.05F));
    //    }

}
