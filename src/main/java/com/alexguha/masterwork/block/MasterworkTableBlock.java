/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The Masterwork Table: for now the block and its model, an altar of slab top, pillar and stepped plinth. */
public class MasterworkTableBlock extends Block {
    public static final MapCodec<MasterworkTableBlock> CODEC = simpleCodec(MasterworkTableBlock::new);

    /** The model's seven elements (assets/masterwork/models/block/masterwork_table.json), bottom to top */
    private static final VoxelShape SHAPE = Shapes.or(
        box(0, 0, 0, 16, 2, 16),     // base
        box(1, 2, 1, 15, 4, 15),     // step
        box(2, 4, 2, 14, 5, 14),     // lower obsidian ring
        box(3, 5, 3, 13, 11, 13),    // pillar
        box(2, 11, 2, 14, 12, 14),   // upper obsidian ring
        box(1, 12, 1, 15, 13, 15),   // under the slab
        box(0, 13, 0, 16, 16, 16));  // slab

    public MasterworkTableBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
