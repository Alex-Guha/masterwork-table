/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.recipe;

import com.alexguha.masterwork.config.MasterworkConfig.ExclusiveMode;
import com.alexguha.masterwork.mixin.RecipeManagerAccessor;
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
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.crafting.SmithingTransformRecipe;
import net.minecraft.world.item.crafting.SmokingRecipe;
import net.minecraft.world.item.crafting.StonecutterRecipe;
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
    private static List<RecipeHolder<?>> removed = List.of();
    /** Whether {@link #removed} holds this load's early pass, for the late one to add to */
    private static boolean early;

    private Exclusivity() {
    }

    public static List<ResourceLocation> removed() {
        return removed.stream().map(RecipeHolder::id).sorted().toList();
    }

    /**
     * The early pass, right after the recipes load and before other mods' reload listeners read them (some value or
     * cache recipes there): only vanilla's own recipe classes, whose results are plain stacks. Other mods' recipes may
     * read item tags for their result, and tags aren't bound yet: asked now, some would remember an empty result.
     */
    public static void applyEarly(RecipeManager manager, HolderLookup.Provider registries, ExclusiveMode mode) {
        removed = remove(manager, registries, mode, true);
        early = true;
    }

    /**
     * The main pass, once item tags are bound (every reload listener has run), before anything is told the data
     * changed: every recipe of another type
     */
    public static void apply(RecipeManager manager, HolderLookup.Provider registries, ExclusiveMode mode) {
        List<RecipeHolder<?>> now = removeFrom(manager, registries, mode);
        List<RecipeHolder<?>> all = new ArrayList<>(early ? removed : List.of());
        all.addAll(now);
        removed = List.copyOf(all);
        early = false;
        if (!removed.isEmpty()) {
            LOGGER.info("Masterwork recipes are the only way to make {}: removed {} other recipe(s) ({} to list them)",
                removed.stream().map(recipe -> result(recipe, registries).getItem().toString()).distinct().sorted()
                    .collect(Collectors.joining(", ")),
                removed.size(), "/masterwork exclusive");
        }
    }

    /** Removes from {@code manager} what exclusivity would, every recipe class, and returns it; records nothing */
    public static List<RecipeHolder<?>> removeFrom(RecipeManager manager, HolderLookup.Provider registries,
                                                   ExclusiveMode mode) {
        return remove(manager, registries, mode, false);
    }

    private static List<RecipeHolder<?>> remove(RecipeManager manager, HolderLookup.Provider registries,
                                                ExclusiveMode mode, boolean vanillaOnly) {
        // the manager's own map, not getRecipes(): another mod may filter that, and the rebuild would drop what it hid
        Collection<RecipeHolder<?>> recipes = List.copyOf(((RecipeManagerAccessor) manager).masterwork$byName().values());
        List<RecipeHolder<?>> remove = toRemove(vanillaOnly
            ? recipes.stream().filter(holder -> holder.value() instanceof MasterworkRecipe || VANILLA.contains(holder.value().getClass())).toList()
            : recipes, registries, mode);
        if (!remove.isEmpty()) {
            Set<RecipeHolder<?>> gone = Set.copyOf(remove);
            manager.replaceRecipes(recipes.stream().filter(recipe -> !gone.contains(recipe)).toList());
        }
        return remove;
    }

    /** Vanilla's recipe classes with a fixed result: exactly these, not other mods' subclasses */
    private static final Set<Class<?>> VANILLA = Set.of(ShapedRecipe.class, ShapelessRecipe.class, SmeltingRecipe.class,
        BlastingRecipe.class, SmokingRecipe.class, CampfireCookingRecipe.class, StonecutterRecipe.class,
        SmithingTransformRecipe.class);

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
