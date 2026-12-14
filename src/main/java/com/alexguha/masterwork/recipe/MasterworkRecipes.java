/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.recipe;

import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.platform.Platform;
import com.alexguha.masterwork.platform.Vanilla;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
//? if >=26.1 {
/*import com.alexguha.masterwork.mixin.RecipeManagerAccessor;
import com.mojang.logging.LogUtils;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
*///?}

/** The Masterwork recipe type and its serializer, both {@code masterwork:crafting}. */
public final class MasterworkRecipes {
    public static final String NAME = "crafting";

    public static Supplier<RecipeType<MasterworkRecipe>> TYPE;
    public static Supplier<RecipeSerializer<MasterworkRecipe>> SERIALIZER;

    private MasterworkRecipes() {
    }

    /** The Masterwork recipe with this id, if there is one */
    public static Optional<RecipeHolder<MasterworkRecipe>> byId(RecipeManager recipes, ResourceLocation id) {
        return Vanilla.recipe(recipes, id)
            .filter(recipe -> recipe.value() instanceof MasterworkRecipe)
            .map(recipe -> Vanilla.holder(id, (MasterworkRecipe) recipe.value()));
    }

    //? if >=26.1 {
    /*/^*
     * Leaves out the recipes whose result can't be made, as recipes failed to load before 26.1 (a count over the item's
     * stack size, components it can't have): a stack is checked only when it is made, and items get their components
     * after recipes load. A craft would make nothing of its ingredients. Run once they have them, at every load.
     ^/
    public static void dropUnmakeable(RecipeManager manager, HolderLookup.Provider registries) {
        List<RecipeHolder<?>> recipes = List.copyOf(((RecipeManagerAccessor) manager).masterwork$recipes().values());
        List<RecipeHolder<?>> kept = recipes.stream().filter(holder -> {
            if (!(holder.value() instanceof MasterworkRecipe recipe)) {
                return true;
            }
            var result = recipe.result();
            return ItemStack.validateStrict(new ItemStack(result.item(), result.count(), result.components())).ifError(error ->
                LogUtils.getLogger().error("Couldn't load Masterwork recipe {}: its result can't be made: {}",
                    Vanilla.id(holder), error.message())).isSuccess();
        }).toList();
        if (kept.size() < recipes.size()) {
            Exclusivity.replace(manager, kept, registries);
        }
    }

    *///?}
    public static void register(Platform platform) {
        TYPE = platform.register(Registries.RECIPE_TYPE, NAME,
            () -> new RecipeType<MasterworkRecipe>() {
                @Override
                public String toString() {
                    return MasterworkTable.MODID + ":" + NAME;
                }
            });
        SERIALIZER = platform.register(Registries.RECIPE_SERIALIZER, NAME, MasterworkRecipe::serializer);
    }
}
