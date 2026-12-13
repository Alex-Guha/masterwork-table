/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.neoforge.mixin;

import net.minecraft.world.Container;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * The container NeoForge's wrapper of a vanilla container stands for (1.21.9's transfer API keeps it private): the
 * table counts a stack seen through two storages once by its identity, and undoes a take exactly ({@code setItem})
 */
@Mixin(value = VanillaContainerWrapper.class, remap = false)
public interface VanillaContainerWrapperAccessor {
    @Accessor("container")
    Container masterwork$container();
}
