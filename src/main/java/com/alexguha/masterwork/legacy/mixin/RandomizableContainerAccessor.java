/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.mixin;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * A loot container's loot table on 1.20.1, which keeps it private (later versions have
 * {@code RandomizableContainer.getLootTable}): its loot not yet rolled, it is never a source. Listed in the mixin
 * config by the Forge build (build.forge.gradle.kts)
 */
@Mixin(RandomizableContainerBlockEntity.class)
public interface RandomizableContainerAccessor {
    @Accessor("lootTable")
    ResourceLocation masterwork$lootTable();
}
