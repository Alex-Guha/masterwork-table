/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.storage;

import com.alexguha.masterwork.platform.Ids;
import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.compat.claims.Claims;
import com.alexguha.masterwork.mixin.BaseContainerBlockEntityAccessor;
import com.alexguha.masterwork.platform.Platform;
import com.alexguha.masterwork.platform.Vanilla;
import net.minecraft.world.LockCode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
//? if >=1.21 {
import net.minecraft.world.RandomizableContainer;
//?}
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

/** Finds the inventories a player may draw from around a table. */
public final class SourceScanner {
    /** Blocks never drawn from, though they hold items: machines and the like. Pack makers can add to it. */
    public static final TagKey<Block> NOT_A_SOURCE =
        TagKey.create(Registries.BLOCK, Ids.of(MasterworkTable.MODID, "not_a_source"));

    private SourceScanner() {
    }

    /**
     * The player's own inventory first, then every storage block in the cube of {@code radius} around {@code centre},
     * nearest first, that the player could open themselves. Storage seen through two blocks (a double chest) is listed
     * once. Only loaded chunks are looked at.
     */
    public static List<ItemSource> scan(ServerPlayer player, BlockPos centre, int radius) {
        ServerLevel level = Vanilla.level(player);
        List<ItemSource> sources = new ArrayList<>();
        Set<Object> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        ItemSource own = new PlayerInventorySource(player.getInventory());
        sources.add(own);
        seen.add(own.identity());
        for (BlockPos pos : storageBlocks(level, centre, radius)) {
            if (!mayOpen(player, level, pos)) {
                continue;
            }
            ItemSource source = MasterworkTable.platform().itemSource(level, pos);
            if (source != null && seen.add(source.identity())) {
                sources.add(source);
            }
        }
        return sources;
    }

    /** The positions in the cube whose block can hold items and isn't {@link #NOT_A_SOURCE}, nearest first */
    private static List<BlockPos> storageBlocks(ServerLevel level, BlockPos centre, int radius) {
        Platform platform = MasterworkTable.platform();
        BlockPos min = centre.offset(-radius, -radius, -radius);
        BlockPos max = centre.offset(radius, radius, radius);
        List<BlockPos> found = new ArrayList<>();
        for (int chunkX = SectionPos.blockToSectionCoord(min.getX()); chunkX <= SectionPos.blockToSectionCoord(max.getX()); chunkX++) {
            for (int chunkZ = SectionPos.blockToSectionCoord(min.getZ()); chunkZ <= SectionPos.blockToSectionCoord(max.getZ()); chunkZ++) {
                // never load a chunk to look in it: storage in unloaded chunks doesn't count
                LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
                if (chunk == null) {
                    continue;
                }
                for (int sectionY = SectionPos.blockToSectionCoord(min.getY()); sectionY <= SectionPos.blockToSectionCoord(max.getY()); sectionY++) {
                    int index = chunk.getSectionIndexFromSectionY(sectionY);
                    if (index < 0 || index >= chunk.getSectionsCount()) {
                        continue;
                    }
                    LevelChunkSection section = chunk.getSection(index);
                    // the section's palette says whether any of its 4,096 blocks could be storage
                    if (section.hasOnlyAir() || !section.maybeHas(state -> platform.mayHoldItems(state.getBlock()))) {
                        continue;
                    }
                    SectionPos sectionPos = SectionPos.of(chunkX, sectionY, chunkZ);
                    for (int x = Math.max(min.getX(), sectionPos.minBlockX()); x <= Math.min(max.getX(), sectionPos.maxBlockX()); x++) {
                        for (int y = Math.max(min.getY(), sectionPos.minBlockY()); y <= Math.min(max.getY(), sectionPos.maxBlockY()); y++) {
                            for (int z = Math.max(min.getZ(), sectionPos.minBlockZ()); z <= Math.min(max.getZ(), sectionPos.maxBlockZ()); z++) {
                                BlockState state = section.getBlockState(x & 15, y & 15, z & 15);
                                if (platform.mayHoldItems(state.getBlock()) && !state.is(NOT_A_SOURCE)) {
                                    found.add(new BlockPos(x, y, z));
                                }
                            }
                        }
                    }
                }
            }
        }
        found.sort(Comparator.comparingDouble(pos -> pos.distSqr(centre)));
        return found;
    }

    /**
     * Whether the player could open the block: not under spawn protection, not locked, and not in a claim that keeps
     * them out. A double chest: both halves, since its storage is one.
     */
    private static boolean mayOpen(ServerPlayer player, ServerLevel level, BlockPos pos) {
        if (!mayOpenHalf(player, level, pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
            return mayOpenHalf(player, level, pos.relative(ChestBlock.getConnectedDirection(state)));
        }
        return true;
    }

    private static boolean mayOpenHalf(ServerPlayer player, ServerLevel level, BlockPos pos) {
        return level.mayInteract(player, pos) && !locked(level, pos) && !unopenedLoot(level, pos)
            && Claims.mayUse(player, level, pos);
    }

    /**
     * A container whose loot hasn't been rolled yet (a dungeon's or a structure's chest no one has opened): reading it
     * would roll the loot then, without the player's luck and the advancements opening it gives. It counts once
     * someone opens it.
     */
    private static boolean unopenedLoot(ServerLevel level, BlockPos pos) {
        //? if <1.21 {
        /*return level.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity container
            && ((com.alexguha.masterwork.mixin.RandomizableContainerAccessor) container).masterwork$lootTable() != null;
        *///?} else {
        return level.getBlockEntity(pos) instanceof RandomizableContainer container && container.getLootTable() != null;
        //?}
    }

    /**
     * Vanilla's lock opens only for a player holding the key in their main hand. Locked containers never count, so
     * the counts don't change with what the player holds.
     */
    private static boolean locked(ServerLevel level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof BaseContainerBlockEntity container
            && !((BaseContainerBlockEntityAccessor) container).masterwork$lockKey().equals(LockCode.NO_LOCK);
    }
}
