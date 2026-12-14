/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.recipe;

import com.alexguha.masterwork.config.MasterworkConfig.ExclusiveMode;
import com.alexguha.masterwork.mixin.RecipeManagerAccessor;
import com.alexguha.masterwork.platform.Vanilla;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.HolderLookup;
//? if >=1.21 {
import net.minecraft.core.component.DataComponentPatch;
//?}
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.RecipeManager;
//? if >=1.21.11 {
/*import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
*///?}
//? if >=26.1 {
/*import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.Recipe;
*///?}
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
        return removed.stream().map(Vanilla::id).sorted().toList();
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
                removed.stream().flatMap(recipe -> results(recipe, registries).stream()).map(result -> result.item().toString())
                    .distinct().sorted()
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
        Collection<RecipeHolder<?>> recipes = all(manager);
        List<RecipeHolder<?>> remove = toRemove(vanillaOnly
            ? recipes.stream().filter(holder -> holder.value() instanceof MasterworkRecipe || VANILLA.contains(holder.value().getClass())).toList()
            : recipes, registries, mode);
        if (!remove.isEmpty()) {
            Set<RecipeHolder<?>> gone = Set.copyOf(remove);
            replace(manager, recipes.stream().filter(recipe -> !gone.contains(recipe)).toList(), registries);
        }
        return remove;
    }

    /** Every recipe the manager holds, as it holds them */
    private static Collection<RecipeHolder<?>> all(RecipeManager manager) {
        //? if >=1.21.11 {
        /*return List.copyOf(((RecipeManagerAccessor) manager).masterwork$recipes().values());
        *///?} else if >=1.21 {
        return List.copyOf(((RecipeManagerAccessor) manager).masterwork$byName().values());
        //?} else {
        /*return ((RecipeManagerAccessor) manager).masterwork$byName().values().stream()
            .<RecipeHolder<?>>map(RecipeHolder::of).toList();
        *///?}
    }

    /** The manager holds these recipes instead (on 1.21.2 and later before it builds what the recipe book shows) */
    static void replace(RecipeManager manager, List<RecipeHolder<?>> recipes, HolderLookup.Provider registries) {
        //? if >=26.1 {
        /*// recipes are a registry's elements from 26.1, and the manager's map is built from its lookup: the same lookup,
        // with only these recipes in it
        Set<Recipe<?>> kept = Collections.newSetFromMap(new IdentityHashMap<>());
        recipes.forEach(recipe -> kept.add(recipe.value()));
        RecipeMap map = RecipeMap.create(registries.lookupOrThrow(Registries.RECIPE).filterElements(kept::contains));
        ((RecipeManagerAccessor) manager).masterwork$setRecipes(map);
        ((RecipeManagerAccessor) manager).masterwork$setLearnableRecipes(
            map.values().stream().filter(recipe -> !recipe.value().isSpecial()).toList());
        *///?} else if >=1.21.11 {
        /*((RecipeManagerAccessor) manager).masterwork$setRecipes(RecipeMap.create(recipes));
        *///?} else if >=1.21 {
        manager.replaceRecipes(recipes);
        //?} else {
        /*manager.replaceRecipes(recipes.stream().<net.minecraft.world.item.crafting.Recipe<?>>map(RecipeHolder::value).toList());
        *///?}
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
        List<Made> exclusive = new ArrayList<>();
        for (RecipeHolder<?> holder : recipes) {
            if (holder.value() instanceof MasterworkRecipe recipe && (mode == ExclusiveMode.ALWAYS || recipe.exclusive())) {
                //? if >=26.1 {
                /*exclusive.add(new Made(recipe.result().item().value(), recipe.result().components()));
                *///?} else {
                exclusive.add(Made.of(recipe.result()));
                //?}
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
            List<Made> results = results(holder, registries);
            if (results.stream().anyMatch(result -> exclusive.stream().anyMatch(ours -> ours.madeBy(result)))) {
                remove.add(holder);
            }
        }
        return remove;
    }

    /** What a recipe makes, as exclusivity compares it: the item, and the components set on top of the item's own */
    //? if <1.21 {
    /*/^* On 1.20.1 an item's data is its tag ^/
    private record Made(Item item, net.minecraft.nbt.CompoundTag components) {
        static Made of(ItemStack stack) {
            return new Made(stack.getItem(), com.alexguha.masterwork.legacy.Items.ownTag(stack));
        }

        boolean madeBy(Made result) {
            return result.item == item && (components == null || components.equals(result.components));
        }
    }
    *///?} else {
    private record Made(Item item, DataComponentPatch components) {
        static Made of(ItemStack stack) {
            return new Made(stack.getItem(), stack.getComponentsPatch());
        }

        /** Whether a recipe making {@code result} makes what this, our recipe's result, is */
        boolean madeBy(Made result) {
            return result.item == item && (components.isEmpty() || components.equals(result.components));
        }
    }
    //?}

    /**
     * A recipe's results, none when it has none to tell or fails to (some mods' recipes throw). From 1.21.2 a recipe
     * tells its result only through its displays (what the recipe book shows), and a recipe without one tells none
     */
    private static List<Made> results(RecipeHolder<?> holder, HolderLookup.Provider registries) {
        try {
            //? if >=26.1 {
            /*ContextMap.Builder builder = ContextMap.builder();
            if (registries instanceof RegistryAccess access) {
                builder.set(SlotDisplayContext.REGISTRIES, access);
            }
            ContextMap context = builder.buildAndValidate(SlotDisplayContext.CONTEXT);
            *///?} else if >=1.21.11 {
            /*ContextMap context = new ContextMap.Builder().withParameter(SlotDisplayContext.REGISTRIES, registries)
                .create(SlotDisplayContext.CONTEXT);
            *///?}
            //? if >=1.21.11 {
            /*List<Made> results = new ArrayList<>();
            holder.value().display().forEach(display -> resolve(display.result(), context, results));
            return results.stream().filter(result -> result.item() != Items.AIR).toList();
            *///?} else if >=1.21 {
            ItemStack result = holder.value().getResultItem(registries);
            return result == null || result.isEmpty() ? List.of() : List.of(Made.of(result));
            //?} else {
            /*ItemStack result = holder.value().getResultItem(registries instanceof net.minecraft.core.RegistryAccess access
                ? access : net.minecraft.core.RegistryAccess.EMPTY);
            return result == null || result.isEmpty() ? List.of() : List.of(Made.of(result));
            *///?}
        } catch (RuntimeException e) {
            return List.of();
        }
    }
    //? if >=26.1 {

    /*/^*
     * What a recipe's result display stands for. A fixed result is read as it is written: a stack can't be made of it
     * before items get their components, which comes after exclusivity's passes when a world loads. Other displays (a
     * mod's own) are asked for their stacks, which may fail then.
     ^/
    private static void resolve(SlotDisplay display, ContextMap context, List<Made> results) {
        if (display instanceof SlotDisplay.ItemStackSlotDisplay stack) {
            results.add(new Made(stack.stack().item().value(), stack.stack().components()));
        } else if (display instanceof SlotDisplay.ItemSlotDisplay item) {
            results.add(new Made(item.item().value(), DataComponentPatch.EMPTY));
        } else if (display instanceof SlotDisplay.Composite composite) {
            composite.contents().forEach(content -> resolve(content, context, results));
        } else {
            display.resolveForStacks(context).forEach(stack -> results.add(Made.of(stack)));
        }
    }
    *///?} else if >=1.21.11 {

    /*/^* What a recipe's result display stands for ^/
    private static void resolve(SlotDisplay display, ContextMap context, List<Made> results) {
        display.resolveForStacks(context).forEach(stack -> results.add(Made.of(stack)));
    }
    *///?}
}
