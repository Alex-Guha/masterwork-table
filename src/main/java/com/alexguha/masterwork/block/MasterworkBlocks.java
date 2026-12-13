/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.block;

import com.alexguha.masterwork.platform.Platform;
import com.alexguha.masterwork.platform.Vanilla;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;

/** The mod's blocks and their items. */
public final class MasterworkBlocks {
    public static final String TABLE_NAME = "masterwork_table";

    public static Supplier<MasterworkTableBlock> TABLE;
    public static Supplier<BlockItem> TABLE_ITEM;
    public static Supplier<BlockEntityType<MasterworkTableBlockEntity>> TABLE_ENTITY;

    private MasterworkBlocks() {
    }

    public static void register(Platform platform) {
        // a bit tougher than normal crafting tables, but not much; any tool or a bare hand still drops it,
        // a pickaxe mines it fastest (data/minecraft/tags/block/mineable/pickaxe.json)
        TABLE = platform.register(Registries.BLOCK, TABLE_NAME, () -> new MasterworkTableBlock(
            Vanilla.blockProperties(TABLE_NAME)
                .mapColor(MapColor.QUARTZ)
                .instrument(NoteBlockInstrument.BASEDRUM)
                .strength(3.5F, 5.0F)
                .sound(SoundType.STONE)
                .noOcclusion()));
        TABLE_ITEM = platform.register(Registries.ITEM, TABLE_NAME,
            () -> new BlockItem(TABLE.get(), Vanilla.blockItemProperties(TABLE_NAME)));
        TABLE_ENTITY = platform.register(Registries.BLOCK_ENTITY_TYPE, TABLE_NAME,
            () -> Vanilla.blockEntityType(MasterworkTableBlockEntity::new, TABLE.get()));
        platform.addToCreativeTab(CreativeModeTabs.FUNCTIONAL_BLOCKS, Items.ENCHANTING_TABLE, TABLE_ITEM);
    }
}
