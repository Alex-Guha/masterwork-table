/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.gametest;

import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.block.MasterworkTableBlock;
import com.alexguha.masterwork.network.DrawIn;
import com.alexguha.masterwork.storage.Extraction;
import com.alexguha.masterwork.storage.ItemSource;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
//? if neoforge && >=1.21.11 {
/*import com.alexguha.masterwork.gametest.neoforge.GameTest;
*///?} else if fabric && >=1.21.11 {
/*import net.fabricmc.fabric.api.gametest.v1.GameTest;
*///?} else {
import net.minecraft.gametest.framework.GameTest;
//?}
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
//? if neoforge && <1.21.11 {
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
//?}
import org.jetbrains.annotations.Nullable;

/** What a craft's draw-in shows: by the spec's tiers, one item, one stack or three stacks per ingredient */
// makeMockServerPlayerInLevel is marked for removal only to say it is for tests
@SuppressWarnings("removal")
//? if neoforge && <1.21.11 {
@GameTestHolder(MasterworkTable.MODID)
@PrefixGameTestTemplate(false)
//?}
public final class DrawInTests {
    private static final BlockPos TABLE = new BlockPos(0, 64, 0);

    // public: Fabric's GameTest runner makes one
    public DrawInTests() {
    }

    /** A source that is only somewhere: the draw-in looks at nothing else */
    private static ItemSource at(@Nullable BlockPos pos) {
        return new ItemSource() {
            public int slots() {
                return 0;
            }

            public ItemStack peek(int slot) {
                return ItemStack.EMPTY;
            }

            public ItemStack take(int slot, int amount) {
                return ItemStack.EMPTY;
            }

            public ItemStack putBack(int slot, ItemStack stack) {
                return stack;
            }

            public Object identity() {
                return this;
            }

            public @Nullable BlockPos pos() {
                return pos;
            }
        };
    }

    private static Extraction.Taken taken(ItemSource source, ItemStack stack, int ingredient) {
        return new Extraction.Taken(source, 0, stack, ingredient, ItemStack.EMPTY, false);
    }

    @GameTest(template = Templates.EMPTY)
    public void tiersByCount(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemSource near = at(TABLE.east(2));
        ItemSource far = at(TABLE.east(6));
        ItemSource farther = at(TABLE.west(7));
        ItemSource own = at(null);
        List<Extraction.Taken> taken = List.of(
            taken(near, new ItemStack(Items.DIAMOND, 3), 0),
            taken(near, new ItemStack(Items.STICK, 30), 1),
            taken(far, new ItemStack(Items.STICK, 40), 1),
            taken(near, new ItemStack(Items.COBBLESTONE, 64), 2),
            taken(near, new ItemStack(Items.COBBLESTONE, 64), 2),
            taken(farther, new ItemStack(Items.COBBLESTONE, 64), 2),
            taken(own, new ItemStack(Items.COBBLESTONE, 100), 2),
            taken(far, new ItemStack(Items.COBBLESTONE, 900), 2));
        DrawIn drawIn = DrawIn.of(TABLE, player, new ItemStack(Items.BEACON), taken, new int[] {4, 0, 8});
        List<DrawIn.Flight> diamonds = drawIn.flights().stream().filter(flight -> flight.item().is(Items.DIAMOND)).toList();
        List<DrawIn.Flight> sticks = drawIn.flights().stream().filter(flight -> flight.item().is(Items.STICK)).toList();
        List<DrawIn.Flight> stone = drawIn.flights().stream().filter(flight -> flight.item().is(Items.COBBLESTONE)).toList();
        helper.assertTrue(diamonds.size() == 1 && diamonds.get(0).item().getCount() == 1 && diamonds.get(0).cell() == 4,
            "3 diamonds, under a stack: one item, onto the ingredient's cell");
        helper.assertTrue(sticks.size() == 1 && sticks.get(0).item().getCount() == 64 && sticks.get(0).from().equals(TABLE.east(6)),
            "70 sticks, a stack to 999: one stack, from the chest that gave most");
        helper.assertTrue(stone.size() == 3 && stone.stream().allMatch(flight -> flight.item().getCount() == 64)
                && stone.stream().map(DrawIn.Flight::from).distinct().count() == 3
                && stone.stream().anyMatch(flight -> flight.entity() == player.getId())
                && stone.stream().noneMatch(flight -> flight.from().equals(TABLE.west(7))),
            "1,192 cobblestone: three stacks, from the three sources that gave most (the player's own among them)");
        helper.assertTrue(drawIn.flights().get(0).from().equals(TABLE.east(2)) || drawIn.flights().get(0).entity() >= 0,
            "nearest first");
        helper.assertTrue(drawIn.ticks() < 100, "a short show: " + drawIn.ticks() + " ticks");
        helper.succeed();
    }

    @GameTest(template = Templates.EMPTY)
    public void gridReadsFromTheFront(GameTestHelper helper) {
        double near = 2.5 / 16;
        double far = 13.5 / 16;
        helper.assertTrue(MasterworkTableBlock.cellCentre(Direction.SOUTH, 0).equals(new Vec3(near, 1, near)),
            "facing south (seen from the south): cell 0 is the north-west corner, far and left");
        helper.assertTrue(MasterworkTableBlock.cellCentre(Direction.NORTH, 0).equals(new Vec3(far, 1, far)),
            "facing north: the south-east corner");
        helper.assertTrue(MasterworkTableBlock.cellCentre(Direction.WEST, 0).equals(new Vec3(far, 1, near)),
            "facing west (seen from the west, looking east): the north-east corner");
        helper.assertTrue(MasterworkTableBlock.cellCentre(Direction.EAST, 2).equals(new Vec3(near, 1, near)),
            "facing east (seen from the east, looking west, north on the right), cell 2 (far right): the north-west corner");
        helper.assertTrue(MasterworkTableBlock.cellCentre(Direction.SOUTH, 4).equals(new Vec3(0.5, 1, 0.5)), "cell 4 the middle");
        helper.succeed();
    }
}
