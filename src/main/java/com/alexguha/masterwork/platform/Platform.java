/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.platform;

import com.mojang.brigadier.CommandDispatcher;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.ItemLike;

/**
 * What the common code needs from the mod loader. Each loader's entry point implements it and hands it to
 * {@link com.alexguha.masterwork.MasterworkTable#init} at startup, before anything is registered.
 */
public interface Platform {
    /**
     * Registers what {@code factory} makes as {@code masterwork:<name>} in {@code registry}, when the loader registers
     * that registry. Call during {@code init}; the returned supplier gives the object once it is registered.
     */
    <T, I extends T> Supplier<I> register(ResourceKey<Registry<T>> registry, String name, Supplier<I> factory);

    /** Lists {@code item} in the creative tab {@code tab}, right after {@code after} (at the end if the tab lacks it). */
    void addToCreativeTab(ResourceKey<CreativeModeTab> tab, ItemLike after, Supplier<? extends ItemLike> item);

    /** Adds commands: {@code commands} is given the server's command dispatcher each time the server builds its commands. */
    void registerCommands(Consumer<CommandDispatcher<CommandSourceStack>> commands);
}
