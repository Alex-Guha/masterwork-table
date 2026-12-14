/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.gametest;

import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.platform.Vanilla;
import com.alexguha.masterwork.storage.ItemSource;
import com.alexguha.masterwork.storage.SourceScanner;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
//? if neoforge && >=1.21.11 {
/*import com.alexguha.masterwork.gametest.neoforge.GameTest;
*///?} else if fabric && >=1.21.11 {
/*import net.fabricmc.fabric.api.gametest.v1.GameTest;
*///?} else {
import net.minecraft.gametest.framework.GameTest;
//?}
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.Blocks;
//? if neoforge && <1.21.11 {
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
//?}
import xaero.pac.common.server.api.OpenPACServerAPI;
import xaero.pac.common.server.claims.api.IServerClaimsManagerAPI;

/**
 * Storage in someone else's claim doesn't count. These need the claim mod in the run ({@code ./gradlew
 * runGameTestServer -PclaimMods}); without it they pass at once. Open Parties and Claims only: FTB Chunks can't run in
 * GameTests (it sends its data to mock players as they join, and NeoForge refuses that).
 */
// makeMockServerPlayerInLevel is marked for removal only to say it is for tests
@SuppressWarnings("removal")
//? if neoforge && <1.21.11 {
@GameTestHolder(MasterworkTable.MODID)
@PrefixGameTestTemplate(false)
//?}
public final class ClaimTests {
    private static final BlockPos TABLE = new BlockPos(4, 1, 4);

    // public: Fabric's GameTest runner makes one
    public ClaimTests() {
    }

    private static boolean counts(ServerPlayer player, GameTestHelper helper, BlockPos chest) {
        List<ItemSource> sources = SourceScanner.scan(player, helper.absolutePos(TABLE), 8);
        return sources.stream().anyMatch(source -> helper.absolutePos(chest).equals(source.pos()));
    }

    @GameTest(template = Templates.ROOM, batch = "claims_opac")
    public void openPartiesAndClaims(GameTestHelper helper) {
        if (!MasterworkTable.platform().isModLoaded("openpartiesandclaims")) {
            helper.succeed();
            return;
        }
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        BlockPos chest = new BlockPos(2, 1, 2);
        helper.setBlock(chest, Blocks.CHEST);
        helper.assertTrue(counts(player, helper, chest), "an unclaimed chest counts");

        IServerClaimsManagerAPI claims = OpenPACServerAPI.get(helper.getLevel().getServer()).getServerClaimsManager();
        ResourceLocation dimension = Vanilla.location(helper.getLevel().dimension());
        int chunkX = SectionPos.blockToSectionCoord(helper.absolutePos(chest).getX());
        int chunkZ = SectionPos.blockToSectionCoord(helper.absolutePos(chest).getZ());
        UUID owner = UUID.randomUUID();
        claims.claim(dimension, owner, 0, chunkX, chunkZ, false);
        helper.assertFalse(counts(player, helper, chest), "in someone else's claim, it doesn't");
        claims.claim(dimension, player.getUUID(), 0, chunkX, chunkZ, false);
        helper.assertTrue(counts(player, helper, chest), "in the player's own claim, it does");
        claims.unclaim(dimension, chunkX, chunkZ);
        helper.assertTrue(counts(player, helper, chest), "unclaimed again, it does");
        helper.succeed();
    }

    /**
     * The protection mods asked through their APIs ({@code -PprotectionMods} puts them in the run): an unprotected chest
     * counts with every one of them present. A call that no longer links fails closed, and the chest wouldn't count.
     */
    @GameTest(template = Templates.ROOM, batch = "claims_protection")
    public void protectionModsLetUnprotectedStorageCount(GameTestHelper helper) {
        List<String> mods = List.of("mffs", "twilightforest", "flan", "yawp", "structures_tweaker", "common-protection-api", "htm").stream()
            .filter(MasterworkTable.platform()::isModLoaded).toList();
        if (mods.isEmpty()) {
            helper.succeed();
            return;
        }
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        BlockPos chest = new BlockPos(2, 1, 2);
        helper.setBlock(chest, Blocks.CHEST);
        helper.assertTrue(counts(player, helper, chest), "an unprotected chest counts with " + mods + " present");
        helper.succeed();
    }
}
