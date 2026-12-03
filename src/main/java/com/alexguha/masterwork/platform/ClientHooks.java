/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.platform;

import com.alexguha.masterwork.network.DrawIn;
import com.alexguha.masterwork.network.GridState;
import com.alexguha.masterwork.network.LockedRecipes;
import com.alexguha.masterwork.network.RecipeList;
import com.alexguha.masterwork.network.TableState;

/**
 * What the client does with the server's payloads. The common code that registers payloads is loaded by dedicated
 * servers too, so it must not name client classes: the client installs its hooks at startup, and a server keeps these
 * defaults, which do nothing.
 */
public interface ClientHooks {
    ClientHooks NONE = new ClientHooks() {
    };

    default void recipesReceived(RecipeList recipes) {
    }

    default void tableStateReceived(TableState state) {
    }

    default void lockedReceived(LockedRecipes locked) {
    }

    default void drawInReceived(DrawIn drawIn) {
    }

    default void gridStateReceived(GridState state) {
    }
}
