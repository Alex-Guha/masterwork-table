/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.network;

import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.storage.Extraction;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Server to the players around a table when a craft starts: what flies from where into which cell of the table's
 * grid. The craft finishes, and the crafter gets the result, when the show ends: {@link #ticks()} after it starts,
 * worked out from this payload alone, so the server and every client agree on it.
 *
 * <p>What flies, by how much of an ingredient the craft draws: under a stack, one item; a stack up to 999, one stack;
 * 1,000 and more, three stacks. Each from the source that gave most of it, the three stacks from the three that gave
 * most. A craft therefore shows at most 27 flights, whatever its counts, and none takes long.
 *
 * <p>Timing: the flights leave one after another, nearest first, a few ticks apart, each taking longer the further it
 * comes from. When the last has landed the result rises above the table and flies to the crafter.
 */
public record DrawIn(BlockPos table, int crafter, ItemStack result, List<Flight> flights) implements CustomPacketPayload {
    /** Nine ingredients of three stacks each */
    public static final int MAX_FLIGHTS = 27;
    /** From the last landing to the result rising */
    public static final int SETTLE_TICKS = 4;
    public static final int RISE_TICKS = 8;
    public static final int TO_CRAFTER_TICKS = 6;
    private static final int THREE_STACKS_FROM = 1000;

    public static final Type<DrawIn> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(MasterworkTable.MODID, "draw_in"));

    /**
     * One thing flying in: {@code item} (one item, or a stack, by its count) from a block at {@code from}, or from the
     * crafter ({@code entity} is then the crafter's id and {@code from} where they stood), onto the grid's cell
     * {@code cell}, 0 to 8. {@code halfBlocks}: how far it comes, in half blocks, measured on the server (where a
     * table on a ship and a crafter beside it are far apart by their positions, and near as players see them).
     */
    public record Flight(BlockPos from, int entity, int cell, ItemStack item, int halfBlocks) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Flight> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, Flight::from,
            ByteBufCodecs.VAR_INT, Flight::entity,
            ByteBufCodecs.VAR_INT, Flight::cell,
            ItemStack.OPTIONAL_STREAM_CODEC, Flight::item,
            ByteBufCodecs.VAR_INT, Flight::halfBlocks,
            Flight::new);
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, DrawIn> STREAM_CODEC = StreamCodec.composite(
        BlockPos.STREAM_CODEC, DrawIn::table,
        ByteBufCodecs.VAR_INT, DrawIn::crafter,
        ItemStack.OPTIONAL_STREAM_CODEC, DrawIn::result,
        Flight.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_FLIGHTS)), DrawIn::flights,
        DrawIn::new);

    /** The show of a craft, from what was taken; {@code cells} is the grid's cell for each ingredient */
    public static DrawIn of(BlockPos table, ServerPlayer crafter, ItemStack result, List<Extraction.Taken> taken, int[] cells) {
        record Source(BlockPos from, int entity) {
        }
        List<Flight> flights = new ArrayList<>();
        for (int ingredient = 0; ingredient < cells.length; ingredient++) {
            // how much each source gave of this ingredient, and an item of it
            Map<Source, Long> given = new LinkedHashMap<>();
            Map<Source, ItemStack> items = new LinkedHashMap<>();
            for (Extraction.Taken one : taken) {
                if (one.ingredient() == ingredient) {
                    BlockPos pos = one.source().pos();
                    Source source = pos == null ? new Source(crafter.blockPosition(), crafter.getId()) : new Source(pos, -1);
                    given.merge(source, (long) one.stack().getCount(), Long::sum);
                    items.putIfAbsent(source, one.stack());
                }
            }
            if (given.isEmpty()) {
                continue;
            }
            long total = given.values().stream().mapToLong(Long::longValue).sum();
            List<Source> largestFirst = given.keySet().stream()
                .sorted(Comparator.comparingLong((Source source) -> given.get(source)).reversed()).toList();
            int stackSize = items.get(largestFirst.get(0)).getMaxStackSize();
            int shown = total < stackSize ? 1 : stackSize;
            int count = total < THREE_STACKS_FROM ? 1 : 3;
            for (int i = 0; i < count; i++) {
                Source source = largestFirst.get(i % largestFirst.size());
                double distance = source.entity() >= 0
                    ? Math.sqrt(crafter.distanceToSqr(Vec3.atCenterOf(table)))
                    : Math.sqrt(source.from().distSqr(table));
                flights.add(new Flight(source.from(), source.entity(), cells[ingredient],
                    items.get(source).copyWithCount(shown), (int) (distance * 2)));
            }
        }
        flights.sort(Comparator.comparingInt(Flight::halfBlocks));
        return new DrawIn(table, crafter.getId(), result.copy(), flights);
    }

    /** When flight {@code index} leaves, in ticks from the craft */
    public int start(int index) {
        int gap = flights.size() <= 1 ? 0 : Mth.clamp(24 / (flights.size() - 1), 1, 4);
        return index * gap;
    }

    /** How long a flight takes to reach the table: about a second from close by, two from the edge of the reach */
    public int travel(Flight flight) {
        return Mth.clamp(14 + flight.halfBlocks(), 18, 40);
    }

    /** When the last flight lands, in ticks from the craft */
    public int landed() {
        int last = 0;
        for (int i = 0; i < flights.size(); i++) {
            last = Math.max(last, start(i) + travel(flights.get(i)));
        }
        return last;
    }

    /** When the result rises from the table */
    public int resultRises() {
        return landed() + SETTLE_TICKS;
    }

    /** The whole show, after which the crafter has the result */
    public int ticks() {
        return resultRises() + RISE_TICKS + TO_CRAFTER_TICKS;
    }

    @Override
    public Type<DrawIn> type() {
        return TYPE;
    }
}
