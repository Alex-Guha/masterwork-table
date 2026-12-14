/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.neoforge.compat.kubejs;

import com.alexguha.masterwork.platform.Ids;
import com.alexguha.masterwork.MasterworkTable;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import dev.latvian.mods.kubejs.recipe.RecipeScriptContext;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponent;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponentType;
import dev.latvian.mods.kubejs.recipe.component.SizedIngredientComponent;
import dev.latvian.mods.kubejs.recipe.component.UniqueIdBuilder;
import dev.latvian.mods.kubejs.recipe.filter.RecipeMatchContext;
import dev.latvian.mods.kubejs.recipe.match.ReplacementMatchInfo;
import dev.latvian.mods.rhino.type.TypeInfo;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

/**
 * KubeJS's {@code masterwork:cell}: a cell of a Masterwork recipe's grid, a sized ingredient or empty. KubeJS's own
 * sized ingredient does everything for a real one ({@code '10000x minecraft:dirt'}, input filters and replacing); this
 * adds the empty cell, {@code {}} in the recipe's JSON, and {@code {}}, {@code null} or {@code ''} in a script. An empty
 * cell is held as a sized ingredient of the empty ingredient.
 */
final class CellComponent implements RecipeComponent<SizedIngredient> {
    static final CellComponent INSTANCE = new CellComponent();
    static final RecipeComponentType<SizedIngredient> TYPE =
        RecipeComponentType.unit(Ids.of(MasterworkTable.MODID, "cell"), INSTANCE);

    private static final SizedIngredient EMPTY_CELL = new SizedIngredient(Ingredient.EMPTY, 1);

    private static final Codec<SizedIngredient> CODEC = new Codec<>() {
        @Override
        public <T> DataResult<Pair<SizedIngredient, T>> decode(DynamicOps<T> ops, T input) {
            boolean empty = ops.getMap(input).result().map(map -> map.entries().findAny().isEmpty()).orElse(false);
            if (empty) {
                return DataResult.success(Pair.of(EMPTY_CELL, ops.empty()));
            }
            return SizedIngredient.NESTED_CODEC.decode(ops, input);
        }

        @Override
        public <T> DataResult<T> encode(SizedIngredient cell, DynamicOps<T> ops, T prefix) {
            return cell.ingredient().isEmpty()
                ? DataResult.success(ops.emptyMap())
                : SizedIngredient.NESTED_CODEC.encode(cell, ops, prefix);
        }
    };

    private CellComponent() {
    }

    private static RecipeComponent<SizedIngredient> sized() {
        return SizedIngredientComponent.SIZED_INGREDIENT.instance();
    }

    @Override
    public RecipeComponentType<?> type() {
        return TYPE;
    }

    @Override
    public Codec<SizedIngredient> codec() {
        return CODEC;
    }

    @Override
    public TypeInfo typeInfo() {
        return sized().typeInfo();
    }

    @Override
    public SizedIngredient wrap(RecipeScriptContext cx, Object from) {
        if (from == null || (from instanceof CharSequence text && text.isEmpty()) || (from instanceof Map<?, ?> map && map.isEmpty())) {
            return EMPTY_CELL;
        }
        return sized().wrap(cx, from);
    }

    @Override
    public boolean hasPriority(RecipeMatchContext cx, Object from) {
        return sized().hasPriority(cx, from);
    }

    @Override
    public boolean matches(RecipeMatchContext cx, SizedIngredient cell, ReplacementMatchInfo match) {
        return !cell.ingredient().isEmpty() && sized().matches(cx, cell, match);
    }

    @Override
    public boolean allowEmpty() {
        return true;
    }

    @Override
    public boolean isEmpty(SizedIngredient cell) {
        return cell.ingredient().isEmpty();
    }

    @Override
    public void buildUniqueId(UniqueIdBuilder builder, SizedIngredient cell) {
        if (!cell.ingredient().isEmpty()) {
            sized().buildUniqueId(builder, cell);
        }
    }

    @Override
    public List<?> spread(SizedIngredient cell) {
        return cell.ingredient().isEmpty() ? List.of() : sized().spread(cell);
    }

    @Override
    public String toString() {
        return "masterwork:cell";
    }
}
