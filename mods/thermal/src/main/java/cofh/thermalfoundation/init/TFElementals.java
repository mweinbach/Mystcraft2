package cofh.thermalfoundation.init;

import cofh.lib.config.ConfigBuilder;
import cofh.core.config.IBaseConfig;
import cofh.lib.util.RegistryObject;
import cofh.thermalexpansion.compat.emi.TELegacyEmiInfo;
import cofh.thermalexpansion.init.TEConfig;
import cofh.thermalfoundation.ThermalFoundationLegacy;
import cofh.thermalfoundation.fluid.AerotheumFluid;
import cofh.thermalfoundation.fluid.CryotheumFluid;
import cofh.thermalfoundation.fluid.ElementalFluid;
import cofh.thermalfoundation.fluid.ManaFluid;
import cofh.thermalfoundation.fluid.PetrotheumFluid;
import cofh.thermalfoundation.fluid.PyrotheumFluid;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import static cofh.thermalfoundation.ThermalFoundationLegacy.ITEMS;

/**
 * Thermal Foundation 1.12's elemental fluids (Blazing Pyrotheum, Gelid Cryotheum, Zephyrean Aerotheum, Tectonic
 * Petrotheum, Primal Mana: {@code TFFluids}) and their dusts ({@code thermalfoundation:material} 1024-1028, flattened
 * to {@code thermalfoundation:dust_<name>}).
 */
public final class TFElementals {

    public static final PyrotheumFluid PYROTHEUM = new PyrotheumFluid();
    public static final CryotheumFluid CRYOTHEUM = new CryotheumFluid();
    public static final AerotheumFluid AEROTHEUM = new AerotheumFluid();
    public static final PetrotheumFluid PETROTHEUM = new PetrotheumFluid();
    public static final ManaFluid MANA = new ManaFluid();

    public static final List<ElementalFluid> FLUIDS = List.of(PYROTHEUM, CRYOTHEUM, AEROTHEUM, PETROTHEUM, MANA);

    public static final RegistryObject<Item> DUST_PYROTHEUM = dust("pyrotheum", "Pyrotheum", Rarity.RARE);
    public static final RegistryObject<Item> DUST_CRYOTHEUM = dust("cryotheum", "Cryotheum", Rarity.RARE);
    public static final RegistryObject<Item> DUST_AEROTHEUM = dust("aerotheum", "Aerotheum", Rarity.RARE);
    public static final RegistryObject<Item> DUST_PETROTHEUM = dust("petrotheum", "Petrotheum", Rarity.RARE);
    public static final RegistryObject<Item> DUST_MANA = dust("mana", "Mana", Rarity.EPIC);

    private TFElementals() {

    }

    private static RegistryObject<Item> dust(String name, String key, Rarity rarity) {

        return ITEMS.register("dust_" + name, (Supplier<Item>) () -> new Item(new Item.Properties().tab(TFLegacyItems.TAB).rarity(rarity)) {

            @Override
            public String getDescriptionId() {

                return "item.thermalfoundation.material.dust" + key + ".name";
            }
        });
    }

    public static void register() {

        TEConfig.addServer(CONFIG);
        ThermalFoundationLegacy.addPart(new ThermalFoundationLegacy.Part() {

            @Override
            public void commonSetup() {

                FLUIDS.forEach(ElementalFluid::addInteractions);
            }
        });
        TELegacyEmiInfo.add(TFElementals::emiPages);
    }

    /** EMI information pages per fluid, with its bucket and dust: what it does in the world and how it is made. */
    static void emiPages(List<TELegacyEmiInfo.Page> pages) {

        Item[] dusts = {DUST_PYROTHEUM.get(), DUST_CRYOTHEUM.get(), DUST_AEROTHEUM.get(), DUST_PETROTHEUM.get(), DUST_MANA.get()};
        for (int i = 0; i < FLUIDS.size(); i++) {
            ElementalFluid fluid = FLUIDS.get(i);
            List<ItemStack> stacks = new ArrayList<>();
            stacks.add(new ItemStack(fluid.bucket().get()));
            stacks.add(new ItemStack(dusts[i]));
            // Three short pages (blocks, entities, making and uses): EMI does not scroll long information text.
            for (String part : new String[]{"", ".entities", ".source"}) {
                List<Component> text = List.of(Component.translatable("info.thermalfoundation.fluid." + fluid.name() + part));
                String id = "/info/" + fluid.name() + (part.isEmpty() ? "" : "_" + part.substring(1));
                pages.add(new TELegacyEmiInfo.Page(new ResourceLocation(ThermalFoundationLegacy.MOD_ID, id), stacks, text));
            }
        }
    }

    /** 1.12 {@code [Fluid.<Name>]} options of Thermal Foundation's {@code common.cfg}. */
    public static final IBaseConfig CONFIG = new IBaseConfig() {

        private Supplier<Boolean> pyroEffect, pyroFall, cryoEffect, cryoFall, aeroEffect, aeroDissipate, aeroFloat,
                petroEffect, petroExtreme, petroFall, manaEffect, manaFall;
        private Supplier<Integer> aeroMaxHeight;

        @Override
        public void apply(ConfigBuilder builder) {

            builder.push("Fluid");
            builder.push("Pyrotheum");
            pyroEffect = builder.comment("If TRUE, Fluid Pyrotheum will be worse than lava.").define("Effect", true);
            pyroFall = builder.comment("If TRUE, Fluid Pyrotheum Source blocks will gradually fall downwards.").define("Fall", true);
            builder.pop();
            builder.push("Cryotheum");
            cryoEffect = builder.comment("If TRUE, Fluid Cryotheum will be worse than lava, except cold.").define("Effect", true);
            cryoFall = builder.comment("If TRUE, Fluid Cryotheum Source blocks will gradually fall downwards.").define("Fall", true);
            builder.pop();
            builder.push("Aerotheum");
            aeroEffect = builder.comment("If TRUE, Fluid Aerotheum will slow and redirect entities on contact.").define("Effect", true);
            aeroDissipate = builder.comment("If TRUE, Fluid Aerotheum Source blocks will dissipate back into air above a given y-value.").define("Dissipate", true);
            aeroFloat = builder.comment("If TRUE, Fluid Aerotheum Source blocks will gradually float upwards.").define("Float", true);
            aeroMaxHeight = builder.comment("This adjusts the y-value where Fluid Aerotheum will *always* dissipate, if that is enabled.").defineInRange("MaxHeight", 120, 60, 240);
            builder.pop();
            builder.push("Petrotheum");
            petroEffect = builder.comment("If TRUE, Fluid Petrotheum will break apart stone blocks.").define("Effect", true);
            petroExtreme = builder.comment("If TRUE, Fluid Petrotheum will have an EXTREME effect on stone blocks. Fun but not recommended.").define("Extreme", false);
            petroFall = builder.comment("If TRUE, Fluid Petrotheum Source blocks will gradually fall downwards.").define("Fall", true);
            builder.pop();
            builder.push("Mana");
            manaEffect = builder.comment("If TRUE, Fluid Mana will do...things.").define("Effect", true);
            manaFall = builder.comment("If TRUE, Fluid Mana Source blocks will gradually fall downwards.").define("Fall", true);
            builder.pop(2);
        }

        @Override
        public void refresh() {

            PyrotheumFluid.effect = pyroEffect.get();
            PyrotheumFluid.enableSourceFall = pyroFall.get();
            CryotheumFluid.effect = cryoEffect.get();
            CryotheumFluid.enableSourceFall = cryoFall.get();
            AerotheumFluid.effect = aeroEffect.get();
            AerotheumFluid.enableSourceDissipate = aeroDissipate.get();
            AerotheumFluid.enableSourceFloat = aeroFloat.get();
            AerotheumFluid.maxHeight = aeroMaxHeight.get();
            PetrotheumFluid.effect = petroEffect.get();
            PetrotheumFluid.extreme = petroExtreme.get();
            PetrotheumFluid.enableSourceFall = petroFall.get();
            ManaFluid.effect = manaEffect.get();
            ManaFluid.enableSourceFall = manaFall.get();
        }
    };

}
