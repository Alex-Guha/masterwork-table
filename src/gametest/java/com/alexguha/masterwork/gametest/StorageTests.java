/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.gametest;

import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.recipe.CountedIngredient;
import com.alexguha.masterwork.storage.Allocation;
import com.alexguha.masterwork.storage.Extraction;
import com.alexguha.masterwork.storage.ItemSource;
import com.alexguha.masterwork.storage.SourceScanner;
import java.util.List;
import net.minecraft.core.BlockPos;
//? if neoforge && >=1.21.11 {
/*import com.alexguha.masterwork.gametest.neoforge.GameTest;
*///?} else if fabric && >=1.21.11 {
/*import net.fabricmc.fabric.api.gametest.v1.GameTest;
*///?} else {
import net.minecraft.gametest.framework.GameTest;
//?}
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.AABB;
//? if !fabric && <1.21.11 {
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
//?}

/**
 * Finding storage around a table, counting a recipe's ingredients in it, and taking them out all or nothing. Each test
 * builds its storage in an empty 9×4×9 room around a table position in its middle.
 */
// makeMockServerPlayerInLevel is marked for removal only to say it is for tests
@SuppressWarnings("removal")
//? if !fabric && <1.21.11 {
@GameTestHolder(MasterworkTable.MODID)
@PrefixGameTestTemplate(false)
//?}
public final class StorageTests {
    private static final String ROOM = Templates.ROOM;
    private static final BlockPos TABLE = new BlockPos(4, 1, 4);
    // the cube around the table is exactly the room: tests run side by side, and must not count each other's storage
    private static final int RADIUS = 4;

    // public: Fabric's GameTest runner makes one
    public StorageTests() {
    }

    private static Container place(GameTestHelper helper, BlockPos pos, net.minecraft.world.level.block.Block block,
                                   ItemStack... stacks) {
        helper.setBlock(pos, block);
        Container container = (Container) TestVersions.blockEntity(helper, pos);
        for (int slot = 0; slot < stacks.length; slot++) {
            container.setItem(slot, stacks[slot]);
        }
        return container;
    }

    private static Allocation count(GameTestHelper helper, ServerPlayer player, int radius,
                                    CountedIngredient... ingredients) {
        List<ItemSource> sources = SourceScanner.scan(player, helper.absolutePos(TABLE), radius);
        return Allocation.of(List.of(ingredients), sources);
    }

    private static CountedIngredient of(net.minecraft.world.item.Item item, int count) {
        return new CountedIngredient(Ingredient.of(item), count);
    }

    private static void expectAvailable(GameTestHelper helper, Allocation allocation, int index, long expected,
                                        String what) {
        helper.assertTrue(allocation.available(index) == expected,
            what + ": expected " + expected + " available, counted " + allocation.available(index));
    }

    private static int countIn(Container container, net.minecraft.world.item.Item item) {
        return container.countItem(item);
    }

    /** A storage showing {@code stacks}, which hands them over or, like a machine's input, never does */
    private record Shown(ItemStack[] stacks, boolean gives) implements ItemSource {
        public int slots() { return stacks.length; }
        public ItemStack peek(int slot) { return stacks[slot]; }
        public boolean gives(int slot) { return gives; }
        public ItemStack take(int slot, int amount) { return gives ? stacks[slot].split(amount) : ItemStack.EMPTY; }
        public ItemStack putBack(int slot, ItemStack stack) { return stack; }
        public Object identity() { return this; }
        public BlockPos pos() { return null; }
    }

    /** A storage showing a stack it never hands over when asked for real: the craft falls short */
    private record Vanishing(ItemStack shown) implements ItemSource {
        public int slots() { return 1; }
        public ItemStack peek(int slot) { return shown; }
        public ItemStack take(int slot, int amount) { return ItemStack.EMPTY; }
        public ItemStack putBack(int slot, ItemStack stack) { return stack; }
        public Object identity() { return this; }
        public BlockPos pos() { return null; }
    }

    /** A creative storage: it gives what is asked and still holds as much */
    private record Endless(ItemStack shown) implements ItemSource {
        public int slots() { return 1; }
        public ItemStack peek(int slot) { return shown; }
        public ItemStack take(int slot, int amount) { return shown.copyWithCount(amount); }
        public ItemStack putBack(int slot, ItemStack stack) { return stack; }
        public Object identity() { return this; }
        public BlockPos pos() { return null; }
    }

    /** A storage that keeps its slots packed, full stacks first, as Create's toolbox does after every take */
    private static final class Repacking implements ItemSource {
        private final ItemStack item;
        private int total;

        Repacking(ItemStack item, int total) {
            this.item = item;
            this.total = total;
        }

        public int slots() { return 4; }
        public ItemStack peek(int slot) { return item.copyWithCount(Math.max(0, Math.min(64, total - slot * 64))); }
        public ItemStack take(int slot, int amount) {
            int got = Math.min(amount, peek(slot).getCount());
            total -= got;
            return item.copyWithCount(got);
        }
        public ItemStack putBack(int slot, ItemStack stack) {
            total += stack.getCount();
            return ItemStack.EMPTY;
        }
        public Object identity() { return this; }
        public BlockPos pos() { return null; }
    }

    /** Takes from a storage that repacks its slots are real takes: a failed craft gives every item back */
    @GameTest(template = ROOM)
    public void repackingStorageGetsEverythingBack(GameTestHelper helper) {
        ServerPlayer player = TestVersions.mockPlayer(helper);
        Repacking toolbox = new Repacking(new ItemStack(Items.DIAMOND), 200);
        Allocation allocation = Allocation.of(List.of(of(Items.DIAMOND, 70),
                new CountedIngredient(Ingredient.of(Items.EMERALD, Items.LAPIS_LAZULI), 1)),
            List.of(toolbox, new Vanishing(new ItemStack(Items.EMERALD))));
        helper.assertTrue(Extraction.extract(allocation, player, helper.absolutePos(TABLE)).isEmpty(), "the emerald never came");
        helper.assertTrue(toolbox.total == 200, "all 200 diamonds back in the toolbox, not " + toolbox.total);
        helper.assertTrue(player.getInventory().countItem(Items.DIAMOND) == 0 && helper.getLevel().getEntitiesOfClass(
            ItemEntity.class, new AABB(helper.absolutePos(TABLE)).inflate(3)).isEmpty(), "none given or dropped instead");
        helper.succeed();
    }

    /** A furnace's output taken back: into that slot as it was, or to the player; never into its input, to be smelted */
    @GameTest(template = ROOM)
    public void machineOutputNeverReturnsToItsInput(GameTestHelper helper) {
        ServerPlayer player = TestVersions.mockPlayer(helper);
        BlockPos pos = new BlockPos(2, 1, 2);
        Container furnace = place(helper, pos, Blocks.FURNACE);
        furnace.setItem(2, new ItemStack(Items.STONE, 10));
        ItemSource source = MasterworkTable.platform().itemSource(helper.getLevel(), helper.absolutePos(pos));
        Allocation allocation = Allocation.of(List.of(of(Items.STONE, 10),
                new CountedIngredient(Ingredient.of(Items.DIAMOND, Items.EMERALD), 1)),
            List.of(source, new Vanishing(new ItemStack(Items.DIAMOND))));
        helper.assertTrue(Extraction.extract(allocation, player, helper.absolutePos(TABLE)).isEmpty(), "the diamond never came");
        helper.assertTrue(furnace.getItem(2).is(Items.STONE) && furnace.getItem(2).getCount() == 10 && furnace.getItem(0).isEmpty(),
            "a craft failing this tick: the output as it was");
        ItemStack taken = source.take(2, 10);
        helper.assertTrue(Extraction.giveBack(source, 2, taken, player).isEmpty(), "all of it found a place");
        helper.assertTrue(furnace.getItem(0).isEmpty() && player.getInventory().countItem(Items.STONE) == 10,
            "a craft cancelled later: the output slot refuses it, so the player has it, and the input stays empty");
        helper.succeed();
    }

    // 1.20.1 keeps item data in NBT: a caught fish's bucket, a banner's patterns and the keys of mods that later
    // versions' not_contents names hold nothing a craft would lose, as their components don't on 1.21; a mod's other
    // keys do
    //? if <1.21 {
    /*@GameTest(template = ROOM)
    public void harmlessNbtCounts(GameTestHelper helper) {
        ServerPlayer player = TestVersions.mockPlayer(helper);
        ItemStack fish = new ItemStack(Items.AXOLOTL_BUCKET);
        fish.getOrCreateTag().putFloat("Health", 14.0F);
        fish.getOrCreateTag().putInt("Variant", 2);
        fish.getOrCreateTag().putInt("Age", 0);
        ItemStack banner = new ItemStack(Items.WHITE_BANNER);
        CompoundTag pattern = new CompoundTag();
        pattern.putString("Pattern", "cre");
        pattern.putInt("Color", 15);
        net.minecraft.nbt.ListTag patterns = new net.minecraft.nbt.ListTag();
        patterns.add(pattern);
        banner.getOrCreateTagElement("BlockEntityTag").put("Patterns", patterns);
        ItemStack spirit = new ItemStack(Items.EMERALD, 2);
        spirit.getOrCreateTag().putInt("maxMiningTime", 400);
        spirit.getOrCreateTag().putInt("rollsPerOperation", 1);
        ItemStack charged = new ItemStack(Items.EMERALD, 3);
        charged.getOrCreateTag().putInt("Energy", 1000);
        place(helper, new BlockPos(2, 1, 2), Blocks.CHEST, fish, banner, spirit, charged);
        Allocation allocation = count(helper, player, RADIUS, of(Items.AXOLOTL_BUCKET, 1), of(Items.WHITE_BANNER, 1),
            of(Items.EMERALD, 1));
        expectAvailable(helper, allocation, 0, 1, "a caught axolotl's bucket counts");
        expectAvailable(helper, allocation, 1, 1, "a patterned banner counts");
        expectAvailable(helper, allocation, 2, 2, "the spirit-like emeralds count, the charged ones don't");
        helper.succeed();
    }
    *///?}

    // A container that says per face what it gives: only what a hopper below could pull counts. A brewing stand gives
    // its potions, not its ingredient; a furnace its output, not its input or fuel (Forge's and Fabric's wrappers asked
    // with no side give every slot otherwise). Not on NeoForge, whose own wrapper of a vanilla machine gives every slot
    // with no side: there they are tagged
    //? if !neoforge {
    /*@GameTest(template = ROOM)
    public void machinesGiveOnlyWhatAHopperBelowCould(GameTestHelper helper) {
        BlockPos standPos = new BlockPos(2, 1, 2);
        Container stand = place(helper, standPos, Blocks.BREWING_STAND);
        stand.setItem(0, new ItemStack(Items.GLASS_BOTTLE));
        stand.setItem(3, new ItemStack(Items.NETHER_WART, 5));
        ItemSource source = MasterworkTable.platform().itemSource(helper.getLevel(), helper.absolutePos(standPos));
        boolean bottleGiven = false;
        for (int slot = 0; slot < source.slots(); slot++) {
            ItemStack there = source.peek(slot);
            helper.assertTrue(!(there.is(Items.NETHER_WART) && source.gives(slot)), "the ingredient is not given");
            bottleGiven |= there.is(Items.GLASS_BOTTLE) && source.gives(slot);
        }
        helper.assertTrue(bottleGiven, "the bottle is");
        BlockPos furnacePos = new BlockPos(4, 1, 2);
        Container furnace = place(helper, furnacePos, Blocks.FURNACE, new ItemStack(Items.IRON_ORE, 4),
            new ItemStack(Items.COAL, 3), new ItemStack(Items.IRON_INGOT, 2));
        source = MasterworkTable.platform().itemSource(helper.getLevel(), helper.absolutePos(furnacePos));
        boolean outputGiven = false;
        for (int slot = 0; slot < source.slots(); slot++) {
            ItemStack there = source.peek(slot);
            helper.assertTrue(!((there.is(Items.IRON_ORE) || there.is(Items.COAL)) && source.gives(slot)),
                "the furnace's input and fuel are not given");
            helper.assertTrue(!(there.is(Items.IRON_ORE) || there.is(Items.COAL)) || source.take(slot, 1).isEmpty(),
                "nor taken");
            outputGiven |= there.is(Items.IRON_INGOT) && source.gives(slot);
        }
        helper.assertTrue(outputGiven, "its output is");
        helper.assertTrue(furnace.getItem(0).getCount() == 4 && furnace.getItem(1).getCount() == 3, "nothing left them");
        helper.succeed();
    }
    *///?}

    /** A creative storage still holds what was taken: nothing goes back, and nothing to the player either */
    @GameTest(template = ROOM)
    public void endlessStorageGetsNothingBack(GameTestHelper helper) {
        ServerPlayer player = TestVersions.mockPlayer(helper);
        Allocation allocation = Allocation.of(List.of(of(Items.DIAMOND, 5),
                new CountedIngredient(Ingredient.of(Items.EMERALD, Items.LAPIS_LAZULI), 1)),
            List.of(new Endless(new ItemStack(Items.DIAMOND, 64)), new Vanishing(new ItemStack(Items.EMERALD))));
        helper.assertTrue(Extraction.extract(allocation, player, helper.absolutePos(TABLE)).isEmpty(), "the emerald never came");
        helper.assertTrue(player.getInventory().countItem(Items.DIAMOND) == 0, "no diamonds made from nothing");
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class,
            new AABB(helper.absolutePos(TABLE)).inflate(3)).isEmpty(), "nor dropped");
        helper.succeed();
    }

    /** What a storage shows but won't hand over doesn't count, even seen first; the same stack seen elsewhere does */
    @GameTest(template = ROOM)
    public void onlyWhatStorageGivesCounts(GameTestHelper helper) {
        ItemStack diamonds = new ItemStack(Items.DIAMOND, 10);
        ItemSource refuses = new Shown(new ItemStack[] {new ItemStack(Items.DIAMOND, 5), diamonds}, false);
        ItemSource gives = new Shown(new ItemStack[] {diamonds}, true);
        Allocation allocation = Allocation.of(List.of(of(Items.DIAMOND, 10)), List.of(refuses, gives));
        expectAvailable(helper, allocation, 0, 10, "the refused five not counted, the shared ten counted once");
        helper.assertTrue(allocation.draws(0).size() == 1 && allocation.draws(0).get(0).source() == gives,
            "drawn from the storage that gives");
        Container chest = place(helper, new BlockPos(1, 1, 1), Blocks.CHEST, new ItemStack(Items.DIAMOND, 3));
        ItemSource source = MasterworkTable.platform().itemSource(helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 1)));
        helper.assertTrue(source.gives(0) && !source.gives(1), "a chest gives what it holds, and nothing from an empty slot");
        helper.assertTrue(countIn(chest, Items.DIAMOND) == 3, "asking takes nothing");
        helper.succeed();
    }

    @GameTest(template = ROOM)
    public void doubleChestCountedOnce(GameTestHelper helper) {
        ServerPlayer player = TestVersions.mockPlayer(helper);
        // a double chest facing north: the left half, and the right half east of it
        helper.setBlock(new BlockPos(1, 1, 1), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.TYPE, ChestType.LEFT));
        helper.setBlock(new BlockPos(2, 1, 1), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.TYPE, ChestType.RIGHT));
        ((Container) TestVersions.blockEntity(helper, new BlockPos(1, 1, 1))).setItem(0, new ItemStack(Items.DIAMOND, 10));
        ((Container) TestVersions.blockEntity(helper, new BlockPos(2, 1, 1))).setItem(0, new ItemStack(Items.DIAMOND, 5));
        expectAvailable(helper, count(helper, player, RADIUS, of(Items.DIAMOND, 1)), 0, 15, "a double chest");
        helper.succeed();
    }

    @GameTest(template = ROOM)
    public void outOfRangeAndMachinesSkipped(GameTestHelper helper) {
        ServerPlayer player = TestVersions.mockPlayer(helper);
        place(helper, new BlockPos(4, 1, 2), Blocks.BARREL, new ItemStack(Items.DIAMOND, 1));
        place(helper, new BlockPos(4, 1, 0), Blocks.BARREL, new ItemStack(Items.DIAMOND, 10));   // 4 blocks away
        place(helper, new BlockPos(5, 1, 4), Blocks.FURNACE, new ItemStack(Items.DIAMOND, 100)); // not_a_source
        expectAvailable(helper, count(helper, player, 3, of(Items.DIAMOND, 1)), 0, 1, "radius 3");
        expectAvailable(helper, count(helper, player, 4, of(Items.DIAMOND, 1)), 0, 11, "radius 4");
        helper.succeed();
    }

    @GameTest(template = ROOM)
    public void lockedChestSkipped(GameTestHelper helper) {
        ServerPlayer player = TestVersions.mockPlayer(helper);
        BlockPos pos = new BlockPos(2, 1, 2);
        place(helper, pos, Blocks.CHEST, new ItemStack(Items.DIAMOND, 10));
        BlockEntity chest = TestVersions.blockEntity(helper, pos);
        CompoundTag tag = TestVersions.save(chest, helper);
        TestVersions.lock(tag, "key");
        TestVersions.load(chest, tag, helper.getLevel().registryAccess());
        // even holding the key: what counts must not change with what the player holds
        ItemStack key = new ItemStack(Items.STICK);
        TestVersions.name(key, "key");
        player.setItemInHand(InteractionHand.MAIN_HAND, key);
        expectAvailable(helper, count(helper, player, RADIUS, of(Items.DIAMOND, 1)), 0, 0, "a locked chest");
        helper.succeed();
    }

    /** A chest whose loot no one has rolled yet isn't read (reading would roll it); opened, it counts */
    @GameTest(template = ROOM)
    public void unopenedLootSkipped(GameTestHelper helper) {
        ServerPlayer player = TestVersions.mockPlayer(helper);
        BlockPos pos = new BlockPos(2, 1, 2);
        place(helper, pos, Blocks.CHEST, new ItemStack(Items.DIAMOND, 10));
        ChestBlockEntity chest = (ChestBlockEntity) TestVersions.blockEntity(helper, pos);
        chest.setLootTable(BuiltInLootTables.SIMPLE_DUNGEON, 1L);
        expectAvailable(helper, count(helper, player, RADIUS, of(Items.DIAMOND, 1)), 0, 0, "a chest with loot to roll");
        helper.assertTrue(TestVersions.lootToRoll(chest), "its loot not rolled by the count");
        chest.unpackLootTable(player);
        helper.assertTrue(count(helper, player, RADIUS, of(Items.DIAMOND, 1)).available(0) >= 10, "opened, it counts");
        helper.succeed();
    }

    @GameTest(template = ROOM)
    public void onlyPlainItemsUsed(GameTestHelper helper) {
        ServerPlayer player = TestVersions.mockPlayer(helper);
        ItemStack damaged = new ItemStack(Items.IRON_SWORD);
        damaged.setDamageValue(10);
        ItemStack named = new ItemStack(Items.IRON_SWORD);
        TestVersions.name(named, "Old Faithful");
        place(helper, new BlockPos(2, 1, 2), Blocks.CHEST, damaged, named, new ItemStack(Items.IRON_SWORD));
        expectAvailable(helper, count(helper, player, RADIUS, of(Items.IRON_SWORD, 1)), 0, 1,
            "a damaged, a named and a plain sword");
        helper.succeed();
    }

    /** Items holding something that would be lost with them aren't used; a component that only names a kind is no loss */
    @GameTest(template = ROOM)
    public void itemsHoldingSomethingSkipped(GameTestHelper helper) {
        ServerPlayer player = TestVersions.mockPlayer(helper);
        ItemStack withData = new ItemStack(Items.DIAMOND, 4);
        CompoundTag data = new CompoundTag();
        data.putInt("stored", 1000);
        TestVersions.customData(withData, data);
        ItemStack rare = new ItemStack(Items.DIAMOND, 2);
        TestVersions.giveKind(rare);
        ItemStack loaded = new ItemStack(Items.CROSSBOW);
        TestVersions.loadCrossbow(loaded, Items.ARROW);
        place(helper, new BlockPos(2, 1, 2), Blocks.CHEST, withData, rare, new ItemStack(Items.DIAMOND, 3), loaded,
            new ItemStack(Items.CROSSBOW));
        Allocation allocation = count(helper, player, RADIUS, of(Items.DIAMOND, 1), of(Items.CROSSBOW, 1));
        expectAvailable(helper, allocation, 0, 5, "diamonds with custom data left out, an epic rarity's counted");
        expectAvailable(helper, allocation, 1, 1, "a loaded crossbow left out");
        helper.succeed();
    }

    @GameTest(template = ROOM)
    public void playerFirstOthersNever(GameTestHelper helper) {
        ServerPlayer player = TestVersions.mockPlayer(helper);
        ServerPlayer other = TestVersions.mockPlayer(helper);
        player.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 3));
        other.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 50));
        Container barrel = place(helper, new BlockPos(2, 1, 2), Blocks.BARREL, new ItemStack(Items.DIAMOND, 5));
        Allocation allocation = count(helper, player, RADIUS, of(Items.DIAMOND, 4));
        expectAvailable(helper, allocation, 0, 8, "the player's 3 and the barrel's 5, not the other player's");
        helper.assertTrue(Extraction.extract(allocation, player, helper.absolutePos(TABLE)).isPresent(), "the craft");
        helper.assertTrue(player.getInventory().countItem(Items.DIAMOND) == 0, "the player's diamonds go first");
        helper.assertTrue(countIn(barrel, Items.DIAMOND) == 4, "then one from the barrel");
        helper.assertTrue(other.getInventory().countItem(Items.DIAMOND) == 50, "never another player's");
        helper.succeed();
    }

    @GameTest(template = ROOM)
    public void overlappingIngredients(GameTestHelper helper) {
        ServerPlayer player = TestVersions.mockPlayer(helper);
        Container chest = place(helper, new BlockPos(2, 1, 2), Blocks.CHEST,
            new ItemStack(Items.OAK_PLANKS, 12), new ItemStack(Items.BIRCH_PLANKS, 3));
        CountedIngredient anyPlanks = new CountedIngredient(TestVersions.ingredient(ItemTags.PLANKS), 10);
        CountedIngredient oak = of(Items.OAK_PLANKS, 5);
        // listed most general first: oak is still served first, and the planks count what it leaves
        Allocation allocation = count(helper, player, RADIUS, anyPlanks, oak);
        expectAvailable(helper, allocation, 1, 12, "oak planks");
        expectAvailable(helper, allocation, 0, 10, "any planks, after oak took 5");
        helper.assertTrue(Extraction.extract(allocation, player, helper.absolutePos(TABLE)).isPresent(), "the craft");
        helper.assertTrue(chest.isEmpty(), "15 planks used, 15 in the chest");

        chest.setItem(0, new ItemStack(Items.OAK_PLANKS, 12));
        chest.setItem(1, new ItemStack(Items.BIRCH_PLANKS, 2));
        Allocation short1 = count(helper, player, RADIUS, anyPlanks, oak);
        expectAvailable(helper, short1, 0, 9, "any planks, one short");
        helper.assertFalse(short1.enough(), "14 planks for 15 needed");
        helper.succeed();
    }

    @GameTest(template = ROOM)
    public void shortfallPutsEverythingBack(GameTestHelper helper) {
        ServerPlayer player = TestVersions.mockPlayer(helper);
        player.getInventory().setItem(7, new ItemStack(Items.DIAMOND, 2));
        Container first = place(helper, new BlockPos(3, 1, 3), Blocks.CHEST, ItemStack.EMPTY, new ItemStack(Items.DIAMOND, 5));
        Container second = place(helper, new BlockPos(1, 1, 1), Blocks.CHEST, new ItemStack(Items.DIAMOND, 3));
        Allocation allocation = count(helper, player, RADIUS, of(Items.DIAMOND, 10));
        helper.assertTrue(allocation.enough(), "2 + 5 + 3 diamonds for 10");
        // the storage changes between the count and the craft
        second.setItem(0, new ItemStack(Items.DIAMOND, 1));
        helper.assertTrue(Extraction.extract(allocation, player, helper.absolutePos(TABLE)).isEmpty(),
            "a craft with diamonds gone should fail");
        helper.assertTrue(player.getInventory().getItem(7).getCount() == 2, "the player's diamonds back in their slot");
        helper.assertTrue(first.getItem(1).getCount() == 5, "the first chest's back in their slot");
        helper.assertTrue(second.getItem(0).getCount() == 1, "the second chest as it was left");
        helper.succeed();
    }

    @GameTest(template = ROOM)
    public void remaindersGoBack(GameTestHelper helper) {
        ServerPlayer player = TestVersions.mockPlayer(helper);
        Container chest = place(helper, new BlockPos(2, 1, 2), Blocks.CHEST, new ItemStack(Items.MILK_BUCKET),
            new ItemStack(Items.MILK_BUCKET), new ItemStack(Items.STONE, 64), new ItemStack(Items.MILK_BUCKET));
        Allocation allocation = count(helper, player, RADIUS, of(Items.MILK_BUCKET, 3));
        var taken = Extraction.extract(allocation, player, helper.absolutePos(TABLE));
        helper.assertTrue(taken.isPresent() && chest.countItem(Items.BUCKET) == 0, "the craft, no bucket back before it finishes");
        // what the craft does when it finishes
        taken.get().forEach(one -> Extraction.giveBack(one.source(), one.slot(), Extraction.remainders(one.stack()), player));
        for (int slot : new int[] {0, 1, 3}) {
            helper.assertTrue(chest.getItem(slot).is(Items.BUCKET), "an empty bucket back in slot " + slot);
        }
        helper.assertTrue(player.getInventory().countItem(Items.BUCKET) == 0, "none in the player's inventory");
        helper.succeed();
    }

    /** 100,000 items across 58 barrels, on two floors of the room */
    @GameTest(timeoutTicks = 200, template = ROOM)
    public void hundredThousand(GameTestHelper helper) {
        ServerPlayer player = TestVersions.mockPlayer(helper);
        int barrels = 0;
        for (int y = 1; y <= 2 && barrels < 58; y++) {
            for (int x = 0; x < 9 && barrels < 58; x++) {
                for (int z = 0; z < 9 && barrels < 58; z++) {
                    if (x == TABLE.getX() && z == TABLE.getZ()) {
                        continue;
                    }
                    ItemStack[] full = new ItemStack[27];
                    for (int slot = 0; slot < 27; slot++) {
                        full[slot] = new ItemStack(Items.COBBLESTONE, 64);
                    }
                    place(helper, new BlockPos(x, y, z), Blocks.BARREL, full);
                    barrels++;
                }
            }
        }
        Allocation allocation = count(helper, player, RADIUS, of(Items.COBBLESTONE, 100_000));
        expectAvailable(helper, allocation, 0, 58L * 27 * 64, "58 full barrels");
        helper.assertTrue(Extraction.extract(allocation, player, helper.absolutePos(TABLE)).isPresent(), "the craft");
        Allocation after = count(helper, player, RADIUS, of(Items.COBBLESTONE, 1));
        expectAvailable(helper, after, 0, 58L * 27 * 64 - 100_000, "what is left");
        helper.succeed();
    }
}
