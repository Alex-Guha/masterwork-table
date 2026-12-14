/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.block;

import com.alexguha.masterwork.advancement.MasterworkTriggers;
import com.alexguha.masterwork.menu.MasterworkMenu;
import com.alexguha.masterwork.platform.Vanilla;
//? if <26.1 {
import com.mojang.serialization.MapCodec;
//?}
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** The Masterwork Table: an altar of slab top, pillar and stepped plinth, opening the table's menu. */
public class MasterworkTableBlock extends Block implements EntityBlock {
    private static final Component TITLE = Component.translatable("container.masterwork.masterwork_table");
    private static final Component BUSY = Component.translatable("masterwork.table.busy");

    //? if >=1.21 && <26.1 {
    public static final MapCodec<MasterworkTableBlock> CODEC = simpleCodec(MasterworkTableBlock::new);
    //?}

    /** The model's seven elements (assets/masterwork/models/block/masterwork_table.json), bottom to top */
    private static final VoxelShape SHAPE = Shapes.or(
        box(0, 0, 0, 16, 3, 16),     // base
        box(1, 3, 1, 15, 4, 15),     // step
        box(2, 4, 2, 14, 5, 14),     // lower obsidian ring
        box(3, 5, 3, 13, 11, 13),    // pillar
        box(2, 11, 2, 14, 12, 14),   // upper obsidian ring
        box(1, 12, 1, 15, 13, 15),   // under the slab
        box(0, 13, 0, 16, 16, 16));  // slab

    /** Where the table's front faces: towards the player who placed it. The grid on its top reads from the front. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** The top's cells are 5.5 pixels apart, centred between the gold lines of its texture */
    private static final double CELL_STEP = 5.5 / 16;

    public MasterworkTableBlock(Properties properties) {
        super(properties);
        // south: what tables placed before they had a facing keep, their grid as it was
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    /** The front of a table's state; south for anything else */
    public static Direction facing(BlockState state) {
        return state.hasProperty(FACING) ? state.getValue(FACING) : Direction.SOUTH;
    }

    /**
     * The centre of the grid's cell {@code cell} on the top of a table facing {@code facing}, within the block (0 to 1):
     * as the menu shows the grid to a player standing at the front, row 0 on the far side and column 0 on the left
     */
    public static Vec3 cellCentre(Direction facing, int cell) {
        Direction away = facing.getOpposite();
        Direction right = away.getClockWise();
        int row = cell / 3;
        int column = cell % 3;
        return new Vec3(
            0.5 + (away.getStepX() * (1 - row) + right.getStepX() * (column - 1)) * CELL_STEP,
            1,
            0.5 + (away.getStepZ() * (1 - row) + right.getStepZ() * (column - 1)) * CELL_STEP);
    }

    //? if >=1.21 && <26.1 {
    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }
    //?}

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MasterworkTableBlockEntity(pos, state);
    }

    /**
     * Opens the menu, whatever the player holds (vanilla passes a click with an item on to this), once the table has
     * finished any craft under way; first gives the player what the table finished for them while they were away.
     * Machines that click blocks as a stand-in player (often under their owner's id) get nothing: they can't use the
     * menu, and what waits for the owner must not go into the machine.
     */
    @Override
    //? if <1.21 {
    /*public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
    *///?} else {
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
    //?}
        if (player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof MasterworkTableBlockEntity table) {
            if (!isRealPlayer(serverPlayer)) {
                return InteractionResult.PASS;
            }
            table.deliverWaiting(serverPlayer);
            if (table.busy()) {
                Vanilla.actionBar(player, BUSY);
            } else if (player.openMenu(new SimpleMenuProvider((id, inventory, opener) -> new MasterworkMenu(id, inventory, table), TITLE))
                .isPresent()) {
                MasterworkTriggers.OPENED_TABLE.get().trigger(serverPlayer);
            }
        }
        return Vanilla.used(level);
    }

    /**
     * Whether a player is a connected one, not a machine's stand-in: those are never in the player list, though some
     * carry their owner's id, and not all are the loader's fake players
     */
    public static boolean isRealPlayer(ServerPlayer player) {
        return Vanilla.server(player).getPlayerList().getPlayer(player.getUUID()) == player;
    }

    //? if forge {
    /*/^* Forge 1.20.1 asks a block for its client extensions as it is made (later loaders register them by event) ^/
    @Override
    public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientBlockExtensions> consumer) {
        consumer.accept(com.alexguha.masterwork.forge.client.TableClientExtensions.INSTANCE);
    }

    *///?}
    /** The server ticks a table to finish its crafts; the client has nothing to tick */
    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                           BlockEntityType<T> type) {
        if (level.isClientSide() || type != MasterworkBlocks.TABLE_ENTITY.get()) {
            return null;
        }
        return (tickLevel, pos, tickState, table) -> ((MasterworkTableBlockEntity) table).serverTick();
    }

    //? if <1.21.11 {
    /** The table's block entity is told it goes (from 1.21.5, the block entity's own preRemoveSideEffects) */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof MasterworkTableBlockEntity table) {
            table.removed();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
    //?}
}
