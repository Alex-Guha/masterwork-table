/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.block;

import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.advancement.MasterworkTriggers;
import com.alexguha.masterwork.storage.Extraction;
import com.alexguha.masterwork.storage.PlayerInventorySource;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * A craft the table is working on, or has finished for a crafter who wasn't there to take it. Its ingredients are
 * already taken; the crafter gets {@code result} when the draw-in ends ({@code finishAt}, in game time). Cancelled,
 * it gives every ingredient back where it came from.
 *
 * @param session the server run it started in: a craft the game stopped in the middle of is cancelled, not finished
 * @param taken   what was taken from where, in stacks a save can hold
 * @param grid    the table's ghosts at the craft, for the loader's crafted event
 * @param levels  the experience levels the craft spent, given back if it is cancelled
 * @param at      where the table stood when the craft started: a table moved since (a ship assembled, a block
 *                swapper) gives nothing back to the storage at the recorded positions, which are no longer its own
 */
public record TableCraft(UUID crafter, UUID session, ResourceLocation recipe, ItemStack result, List<Taken> taken,
                         List<ItemStack> grid, long finishAt, int levels, Optional<GlobalPos> at) {
    /**
     * Items taken from one slot: of the block at {@code from}, or of the crafter's inventory when it is empty. A save
     * holds stacks of at most 99, so a bigger take is split into several. Nothing goes back to an {@code endless} slot
     * (a creative storage, which still holds as much).
     */
    public record Taken(Optional<BlockPos> from, int slot, ItemStack stack, boolean endless) {
        public static final Codec<Taken> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BlockPos.CODEC.optionalFieldOf("from").forGetter(Taken::from),
            Codec.INT.fieldOf("slot").forGetter(Taken::slot),
            ItemStack.CODEC.fieldOf("stack").forGetter(Taken::stack),
            Codec.BOOL.optionalFieldOf("endless", false).forGetter(Taken::endless)
        ).apply(instance, Taken::new));

        public static List<Taken> of(List<Extraction.Taken> journal) {
            List<Taken> taken = new ArrayList<>();
            for (Extraction.Taken one : journal) {
                ItemStack rest = one.stack().copy();
                while (!rest.isEmpty()) {
                    taken.add(new Taken(Optional.ofNullable(one.source().pos()), one.slot(),
                        rest.split(Math.min(99, rest.getMaxStackSize())), one.endless()));
                }
            }
            return taken;
        }
    }

    public static final Codec<TableCraft> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        UUIDUtil.CODEC.fieldOf("crafter").forGetter(TableCraft::crafter),
        UUIDUtil.CODEC.fieldOf("session").forGetter(TableCraft::session),
        ResourceLocation.CODEC.fieldOf("recipe").forGetter(TableCraft::recipe),
        ItemStack.CODEC.fieldOf("result").forGetter(TableCraft::result),
        Taken.CODEC.listOf().fieldOf("taken").forGetter(TableCraft::taken),
        ItemStack.OPTIONAL_CODEC.listOf().fieldOf("grid").forGetter(TableCraft::grid),
        Codec.LONG.fieldOf("finish_at").forGetter(TableCraft::finishAt),
        Codec.INT.optionalFieldOf("levels", 0).forGetter(TableCraft::levels),
        GlobalPos.CODEC.optionalFieldOf("at").forGetter(TableCraft::at)
    ).apply(instance, TableCraft::new));

    private static final Map<MinecraftServer, UUID> SESSIONS = new WeakHashMap<>();

    /** This run of the server: a new one each time a world is opened or a server started */
    public static UUID session(MinecraftServer server) {
        return SESSIONS.computeIfAbsent(server, key -> UUID.randomUUID());
    }

    /** Whether the table is still where the craft started (true for a craft saved before tables recorded it) */
    public boolean startedAt(Level level, BlockPos table) {
        return at.map(start -> start.dimension() == level.dimension() && start.pos().equals(table)).orElse(true);
    }

    /** Gives the result to the crafter and fires what a crafting table's result slot does */
    public void deliver(ServerPlayer player, BlockPos table) {
        ItemStack given = result.copy();
        CriteriaTriggers.RECIPE_CRAFTED.trigger(player, recipe, taken.stream().map(Taken::stack).toList());
        given.onCraftedBy(player.level(), player, given.getCount());   // also counts it in the "crafted" statistic
        MasterworkTriggers.CRAFTED_AT_TABLE.get().trigger(player, recipe, given);
        MasterworkTable.platform().fireItemCrafted(player, given, new SimpleContainer(grid.toArray(ItemStack[]::new)));
        player.level().playSound(null, table, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
        ItemStack rest = new PlayerInventorySource(player.getInventory()).insert(given);
        if (!rest.isEmpty()) {
            player.drop(rest, false);   // at the player's feet, as a crafting table does with a full inventory
        }
    }
}
