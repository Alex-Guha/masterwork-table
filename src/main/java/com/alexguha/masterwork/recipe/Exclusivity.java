/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.recipe;

import com.alexguha.masterwork.config.MasterworkConfig.ExclusiveMode;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import org.slf4j.Logger;

/**
 * Makes the table the only way to make what its recipes make: after every load of recipes (every mod's, packs' and
 * scripts' changes included), each recipe of another type whose result a Masterwork recipe makes is removed. Matched
 * by item, and by item and components when the Masterwork result sets components (a recipe for one enchanted book
 * removes no other enchanted book's). Other Masterwork recipes are never removed. Best effort: secondary outputs,
 * dynamic recipes and crafting outside the recipe system are out of its reach.
 */
public final class Exclusivity {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** What the last load removed, for {@code /masterwork exclusive} */
    private static List<ResourceLocation> removed = List.of();

    private Exclusivity() {
    }

    public static List<ResourceLocation> removed() {
        return removed;
    }

    public static void apply(RecipeManager manager, HolderLookup.Provider registries, ExclusiveMode mode) {
        List<RecipeHolder<?>> remove = toRemove(manager.getRecipes(), registries, mode);
        removed = remove.stream().map(RecipeHolder::id).sorted().toList();
        if (remove.isEmpty()) {
            return;
        }
        Set<ResourceLocation> ids = Set.copyOf(removed);
        manager.replaceRecipes(manager.getRecipes().stream().filter(recipe -> !ids.contains(recipe.id())).toList());
        LOGGER.info("Masterwork recipes are the only way to make {}: removed {} other recipe(s) ({} to list them)",
            remove.stream().map(recipe -> result(recipe, registries).getItem().toString()).distinct().sorted()
                .collect(Collectors.joining(", ")),
            remove.size(), "/masterwork exclusive");
    }

    /** The recipes exclusivity would remove from {@code recipes} in {@code mode} */
    public static List<RecipeHolder<?>> toRemove(Collection<RecipeHolder<?>> recipes, HolderLookup.Provider registries,
                                                 ExclusiveMode mode) {
        if (mode == ExclusiveMode.NEVER) {
            return List.of();
        }
        List<ItemStack> exclusive = new ArrayList<>();
        for (RecipeHolder<?> holder : recipes) {
            if (holder.value() instanceof MasterworkRecipe recipe && (mode == ExclusiveMode.ALWAYS || recipe.exclusive())) {
                exclusive.add(recipe.result());
            }
        }
        if (exclusive.isEmpty()) {
            return List.of();
        }
        List<RecipeHolder<?>> remove = new ArrayList<>();
        for (RecipeHolder<?> holder : recipes) {
            if (holder.value() instanceof MasterworkRecipe) {
                continue;
            }
            ItemStack result = result(holder, registries);
            if (!result.isEmpty() && exclusive.stream().anyMatch(ours -> makes(ours, result))) {
                remove.add(holder);
            }
        }
        return remove;
    }

    /** Whether a recipe making {@code result} makes what our recipe's {@code ours} is */
    private static boolean makes(ItemStack ours, ItemStack result) {
        return ours.getComponentsPatch().isEmpty() ? result.is(ours.getItem()) : ItemStack.isSameItemSameComponents(ours, result);
    }

    /** A recipe's result, or nothing when it has none to tell or fails to (some mods' recipes throw) */
    private static ItemStack result(RecipeHolder<?> holder, HolderLookup.Provider registries) {
        try {
            ItemStack result = holder.value().getResultItem(registries);
            return result == null ? ItemStack.EMPTY : result;
        } catch (RuntimeException e) {
            return ItemStack.EMPTY;
        }
    }
}
