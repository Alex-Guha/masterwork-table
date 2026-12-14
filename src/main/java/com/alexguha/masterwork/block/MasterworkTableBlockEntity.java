/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.block;

import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.recipe.GridMatch;
import com.alexguha.masterwork.recipe.MasterworkRecipe;
import com.alexguha.masterwork.recipe.MasterworkRecipes;
import com.alexguha.masterwork.network.GridState;
import com.alexguha.masterwork.storage.Allocation;
import com.alexguha.masterwork.storage.Extraction;
import com.alexguha.masterwork.storage.ItemSource;
import com.alexguha.masterwork.storage.PlayerInventorySource;
import com.alexguha.masterwork.storage.SourceScanner;
import com.alexguha.masterwork.platform.Vanilla;
import java.util.Collection;
import net.minecraft.world.item.crafting.RecipeManager;
//? if >=1.21.11 {
/*import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
*///?}
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Clearable;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/**
 * What a table remembers: its 3×3 grid of ghosts (placeholders, never real items) and the recipe selected, both shared
 * by everyone using it and kept across restarts until a craft clears them; the craft it is working on, and results
 * and items kept for crafters who were away.
 */
public class MasterworkTableBlockEntity extends BlockEntity implements Clearable {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** The furthest the config may set the table's reach: a cube of 33 blocks a side */
    public static final int RADIUS = 16;

    /** How far around the table storage counts, as the config sets it (8 by default) */
    public static int radius() {
        return Math.min(RADIUS, MasterworkTable.platform().config().maxRadius());
    }
    public static final int CELLS = 9;
    private static final int GRID_STATE_TICKS = 40;
    private static final int GRID_STATE_RANGE = 16;

    /** The ghosts, one item each. Not a Container of the block entity, so hoppers and pipes never see it. */
    private final SimpleContainer grid = new SimpleContainer(CELLS) {
        @Override
        public void setChanged() {
            super.setChanged();
            MasterworkTableBlockEntity.this.changed();
        }
    };
    private @Nullable ResourceLocation selected;
    /** The craft under way: the table is busy until it finishes */
    private @Nullable TableCraft crafting;
    /** Crafts finished while their crafter was away, kept for them */
    private final List<TableCraft> waiting = new ArrayList<>();
    /**
     * What was given back to a crafter who was away (a craft cancelled by a restart: items that fit nowhere, the levels
     * it spent), kept for them
     */
    private final List<Owed> owed = new ArrayList<>();

    /** Items, or experience levels (the stack then empty), kept for a player */
    public record Owed(UUID player, ItemStack stack, int levels) {
        public static final Codec<Owed> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.CODEC.fieldOf("player").forGetter(Owed::player),
            ItemStack.OPTIONAL_CODEC.optionalFieldOf("stack", ItemStack.EMPTY).forGetter(Owed::stack),
            Codec.INT.optionalFieldOf("levels", 0).forGetter(Owed::levels)
        ).apply(instance, Owed::new));
    }
    /** Counts every change, so that each open menu can tell when to send its player the new state */
    private int changes;
    /** On the server: the cells each nearby player was last told are ready, and when to count them again */
    private final Map<UUID, Integer> readySent = new HashMap<>();
    private int gridStateCooldown;
    private boolean gridStateDue;
    /** On the client: see {@link #readyCells()} and {@link #lift()} */
    private int readyCells;
    private final float[] lift = new float[CELLS];
    private final float[] spin = new float[CELLS];
    private float liftTime;

    public MasterworkTableBlockEntity(BlockPos pos, BlockState state) {
        super(MasterworkBlocks.TABLE_ENTITY.get(), pos, state);
    }

    public SimpleContainer grid() {
        return grid;
    }

    public int changes() {
        return changes;
    }

    private void changed() {
        changes++;
        setChanged();
        if (level != null && !level.isClientSide()) {
            // the grid and recipe to the players around, for the table's top
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            gridStateDue = true;
        }
    }

    /** What players around see of the table: its grid and recipe, never what a craft took or what waits for whom */
    @Override
    //? if <1.21 {
    /*public CompoundTag getUpdateTag() {
    *///?} else {
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
    //?}
        //? if >=1.21.11 {
        /*try (ProblemReporter.ScopedCollector problems = new ProblemReporter.ScopedCollector(problemPath(), LOGGER)) {
            TagValueOutput output = TagValueOutput.createWithContext(problems, registries);
            ContainerHelper.saveAllItems(output, grid.getItems(), true);
            if (selected != null) {
                output.putString("Recipe", selected.toString());
            }
            return output.buildResult();
        }
        *///?} else if >=1.21 {
        CompoundTag tag = new CompoundTag();
        ContainerHelper.saveAllItems(tag, grid.getItems(), registries);
        if (selected != null) {
            tag.putString("Recipe", selected.toString());
        }
        return tag;
        //?} else {
        /*CompoundTag tag = new CompoundTag();
        ContainerHelper.saveAllItems(tag, grid.getItems());
        if (selected != null) {
            tag.putString("Recipe", selected.toString());
        }
        return tag;
        *///?}
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** On the client: the cells whose ingredient the player has enough of, as the server last counted */
    public int readyCells() {
        return readyCells;
    }

    public void setReadyCells(int readyCells) {
        this.readyCells = readyCells;
    }

    /** On the client: how far each cell's item has risen, 0 lying on the top to 1 floating, for the renderer to ease */
    public float[] lift() {
        return lift;
    }

    /** On the client: each floating cell's turn, in degrees from lying (-180 to 180) */
    public float[] spin() {
        return spin;
    }

    /** On the client: the time {@link #lift()} was last moved, in ticks; the renderer's, kept per table */
    public float liftTime() {
        return liftTime;
    }

    public void setLiftTime(float liftTime) {
        this.liftTime = liftTime;
    }

    public @Nullable ResourceLocation selectedId() {
        return selected;
    }

    /** The recipe selected, if it still exists (a /reload can remove it) */
    public Optional<RecipeHolder<MasterworkRecipe>> selectedRecipe() {
        if (selected == null || level == null) {
            return Optional.empty();
        }
        return recipeManager().flatMap(recipes -> MasterworkRecipes.byId(recipes, selected));
    }

    private Collection<RecipeHolder<MasterworkRecipe>> recipes() {
        return recipeManager().map(Vanilla::masterworkRecipes).orElse(List.of());
    }

    /** The recipes: the server's; on the client none from 1.21.2 on (they aren't sent), the client's copy before */
    private Optional<RecipeManager> recipeManager() {
        if (level instanceof ServerLevel server) {
            return Optional.of(server.getServer().getRecipeManager());
        }
        //? if >=1.21.11 {
        /*return Optional.empty();
        *///?} else {
        return level == null ? Optional.empty() : Optional.of(level.getRecipeManager());
        //?}
    }

    /** Selects a recipe from the list (or JEI): its ingredients fill the grid in the recipe's own order */
    public void select(RecipeHolder<MasterworkRecipe> recipe) {
        grid.clearContent();
        // each ingredient in its cell of the recipe's layout
        List<Ingredient> ingredients = recipe.value().ingredients().stream().map(counted -> counted.ingredient()).toList();
        for (int i = 0; i < ingredients.size(); i++) {
            List<ItemStack> items = Vanilla.items(ingredients.get(i));
            grid.setItem(recipe.value().cells().get(i), items.isEmpty() ? ItemStack.EMPTY : items.get(0).copyWithCount(1));
        }
        selected = Vanilla.id(recipe);
        changed();
    }

    /** Deselects the recipe and empties the grid: after a craft, or when the player asks */
    public void clear() {
        grid.clearContent();
        selected = null;
        changed();
    }

    /**
     * After a player placed or removed a ghost: a selected recipe the ghosts no longer fit is deselected (the ghosts
     * stay, as a filter); with none selected, ghosts that are exactly one recipe's ingredients select it, where they are.
     * Never one of two recipes with the same ingredients: the player picks from the list.
     */
    public void ghostsChanged() {
        List<ItemStack> ghosts = grid.getItems().stream().filter(stack -> !stack.isEmpty()).toList();
        Optional<RecipeHolder<MasterworkRecipe>> current = selectedRecipe();
        if (current.isPresent() && !GridMatch.exactly(ghosts, current.get().value().ingredients())) {
            selected = null;
        }
        if (selectedRecipe().isEmpty() && !ghosts.isEmpty()) {
            List<RecipeHolder<MasterworkRecipe>> fitting = recipes().stream()
                .filter(recipe -> GridMatch.exactly(ghosts, recipe.value().ingredients()))
                .toList();
            selected = fitting.size() == 1 ? Vanilla.id(fitting.get(0)) : null;
        }
        changed();
    }

    /** Whether a craft is under way: nobody can use the table until it finishes */
    public boolean busy() {
        return crafting != null;
    }

    public List<TableCraft> waiting() {
        return List.copyOf(waiting);
    }

    public List<Owed> owed() {
        return List.copyOf(owed);
    }

    /** Starts a craft whose ingredients are taken: it finishes on its own at {@link TableCraft#finishAt()} */
    public void startCraft(TableCraft craft) {
        crafting = craft;
        changed();
    }

    /** Every tick on the server: a craft from before the game last stopped is cancelled, one due finishes */
    public void serverTick() {
        if (crafting == null) {
            // every 2 s, and soon after a change: which cells each player near the table has enough for
            gridStateCooldown--;
            if (gridStateCooldown <= 0 || gridStateDue && gridStateCooldown <= GRID_STATE_TICKS - 5) {
                gridStateCooldown = GRID_STATE_TICKS;
                gridStateDue = false;
                sendGridStates();
            }
            return;
        }
        if (!crafting.session().equals(TableCraft.session(level.getServer()))) {
            cancelCraft(false);
        } else if (level.getGameTime() >= crafting.finishAt()) {
            finishCraft();
        }
    }

    /** Tells each player within {@link #GRID_STATE_RANGE} which cells they have enough for, when that changed */
    private void sendGridStates() {
        List<ServerPlayer> near = ((ServerLevel) level).players().stream()
            .filter(player -> player.distanceToSqr(Vec3.atCenterOf(worldPosition)) < GRID_STATE_RANGE * GRID_STATE_RANGE)
            .toList();
        // a player who left is told again when they come back: their client may have dropped the table meanwhile
        readySent.keySet().retainAll(near.stream().map(ServerPlayer::getUUID).toList());
        for (ServerPlayer player : near) {
            int ready = readyCellsFor(player);
            Integer sent = readySent.put(player.getUUID(), ready);
            if (sent == null || sent != ready) {
                MasterworkTable.platform().sendToPlayer(player, new GridState(worldPosition, ready));
            }
        }
    }

    /**
     * The cells whose ingredient of the selected recipe the player could draw all of (bit {@code n} for cell {@code n}):
     * the craft's own count, from their point of view; none without a recipe
     */
    public int readyCellsFor(ServerPlayer player) {
        Optional<RecipeHolder<MasterworkRecipe>> selected = selectedRecipe();
        if (selected.isEmpty()) {
            return 0;
        }
        MasterworkRecipe recipe = selected.get().value();
        Allocation allocation = recipe.allocate(Allocation.Stock.of(SourceScanner.scan(player, worldPosition, radius())));
        int[] cells = GridMatch.cells(grid.getItems(), recipe.ingredients());
        int ready = 0;
        for (int i = 0; i < cells.length; i++) {
            if (allocation.available(i) >= recipe.ingredients().get(i).count() && !grid.getItem(cells[i]).isEmpty()) {
                ready |= 1 << cells[i];
            }
        }
        return ready;
    }

    /**
     * Gives the craft's result to its crafter, puts its crafting remainders (empty buckets) back where the ingredients
     * came from, and clears the table. A crafter who is not online (they left; the server kept crafting) gets the
     * result the next time they use the table.
     */
    private void finishCraft() {
        TableCraft craft = crafting;
        crafting = null;
        ServerPlayer crafter = crafter(craft);
        for (TableCraft.Taken taken : craft.taken()) {
            giveBack(craft, taken, Extraction.remainders(taken.stack()), crafter, false);
        }
        if (crafter != null) {
            craft.deliver(crafter, worldPosition);
        } else {
            waiting.add(craft);
        }
        clear();
    }

    /**
     * Cancels the craft under way: the items shown flying in were never the table's, so every ingredient goes back
     * where it came from, and the recipe stays selected for another try. When the table is going ({@code removed}),
     * what fits nowhere drops; otherwise what is the crafter's and can't reach them waits for them.
     */
    private void cancelCraft(boolean removed) {
        TableCraft craft = crafting;
        crafting = null;
        ServerPlayer crafter = crafter(craft);
        for (TableCraft.Taken taken : craft.taken()) {
            giveBack(craft, taken, taken.stack(), crafter, removed);
        }
        if (craft.levels() > 0) {
            if (crafter != null) {
                crafter.giveExperienceLevels(craft.levels());
            } else if (removed) {
                dropLevels(craft.levels());
            } else {
                owed.add(new Owed(craft.crafter(), ItemStack.EMPTY, craft.levels()));
            }
        }
        changed();
    }

    /**
     * Levels given back to no one (the table is going and its crafter is away), as experience orbs on the table: as
     * many points as those levels take from none, as nothing says what the crafter had
     */
    private void dropLevels(int levels) {
        int points = 0;
        for (int level = 0; level < levels; level++) {
            points += experienceForLevel(level);
        }
        ExperienceOrb.award((ServerLevel) level, Vec3.atCenterOf(worldPosition), points);
    }

    /** Vanilla's points from {@code level} to the next ({@code Player.getXpNeededForNextLevel}) */
    private static int experienceForLevel(int level) {
        return level >= 30 ? 112 + (level - 30) * 9 : level >= 15 ? 37 + (level - 15) * 5 : 7 + level * 2;
    }

    private @Nullable ServerPlayer crafter(TableCraft craft) {
        return level.getServer().getPlayerList().getPlayer(craft.crafter());
    }

    /**
     * Gives items back to the slot they came from, or that storage, or the crafter's inventory; what fits nowhere drops
     * at the crafter's feet, or on the table when it is going, or is kept for a crafter who is away
     */
    private void giveBack(TableCraft craft, TableCraft.Taken taken, ItemStack items, @Nullable ServerPlayer crafter,
                          boolean removed) {
        if (items.isEmpty() || taken.endless()) {
            return;
        }
        ServerLevel serverLevel = (ServerLevel) level;
        ItemSource source = null;
        if (taken.from().isPresent()) {
            BlockPos pos = taken.from().get();
            // a table moved since the craft started finds other blocks at those positions: the crafter gets it all
            if (craft.startedAt(level, worldPosition) && serverLevel.isLoaded(pos)) {
                source = MasterworkTable.platform().itemSource(serverLevel, pos);   // null if it was broken since
            }
        } else if (crafter != null) {
            source = new PlayerInventorySource(crafter.getInventory());
        }
        ItemStack rest = Extraction.giveBack(source, taken.slot(), items, crafter);
        if (rest.isEmpty()) {
            return;
        }
        if (removed) {
            Extraction.drop(serverLevel, worldPosition, rest);
        } else if (crafter != null) {
            Vanilla.drop(crafter, rest);
        } else {
            owed.add(new Owed(craft.crafter(), rest, 0));
        }
    }

    /** Gives a player what the table finished, or gave back, for them while they were away */
    public void deliverWaiting(ServerPlayer player) {
        List<TableCraft> theirs = waiting.stream().filter(craft -> craft.crafter().equals(player.getUUID())).toList();
        List<Owed> theirItems = owed.stream().filter(one -> one.player().equals(player.getUUID())).toList();
        if (theirs.isEmpty() && theirItems.isEmpty()) {
            return;
        }
        waiting.removeAll(theirs);
        owed.removeAll(theirItems);
        theirs.forEach(craft -> craft.deliver(player, worldPosition));
        for (Owed one : theirItems) {
            if (one.levels() > 0) {
                player.giveExperienceLevels(one.levels());
            }
            ItemStack rest = Extraction.giveBack(null, 0, one.stack(), player);
            if (!rest.isEmpty()) {
                Vanilla.drop(player, rest);
            }
        }
        changed();
    }

    /** The table is being broken or replaced: a craft under way is cancelled, and what waits drops */
    //? if >=1.21.11 {
    /*/^* The block goes (another block replaces it): {@link #removed} ^/
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        removed();
    }
    *///?}

    public void removed() {
        if (crafting != null) {
            cancelCraft(true);
        }
        waiting.forEach(craft -> Extraction.drop((ServerLevel) level, worldPosition, craft.result()));
        owed.forEach(one -> {
            Extraction.drop((ServerLevel) level, worldPosition, one.stack());
            if (one.levels() > 0) {
                dropLevels(one.levels());
            }
        });
        waiting.clear();
        owed.clear();
    }

    /**
     * Forgets the craft under way and what waits for whom, giving nothing back. Movers that carry a block's data to a
     * new place (Sable's ship assembly, {@code /clone ... move}) save the table, clear it, then remove it: the copy
     * holds the craft and its items, so the table left behind must have none to return. Commands that overwrite a
     * table ({@code /setblock}, {@code /fill}) clear it too, as they empty a chest.
     */
    @Override
    public void clearContent() {
        crafting = null;
        waiting.clear();
        owed.clear();
        setChanged();
    }

    //? if >=1.21.11 {
    /*@Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, grid.getItems(), true);
        if (selected != null) {
            output.putString("Recipe", selected.toString());
        }
        output.storeNullable("Crafting", TableCraft.CODEC, crafting);
        if (!waiting.isEmpty()) {
            output.store("Waiting", TableCraft.CODEC.listOf(), List.copyOf(waiting));
        }
        if (!owed.isEmpty()) {
            output.store("Owed", Owed.CODEC.listOf(), List.copyOf(owed));
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        Collections.fill(grid.getItems(), ItemStack.EMPTY);   // not clearContent: loading is no change to send anyone
        ContainerHelper.loadAllItems(input, grid.getItems());
        readyCells = 0;   // on the client, a new grid: the server tells again which cells are ready
        selected = input.getString("Recipe").map(ResourceLocation::tryParse).orElse(null);
        crafting = input.read("Crafting", TableCraft.CODEC).orElse(null);
        waiting.clear();
        input.read("Waiting", TableCraft.CODEC.listOf()).ifPresent(waiting::addAll);
        owed.clear();
        input.read("Owed", Owed.CODEC.listOf()).ifPresent(owed::addAll);
    }
    *///?} else if <1.21 {
    /*@Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, grid.getItems());
        if (selected != null) {
            tag.putString("Recipe", selected.toString());
        }
        if (crafting != null) {
            TableCraft.CODEC.encodeStart(NbtOps.INSTANCE, crafting).result().ifPresent(craft -> tag.put("Crafting", craft));
        }
        if (!waiting.isEmpty()) {
            TableCraft.CODEC.listOf().encodeStart(NbtOps.INSTANCE, waiting).result().ifPresent(crafts -> tag.put("Waiting", crafts));
        }
        if (!owed.isEmpty()) {
            Owed.CODEC.listOf().encodeStart(NbtOps.INSTANCE, owed).result().ifPresent(items -> tag.put("Owed", items));
        }
    }

    /^* 1.20.1: no registries are needed to read the table's data (items name themselves by id) ^/
    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        Collections.fill(grid.getItems(), ItemStack.EMPTY);   // not clearContent: loading is no change to send anyone
        ContainerHelper.loadAllItems(tag, grid.getItems());
        readyCells = 0;   // on the client, a new grid: the server tells again which cells are ready
        selected = tag.contains("Recipe") ? ResourceLocation.tryParse(tag.getString("Recipe")) : null;
        crafting = tag.contains("Crafting")
            ? TableCraft.CODEC.parse(NbtOps.INSTANCE, tag.get("Crafting")).resultOrPartial(LOGGER::error).orElse(null)
            : null;
        waiting.clear();
        if (tag.contains("Waiting")) {
            TableCraft.CODEC.listOf().parse(NbtOps.INSTANCE, tag.get("Waiting")).resultOrPartial(LOGGER::error).ifPresent(waiting::addAll);
        }
        owed.clear();
        if (tag.contains("Owed")) {
            Owed.CODEC.listOf().parse(NbtOps.INSTANCE, tag.get("Owed")).resultOrPartial(LOGGER::error).ifPresent(owed::addAll);
        }
    }
    *///?} else {
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, grid.getItems(), registries);
        if (selected != null) {
            tag.putString("Recipe", selected.toString());
        }
        RegistryOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
        if (crafting != null) {
            TableCraft.CODEC.encodeStart(ops, crafting).ifSuccess(craft -> tag.put("Crafting", craft));
        }
        if (!waiting.isEmpty()) {
            TableCraft.CODEC.listOf().encodeStart(ops, waiting).ifSuccess(crafts -> tag.put("Waiting", crafts));
        }
        if (!owed.isEmpty()) {
            Owed.CODEC.listOf().encodeStart(ops, owed).ifSuccess(items -> tag.put("Owed", items));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        Collections.fill(grid.getItems(), ItemStack.EMPTY);   // not clearContent: loading is no change to send anyone
        ContainerHelper.loadAllItems(tag, grid.getItems(), registries);
        readyCells = 0;   // on the client, a new grid: the server tells again which cells are ready
        selected = tag.contains("Recipe") ? ResourceLocation.tryParse(tag.getString("Recipe")) : null;
        RegistryOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
        crafting = tag.contains("Crafting")
            ? TableCraft.CODEC.parse(ops, tag.get("Crafting")).resultOrPartial(LOGGER::error).orElse(null)
            : null;
        waiting.clear();
        if (tag.contains("Waiting")) {
            TableCraft.CODEC.listOf().parse(ops, tag.get("Waiting")).resultOrPartial(LOGGER::error).ifPresent(waiting::addAll);
        }
        owed.clear();
        if (tag.contains("Owed")) {
            Owed.CODEC.listOf().parse(ops, tag.get("Owed")).resultOrPartial(LOGGER::error).ifPresent(owed::addAll);
        }
    }
    //?}
}
