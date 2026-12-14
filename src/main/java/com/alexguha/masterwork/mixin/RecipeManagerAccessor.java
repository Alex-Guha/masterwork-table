/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.mixin;

import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
//? if >=1.21.11 {
/*import net.minecraft.world.item.crafting.RecipeMap;
*///?}
//? if >=26.1 {
/*import java.util.Collection;
import org.spongepowered.asm.mixin.Mutable;
*///?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Every loaded recipe, as the manager holds them: other mods may filter what {@code getRecipes()} returns (stage mods
 * hide locked recipes there), and exclusivity rebuilds the manager from what it reads
 */
@Mixin(RecipeManager.class)
public interface RecipeManagerAccessor {
    //? if >=26.1 {
    /*@Accessor("recipes")
    RecipeMap masterwork$recipes();

    @Accessor("recipes")
    @Mutable
    void masterwork$setRecipes(RecipeMap recipes);

    /^* What the recipe book may unlock: every recipe but special ones, worked out with the map ^/
    @Accessor("learnableRecipes")
    @Mutable
    void masterwork$setLearnableRecipes(Collection<RecipeHolder<?>> recipes);
    *///?} else if >=1.21.11 {
    /*@Accessor("recipes")
    RecipeMap masterwork$recipes();

    @Accessor("recipes")
    void masterwork$setRecipes(RecipeMap recipes);
    *///?} else if >=1.21 {
    @Accessor("byName")
    Map<ResourceLocation, RecipeHolder<?>> masterwork$byName();
    //?} else {
    /*@Accessor("byName")
    Map<ResourceLocation, net.minecraft.world.item.crafting.Recipe<?>> masterwork$byName();
    *///?}
}
