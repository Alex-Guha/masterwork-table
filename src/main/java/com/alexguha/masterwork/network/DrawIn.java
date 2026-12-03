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

/**
 * Server to the players around a table when a craft starts: what flies from where into which cell of the table's
 * grid. The craft finishes, and the crafter gets the result, when the show ends: {@link #ticks()} after it starts,
 * worked out from this payload alone, so the server and every client agree on it.
 *
 * <p>Timing: the flights start one after another, nearest first, a few ticks apart. Each is a stream of items, one
 * every {@link #ITEM_GAP} ticks, more of them the more is drawn, each taking longer the further it comes from. When the
 * last item has landed the result rises above the table and flies to the crafter.
 */
public record DrawIn(BlockPos table, int crafter, ItemStack result, List<Flight> flights) implements CustomPacketPayload {
    /** The most flights a craft shows: past that, the largest draws */
    public static final int MAX_FLIGHTS = 32;
    public static final int ITEM_GAP = 3;
    /** From the last landing to the result rising */
    public static final int SETTLE_TICKS = 4;
    public static final int RISE_TICKS = 8;
    public static final int TO_CRAFTER_TICKS = 6;

    public static final Type<DrawIn> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(MasterworkTable.MODID, "draw_in"));

    /**
     * {@code count} items of one ingredient from one source: a block at {@code from}, or the crafter's own inventory
     * ({@code entity} is then the crafter's id and {@code from} where they stood). {@code cell} is the grid's cell, 0 to
     * 8, the items land on.
     */
    public record Flight(BlockPos from, int entity, int cell, ItemStack item, long count) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Flight> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, Flight::from,
            ByteBufCodecs.VAR_INT, Flight::entity,
            ByteBufCodecs.VAR_INT, Flight::cell,
            ItemStack.OPTIONAL_STREAM_CODEC, Flight::item,
            ByteBufCodecs.VAR_LONG, Flight::count,
            Flight::new);
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, DrawIn> STREAM_CODEC = StreamCodec.composite(
        BlockPos.STREAM_CODEC, DrawIn::table,
        ByteBufCodecs.VAR_INT, DrawIn::crafter,
        ItemStack.OPTIONAL_STREAM_CODEC, DrawIn::result,
        Flight.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_FLIGHTS)), DrawIn::flights,
        DrawIn::new);

    /**
     * The show of a craft: what was taken, merged by source and ingredient, the {@link #MAX_FLIGHTS} largest kept,
     * nearest first. {@code cells} is the grid's cell for each ingredient.
     */
    public static DrawIn of(BlockPos table, ServerPlayer crafter, ItemStack result, List<Extraction.Taken> taken, int[] cells) {
        record Key(BlockPos from, boolean crafter, int ingredient) {
        }
        Map<Key, Flight> merged = new LinkedHashMap<>();
        for (Extraction.Taken one : taken) {
            BlockPos pos = one.source().pos();
            Key key = new Key(pos == null ? crafter.blockPosition() : pos, pos == null, one.ingredient());
            merged.merge(key,
                new Flight(key.from(), pos == null ? crafter.getId() : -1, cells[one.ingredient()],
                    one.stack().copyWithCount(1), one.stack().getCount()),
                (a, b) -> new Flight(a.from(), a.entity(), a.cell(), a.item(), a.count() + b.count()));
        }
        List<Flight> flights = new ArrayList<>(merged.values());
        flights.sort(Comparator.comparingLong(Flight::count).reversed());
        flights = new ArrayList<>(flights.subList(0, Math.min(MAX_FLIGHTS, flights.size())));
        flights.sort(Comparator.comparingDouble(flight -> flight.from().distSqr(table)));
        return new DrawIn(table, crafter.getId(), result.copy(), flights);
    }

    /** When flight {@code index} starts, in ticks from the craft */
    public int start(int index) {
        int gap = flights.size() <= 1 ? 0 : Mth.clamp(30 / (flights.size() - 1), 1, 4);
        return index * gap;
    }

    /** How many items a flight shows: one for a single item, up to ten for thousands */
    public static int items(long count) {
        return Mth.clamp(1 + (int) (Math.log10(Math.max(1, count)) * 3), 1, 10);
    }

    /** How long each of a flight's items takes to reach the table */
    public int travel(Flight flight) {
        return Mth.clamp(10 + (int) (Math.sqrt(flight.from().distSqr(table)) * 1.5), 12, 30);
    }

    /** When the last item lands, in ticks from the craft */
    public int landed() {
        int last = 0;
        for (int i = 0; i < flights.size(); i++) {
            Flight flight = flights.get(i);
            last = Math.max(last, start(i) + (items(flight.count()) - 1) * ITEM_GAP + travel(flight));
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
