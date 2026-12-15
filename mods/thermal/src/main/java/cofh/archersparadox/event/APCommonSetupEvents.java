package cofh.archersparadox.event;

import cofh.core.config.IBaseConfig;
import cofh.lib.config.ConfigBuilder;
import net.fabricmc.fabric.api.object.builder.v1.trade.TradeOfferHelper;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;

import java.util.function.Supplier;

import static cofh.archersparadox.ArchersParadox.ITEMS;
import static cofh.archersparadox.init.APIDs.*;

/**
 * Archer's Paradox's Fletcher trades.
 * <p>
 * Port (finished by the port): upstream 1.19's {@code APCommonSetupEvents#setupVillagerTrades} has its body commented
 * out and its config switch missing. The trades are upstream's (the commented body, the same as AP 1.16.5 shipped and
 * AP 1.20.1 ships), registered through Fabric's {@link TradeOfferHelper} in place of Forge's
 * {@code VillagerTradesEvent}, with AP 1.16.5's {@code Enable Fletcher Trades} switch in
 * {@code archers_paradox-server.toml}. The switch is read when a villager rolls its offers, so turning it off stops new
 * offers without a restart (Fabric's helper registers the listings once at startup).
 */
public final class APCommonSetupEvents {

    public static boolean enableFletcherTrades = true;

    private APCommonSetupEvents() {

    }

    public static void setupVillagerTrades() {

        // Novice
        trade(1, 1, 8, ID_TRAINING_ARROW, 8, 16, 1);
        // Apprentice
        trade(2, 1, 4, ID_PRISMARINE_ARROW, 4, 12, 5);
        trade(2, 1, 4, ID_QUARTZ_ARROW, 4, 12, 5);
        trade(2, 1, 4, ID_SLIME_ARROW, 4, 12, 5);
        // Journeyman
        trade(3, 3, 4, ID_BLAZE_ARROW, 4, 12, 10);
        trade(3, 3, 4, ID_FROST_ARROW, 4, 12, 10);
        trade(3, 3, 4, ID_LIGHTNING_ARROW, 4, 12, 10);
        // Expert
        trade(4, 4, 4, ID_CHALLENGE_ARROW, 4, 8, 15);
        // Master
        trade(5, 4, 2, ID_PHANTASMAL_ARROW, 2, 8, 20);
    }

    /**
     * Forge's {@code BasicItemListing(emeralds, arrows, result, maxTrades, xp, 0.05F)}.
     */
    private static void trade(int level, int emeralds, int arrows, String result, int count, int maxTrades, int xp) {

        TradeOfferHelper.registerVillagerOffers(VillagerProfession.FLETCHER, level, factories -> factories.add(listing(emeralds, arrows, result, count, maxTrades, xp)));
    }

    public static VillagerTrades.ItemListing listing(int emeralds, int arrows, String result, int count, int maxTrades, int xp) {

        return (trader, random) -> enableFletcherTrades
                ? new MerchantOffer(new ItemStack(Items.EMERALD, emeralds), new ItemStack(Items.ARROW, arrows), new ItemStack(ITEMS.get(result), count), maxTrades, xp, 0.05F)
                : null;
    }

    // region CONFIG
    public static final IBaseConfig CONFIG = new IBaseConfig() {

        @Override
        public void apply(ConfigBuilder builder) {

            cfgFletcherTrades = builder
                    .comment("If TRUE, trades will be added to Fletcher Villagers.")
                    .define("Enable Fletcher Trades", true);
        }

        @Override
        public void refresh() {

            enableFletcherTrades = cfgFletcherTrades.get();
        }

        private Supplier<Boolean> cfgFletcherTrades;
    };
    // endregion

}
