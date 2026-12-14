/*
 * Mekanism 1.19.2 port - Fabric loader adapter.
 * Copyright (c) 2026 Mekanism 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package ports.mekanism.fabric;

import java.util.Set;
import mekanism.api.Action;
import mekanism.api.energy.IStrictEnergyHandler;
import mekanism.api.capabilities.LazyOptional;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.integration.energy.teamreborn.TREnergyIntegration;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import team.reborn.energy.api.EnergyStorage;

/**
 * Registers Mekanism's Team Reborn Energy storages ({@link Capabilities#ENERGY}, see {@link TREnergyIntegration}) with
 * Team Reborn Energy's lookups, and finds other mods' storages for Mekanism. Block entities are registered directly. Items
 * that expose energy are registered as {@link EnergyStorage#ITEM}.
 */
final class FabricEnergy {

    private FabricEnergy() {
    }

    static void registerBlockEntityLookups(BlockEntityType<?>... types) {
        EnergyStorage.SIDED.registerForBlockEntities((blockEntity, side) -> blockEntity.getCapability(Capabilities.ENERGY, side).orElse(null), types);
    }

    /**
     * Exposes the port's own energy items. Other mods' items are left to their own providers; looking them up here would
     * call back into {@link #foreignEnergy(ContainerItemContext)}.
     */
    static void registerItemLookups(Set<String> namespaces) {
        Set<String> mods = Set.copyOf(namespaces);
        EnergyStorage.ITEM.registerFallback((stack, context) -> owned(mods, stack)
              && stack.getCapability(Capabilities.ENERGY).isPresent() ? new ItemEnergyStorage(context) : null);
    }

    private static boolean owned(Set<String> namespaces, ItemStack stack) {
        return !stack.isEmpty() && namespaces.contains(Registry.ITEM.getKey(stack.getItem()).getNamespace());
    }

    static LazyOptional<EnergyStorage> foreignEnergy(BlockEntity blockEntity, Direction side) {
        EnergyStorage storage = EnergyStorage.SIDED.find(blockEntity.getLevel(), blockEntity.getBlockPos(), blockEntity.getBlockState(), blockEntity, side);
        return storage == null ? LazyOptional.empty() : LazyOptional.of(() -> storage);
    }

    static LazyOptional<EnergyStorage> foreignEnergy(ContainerItemContext context) {
        EnergyStorage storage = context.find(EnergyStorage.ITEM);
        return storage == null ? LazyOptional.empty() : LazyOptional.of(() -> storage);
    }

    /**
     * One of the port's energy items as a Team Reborn Energy storage. Mekanism's item handlers change the stack
     * immediately, so the change is applied to a copy of the stack and exchanged into the context; aborting the
     * transaction drops the copy.
     */
    private static final class ItemEnergyStorage implements EnergyStorage {

        private final ContainerItemContext context;

        private ItemEnergyStorage(ContainerItemContext context) {
            this.context = context;
        }

        @Override
        public boolean supportsInsertion() {
            Opened opened = open();
            return opened != null && opened.storage().supportsInsertion();
        }

        @Override
        public long insert(long maxAmount, TransactionContext transaction) {
            Opened opened = open();
            if (opened == null || maxAmount <= 0 || !opened.storage().supportsInsertion()) {
                return 0;
            }
            long accepted = TREnergyIntegration.insert(opened.handler(), maxAmount, Action.EXECUTE);
            return accepted > 0 && FabricTransfer.commitItem(context, opened.stack(), transaction) ? accepted : 0;
        }

        @Override
        public boolean supportsExtraction() {
            Opened opened = open();
            return opened != null && opened.storage().supportsExtraction();
        }

        @Override
        public long extract(long maxAmount, TransactionContext transaction) {
            Opened opened = open();
            if (opened == null || maxAmount <= 0 || !opened.storage().supportsExtraction()) {
                return 0;
            }
            long accepted = TREnergyIntegration.extract(opened.handler(), maxAmount, Action.EXECUTE);
            return accepted > 0 && FabricTransfer.commitItem(context, opened.stack(), transaction) ? accepted : 0;
        }

        @Override
        public long getAmount() {
            Opened opened = open();
            return opened == null ? 0 : opened.storage().getAmount();
        }

        @Override
        public long getCapacity() {
            Opened opened = open();
            return opened == null ? 0 : opened.storage().getCapacity();
        }

        private Opened open() {
            if (context.getItemVariant().isBlank()) {
                return null;
            }
            int count = FabricTransfer.clampToInt(context.getAmount());
            if (count <= 0) {
                return null;
            }
            ItemStack stack = context.getItemVariant().toStack(count);
            IStrictEnergyHandler handler = stack.getCapability(Capabilities.STRICT_ENERGY).orElse(null);
            EnergyStorage storage = stack.getCapability(Capabilities.ENERGY).orElse(null);
            return handler == null || storage == null ? null : new Opened(stack, handler, storage);
        }

        private record Opened(ItemStack stack, IStrictEnergyHandler handler, EnergyStorage storage) {
        }
    }
}
