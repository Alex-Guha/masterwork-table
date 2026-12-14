/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.gametest.fabric;

import com.alexguha.masterwork.fabric.StorageSource;
import com.alexguha.masterwork.gametest.Templates;
import com.alexguha.masterwork.storage.ItemSource;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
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
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Fabric's storage source over a container that says per face what it gives (docs/lessons/storage.md, Fabric) */
public class FabricStorageTests {
    // public: Fabric's GameTest runner makes one
    public FabricStorageTests() {
    }

    /** Two slots every face lists, of which only slot 1 lets anything out (a safe's slot 0, a machine's input) */
    private static final class Faced extends SimpleContainer implements WorldlyContainer {
        int changes;

        Faced() {
            super(2);
        }

        @Override
        public void setChanged() {
            super.setChanged();
            changes++;
        }

        @Override
        public int[] getSlotsForFace(Direction face) {
            return new int[] {0, 1};
        }

        @Override
        public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction face) {
            return true;
        }

        @Override
        public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction face) {
            return slot == 1;
        }
    }

    @GameTest(template = Templates.EMPTY)
    public void onlyWhatSomeFaceGivesCounts(GameTestHelper helper) {
        Faced container = new Faced();
        container.setItem(0, new ItemStack(Items.DIAMOND, 5));
        container.setItem(1, new ItemStack(Items.EMERALD, 5));
        ItemSource source = new StorageSource(InventoryStorage.of(container, null), BlockPos.ZERO, container);
        helper.assertFalse(source.gives(0), "a slot no face gives from is not counted");
        helper.assertTrue(source.take(0, 5).isEmpty(), "nor taken from");
        helper.assertTrue(container.getItem(0).getCount() == 5, "the diamonds stay");
        helper.assertTrue(source.gives(1), "a slot a face gives from counts");
        ItemStack taken = source.take(1, 2);
        helper.assertTrue(taken.is(Items.EMERALD) && taken.getCount() == 2, "and is taken from");
        helper.succeed();
    }

    @GameTest(template = Templates.EMPTY)
    public void restoreTellsTheContainer(GameTestHelper helper) {
        Faced container = new Faced();
        container.setItem(1, new ItemStack(Items.EMERALD, 5));
        ItemSource source = new StorageSource(InventoryStorage.of(container, null), BlockPos.ZERO, container);
        ItemStack taken = source.take(1, 2);
        int before = container.changes;
        helper.assertTrue(source.restore(1, container.getItem(1).copy(), taken), "the take is undone");
        helper.assertTrue(container.getItem(1).getCount() == 5, "the slot holds what it held");
        helper.assertTrue(container.changes > before, "the container is told it changed");
        helper.succeed();
    }
}
