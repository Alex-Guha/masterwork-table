/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.neoforge.mixin;

import net.minecraft.core.Direction;
import net.minecraft.world.WorldlyContainer;
import net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The container and side of NeoForge's wrapper of a worldly container (furnaces, brewing stands, shulker boxes) */
@Mixin(value = WorldlyContainerWrapper.class, remap = false)
public interface WorldlyContainerWrapperAccessor {
    @Accessor("container")
    WorldlyContainer masterwork$container();

    @Accessor("side")
    @Nullable Direction masterwork$side();
}
