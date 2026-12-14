/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.gametest;

import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.recipe.MasterworkRecipe;
import com.alexguha.masterwork.recipe.Requirement;
import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.util.List;
import net.minecraft.advancements.AdvancementHolder;
//? if neoforge && >=1.21.11 {
/*import com.alexguha.masterwork.gametest.neoforge.GameTest;
*///?} else if fabric && >=1.21.11 {
/*import net.fabricmc.fabric.api.gametest.v1.GameTest;
*///?} else {
import net.minecraft.gametest.framework.GameTest;
//?}
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.block.Blocks;
//? if neoforge && <1.21.11 {
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
//?}

/** Recipe requirements: each kind read from JSON and tested against a mock player, before and after it is met. */
// makeMockServerPlayerInLevel is marked for removal only to say it is for tests
@SuppressWarnings("removal")
//? if neoforge && <1.21.11 {
@GameTestHolder(MasterworkTable.MODID)
@PrefixGameTestTemplate(false)
//?}
public final class RequirementTests {
    private static final String EMPTY = Templates.EMPTY;

    // public: Fabric's GameTest runner makes one
    public RequirementTests() {
    }

    private static <T> DataResult<T> parse(GameTestHelper helper, com.mojang.serialization.Codec<T> codec, String json) {
        return codec.parse(helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE),
            JsonParser.parseString(json));
    }

    private static Requirement requirement(GameTestHelper helper, String json) {
        return parse(helper, Requirement.CODEC, json).getOrThrow();
    }

    private static void check(GameTestHelper helper, Requirement requirement, ServerPlayer player, boolean expected,
                              String when) {
        helper.assertTrue(requirement.test(player) == expected,
            requirement.type() + " should be " + (expected ? "met" : "unmet") + " " + when);
    }

    @GameTest(template = EMPTY)
    public void advancement(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        Requirement requirement = requirement(helper, """
            {"type": "advancement", "advancement": "minecraft:story/root"}""");
        check(helper, requirement, player, false, "before the advancement");
        AdvancementHolder root = helper.getLevel().getServer().getAdvancements()
            .get(ResourceLocation.withDefaultNamespace("story/root"));
        for (String criterion : root.value().criteria().keySet()) {
            player.getAdvancements().award(root, criterion);
        }
        check(helper, requirement, player, true, "after the advancement");
        // the description carries the advancement's own title
        Component line = requirement.describe(helper.getLevel().getServer());
        helper.assertTrue(line.getContents() instanceof TranslatableContents contents
                && contents.getArgs()[0].equals(root.value().display().orElseThrow().getTitle()),
            "the advancement line should name its title, not " + line);

        Requirement missing = requirement(helper, """
            {"type": "advancement", "advancement": "masterwork:no_such_advancement"}""");
        check(helper, missing, player, false, "when the advancement doesn't exist");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void stat(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        Requirement jumps = requirement(helper, """
            {"type": "stat", "stat_type": "minecraft:custom", "stat": "minecraft:jump", "min": 3}""");
        Requirement mined = requirement(helper, """
            {"type": "stat", "stat_type": "minecraft:mined", "stat": "minecraft:stone", "min": 1}""");
        player.getStats().setValue(player, Stats.CUSTOM.get(Stats.JUMP), 2);
        check(helper, jumps, player, false, "at 2 jumps of 3");
        player.getStats().setValue(player, Stats.CUSTOM.get(Stats.JUMP), 3);
        check(helper, jumps, player, true, "at 3 jumps of 3");
        check(helper, mined, player, false, "before mining stone");
        player.awardStat(Stats.BLOCK_MINED.get(Blocks.STONE));
        check(helper, mined, player, true, "after mining stone");

        helper.assertTrue(parse(helper, Requirement.CODEC, """
                {"type": "stat", "stat_type": "minecraft:custom", "stat": "minecraft:no_such_stat", "min": 1}""")
                .isError(), "an unknown stat should fail to load");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void dimension(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        check(helper, requirement(helper, """
            {"type": "dimension", "dimension": "minecraft:overworld"}"""), player, true, "in the overworld");
        check(helper, requirement(helper, """
            {"type": "dimension", "dimension": "minecraft:the_nether"}"""), player, false, "outside the Nether");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void xpLevel(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        Requirement requirement = requirement(helper, """
            {"type": "xp_level", "min": 30}""");
        player.setExperienceLevels(29);
        check(helper, requirement, player, false, "at level 29");
        player.setExperienceLevels(30);
        check(helper, requirement, player, true, "at level 30");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void predicate(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        // the object form, and the list of loot conditions an advancement trigger also takes before 26.1; from 26.1 one
        // loot condition, keyed "type". Every form on every version. Sneaking, not a game mode: the mock player of 1.21.5
        // and later is always in creative
        Requirement object = requirement(helper, """
            {"type": "predicate", "description": "Be sneaking",
             "predicate": {"flags": {"is_sneaking": true}}}""");
        Requirement conditions = requirement(helper, """
            {"type": "predicate", "predicate": [{"condition": "minecraft:entity_properties", "entity": "this",
              "predicate": {"flags": {"is_sneaking": true}}}]}""");
        Requirement condition = requirement(helper, """
            {"type": "predicate", "predicate": {"type": "minecraft:entity_properties", "entity": "this",
              "predicate": {"flags": {"is_sneaking": true}}}}""");
        player.setPose(Pose.STANDING);
        check(helper, object, player, false, "standing (object form)");
        check(helper, conditions, player, false, "standing (condition list)");
        check(helper, condition, player, false, "standing (one condition)");
        player.setPose(Pose.CROUCHING);   // what sneaking is, to a predicate
        check(helper, object, player, true, "sneaking (object form)");
        check(helper, conditions, player, true, "sneaking (condition list)");
        check(helper, condition, player, true, "sneaking (one condition)");
        helper.assertTrue(object.describe(helper.getLevel().getServer()).getString().equals("Be sneaking"),
            "a predicate should be shown as its description");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void unknownType(GameTestHelper helper) {
        DataResult<Requirement> result = parse(helper, Requirement.CODEC, """
            {"type": "advancment", "advancement": "minecraft:story/root"}""");
        helper.assertTrue(result.error().map(error -> error.message().contains("Unknown requirement type")).orElse(false),
            "a misspelt type should fail with a clear message, not " + result);
        helper.succeed();
    }

    /** The whole recipe: every requirement must be met, the description replaces the lines, and players never get them */
    @GameTest(template = EMPTY)
    public void recipe(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        MasterworkRecipe recipe = parse(helper, MasterworkRecipe.CODEC.codec(), """
            {"type": "masterwork:crafting",
             "ingredients": [{"ingredient": {"item": "minecraft:diamond"}, "count": 100000}],
             "result": {"id": "minecraft:beacon"},
             "requirements": [{"type": "xp_level", "min": 10}, {"type": "dimension", "dimension": "minecraft:overworld"}],
             "requirements_description": "Reach level 10 in the overworld"}""").getOrThrow();
        player.setExperienceLevels(9);
        helper.assertFalse(recipe.requirementsMet(player), "one requirement unmet: the recipe should be locked");
        player.setExperienceLevels(10);
        helper.assertTrue(recipe.requirementsMet(player), "every requirement met: the recipe should be open");
        List<Component> lines = recipe.describeRequirements(helper.getLevel().getServer());
        helper.assertTrue(lines.size() == 1 && lines.get(0).getString().equals("Reach level 10 in the overworld"),
            "requirements_description should replace the lines, not give " + lines);

        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
        MasterworkRecipe.STREAM_CODEC.encode(buffer, recipe);
        MasterworkRecipe sent = MasterworkRecipe.STREAM_CODEC.decode(buffer);
        helper.assertTrue(sent.requirements().isEmpty() && sent.ingredients().get(0).count() == 100_000,
            "players should get the ingredients and result, never the requirements");
        helper.succeed();
    }
}
