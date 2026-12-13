/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.neoforge.mixin;

import net.neoforged.neoforge.transfer.CombinedResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Which handler of a combined one holds an index, and at which of its own (a double chest: one per half) */
@Mixin(value = CombinedResourceHandler.class, remap = false)
public interface CombinedResourceHandlerInvoker {
    @Invoker("getHandlerIndex")
    int masterwork$handlerIndex(int index);

    @Invoker("getHandlerFromIndex")
    ResourceHandler<?> masterwork$handler(int handlerIndex);

    @Invoker("getSlotFromIndex")
    int masterwork$slot(int index, int handlerIndex);
}
