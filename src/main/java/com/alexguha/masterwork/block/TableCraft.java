/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.block;

import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.storage.PlayerInventorySource;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

/**
 * A craft the table is working on, or has finished for a crafter who wasn't there to take it. Its ingredients are
 * already taken; the crafter gets {@code result} when the draw-in ends ({@code finishAt}, in game time).
 *
 * @param ingredients what was taken, for the {@code minecraft:recipe_crafted} trigger
 * @param grid        the table's ghosts at the craft, for the loader's crafted event
 */
public record TableCraft(UUID crafter, ResourceLocation recipe, ItemStack result, List<ItemStack> ingredients,
                         List<ItemStack> grid, long finishAt) {
    public static final Codec<TableCraft> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        UUIDUtil.CODEC.fieldOf("crafter").forGetter(TableCraft::crafter),
        ResourceLocation.CODEC.fieldOf("recipe").forGetter(TableCraft::recipe),
        ItemStack.CODEC.fieldOf("result").forGetter(TableCraft::result),
        ItemStack.CODEC.listOf().fieldOf("ingredients").forGetter(TableCraft::ingredients),
        ItemStack.OPTIONAL_CODEC.listOf().fieldOf("grid").forGetter(TableCraft::grid),
        Codec.LONG.fieldOf("finish_at").forGetter(TableCraft::finishAt)
    ).apply(instance, TableCraft::new));

    /** {@code ingredients} split into stacks a save can hold (at most 99 each) */
    public static List<ItemStack> savable(List<ItemStack> stacks) {
        List<ItemStack> split = new ArrayList<>();
        for (ItemStack stack : stacks) {
            ItemStack rest = stack.copy();
            while (!rest.isEmpty()) {
                split.add(rest.split(Math.min(99, rest.getMaxStackSize())));
            }
        }
        return split;
    }

    /** Gives the result to the crafter and fires what a crafting table's result slot does */
    public void deliver(ServerPlayer player, BlockPos table) {
        ItemStack given = result.copy();
        CriteriaTriggers.RECIPE_CRAFTED.trigger(player, recipe, ingredients);
        given.onCraftedBy(player.level(), player, given.getCount());   // also counts it in the "crafted" statistic
        MasterworkTable.platform().fireItemCrafted(player, given, new SimpleContainer(grid.toArray(ItemStack[]::new)));
        player.level().playSound(null, table, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
        ItemStack rest = new PlayerInventorySource(player.getInventory()).insert(given);
        if (!rest.isEmpty()) {
            player.drop(rest, false);   // at the player's feet, as a crafting table does with a full inventory
        }
    }
}
