/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.mixin;

import net.minecraft.core.NonNullList;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** A container's own list on 1.20.1, which keeps it private (later: {@code getItems}). Listed by the Forge build */
@Mixin(SimpleContainer.class)
public interface SimpleContainerAccessor {
    @Accessor("items")
    NonNullList<ItemStack> masterwork$items();
}
