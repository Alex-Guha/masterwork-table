/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.fabric.mixin;

import net.fabricmc.fabric.api.transfer.v1.item.base.SingleStackStorage;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * The stack a one-stack slot holds itself (a vanilla container's slot: the container's own stack), which Fabric keeps
 * protected: the table counts a stack seen through two storages once by its identity (the two halves of a double chest
 * are two storages over the same stacks), and undoes a take of this tick by setting the slot back exactly, as NeoForge's
 * {@code setStackInSlot} does (a machine's output takes no inserts)
 */
@Mixin(value = SingleStackStorage.class, remap = false)
public interface SingleStackStorageAccessor {
    @Invoker("getStack")
    ItemStack masterwork$getStack();

    @Invoker("setStack")
    void masterwork$setStack(ItemStack stack);
}
