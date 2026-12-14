/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.storage;

import com.alexguha.masterwork.platform.Ids;
import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.recipe.CountedIngredient;
import com.alexguha.masterwork.platform.Vanilla;
import it.unimi.dsi.fastutil.Hash;
import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenCustomHashMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
//? if <1.21 {
/*import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
*///?} else {
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.WritableBookContent;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.entity.PotDecorations;
//?}
import org.jetbrains.annotations.Nullable;

/**
 * How a recipe's ingredients would be drawn from a list of sources: how many of each are available, and which slots
 * each would take from. Counting and crafting use the same allocation, so the counts shown never promise a craft that
 * fails. When ingredients overlap ({@code #planks} and {@code oak_planks}), the most specific (the one matching the
 * fewest items) is served first, and the others count only what it leaves.
 */
public final class Allocation {
    /** Stacks of one item with the same components are one kind (vanilla's {@code ItemStackLinkedSet.TYPE_AND_TAG}) */
    private static final Hash.Strategy<ItemStack> SAME_ITEM_AND_COMPONENTS = new Hash.Strategy<>() {
        @Override
        public int hashCode(ItemStack stack) {
            return ItemStack.hashItemAndComponents(stack);
        }

        @Override
        public boolean equals(ItemStack a, ItemStack b) {
            return a == b || a != null && b != null && a.isEmpty() == b.isEmpty() && ItemStack.isSameItemSameComponents(a, b);
        }
    };

    /** {@code amount} items to take from one slot of one source */
    public record Draw(ItemSource source, int slot, int amount) {
    }

    private final List<CountedIngredient> ingredients;
    private final int asIs;
    private final long[] available;
    private final List<List<Draw>> draws;

    private Allocation(List<CountedIngredient> ingredients, int asIs, long[] available, List<List<Draw>> draws) {
        this.ingredients = ingredients;
        this.asIs = asIs;
        this.available = available;
        this.draws = draws;
    }

    /**
     * Every slot with items in the sources, read once: a menu counts all its recipes from one stock. The sources in the
     * order they are drawn from: the player's inventory first, as {@link SourceScanner} lists them.
     */
    public static final class Stock {
        private final List<ItemSource> sources = new ArrayList<>();
        private final List<Integer> slots = new ArrayList<>();
        private final List<ItemStack> stacks = new ArrayList<>();
        /**
         * The slots grouped by kind of stack, one item with the same components: every ingredient takes all of a kind
         * or none of it, so each kind is tested once rather than each stack
         */
        private final List<Kind> kinds = new ArrayList<>();
        private final Map<Item, List<Kind>> kindsByItem = new IdentityHashMap<>();
        /** What {@link #usable} found for each ingredient (by value: recipes share tags), plain and taken as is */
        private final Map<Ingredient, Usable> usable = new HashMap<>();
        private final Map<Ingredient, Usable> usableAsIs = new HashMap<>();

        /** One kind of stack, as one of its stacks, and the stock's slots that hold it, in drawing order */
        private record Kind(ItemStack sample, IntList slots) {
        }

        public static Stock of(List<ItemSource> sources) {
            Stock stock = new Stock();
            // two sources can show the same stack (both halves of a double chest, a storage controller and its
            // drawers): a stack already seen is counted once
            Set<ItemStack> seen = Collections.newSetFromMap(new IdentityHashMap<>());
            // most stacks carry no components of their own: those are told apart by their item alone, cheaper than
            // hashing every component
            Map<Item, Kind> plainKinds = new IdentityHashMap<>();
            Map<ItemStack, Kind> patchedKinds = new Object2ObjectOpenCustomHashMap<>(SAME_ITEM_AND_COMPONENTS);
            for (ItemSource source : sources) {
                for (int index = 0; index < source.slots(); index++) {
                    ItemStack stack = source.peek(index);
                    // asked before the stack is marked seen: another source may give what this one only shows
                    if (!stack.isEmpty() && source.gives(index) && seen.add(stack)) {
                        boolean plain = stack.getComponentsPatch().isEmpty();
                        Kind kind = plain ? plainKinds.get(stack.getItem()) : patchedKinds.get(stack);
                        if (kind == null) {
                            kind = new Kind(stack, new IntArrayList());
                            if (plain) {
                                plainKinds.put(stack.getItem(), kind);
                            } else {
                                patchedKinds.put(stack, kind);
                            }
                            stock.kinds.add(kind);
                            stock.kindsByItem.computeIfAbsent(stack.getItem(), item -> new ArrayList<>()).add(kind);
                        }
                        kind.slots().add(stock.stacks.size());
                        stock.sources.add(source);
                        stock.slots.add(index);
                        stock.stacks.add(stack);
                    }
                }
            }
            return stock;
        }

        /** The stock's slots, in drawing order, whose items the ingredient may use ({@link #usable}), and their total */
        private record Usable(int[] slots, long total) {
        }

        private Usable usable(Ingredient ingredient, boolean asIs) {
            return (asIs ? usableAsIs : usable).computeIfAbsent(ingredient, key -> findUsable(key, asIs));
        }

        private Usable findUsable(Ingredient ingredient, boolean asIs) {
            List<Kind> candidates = kinds;
            if (MasterworkTable.platform().matchesListedItems(ingredient)) {
                // only the kinds of the items it lists
                candidates = new ArrayList<>();
                Set<Item> listed = Collections.newSetFromMap(new IdentityHashMap<>());
                for (ItemStack item : Vanilla.items(ingredient)) {
                    if (listed.add(item.getItem())) {
                        candidates.addAll(kindsByItem.getOrDefault(item.getItem(), List.of()));
                    }
                }
            }
            IntList found = new IntArrayList();
            int matching = 0;
            for (Kind kind : candidates) {
                if (Allocation.usable(kind.sample(), ingredient, asIs)) {
                    found.addAll(kind.slots());
                    matching++;
                }
            }
            int[] slots = found.toIntArray();
            if (matching > 1) {
                Arrays.sort(slots);   // several kinds' slots, back in drawing order
            }
            long total = 0;
            for (int slot : slots) {
                total += stacks.get(slot).getCount();
            }
            return new Usable(slots, total);
        }
    }

    public static Allocation of(List<CountedIngredient> ingredients, List<ItemSource> sources) {
        return of(ingredients, Stock.of(sources));
    }

    public static Allocation of(List<CountedIngredient> ingredients, Stock stock) {
        return of(ingredients, stock, -1);
    }

    /** As {@link #of(List, Stock)}, ingredient {@code asIs} taking items as they are (-1 for none) */
    public static Allocation of(List<CountedIngredient> ingredients, Stock stock, int asIs) {
        return allocate(ingredients, stock, asIs, false);
    }

    /** Whether the stock holds enough of every ingredient, as {@code of(...).enough()} says, stopping at the first short */
    public static boolean enough(List<CountedIngredient> ingredients, Stock stock, int asIs) {
        return allocate(ingredients, stock, asIs, true) != null;
    }

    /** The allocation; with {@code stopWhenShort}, null as soon as an ingredient is short */
    private static @Nullable Allocation allocate(List<CountedIngredient> ingredients, Stock stock, int asIs,
                                                 boolean stopWhenShort) {
        // how many items of each slot the ingredients served so far have claimed: few slots, as each stops when served
        Int2IntMap claimed = new Int2IntOpenHashMap();
        long[] available = new long[ingredients.size()];
        List<List<Draw>> draws = new ArrayList<>();
        for (int i = 0; i < ingredients.size(); i++) {
            draws.add(new ArrayList<>());
        }
        List<Integer> mostSpecificFirst = IntStream.range(0, ingredients.size()).boxed()
            .sorted(Comparator.comparingInt(i -> Vanilla.items(ingredients.get(i).ingredient()).size()))
            .toList();
        for (int i : mostSpecificFirst) {
            Stock.Usable usable = stock.usable(ingredients.get(i).ingredient(), i == asIs);
            // what its slots hold, less what earlier ingredients claimed of them
            available[i] = usable.total();
            for (Int2IntMap.Entry entry : claimed.int2IntEntrySet()) {
                if (Arrays.binarySearch(usable.slots(), entry.getIntKey()) >= 0) {
                    available[i] -= entry.getIntValue();
                }
            }
            long needed = ingredients.get(i).count();
            if (stopWhenShort && available[i] < needed) {
                return null;
            }
            for (int slot : usable.slots()) {
                if (needed == 0) {
                    break;
                }
                int unclaimed = stock.stacks.get(slot).getCount() - claimed.get(slot);
                int claiming = (int) Math.min(unclaimed, needed);
                if (claiming > 0) {
                    draws.get(i).add(new Draw(stock.sources.get(slot), stock.slots.get(slot), claiming));
                    claimed.put(slot, claimed.get(slot) + claiming);
                    needed -= claiming;
                }
            }
        }
        return new Allocation(ingredients, asIs, available, draws);
    }

    /**
     * Whether a stack may be used for an ingredient. Like the recipe book's autofill, the table never takes damaged,
     * enchanted or renamed items, nor anything holding something that would be lost with it ({@link #holdsSomething}),
     * unless the ingredient asks for such items itself.
     */
    public static boolean usable(ItemStack stack, Ingredient ingredient) {
        return usable(stack, ingredient, false);
    }

    /** {@link #usable(ItemStack, Ingredient)}, or any item the ingredient matches when it is taken {@code asIs} */
    public static boolean usable(ItemStack stack, Ingredient ingredient, boolean asIs) {
        if (!ingredient.test(stack)) {
            return false;
        }
        if (asIs || MasterworkTable.platform().testsComponents(ingredient)) {
            return true;
        }
        //? if <1.21 {
        /*if (stack.isDamaged() || stack.isEnchanted() || stack.hasCustomHoverName()) {
            return false;
        }
        if (stack.getItem() instanceof net.minecraft.world.item.MobBucketItem) {
            return true;   // the mob's data names a kind of fish or axolotl, as 1.21's bucket data does
        }
        CompoundTag tag = stack.getTag();
        return tag == null || tag.getAllKeys().stream().noneMatch(key -> holdsSomething(key, tag));
        *///?} else {
        if (stack.isDamaged() || stack.isEnchanted() || stack.has(DataComponents.CUSTOM_NAME)) {
            return false;
        }
        for (TypedDataComponent<?> component : stack.getComponentsPatch().split().added()) {
            if (holdsSomething(component.type(), component.value())) {
                return false;
            }
        }
        return true;
        //?}
    }
    //? if <1.21 {

    /*/^*
     * Before 1.20.5 an item kept its data in NBT, as keys of its tag: these of vanilla's name a kind or a look (a potion,
     * a colour, a fish in a bucket, a model) and are no loss; so are these of other mods, the keys of what later
     * versions' {@code masterwork:not_contents} names (an animation's id, a spoiling timer, a storage's wood and colours,
     * an upgrade's face and slot, a spirit's mining time and rolls)
     ^/
    private static final Set<String> KINDS = Set.of("Damage", "RepairCost", "display", "CustomModelData", "HideFlags",
        "Unbreakable", "Enchantments", "StoredEnchantments", "AttributeModifiers", "CanDestroy", "CanPlaceOn", "Potion",
        "CustomPotionColor", "CustomPotionEffects", "Effects", "Fireworks", "Explosion", "BucketVariantTag", "SkullOwner",
        "instrument", "DebugProperty", "Recipes",
        "GeckoLibID", "spoiled:SpoilTimer", "spoiled:SpoilMaxTime", "woodType", "mainColor", "accentColor", "Direction",
        "Slot", "maxMiningTime", "rollsPerOperation");

    /^*
     * Whether a key of an item's tag holds something that would be lost with it: another mod's always does (mods keep
     * contents there: storage cells, backpacks, energy, fluids), vanilla's when it holds contents (a bundle's items, a
     * loaded crossbow, a book's pages, a block's data with something in it) or is something of its own (a map, a trim,
     * a lodestone, a written book, an entity). The tag {@code masterwork:not_contents} names components, which 1.20.1
     * doesn't have: it has no effect here
     ^/
    private static boolean holdsSomething(String key, CompoundTag tag) {
        if (KINDS.contains(key)) {
            return false;
        }
        return switch (key) {
            case "Items", "ChargedProjectiles", "pages" -> !tag.getList(key, Tag.TAG_COMPOUND).isEmpty()
                || !tag.getList(key, Tag.TAG_STRING).isEmpty();
            case "Charged" -> false;
            case "BlockEntityTag" -> {
                // a shulker box's items, a hive's bees, a pot's sherds, any other block's data
                CompoundTag data = tag.getCompound(key);
                yield data.getAllKeys().stream().anyMatch(inner -> switch (inner) {
                    case "Items", "Bees", "sherds" -> !data.getList(inner, Tag.TAG_COMPOUND).isEmpty()
                        || !data.getList(inner, Tag.TAG_STRING).isEmpty();
                    case "id", "Patterns", "Base" -> false;   // a banner's or shield's look
                    default -> true;
                });
            }
            default -> true;
        };
    }
    *///?} else {

    /** Components that hold nothing a craft would lose, though another mod's (pack makers add to it) */
    public static final TagKey<DataComponentType<?>> NOT_CONTENTS = TagKey.create(Registries.DATA_COMPONENT_TYPE,
        Ids.of(MasterworkTable.MODID, "not_contents"));

    /** Vanilla's components that are something of their own, set at all: a block's or entity's data, a map, a trim */
    private static final Set<DataComponentType<?>> HOLDING = Set.of(DataComponents.BLOCK_ENTITY_DATA,
        DataComponents.ENTITY_DATA, DataComponents.CONTAINER_LOOT, DataComponents.WRITTEN_BOOK_CONTENT,
        DataComponents.MAP_ID, DataComponents.LODESTONE_TRACKER, DataComponents.TRIM);

    /**
     * Whether a component an item carries holds something that would be lost with it. Another mod's always does,
     * unless tagged {@link #NOT_CONTENTS}: mods keep contents there (storage cells, backpacks, energy, fluids); vanilla's
     * when it holds contents (a shulker box's items, a bundle's, bees, a loaded crossbow, custom data, a book's pages,
     * a decorated pot's sherds) or is one of {@link #HOLDING}. Vanilla's others name a kind (a potion, a colour, a
     * fish in a bucket) or a look, and are no loss.
     */
    private static boolean holdsSomething(DataComponentType<?> type, Object value) {
        ResourceLocation id = BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(type);
        if (id == null || !id.getNamespace().equals(ResourceLocation.DEFAULT_NAMESPACE)) {
            return !BuiltInRegistries.DATA_COMPONENT_TYPE.wrapAsHolder(type).is(NOT_CONTENTS);
        }
        if (HOLDING.contains(type)) {
            return true;
        }
        if (type == DataComponents.CONTAINER) {
            return ((ItemContainerContents) value).nonEmptyItems().iterator().hasNext();
        }
        if (type == DataComponents.BUNDLE_CONTENTS) {
            return !((BundleContents) value).isEmpty();
        }
        if (type == DataComponents.CUSTOM_DATA) {
            return !((CustomData) value).isEmpty();
        }
        if (type == DataComponents.BEES) {
            return !((List<?>) value).isEmpty();
        }
        if (type == DataComponents.CHARGED_PROJECTILES) {
            return !((ChargedProjectiles) value).isEmpty();
        }
        if (type == DataComponents.WRITABLE_BOOK_CONTENT) {
            return !((WritableBookContent) value).pages().isEmpty();
        }
        if (type == DataComponents.POT_DECORATIONS) {
            return !value.equals(PotDecorations.EMPTY);
        }
        return false;
    }
    //?}

    public List<CountedIngredient> ingredients() {
        return ingredients;
    }

    /** Whether a stack may be used for ingredient {@code index}, as this allocation chose its slots */
    public boolean accepts(ItemStack stack, int index) {
        return usable(stack, ingredients.get(index).ingredient(), index == asIs);
    }

    /** How many items ingredient {@code index} can use, after more specific ingredients took theirs */
    public long available(int index) {
        return available[index];
    }

    /** Whether there is enough of every ingredient to craft */
    public boolean enough() {
        for (int i = 0; i < ingredients.size(); i++) {
            if (available[i] < ingredients.get(i).count()) {
                return false;
            }
        }
        return true;
    }

    /** The slots ingredient {@code index} takes from, and how many from each */
    public List<Draw> draws(int index) {
        return draws.get(index);
    }
}
