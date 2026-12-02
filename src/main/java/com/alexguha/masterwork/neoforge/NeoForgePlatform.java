/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.neoforge;

import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.platform.Platform;
import com.alexguha.masterwork.storage.ItemSource;
import com.mojang.brigadier.CommandDispatcher;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.Nullable;

/** {@link Platform} on NeoForge: deferred registers, the mod bus's events and the game bus's. */
final class NeoForgePlatform implements Platform {
    private final IEventBus modEventBus;
    private final Map<ResourceKey<?>, DeferredRegister<?>> registers = new HashMap<>();
    /** The blocks with an item handler provider, every mod's: known once every mod has registered its providers */
    private Set<Block> blocksWithItems = Set.of();

    NeoForgePlatform(IEventBus modEventBus) {
        this.modEventBus = modEventBus;
        // the lowest priority, so that it runs after every mod has registered its providers
        modEventBus.addListener(EventPriority.LOWEST, RegisterCapabilitiesEvent.class, event ->
            blocksWithItems = BuiltInRegistries.BLOCK.stream()
                .filter(block -> event.isBlockRegistered(Capabilities.ItemHandler.BLOCK, block))
                .collect(Collectors.toUnmodifiableSet()));
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T, I extends T> Supplier<I> register(ResourceKey<Registry<T>> registry, String name,
                                                 Supplier<I> factory) {
        DeferredRegister<T> register = (DeferredRegister<T>) registers.computeIfAbsent(registry, key -> {
            DeferredRegister<T> created = DeferredRegister.create(registry, MasterworkTable.MODID);
            created.register(modEventBus);
            return created;
        });
        return register.register(name, factory);
    }

    @Override
    public void addToCreativeTab(ResourceKey<CreativeModeTab> tab, ItemLike after, Supplier<? extends ItemLike> item) {
        modEventBus.addListener(BuildCreativeModeTabContentsEvent.class, event -> {
            if (event.getTabKey() != tab) {
                return;
            }
            ItemStack anchor = new ItemStack(after);
            ItemStack stack = new ItemStack(item.get());
            // insertAfter throws when the anchor is missing, which another mod or a pack can arrange
            if (event.getParentEntries().contains(anchor) && event.getSearchEntries().contains(anchor)) {
                event.insertAfter(anchor, stack, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
            } else {
                event.accept(stack);
            }
        });
    }

    @Override
    public void registerCommands(Consumer<CommandDispatcher<CommandSourceStack>> commands) {
        // the game bus, not the mod bus: the server builds its commands at every start and every /reload
        NeoForge.EVENT_BUS.addListener(RegisterCommandsEvent.class, event -> commands.accept(event.getDispatcher()));
    }

    @Override
    public boolean mayHoldItems(Block block) {
        return blocksWithItems.contains(block);
    }

    @Override
    public @Nullable ItemSource itemSource(ServerLevel level, BlockPos pos) {
        IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, null);
        return handler == null ? null : new ItemHandlerSource(handler, pos.immutable());
    }

    @Override
    public boolean testsComponents(Ingredient ingredient) {
        return !ingredient.isSimple();
    }

    @Override
    public ItemStack craftingRemainder(ItemStack item) {
        return item.getCraftingRemainingItem();
    }
}
