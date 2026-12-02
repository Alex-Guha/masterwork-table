/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.block;

import com.alexguha.masterwork.menu.MasterworkMenu;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The Masterwork Table: an altar of slab top, pillar and stepped plinth, opening the table's menu. */
public class MasterworkTableBlock extends Block implements EntityBlock {
    private static final Component TITLE = Component.translatable("container.masterwork.masterwork_table");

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

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MasterworkTableBlockEntity(pos, state);
    }

    /** Opens the menu, whatever the player holds (vanilla passes a click with an item on to this) */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof MasterworkTableBlockEntity table) {
            player.openMenu(new SimpleMenuProvider((id, inventory, opener) -> new MasterworkMenu(id, inventory, table), TITLE));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
