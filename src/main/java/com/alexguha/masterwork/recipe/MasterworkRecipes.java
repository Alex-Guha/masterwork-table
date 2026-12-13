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
import net.minecraft.world.item.crafting.RecipeType;

/** The Masterwork recipe type and its serializer, both {@code masterwork:crafting}. */
public final class MasterworkRecipes {
    public static final String NAME = "crafting";

    public static Supplier<RecipeType<MasterworkRecipe>> TYPE;
    public static Supplier<MasterworkRecipe.Serializer> SERIALIZER;

    private MasterworkRecipes() {
    }

    /** The Masterwork recipe with this id, if there is one */
    public static Optional<RecipeHolder<MasterworkRecipe>> byId(RecipeManager recipes, ResourceLocation id) {
        return Vanilla.recipe(recipes, id)
            .filter(recipe -> recipe.value() instanceof MasterworkRecipe)
            .map(recipe -> Vanilla.holder(id, (MasterworkRecipe) recipe.value()));
    }

    public static void register(Platform platform) {
        TYPE = platform.register(Registries.RECIPE_TYPE, NAME,
            () -> new RecipeType<MasterworkRecipe>() {
                @Override
                public String toString() {
                    return MasterworkTable.MODID + ":" + NAME;
                }
            });
        SERIALIZER = platform.register(Registries.RECIPE_SERIALIZER, NAME, MasterworkRecipe.Serializer::new);
    }
}
