/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.gametest;
import com.alexguha.masterwork.platform.Ids;
import com.alexguha.masterwork.platform.Vanilla;

import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeManager;

/**
 * Looks at the recipes where other mods take their copy (test scaffolding): a reload listener of another mod (as
 * Replication values items from recipes), and the first listener of the tags-updated event (as mods cache recipes when
 * tags are bound). Each records whether vanilla's diamond sword recipe, which a test recipe makes exclusive, was there.
 * Each loader's hooks (gametest.neoforge, gametest.fabric) call these.
 */
public final class RecipeWatchers {
    private static final ResourceLocation SWORD = Ids.vanilla("diamond_sword");
    static volatile Boolean swordSeenByReloadListener;
    static volatile Boolean swordSeenWhenTagsUpdated;
    /** The recipe manager of the load under way */
    private static volatile Supplier<RecipeManager> loading;

    private RecipeWatchers() {
    }

    /** A load began, whose recipes {@code recipes} gives */
    public static void loading(Supplier<RecipeManager> recipes) {
        loading = recipes;
    }

    /** Another mod's reload listener runs */
    public static void reloadListenerRuns() {
        if (loading != null) {
            swordSeenByReloadListener = Vanilla.recipe(loading.get(), SWORD).isPresent();
        }
    }

    /** The first listener of the tags-updated event runs, after a data load */
    public static void tagsUpdated() {
        if (loading != null) {
            swordSeenWhenTagsUpdated = Vanilla.recipe(loading.get(), SWORD).isPresent();
        }
    }
}
