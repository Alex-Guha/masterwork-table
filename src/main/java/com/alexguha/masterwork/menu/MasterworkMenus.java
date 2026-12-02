/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.menu;

import com.alexguha.masterwork.block.MasterworkBlocks;
import com.alexguha.masterwork.platform.Platform;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;

/** The table's menu type */
public final class MasterworkMenus {
    public static Supplier<MenuType<MasterworkMenu>> TABLE;

    private MasterworkMenus() {
    }

    public static void register(Platform platform) {
        // the client's menu is made from this, with no data of its own: it learns the rest from our payloads
        TABLE = platform.register(Registries.MENU, MasterworkBlocks.TABLE_NAME,
            () -> new MenuType<>(MasterworkMenu::new, FeatureFlags.VANILLA_SET));
    }
}
