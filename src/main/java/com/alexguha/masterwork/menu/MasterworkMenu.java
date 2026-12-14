/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.menu;

import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.block.MasterworkTableBlockEntity;
import com.alexguha.masterwork.block.TableCraft;
import com.alexguha.masterwork.network.DrawIn;
import com.alexguha.masterwork.network.TableState;
import com.alexguha.masterwork.recipe.GridMatch;
import com.alexguha.masterwork.recipe.MasterworkRecipe;
import com.alexguha.masterwork.recipe.MasterworkRecipes;
import com.alexguha.masterwork.storage.Allocation;
import com.alexguha.masterwork.storage.Extraction;
import com.alexguha.masterwork.storage.SourceScanner;
import com.alexguha.masterwork.platform.Vanilla;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The table's menu: its 3×3 grid of ghosts above the player's inventory. A ghost cell never holds a real item: a click
 * with an item sets a ghost of it and the player keeps the item, a click with an empty hand clears it, and no other
 * click (drag, double click, shift click, hotbar key, drop key) takes anything out. The grid is the table's own, so
 * every open menu shows the same ghosts. Recipes, counts and the Craft button travel in our own payloads.
 */
public class MasterworkMenu extends AbstractContainerMenu {
    /** Where the table's own panel starts on the screen: the recipe book is to its left */
    public static final int PANEL_X = 149;
    public static final int GRID_X = PANEL_X + 61;
    public static final int GRID_Y = 17;
    public static final int INVENTORY_X = PANEL_X + 8;
    public static final int INVENTORY_Y = 84;
    private static final int CELLS = MasterworkTableBlockEntity.CELLS;
    /** How often the counts are sent while the menu is open, in ticks */
    private static final int UPDATE_TICKS = 20;
    /** Each craft scans every storage around the table: one per player every few ticks at most */
    private static final int CRAFT_COOLDOWN_TICKS = 5;
    /** How far from the table players see a craft's draw-in */
    private static final int DRAW_IN_RANGE = 48;

    private final Container grid;
    /** The table, on the server; null on the client */
    private final @Nullable MasterworkTableBlockEntity table;
    private final Player player;
    private int ticksToUpdate;
    /** The table's change count when the state was last sent: a change by anyone sends a new state at once */
    private int changesSent = -1;
    /** On the server: the recipes locked and craftable for the player, as last counted (each second) */
    private Set<ResourceLocation> lockedCounted = Set.of();
    private Set<ResourceLocation> craftableCounted = Set.of();
    /** The game time from which this menu may craft again */
    private long nextCraft;
    /** On the client: the last state the server sent */
    private TableState state = TableState.NONE;

    /** The client's menu */
    public MasterworkMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, new SimpleContainer(CELLS), null);
    }

    /** The server's menu, on a table */
    public MasterworkMenu(int containerId, Inventory inventory, MasterworkTableBlockEntity table) {
        this(containerId, inventory, table.grid(), table);
    }

    private MasterworkMenu(int containerId, Inventory inventory, Container grid, @Nullable MasterworkTableBlockEntity table) {
        super(MasterworkMenus.TABLE.get(), containerId);
        this.grid = grid;
        this.table = table;
        this.player = inventory.player;
        for (int cell = 0; cell < CELLS; cell++) {
            addSlot(new GhostSlot(grid, cell, GRID_X + cell % 3 * 18, GRID_Y + cell / 3 * 18));
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                //? if >=26.4 {
                /*addSlot(new Slot(inventory, 9 + row * 9 + column, INVENTORY_X + column * 18, INVENTORY_Y + row * 18,
                    Slot.Section.INVENTORY));
                *///?} else {
                addSlot(new Slot(inventory, 9 + row * 9 + column, INVENTORY_X + column * 18, INVENTORY_Y + row * 18));
                //?}
            }
        }
        for (int column = 0; column < 9; column++) {
            //? if >=26.4 {
            /*addSlot(new Slot(inventory, column, INVENTORY_X + column * 18, INVENTORY_Y + 58, Slot.Section.HOTBAR));
            *///?} else {
            addSlot(new Slot(inventory, column, INVENTORY_X + column * 18, INVENTORY_Y + 58));
            //?}
        }
    }

    /** A cell of the grid: shows a ghost, and nothing can be put in or taken out of it by vanilla's click handling */
    public static final class GhostSlot extends Slot {
        GhostSlot(Container grid, int cell, int x, int y) {
            //? if >=26.4 {
            /*super(grid, cell, x, y, Slot.Section.INPUT);   // what screen readers call the cells
            *///?} else {
            super(grid, cell, x, y);
            //?}
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (slotId >= 0 && slotId < CELLS) {
            ItemStack ghost = switch (clickType) {
                case PICKUP -> getCarried();                                  // an empty hand clears the cell
                case SWAP -> player.getInventory().getItem(button);          // a hotbar key sets that slot's item
                case QUICK_MOVE, THROW -> ItemStack.EMPTY;                   // shift click or the drop key clear it
                default -> null;                                             // a drag, middle or double click: nothing
            };
            if (ghost != null) {
                setGhost(slotId, ghost);
            }
            return;
        }
        super.clicked(slotId, button, clickType, player);
    }

    /**
     * Shift click on an inventory item: its ghost goes in the first empty cell, even when the grid shows it already, as
     * a recipe can call for an item in several cells
     */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack stack = slots.get(index).getItem();
        if (index >= CELLS && !stack.isEmpty()) {
            for (int cell = 0; cell < CELLS; cell++) {
                if (grid.getItem(cell).isEmpty()) {
                    setGhost(cell, stack);
                    break;
                }
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return !(slot instanceof GhostSlot) && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public boolean canDragTo(Slot slot) {
        return !(slot instanceof GhostSlot);
    }

    /** A ghost of {@code stack} in {@code cell}, for an item the player doesn't hold (from a recipe viewer) */
    public void placeGhost(int cell, ItemStack stack) {
        if (cell >= 0 && cell < CELLS && !stack.isEmpty()) {
            setGhost(cell, stack);
        }
    }

    private void setGhost(int cell, ItemStack stack) {
        grid.setItem(cell, stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1));
        if (table != null) {
            table.ghostsChanged();
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return table == null || !table.busy() && Container.stillValidBlockEntity(table, player);
    }

    /**
     * Every tick on the server: the slots as vanilla does, then our state each second, and the selected recipe's counts
     * at once when the table changed
     */
    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (table == null || !(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        if (--ticksToUpdate <= 0) {
            ticksToUpdate = UPDATE_TICKS;
            changesSent = table.changes();
            MasterworkTable.platform().sendToPlayer(serverPlayer, state(serverPlayer));
        } else if (table.changes() != changesSent) {
            // the grid or the selection: which recipes are locked or craftable doesn't depend on them
            changesSent = table.changes();
            MasterworkTable.platform().sendToPlayer(serverPlayer, selectedState(serverPlayer));
        }
    }

    /** What the player's screen shows, every recipe counted now */
    public TableState state(ServerPlayer player) {
        Allocation.Stock stock = stock(player);
        Set<ResourceLocation> locked = new HashSet<>();
        Set<ResourceLocation> craftable = new HashSet<>();
        for (RecipeHolder<MasterworkRecipe> recipe : Vanilla.masterworkRecipes(Vanilla.server(player))) {
            MasterworkRecipe value = recipe.value();
            if (!value.requirementsMet(player)) {
                locked.add(Vanilla.id(recipe));
            } else if (value.canPay(player) && Allocation.enough(value.ingredients(), stock, value.copyIngredient())) {
                craftable.add(Vanilla.id(recipe));
            }
        }
        lockedCounted = locked;
        craftableCounted = craftable;
        return selectedState(stock);
    }

    /** What the player's screen shows, the selected recipe counted now, the others as last counted */
    private TableState selectedState(ServerPlayer player) {
        return selectedState(stock(player));
    }

    private TableState selectedState(Allocation.Stock stock) {
        Optional<RecipeHolder<MasterworkRecipe>> selected = table.selectedRecipe();
        List<Long> available = selected.map(recipe -> {
            Allocation allocation = recipe.value().allocate(stock);
            return IntStream.range(0, recipe.value().ingredients().size()).mapToObj(allocation::available).toList();
        }).orElse(List.of());
        return new TableState(containerId, selected.map(Vanilla::id), available, lockedCounted, craftableCounted);
    }

    /** What the player may draw from: their inventory and the storage around the table */
    private Allocation.Stock stock(ServerPlayer player) {
        return Allocation.Stock.of(SourceScanner.scan(player, table.getBlockPos(), MasterworkTableBlockEntity.radius()));
    }

    /** From the recipe list: select a recipe, or none to empty the grid */
    public void select(ServerPlayer player, Optional<ResourceLocation> id) {
        if (id.isEmpty()) {
            table.clear();
            return;
        }
        MasterworkRecipes.byId(Vanilla.server(player).getRecipeManager(), id.get()).ifPresent(table::select);
    }

    /**
     * The Craft button. The server checks everything again (the requirements, then a fresh count) and takes the
     * ingredients; the table then shows them flying in, and the crafter gets the result when the show ends. Every menu
     * on the table closes meanwhile: it is busy.
     */
    public void craft(ServerPlayer player) {
        long now = player.level().getGameTime();
        if (now < nextCraft || table.busy()) {
            return;
        }
        Optional<RecipeHolder<MasterworkRecipe>> selected = table.selectedRecipe();
        if (selected.isEmpty() || !selected.get().value().requirementsMet(player) || !selected.get().value().canPay(player)) {
            return;   // the button is greyed then: only a menu a moment behind the server gets here
        }
        nextCraft = now + CRAFT_COOLDOWN_TICKS;   // a refused click doesn't hold up the next one
        MasterworkRecipe recipe = selected.get().value();
        Optional<List<Extraction.Taken>> taken =
            Extraction.extract(recipe.allocate(stock(player)), player, table.getBlockPos());
        if (taken.isEmpty()) {
            Vanilla.actionBar(player, Component.translatable("masterwork.craft.storage_changed"));
            ticksToUpdate = 0;   // the right counts at once
            return;
        }
        // the levels, as the anvil takes them: none from a creative player
        int levels = player.getAbilities().instabuild ? 0 : recipe.xpCost();
        if (levels > 0) {
            player.giveExperienceLevels(-levels);
        }
        // the result, with the components of the item taken for the cell that carries them over
        ItemStack source = taken.get().stream().filter(one -> one.ingredient() == recipe.copyIngredient())
            .findFirst().map(Extraction.Taken::stack).orElse(ItemStack.EMPTY);
        ItemStack result = recipe.resultFrom(source);
        List<ItemStack> grid = table.grid().getItems().stream().map(ItemStack::copy).toList();
        DrawIn drawIn = DrawIn.of(table.getBlockPos(), player, result, taken.get(),
            GridMatch.cells(grid, recipe.ingredients()));
        table.startCraft(new TableCraft(player.getUUID(), TableCraft.session(Vanilla.server(player)), Vanilla.id(selected.get()),
            result, TableCraft.Taken.of(taken.get()), grid, now + drawIn.ticks(), levels,
            Optional.of(GlobalPos.of(player.level().dimension(), table.getBlockPos()))));
        player.closeContainer();
        for (ServerPlayer watcher : Vanilla.level(player).players()) {
            // by the entity's distance, which Sable measures as players see it when the table is on a ship
            if (watcher.distanceToSqr(Vec3.atCenterOf(table.getBlockPos())) < DRAW_IN_RANGE * DRAW_IN_RANGE) {
                MasterworkTable.platform().sendToPlayer(watcher, drawIn);
            }
        }
    }

    /** On the client: the last state the server sent, if it is for this menu */
    public TableState state() {
        return state.containerId() == containerId ? state : TableState.NONE;
    }

    public void setState(TableState state) {
        this.state = state;
    }
}
