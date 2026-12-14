/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.gametest;

import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.block.MasterworkBlocks;
import com.alexguha.masterwork.block.MasterworkTableBlockEntity;
import com.alexguha.masterwork.menu.MasterworkMenu;
import com.alexguha.masterwork.network.GridState;
import com.alexguha.masterwork.network.LockedRecipes;
import com.alexguha.masterwork.network.TableState;
import com.alexguha.masterwork.recipe.MasterworkRecipe;
import com.alexguha.masterwork.recipe.MasterworkRecipes;
import com.alexguha.masterwork.platform.Vanilla;
import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
//? if neoforge && >=1.21.11 {
/*import com.alexguha.masterwork.gametest.neoforge.GameTest;
*///?} else if fabric && >=1.21.11 {
/*import net.fabricmc.fabric.api.gametest.v1.GameTest;
*///?} else {
import net.minecraft.gametest.framework.GameTest;
//?}
import net.minecraft.nbt.CompoundTag;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.GameType;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
//? if neoforge {
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
//?} else {
/*import net.fabricmc.fabric.api.entity.FakePlayer;
*///?}
//? if neoforge && <1.21.11 {
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
//?}

/**
 * The table's menu on the server: ghost cells that never take or give a real item, selecting by placing ghosts, and
 * crafting. Each test that crafts runs in a batch of its own: the table draws from 8 blocks around it (16 at most), further than
 * the room, and must not find another test's storage. The recipes are in src/gametest/resources.
 */
// makeMockServerPlayerInLevel is marked for removal only to say it is for tests
@SuppressWarnings("removal")
//? if neoforge && <1.21.11 {
@GameTestHolder(MasterworkTable.MODID)
@PrefixGameTestTemplate(false)
//?}
public final class MenuTests {
    private static final String ROOM = Templates.ROOM;
    private static final BlockPos TABLE = new BlockPos(4, 1, 4);
    private static final int FIRST_INVENTORY_SLOT = MasterworkTableBlockEntity.CELLS;   // the menu's slot for inventory slot 9

    // public: Fabric's GameTest runner makes one
    public MenuTests() {
    }

    private static MasterworkTableBlockEntity table(GameTestHelper helper) {
        helper.setBlock(TABLE, MasterworkBlocks.TABLE.get());
        return (MasterworkTableBlockEntity) TestVersions.blockEntity(helper, TABLE);
    }

    private static RecipeHolder<MasterworkRecipe> recipe(GameTestHelper helper, String name) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("masterwork_test", name);
        return Vanilla.masterworkRecipes(helper.getLevel().getServer()).stream()
            .filter(recipe -> Vanilla.id(recipe).equals(id)).findFirst().orElseThrow();
    }

    private static Container chest(GameTestHelper helper, BlockPos pos, ItemStack... stacks) {
        helper.setBlock(pos, Blocks.CHEST);
        Container chest = (Container) TestVersions.blockEntity(helper, pos);
        for (int slot = 0; slot < stacks.length; slot++) {
            chest.setItem(slot, stacks[slot]);
        }
        return chest;
    }

    /** The table as a restart would bring it back: saved, then loaded into a new block entity */
    private static MasterworkTableBlockEntity reloaded(GameTestHelper helper, MasterworkTableBlockEntity table) {
        CompoundTag tag = table.saveWithoutMetadata(helper.getLevel().registryAccess());
        MasterworkTableBlockEntity copy = new MasterworkTableBlockEntity(table.getBlockPos(), table.getBlockState());
        TestVersions.load(copy, tag, helper.getLevel().registryAccess());
        return copy;
    }

    private static boolean advancementDone(GameTestHelper helper, ServerPlayer player, String name) {
        AdvancementHolder advancement = helper.getLevel().getServer().getAdvancements()
            .get(ResourceLocation.fromNamespaceAndPath("masterwork_test", name));
        return player.getAdvancements().getOrStartProgress(advancement).isDone();
    }

    private static boolean ghost(MasterworkTableBlockEntity table, int cell, Item item) {
        ItemStack ghost = table.grid().getItem(cell);
        return item == null ? ghost.isEmpty() : ghost.is(item) && ghost.getCount() == 1;
    }

    @GameTest(template = ROOM, batch = "ghosts")   // its own batch: it checks that nothing lies on the ground around
    public void ghostCellsMoveNothing(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        // mock players all stand near the world's origin, where other tests drop items at their feet: this one checks
        // the ground around itself, so it stands in its own room
        TestVersions.moveTo(player, helper.absoluteVec(Vec3.atCenterOf(TABLE.east(2))));
        MasterworkTableBlockEntity table = table(helper);
        MasterworkMenu menu = new MasterworkMenu(1, player.getInventory(), table);
        player.getInventory().setItem(0, new ItemStack(Items.STONE, 10));          // hotbar
        player.getInventory().setItem(9, new ItemStack(Items.GOLD_INGOT, 7));      // first row of the inventory

        menu.setCarried(new ItemStack(Items.DIAMOND, 5));
        menu.clicked(0, 0, ClickType.PICKUP, player);
        helper.assertTrue(ghost(table, 0, Items.DIAMOND) && menu.getCarried().getCount() == 5,
            "a click with 5 diamonds sets a ghost and keeps all 5");
        menu.clicked(0, 1, ClickType.PICKUP, player);
        helper.assertTrue(ghost(table, 0, Items.DIAMOND) && menu.getCarried().getCount() == 5,
            "a right click too");
        menu.clicked(1, 0, ClickType.SWAP, player);
        helper.assertTrue(ghost(table, 1, Items.STONE) && player.getInventory().getItem(0).getCount() == 10,
            "a hotbar key sets that item's ghost and keeps the item");
        menu.clicked(FIRST_INVENTORY_SLOT, 0, ClickType.QUICK_MOVE, player);
        helper.assertTrue(ghost(table, 2, Items.GOLD_INGOT) && player.getInventory().getItem(9).getCount() == 7,
            "shift click on an inventory item sets its ghost in the first empty cell and keeps the item");
        menu.clicked(FIRST_INVENTORY_SLOT, 0, ClickType.QUICK_MOVE, player);
        helper.assertTrue(ghost(table, 3, Items.GOLD_INGOT), "shift clicking it again places a second ghost of it: a recipe can call for it twice");

        menu.placeGhost(4, new ItemStack(Items.EMERALD, 7));
        menu.placeGhost(9, new ItemStack(Items.EMERALD));
        helper.assertTrue(ghost(table, 4, Items.EMERALD) && player.getInventory().countItem(Items.EMERALD) == 0,
            "a ghost dragged from a recipe viewer: one emerald's ghost, though the player has none; a cell past the grid ignored");

        menu.clicked(0, 0, ClickType.CLONE, player);
        menu.clicked(1, 0, ClickType.QUICK_CRAFT, player);
        menu.clicked(FIRST_INVENTORY_SLOT, 0, ClickType.PICKUP_ALL, player);
        helper.assertTrue(menu.getCarried().is(Items.DIAMOND) && menu.getCarried().getCount() == 5,
            "middle click, drag and double click take no ghost");
        menu.clicked(1, 0, ClickType.THROW, player);
        helper.assertTrue(ghost(table, 1, null), "the drop key clears a ghost");
        menu.setCarried(ItemStack.EMPTY);
        menu.clicked(2, 0, ClickType.PICKUP, player);
        helper.assertTrue(ghost(table, 2, null) && menu.getCarried().isEmpty(), "an empty hand clears a ghost, gets nothing");

        menu.removed(player);
        helper.assertTrue(ghost(table, 0, Items.DIAMOND), "closing the menu keeps the table's ghosts");
        helper.assertTrue(player.getInventory().countItem(Items.DIAMOND) == 0, "and gives nothing");
        List<ItemEntity> dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(4));
        helper.assertTrue(dropped.isEmpty(), "and drops nothing: " + dropped);
        helper.succeed();
    }

    @GameTest(template = ROOM)
    public void placingGhostsSelects(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        MasterworkTableBlockEntity table = table(helper);
        MasterworkMenu menu = new MasterworkMenu(1, player.getInventory(), table);
        menu.setCarried(new ItemStack(Items.STICK));
        menu.clicked(8, 0, ClickType.PICKUP, player);
        helper.assertTrue(table.selectedRecipe().isEmpty(), "one of two ingredients: nothing selected yet");
        menu.setCarried(new ItemStack(Items.DIAMOND));
        menu.clicked(4, 0, ClickType.PICKUP, player);
        helper.assertTrue(table.selectedRecipe().map(recipe -> Vanilla.id(recipe).getPath().equals("sword")).orElse(false),
            "the sword's two ingredients select it");
        helper.assertTrue(ghost(table, 8, Items.STICK) && ghost(table, 4, Items.DIAMOND), "with the ghosts where they were put");
        menu.setCarried(new ItemStack(Items.DIRT));
        menu.clicked(0, 0, ClickType.PICKUP, player);
        helper.assertTrue(table.selectedRecipe().isEmpty() && ghost(table, 4, Items.DIAMOND),
            "a ghost the recipe doesn't use deselects it and keeps the ghosts");

        table.clear();
        menu.setCarried(new ItemStack(Items.EMERALD));
        menu.clicked(0, 0, ClickType.PICKUP, player);
        menu.setCarried(new ItemStack(Items.LAPIS_LAZULI));
        menu.clicked(1, 0, ClickType.PICKUP, player);
        helper.assertTrue(table.selectedRecipe().isEmpty(), "two recipes with the same ingredients: neither is selected");
        menu.select(player, Optional.of(Vanilla.id(recipe(helper, "twin_b"))));
        helper.assertTrue(table.selectedRecipe().map(recipe -> Vanilla.id(recipe).getPath().equals("twin_b")).orElse(false)
                && ghost(table, 0, Items.LAPIS_LAZULI) && ghost(table, 1, Items.EMERALD),
            "the list selects it, laid out in the recipe's own order");
        helper.succeed();
    }

    @GameTest(template = ROOM, batch = "craft")
    public void craftGivesResultAndClears(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        MasterworkTableBlockEntity table = table(helper);
        MasterworkMenu menu = new MasterworkMenu(1, player.getInventory(), table);
        player.getInventory().setItem(5, new ItemStack(Items.DIAMOND, 1));
        Container chest = chest(helper, new BlockPos(1, 1, 1), new ItemStack(Items.DIAMOND, 4), new ItemStack(Items.STICK, 2));
        menu.select(player, Optional.of(Vanilla.id(recipe(helper, "sword"))));
        menu.craft(player);
        helper.assertTrue(player.getInventory().countItem(Items.DIAMOND) == 0 && chest.countItem(Items.DIAMOND) == 2
                && chest.countItem(Items.STICK) == 0,
            "the ingredients taken at once: the player's diamond first, then 2 of the chest's 4, and both sticks");
        helper.assertTrue(player.getInventory().countItem(Items.DIAMOND_SWORD) == 0 && table.busy() && !menu.stillValid(player),
            "no sword yet: the table is busy with the draw-in, and its menus close");
        helper.succeedWhen(() -> {
            helper.assertTrue(player.getInventory().countItem(Items.DIAMOND_SWORD) == 1, "the sword in the inventory");
            helper.assertTrue(!table.busy() && table.selectedRecipe().isEmpty() && table.grid().isEmpty(), "the table cleared");
            helper.assertTrue(player.getStats().getValue(Stats.ITEM_CRAFTED.get(Items.DIAMOND_SWORD)) == 1, "counted as crafted");
            helper.assertTrue(advancementDone(helper, player, "crafted_sword") && !advancementDone(helper, player, "crafted_cake"),
                "masterwork:crafted_at_table granted the sword's advancement, by recipe and item, and not the cake's");
        });
    }

    @GameTest(template = ROOM, batch = "craft_cells")
    public void anItemInSeveralCells(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        MasterworkTableBlockEntity table = table(helper);
        MasterworkMenu menu = new MasterworkMenu(1, player.getInventory(), table);
        ResourceLocation beacon = ResourceLocation.fromNamespaceAndPath(MasterworkTable.MODID, "beacon");
        Container chest = chest(helper, new BlockPos(1, 1, 1), new ItemStack(Items.GLASS, 4), new ItemStack(Items.OBSIDIAN, 3),
            new ItemStack(Items.NETHER_STAR));
        helper.assertTrue(!menu.state(player).craftable().contains(beacon),
            "the beacon conversion, vanilla's recipe a cell an item: 4 glass are not the 5 it needs");
        chest.setItem(3, new ItemStack(Items.GLASS));
        helper.assertTrue(menu.state(player).craftable().contains(beacon), "a fifth glass, in another slot, makes it craftable");
        menu.select(player, Optional.of(beacon));
        helper.assertTrue(ghost(table, 0, Items.GLASS) && ghost(table, 3, Items.GLASS) && ghost(table, 4, Items.NETHER_STAR)
                && ghost(table, 5, Items.GLASS) && ghost(table, 8, Items.OBSIDIAN),
            "selecting it lays the grid out as vanilla's recipe: glass above and around the star, obsidian below");
        menu.craft(player);
        helper.assertTrue(chest.isEmpty(), "every cell took its item: the chest emptied");
        helper.succeedWhen(() -> helper.assertTrue(player.getInventory().countItem(Items.BEACON) == 1, "the beacon given"));
    }

    @GameTest(template = ROOM)
    public void emptyCellsKeepTheLayout(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        MasterworkTableBlockEntity table = table(helper);
        MasterworkMenu menu = new MasterworkMenu(1, player.getInventory(), table);
        menu.select(player, Optional.of(ResourceLocation.fromNamespaceAndPath(MasterworkTable.MODID, "mace")));
        helper.assertTrue(ghost(table, 0, null) && ghost(table, 1, Items.HEAVY_CORE) && ghost(table, 3, null)
                && ghost(table, 4, Items.BREEZE_ROD) && ghost(table, 7, null),
            "the mace conversion keeps vanilla's shape: the heavy core top middle, the breeze rod below it");
        helper.assertTrue(table.selectedRecipe().isPresent(), "and stays selected: its ghosts are its ingredients");
        helper.succeed();
    }

    @GameTest(template = ROOM, batch = "craft_xp")
    public void levelsSpentAndGivenBack(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);   // mock players start in creative, which spends no levels
        MasterworkTableBlockEntity table = table(helper);
        MasterworkMenu menu = new MasterworkMenu(1, player.getInventory(), table);
        Container chest = chest(helper, new BlockPos(1, 1, 1), new ItemStack(Items.AMETHYST_SHARD, 2));
        ResourceLocation id = Vanilla.id(recipe(helper, "xp_cost"));
        player.setExperienceLevels(4);
        helper.assertTrue(!menu.state(player).craftable().contains(id) && !menu.state(player).locked().contains(id),
            "4 levels for a 5-level recipe: not craftable, and not locked either (a cost, not a requirement)");
        menu.select(player, Optional.of(id));
        menu.craft(player);
        helper.assertTrue(!table.busy() && chest.countItem(Items.AMETHYST_SHARD) == 2 && player.experienceLevel == 4,
            "crafting anyway does nothing");
        player.setExperienceLevels(7);
        helper.assertTrue(menu.state(player).craftable().contains(id), "7 levels: craftable");
        menu.craft(player);
        helper.assertTrue(table.busy() && chest.isEmpty() && player.experienceLevel == 2, "the craft spends 5 levels");
        helper.destroyBlock(TABLE);
        helper.assertTrue(player.experienceLevel == 7 && chest.countItem(Items.AMETHYST_SHARD) == 2,
            "breaking the table cancels it: the levels come back with the shards");
        helper.succeed();
    }

    @GameTest(template = ROOM, batch = "craft_xp_creative")
    public void creativePaysNoLevels(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.CREATIVE);
        MasterworkTableBlockEntity table = table(helper);
        MasterworkMenu menu = new MasterworkMenu(1, player.getInventory(), table);
        chest(helper, new BlockPos(1, 1, 1), new ItemStack(Items.AMETHYST_SHARD, 2));
        menu.select(player, Optional.of(Vanilla.id(recipe(helper, "xp_cost"))));
        menu.craft(player);
        helper.assertTrue(table.busy() && player.experienceLevel == 0, "in creative, as at the anvil: no levels needed or spent");
        helper.succeedWhen(() -> helper.assertTrue(player.getInventory().countItem(Items.EXPERIENCE_BOTTLE) == 1, "the result given"));
    }

    @GameTest(template = ROOM, batch = "craft_upgrade")
    public void componentsCarryOver(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        MasterworkTableBlockEntity table = table(helper);
        MasterworkMenu menu = new MasterworkMenu(1, player.getInventory(), table);
        ItemStack old = new ItemStack(Items.DIAMOND_SWORD);
        old.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS), 3);
        old.setDamageValue(100);
        old.set(DataComponents.CUSTOM_NAME, Component.literal("Old Faithful"));
        player.getInventory().setItem(2, old);
        chest(helper, new BlockPos(1, 1, 1), new ItemStack(Items.NETHERITE_INGOT));
        ResourceLocation id = Vanilla.id(recipe(helper, "upgrade"));
        helper.assertTrue(menu.state(player).craftable().contains(id),
            "the enchanted, damaged, named sword counts for the cell that carries its components over");
        menu.select(player, Optional.of(id));
        menu.craft(player);
        helper.assertTrue(player.getInventory().countItem(Items.DIAMOND_SWORD) == 0, "the sword taken");
        helper.succeedWhen(() -> {
            // by item alone: the sword's components are the old one's, which findSlotMatchingItem would compare
            ItemStack made = Vanilla.mainItems(player.getInventory()).stream().filter(stack -> stack.is(Items.NETHERITE_SWORD))
                .findFirst().orElse(ItemStack.EMPTY);
            helper.assertTrue(made.is(Items.NETHERITE_SWORD), "a netherite sword given");
            helper.assertTrue(made.getDamageValue() == 100 && "Old Faithful".equals(made.getHoverName().getString())
                    && made.getEnchantments().size() == 1,
                "keeping the old sword's damage, name and enchantment, as smithing would: " + made.getComponentsPatch());
        });
    }

    @GameTest(template = ROOM, batch = "craft_busy")
    public void busyTableCraftsOnce(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        MasterworkTableBlockEntity table = table(helper);
        MasterworkMenu menu = new MasterworkMenu(1, player.getInventory(), table);
        player.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 6));
        player.getInventory().setItem(1, new ItemStack(Items.STICK, 4));
        menu.select(player, Optional.of(Vanilla.id(recipe(helper, "sword"))));
        menu.craft(player);
        helper.assertTrue(reloaded(helper, table).busy(), "a craft under way is saved with the table");
        helper.runAfterDelay(10, () -> {     // past the craft cooldown, still in the draw-in
            menu.craft(player);
            helper.assertTrue(player.getInventory().countItem(Items.DIAMOND) == 3, "a busy table takes nothing more");
            helper.succeedWhen(() -> {
                helper.assertTrue(player.getInventory().countItem(Items.DIAMOND_SWORD) == 1, "one sword");
                menu.craft(player);
                helper.assertTrue(player.getInventory().countItem(Items.DIAMOND) == 3, "nothing selected: no second craft");
            });
        });
    }

    @GameTest(template = ROOM, batch = "craft_broken")
    public void breakingTheTableCancelsTheCraft(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        MasterworkTableBlockEntity table = table(helper);
        MasterworkMenu menu = new MasterworkMenu(1, player.getInventory(), table);
        player.getInventory().setItem(4, new ItemStack(Items.DIAMOND, 1));
        Container chest = chest(helper, new BlockPos(1, 1, 1), new ItemStack(Items.DIAMOND, 2), new ItemStack(Items.STICK, 2));
        menu.select(player, Optional.of(Vanilla.id(recipe(helper, "sword"))));
        menu.craft(player);
        helper.assertTrue(chest.isEmpty() && player.getInventory().countItem(Items.DIAMOND) == 0, "the craft took everything");
        helper.destroyBlock(TABLE);
        helper.assertTrue(player.getInventory().countItem(Items.DIAMOND_SWORD) == 0, "no sword: the craft is cancelled");
        helper.assertTrue(player.getInventory().getItem(4).is(Items.DIAMOND) && chest.getItem(0).is(Items.DIAMOND)
                && chest.getItem(0).getCount() == 2 && chest.getItem(1).is(Items.STICK) && chest.getItem(1).getCount() == 2,
            "every ingredient back in the slot it came from");
        helper.succeed();
    }

    /** Moves the table as {@code /clone ... move} does (as Sable's ship assembly does): save, clear, place the copy */
    private static MasterworkTableBlockEntity moved(GameTestHelper helper, BlockPos to) {
        BlockPos from = helper.absolutePos(TABLE);
        BlockPos at = helper.absolutePos(to);
        MinecraftServer server = helper.getLevel().getServer();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(),
            "clone %d %d %d %d %d %d %d %d %d replace move".formatted(from.getX(), from.getY(), from.getZ(),
                from.getX(), from.getY(), from.getZ(), at.getX(), at.getY(), at.getZ()));
        return (MasterworkTableBlockEntity) TestVersions.blockEntity(helper, to);
    }

    @GameTest(template = ROOM, batch = "craft_moved")
    public void aMovedTableCarriesItsCraft(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        MasterworkTableBlockEntity table = table(helper);
        MasterworkMenu menu = new MasterworkMenu(1, player.getInventory(), table);
        Container chest = chest(helper, new BlockPos(1, 1, 1), new ItemStack(Items.DIAMOND, 3), new ItemStack(Items.STICK, 2));
        menu.select(player, Optional.of(Vanilla.id(recipe(helper, "sword"))));
        menu.craft(player);
        MasterworkTableBlockEntity copy = moved(helper, new BlockPos(7, 1, 7));
        helper.assertTrue(chest.isEmpty() && copy.busy(), "the moved table goes on crafting; nothing given back");
        helper.succeedWhen(() -> {
            helper.assertTrue(!copy.busy() && player.getInventory().countItem(Items.DIAMOND_SWORD) == 1, "one sword");
            helper.assertTrue(chest.isEmpty() && player.getInventory().countItem(Items.DIAMOND) == 0
                && helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(TABLE)).inflate(8))
                .isEmpty(), "and no diamonds anywhere");
        });
    }

    @GameTest(template = ROOM, batch = "craft_moved_cancel")
    public void aMovedTableGivesBackToTheCrafter(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        MasterworkTableBlockEntity table = table(helper);
        MasterworkMenu menu = new MasterworkMenu(1, player.getInventory(), table);
        Container chest = chest(helper, new BlockPos(1, 1, 1), new ItemStack(Items.DIAMOND, 3), new ItemStack(Items.STICK, 2));
        menu.select(player, Optional.of(Vanilla.id(recipe(helper, "sword"))));
        menu.craft(player);
        MasterworkTableBlockEntity copy = moved(helper, new BlockPos(7, 1, 7));
        // the next run of the game cancels it: the positions it took from may hold other storage now
        CompoundTag tag = copy.saveWithoutMetadata(helper.getLevel().registryAccess());
        TestVersions.putUuid(TestVersions.child(tag, "Crafting"), "session", UUID.randomUUID());
        TestVersions.load(copy, tag, helper.getLevel().registryAccess());
        helper.runAfterDelay(1, () -> {
            helper.assertTrue(!copy.busy(), "cancelled");
            helper.assertTrue(chest.isEmpty() && player.getInventory().countItem(Items.DIAMOND) == 3
                && player.getInventory().countItem(Items.STICK) == 2, "everything to the crafter, nothing to the chest");
            helper.succeed();
        });
    }

    @GameTest(timeoutTicks = 200, template = ROOM, batch = "craft_moved_waiting")
    public void aMovedTableCarriesWhatWaits(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        MasterworkTableBlockEntity table = table(helper);
        MasterworkMenu menu = new MasterworkMenu(1, player.getInventory(), table);
        player.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 3));
        player.getInventory().setItem(1, new ItemStack(Items.STICK, 2));
        menu.select(player, Optional.of(Vanilla.id(recipe(helper, "sword"))));
        menu.craft(player);
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.runAfterDelay(120, () -> {
            helper.assertTrue(!table.busy() && table.waiting().size() == 1, "finished, and kept for the crafter");
            MasterworkTableBlockEntity copy = moved(helper, new BlockPos(7, 1, 7));
            helper.assertTrue(copy.waiting().size() == 1, "the moved table keeps it");
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(TABLE)).inflate(8))
                .isEmpty(), "and nothing dropped where it stood");
            helper.succeed();
        });
    }

    @GameTest(template = ROOM)
    public void cardboardBoxesCantTakeTheTable(GameTestHelper helper) {
        helper.assertTrue(MasterworkBlocks.TABLE.get().defaultBlockState().is(TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath("mekanism", "cardboard_blacklist"))), "in Mekanism's blacklist");
        helper.succeed();
    }

    @GameTest(template = ROOM, batch = "craft_restart")
    public void aRestartCancelsTheCraft(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        MasterworkTableBlockEntity table = table(helper);
        MasterworkMenu menu = new MasterworkMenu(1, player.getInventory(), table);
        Container chest = chest(helper, new BlockPos(1, 1, 1), new ItemStack(Items.MILK_BUCKET));
        menu.select(player, Optional.of(Vanilla.id(recipe(helper, "bucket"))));
        menu.craft(player);
        helper.assertTrue(chest.isEmpty() && table.busy(), "the craft took the milk");
        // the table as the next run of the game loads it: the craft's session is not this one
        CompoundTag tag = table.saveWithoutMetadata(helper.getLevel().registryAccess());
        TestVersions.putUuid(TestVersions.child(tag, "Crafting"), "session", UUID.randomUUID());
        TestVersions.load(table, tag, helper.getLevel().registryAccess());
        helper.runAfterDelay(1, () -> {
            helper.assertTrue(!table.busy() && table.waiting().isEmpty(), "cancelled, not finished");
            helper.assertTrue(chest.getItem(0).is(Items.MILK_BUCKET) && chest.countItem(Items.BUCKET) == 0,
                "the milk back, and no empty bucket with it");
            helper.assertTrue(table.selectedRecipe().isPresent(), "the recipe still selected, to try again");
            helper.assertTrue(player.getInventory().countItem(Items.CAKE) == 0, "no cake");
            helper.succeed();
        });
    }

    @GameTest(template = ROOM, batch = "craft_remainders")
    public void remaindersComeBackWhenTheCraftFinishes(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        MasterworkTableBlockEntity table = table(helper);
        MasterworkMenu menu = new MasterworkMenu(1, player.getInventory(), table);
        Container chest = chest(helper, new BlockPos(1, 1, 1), new ItemStack(Items.STONE), new ItemStack(Items.MILK_BUCKET));
        menu.select(player, Optional.of(Vanilla.id(recipe(helper, "bucket"))));
        menu.craft(player);
        helper.assertTrue(chest.countItem(Items.BUCKET) == 0, "no empty bucket while the table works");
        helper.succeedWhen(() -> {
            helper.assertTrue(player.getInventory().countItem(Items.CAKE) == 1, "the cake");
            helper.assertTrue(chest.getItem(1).is(Items.BUCKET), "the empty bucket in the milk's slot");
        });
    }

    @GameTest(template = ROOM, batch = "craft_absent")
    public void resultWaitsForAnAbsentCrafter(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        MasterworkTableBlockEntity table = table(helper);
        MasterworkMenu menu = new MasterworkMenu(1, player.getInventory(), table);
        player.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 3));
        player.getInventory().setItem(1, new ItemStack(Items.STICK, 2));
        menu.select(player, Optional.of(Vanilla.id(recipe(helper, "sword"))));
        menu.craft(player);
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.succeedWhen(() -> {
            helper.assertTrue(!table.busy() && table.waiting().size() == 1, "finished, and kept for the crafter");
            helper.assertTrue(reloaded(helper, table).waiting().stream()
                .anyMatch(craft -> craft.result().is(Items.DIAMOND_SWORD) && craft.crafter().equals(player.getUUID())),
                "kept across a restart");
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(TABLE)).inflate(3))
                .isEmpty(), "nothing dropped while the table stands");
            helper.destroyBlock(TABLE);
            helper.assertItemEntityPresent(Items.DIAMOND_SWORD, TABLE, 2);
        });
    }

    /** A machine clicking blocks under the crafter's id (Create's deployer does) takes nothing that waits for them */
    @GameTest(template = ROOM, batch = "craft_absent_machine")
    public void machinesTakeNothingWaiting(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        MasterworkTableBlockEntity table = table(helper);
        MasterworkMenu menu = new MasterworkMenu(1, player.getInventory(), table);
        player.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 3));
        player.getInventory().setItem(1, new ItemStack(Items.STICK, 2));
        menu.select(player, Optional.of(Vanilla.id(recipe(helper, "sword"))));
        menu.craft(player);
        helper.getLevel().getServer().getPlayerList().remove(player);
        //? if neoforge {
        FakePlayer machine = FakePlayerFactory.get(helper.getLevel(), new GameProfile(player.getUUID(), "[machine]"));
        //?} else {
        /*FakePlayer machine = FakePlayer.get(helper.getLevel(), new GameProfile(player.getUUID(), "[machine]"));
        *///?}
        helper.succeedWhen(() -> {
            helper.assertTrue(!table.busy() && table.waiting().size() == 1, "finished, and kept for the crafter");
            helper.useBlock(TABLE, machine);
            helper.assertTrue(table.waiting().size() == 1 && machine.getInventory().isEmpty(), "the machine took nothing");
            helper.assertFalse(machine.containerMenu instanceof MasterworkMenu, "no menu for a machine");
            MasterworkTable.platform().sendToPlayer(machine, new GridState(helper.absolutePos(TABLE), 0));
        });
    }

    @GameTest(template = ROOM, batch = "craft_full_inventory")
    public void craftDropsResultWhenFull(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        MasterworkTableBlockEntity table = table(helper);
        MasterworkMenu menu = new MasterworkMenu(1, player.getInventory(), table);
        for (int slot = 0; slot < Vanilla.mainItems(player.getInventory()).size(); slot++) {
            player.getInventory().setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
        }
        chest(helper, new BlockPos(1, 1, 1), new ItemStack(Items.DIAMOND, 3), new ItemStack(Items.STICK, 2));
        menu.select(player, Optional.of(Vanilla.id(recipe(helper, "sword"))));
        menu.craft(player);
        helper.succeedWhen(() -> {
            helper.assertTrue(table.selectedRecipe().isEmpty(), "the craft happened");
            helper.assertTrue(player.getInventory().countItem(Items.DIAMOND_SWORD) == 0, "not in the full inventory");
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(3))
                    .stream().anyMatch(item -> item.getItem().is(Items.DIAMOND_SWORD)),
                "a full inventory: the sword dropped at the player's feet (the mock player is in creative mode, where"
                    + " vanilla's Inventory.add deletes what doesn't fit)");
        });
    }

    @GameTest(template = ROOM, batch = "craft_locked")
    public void lockedRecipeWaits(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        MasterworkTableBlockEntity table = table(helper);
        MasterworkMenu menu = new MasterworkMenu(1, player.getInventory(), table);
        player.getInventory().setItem(0, new ItemStack(Items.DIRT, 1));
        menu.select(player, Optional.of(Vanilla.id(recipe(helper, "locked"))));
        helper.assertTrue(table.selectedRecipe().isPresent(), "a locked recipe can be selected");
        menu.craft(player);
        helper.assertTrue(player.getInventory().countItem(Items.GRASS_BLOCK) == 0
            && player.getInventory().countItem(Items.DIRT) == 1, "but not crafted below level 30");
        player.setExperienceLevels(30);
        helper.runAfterDelay(10, () -> {     // past the craft cooldown
            menu.craft(player);
            helper.succeedWhen(() -> helper.assertTrue(player.getInventory().countItem(Items.GRASS_BLOCK) == 1,
                "crafted at level 30"));
        });
    }

    @GameTest(template = ROOM, batch = "craftable")
    public void stateFlagsCraftableAndLocked(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        MasterworkTableBlockEntity table = table(helper);
        MasterworkMenu menu = new MasterworkMenu(1, player.getInventory(), table);
        player.getInventory().setItem(0, new ItemStack(Items.DIRT, 1));
        player.getInventory().setItem(1, new ItemStack(Items.EMERALD, 1));
        player.getInventory().setItem(2, new ItemStack(Items.LAPIS_LAZULI, 1));
        chest(helper, new BlockPos(1, 1, 1), new ItemStack(Items.DIAMOND, 3), new ItemStack(Items.STICK, 2));
        TableState state = menu.state(player);
        helper.assertTrue(state.locked().equals(Set.of(Vanilla.id(recipe(helper, "locked")))), "only the level 30 recipe locked");
        helper.assertTrue(Set.copyOf(LockedRecipes.of(player)).equals(state.locked()), "and the same for recipe viewers, table closed");
        helper.assertTrue(state.craftable().equals(Set.of(Vanilla.id(recipe(helper, "sword")), Vanilla.id(recipe(helper, "twin_a")))),
            "the sword from the chest and twin_a from the inventory craftable; twin_b, 9 of each, not; the locked recipe not"
                + " although its dirt is there");
        helper.succeed();
    }

    @GameTest(template = ROOM, batch = "opened")
    public void openingTheTableTriggers(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        table(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE));
        helper.assertFalse(advancementDone(helper, player, "opened_table"), "not yet opened");
        helper.useBlock(TABLE, player);
        helper.assertTrue(player.containerMenu instanceof MasterworkMenu, "the menu opened, stone in hand");
        helper.assertTrue(advancementDone(helper, player, "opened_table"), "masterwork:opened_table granted the advancement");
        helper.succeed();
    }

    @GameTest(template = ROOM, batch = "ready_cells")
    public void readyCellsAndWhatPlayersSee(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        MasterworkTableBlockEntity table = table(helper);
        MasterworkMenu menu = new MasterworkMenu(1, player.getInventory(), table);
        helper.assertTrue(table.readyCellsFor(player) == 0, "no recipe: nothing ready");
        menu.select(player, Optional.of(Vanilla.id(recipe(helper, "sword"))));   // diamonds in cell 0, sticks in cell 1
        player.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 3));
        player.getInventory().setItem(1, new ItemStack(Items.STICK, 1));
        helper.assertTrue(table.readyCellsFor(player) == 0b01, "3 of 3 diamonds: cell 0 ready; 1 of 2 sticks: cell 1 not");
        chest(helper, new BlockPos(1, 1, 1), new ItemStack(Items.STICK, 1));
        helper.assertTrue(table.readyCellsFor(player) == 0b11, "the chest's stick makes 2: both ready");
        CompoundTag shown = table.getUpdateTag(helper.getLevel().registryAccess());
        helper.assertTrue(shown.contains("Items") && TestVersions.string(shown, "Recipe").equals("masterwork_test:sword"),
            "players around get the grid and the recipe");
        menu.craft(player);
        helper.assertTrue(table.busy() && !table.getUpdateTag(helper.getLevel().registryAccess()).contains("Crafting"),
            "but never what a craft took");
        helper.succeed();
    }
}
