/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.gametest.neoforge;

import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.gametest.Templates;
import com.alexguha.masterwork.gametest.TestVersions;
import com.alexguha.masterwork.storage.ItemSource;
import com.alexguha.masterwork.storage.SourceScanner;
import de.z0rdak.yawp.core.flag.BooleanFlag;
import de.z0rdak.yawp.core.flag.FlagState;
import de.z0rdak.yawp.core.flag.RegionFlag;
import de.z0rdak.yawp.core.region.GlobalRegion;
import de.z0rdak.yawp.data.region.RegionDataManager;
import io.github.flemmli97.flan.claim.Claim;
import io.github.flemmli97.flan.claim.ClaimStorage;
import io.github.flemmli97.flan.player.ClaimMode;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Protection mods refusing: storage they protect from the player doesn't count, and counts again once the protection
 * is gone. NeoForge 1.21.1 only, compiled against the protection mods' own APIs to set the protection up; they need
 * the mods in the run ({@code ./gradlew runGameTestServer -PprotectionMods}), and pass at once without them. MFFS
 * (an active, powered interdiction matrix), Twilight Forest (not in GameTest runs) and Structures Tweaker (a generated
 * structure) are not set up here.
 */
// makeMockServerPlayerInLevel is marked for removal only to say it is for tests
@SuppressWarnings("removal")
@GameTestHolder(MasterworkTable.MODID)
@PrefixGameTestTemplate(false)
public final class ProtectionTests {
    private static final BlockPos TABLE = new BlockPos(4, 1, 4);
    private static final BlockPos CHEST = new BlockPos(2, 1, 2);

    public ProtectionTests() {
    }

    private static boolean counts(ServerPlayer player, GameTestHelper helper) {
        List<ItemSource> sources = SourceScanner.scan(player, helper.absolutePos(TABLE), 8);
        return sources.stream().anyMatch(source -> helper.absolutePos(CHEST).equals(source.pos()));
    }

    @GameTest(template = Templates.ROOM, batch = "protection_flan")
    public void flanClaimRefuses(GameTestHelper helper) {
        if (!MasterworkTable.platform().isModLoaded("flan")) {
            helper.succeed();
            return;
        }
        ServerPlayer player = TestVersions.mockPlayer(helper);
        helper.setBlock(CHEST, Blocks.CHEST);
        helper.assertTrue(counts(player, helper), "an unclaimed chest counts");

        ClaimStorage storage = ClaimStorage.get(helper.getLevel());
        BlockPos chest = helper.absolutePos(CHEST);
        Claim claim = storage.createAdminClaim(chest.offset(-1, -1, -1), chest.offset(1, 1, 1), helper.getLevel(), false);
        helper.assertTrue(claim != null, "Flan made the admin claim");
        helper.assertFalse(counts(player, helper), "in an admin claim the player isn't trusted in, it doesn't");
        storage.deleteClaim(claim, true, ClaimMode.DEFAULT, helper.getLevel());
        helper.assertTrue(counts(player, helper), "with the claim gone, it does again");
        helper.succeed();
    }

    @GameTest(template = Templates.ROOM, batch = "protection_yawp")
    public void yawpDeniedUseRefuses(GameTestHelper helper) {
        if (!MasterworkTable.platform().isModLoaded("yawp")) {
            helper.succeed();
            return;
        }
        ServerPlayer player = TestVersions.mockPlayer(helper);
        helper.setBlock(CHEST, Blocks.CHEST);
        helper.assertTrue(counts(player, helper), "a chest counts with no flag set");

        GlobalRegion global = RegionDataManager.getGlobalRegion();
        global.addFlag(new BooleanFlag(RegionFlag.USE_BLOCKS, FlagState.DENIED, false));
        try {
            helper.assertFalse(counts(player, helper), "with use-blocks denied, it doesn't");
        } finally {
            global.removeFlag(RegionFlag.USE_BLOCKS.name);
        }
        helper.assertTrue(counts(player, helper), "with the flag removed, it does again");

        global.addFlag(new BooleanFlag(RegionFlag.CONTAINER_ACCESS, FlagState.DENIED, false));
        try {
            helper.assertFalse(counts(player, helper), "with container access denied, it doesn't");
        } finally {
            global.removeFlag(RegionFlag.CONTAINER_ACCESS.name);
        }
        helper.succeed();
    }
}
