// The root project (Stonecutter's controller): the active node, the comment constants, and what every node shares: the
// build's version and source tree, and build/checks/version.txt for the scripts.
stonecutter active "1.21.1-neoforge"

stonecutter parameters {
    val loader = current.project.substringAfter('-')
    // `//? if neoforge {` ... `//?}`, `//? if fabric {`, `//? if forge {`; `//? if !fabric {` for NeoForge and Forge alike
    constants { match(loader, "neoforge", "fabric", "forge") }
    // Forge's packages where NeoForge kept Forge's classes under its own name (FakePlayer, GameTestHolder, the mod list)
    replacements {
        string(loader == "forge") {
            replace("net.neoforged.neoforge.", "net.minecraftforge.")
            replace("net.neoforged.fml.", "net.minecraftforge.fml.")
            replace("net.neoforged.bus.api.", "net.minecraftforge.eventbus.api.")
            replace("import net.neoforged.fml.common.EventBusSubscriber;", "import net.minecraftforge.fml.common.Mod.EventBusSubscriber;")
        }
    }
    // GameTests from 1.21.5, when vanilla's @GameTest is gone: each test file imports the loader's (NeoForge: ours,
    // gametest.neoforge.GameTest, with vanilla's attributes). Fabric's has its own attributes (structure, maxTicks with a
    // default of 20, an environment for a batch: data/masterwork/test_environment in src/gametest/resources-1.21.2); a
    // test that needs longer puts timeoutTicks first. Replacements must not overlap: the longest match wins
    replacements {
        string(current.parsed >= "1.21.11" && loader == "fabric") {
            replace("@GameTest(template = ", "@GameTest(maxTicks = 100, structure = ")
            replace("@GameTest(timeoutTicks = 200, template = ", "@GameTest(maxTicks = 200, structure = ")
            replace("batch = \"", "environment = \"masterwork:batch_")
        }
    }
    // Minecraft 1.20.1 (Forge): what came later is stood in for by our own classes of the same names (legacy/). Targets
    // no other text contains (a replacement runs backwards too), sources no other replacement's overlap (the longest
    // match wins, across every node's rules: ResourceLocation's factories go through platform.Ids for that reason)
    replacements {
        string(current.parsed < "1.21") {
            replace("import net.minecraft.network.codec.StreamCodec;", "import com.alexguha.masterwork.legacy.StreamCodec;")
            replace("import net.minecraft.network.codec.ByteBufCodecs;", "import com.alexguha.masterwork.legacy.ByteBufCodecs;")
            replace("import net.minecraft.network.RegistryFriendlyByteBuf;", "import com.alexguha.masterwork.legacy.RegistryFriendlyByteBuf;")
            replace("import net.minecraft.network.protocol.common.custom.CustomPacketPayload;", "import com.alexguha.masterwork.legacy.CustomPacketPayload;")
            replace("import net.minecraft.network.chat.ComponentSerialization;", "import com.alexguha.masterwork.legacy.ComponentSerialization;")
            replace("import net.minecraft.world.item.crafting.RecipeHolder;", "import com.alexguha.masterwork.legacy.RecipeHolder;")
            replace("import net.minecraft.world.item.crafting.RecipeInput;", "import com.alexguha.masterwork.legacy.RecipeInput;")
            replace("ItemStack.STRICT_CODEC", "com.alexguha.masterwork.legacy.Codecs.RECIPE_RESULT")
            replace("EntityPredicate.ADVANCEMENT_CODEC", "com.alexguha.masterwork.legacy.Codecs.PLAYER_PREDICATE")
            replace("import net.minecraft.client.gui.components.WidgetSprites;", "import com.alexguha.masterwork.legacy.WidgetSprites;")
            replace("import net.minecraft.client.gui.components.ImageButton;", "import com.alexguha.masterwork.legacy.ImageButton;")
            replace("RecipeBookComponent.RECIPE_BUTTON_SPRITES", "com.alexguha.masterwork.legacy.WidgetSprites.RECIPE_BUTTON")
            replace("Math.clamp(", "net.minecraft.util.Mth.clamp(")
            // JEI 15's screen properties: getters
            replace("public Class<? extends Screen> screenClass()", "public Class<? extends Screen> getScreenClass()")
            replace("public int guiLeft()", "public int getGuiLeft()")
            replace("public int guiTop()", "public int getGuiTop()")
            replace("public int guiXSize()", "public int getGuiXSize()")
            replace("public int guiYSize()", "public int getGuiYSize()")
            replace("public int screenWidth()", "public int getScreenWidth()")
            replace("public int screenHeight()", "public int getScreenHeight()")
            // the recipe's optional fields: strict, as from 1.20.5 (Codecs.strict)
            replace("Requirement.CODEC.listOf().optionalFieldOf(\"requirements\", List.of())", "com.alexguha.masterwork.legacy.Codecs.strict(Requirement.CODEC.listOf(), \"requirements\", List.of())")
            replace("ComponentSerialization.CODEC.optionalFieldOf(\"requirements_description\")", "com.alexguha.masterwork.legacy.Codecs.strict(ComponentSerialization.CODEC, \"requirements_description\")")
            replace("Codec.BOOL.optionalFieldOf(\"exclusive\", true)", "com.alexguha.masterwork.legacy.Codecs.strict(Codec.BOOL, \"exclusive\", true)")
            replace("ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf(\"xp_cost\", 0)", "com.alexguha.masterwork.legacy.Codecs.strict(ExtraCodecs.NON_NEGATIVE_INT, \"xp_cost\", 0)")
            replace("ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf(\"copy_components_from\")", "com.alexguha.masterwork.legacy.Codecs.strict(ExtraCodecs.NON_NEGATIVE_INT, \"copy_components_from\")")
            replace("ExtraCodecs.POSITIVE_INT.optionalFieldOf(\"count\", 1)", "com.alexguha.masterwork.legacy.Codecs.strict(ExtraCodecs.POSITIVE_INT, \"count\", 1)")
            replace("ComponentSerialization.CODEC.optionalFieldOf(\"description\")", "com.alexguha.masterwork.legacy.Codecs.strict(ComponentSerialization.CODEC, \"description\")")
            replace("Requirement::codecOf);", "type -> codecOf(type).map(codec -> codec.codec()));")
            replace("StatAtLeast::codecOf);", "type -> codecOf(type).codec());")
            replace("ItemEntityRenderer.renderMultipleFromCount(", "com.alexguha.masterwork.legacy.ItemClusters.render(")
            replace("ItemStack.isSameItemSameComponents(", "ItemStack.isSameItemSameTags(")
            replace("ItemStack.hashItemAndComponents(", "com.alexguha.masterwork.legacy.Items.hash(")
            replace("ItemStack.listMatches(", "com.alexguha.masterwork.legacy.Items.listMatches(")
            replace("stack.getComponentsPatch().isEmpty()", "com.alexguha.masterwork.legacy.Items.ownTag(stack) == null")
            replace(".getOrThrow()", ".getOrThrow(false, error -> { })")
            replace(".ifSuccess(", ".result().ifPresent(")
            replace(".validate(MasterworkRecipe::checkIngredients)", ".flatXmap(MasterworkRecipe::checkIngredients, MasterworkRecipe::checkIngredients)")
            replace(".validate(MasterworkRecipe::checkCopy)", ".flatXmap(MasterworkRecipe::checkCopy, MasterworkRecipe::checkCopy)")
            replace(".withColor(canPay(recipe) ? XP_GREEN : XP_RED)", ".withStyle(style -> style.withColor(canPay(recipe) ? XP_GREEN : XP_RED))")
            replace("protected BlockState rotate(", "public BlockState rotate(")
            replace("protected BlockState mirror(", "public BlockState mirror(")
            replace("protected VoxelShape getShape(", "public VoxelShape getShape(")
            replace("protected void onRemove(", "public void onRemove(")
            replace("table.grid().getItems()", "com.alexguha.masterwork.legacy.Items.of(table.grid())")
            replace("grid.getItems()", "com.alexguha.masterwork.legacy.Items.of(grid)")
            replace("ItemStack.OPTIONAL_CODEC", "com.alexguha.masterwork.legacy.Codecs.OPTIONAL_ITEM_STACK")
            replace("Ingredient.CODEC_NONEMPTY", "com.alexguha.masterwork.legacy.Codecs.INGREDIENT")
            replace("getResultItem(HolderLookup.Provider registries)", "getResultItem(net.minecraft.core.RegistryAccess registries)")
            replace("ItemStack.STREAM_CODEC", "com.alexguha.masterwork.legacy.ByteBufCodecs.ITEM_STACK")
            replace("ItemStack.OPTIONAL_STREAM_CODEC", "com.alexguha.masterwork.legacy.ByteBufCodecs.OPTIONAL_ITEM_STACK")
            replace("BlockPos.STREAM_CODEC", "com.alexguha.masterwork.legacy.ByteBufCodecs.BLOCK_POS")
            replace("Ingredient.CONTENTS_STREAM_CODEC", "com.alexguha.masterwork.legacy.ByteBufCodecs.INGREDIENT")
        }
    }
    // Classes and packages Mojang renamed: the source keeps the 1.21.1 names. A replacement also runs backwards on
    // older nodes, so each must be a name no other text contains
    replacements {
        string(current.parsed >= "1.21.11") {
            replace("ResourceLocation", "Identifier")
            // REI's CategoryIdentifier is no renamed ResourceLocation: the longer match keeps it as it is both ways
            replace("CategoryIdentifier", "CategoryIdentifier")
            replace("net.minecraft.advancements.critereon.", "net.minecraft.advancements.criterion.")
            replace("net.minecraft.client.ParticleStatus", "net.minecraft.server.level.ParticleStatus")
            replace("import net.minecraft.Util;", "import net.minecraft.util.Util;")
            // NeoForge's transfer API (1.21.9): the item capability and the stack-aware crafting remainder
            replace("Capabilities.ItemHandler.BLOCK", "Capabilities.Item.BLOCK")
            replace("getCraftingRemainingItem()", "getCraftingRemainder()")
        }
    }
    // 26.4 moved these; a block's sounds are a data-driven set, named by key
    replacements {
        string(current.parsed >= "26.4") {
            replace("import net.minecraft.client.renderer.RenderPipelines;", "import net.minecraft.client.gui.GuiPipeline;")
            replace("RenderPipelines.GUI_TEXTURED", "GuiPipeline.TEXTURED")
            replace("import net.minecraft.world.level.block.SoundType;", "import net.minecraft.world.level.block.sounds.BlockSoundSets;")
            replace("SoundType.STONE", "BlockSoundSets.STONE")
            replace("import net.minecraft.commands.SharedSuggestionProvider;", "import net.minecraft.commands.suggestions.SuggestionContext;")
            replace("SharedSuggestionProvider.suggestResource(", "SuggestionContext.suggestResource(")
            replace("Commands.LEVEL_GAMEMASTERS", "net.minecraft.commands.CommandPermissionLevels.LEVEL_GAMEMASTERS")
            replace("getUpdateTag(HolderLookup.Provider registries)", "getUpdateTag(net.minecraft.core.HolderGetter.Provider registries)")
        }
    }
    // Fabric API's names from 26.1, Mojang's where it had its own
    replacements {
        string(current.parsed >= "26.1" && loader == "fabric") {
            replace("InventoryStorage", "ContainerStorage")
            replace("ParticleRendererRegistry", "ParticleGroupRegistry")
            replace("import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;", "import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;")
            replace("ItemGroupEvents.modifyEntriesEvent(", "CreativeModeTabEvents.modifyOutputEvent(")
            replace("entries.addAfter(", "entries.insertAfter(")
            replace("PayloadTypeRegistry.playS2C()", "PayloadTypeRegistry.clientboundPlay()")
            replace("PayloadTypeRegistry.playC2S()", "PayloadTypeRegistry.serverboundPlay()")
        }
        // from 26.4 screens and block entity renderers are entries of client registries (Fabric API lets mods add to them
        // while they initialise), under the id of what they are for
        string(current.parsed >= "26.4" && loader == "fabric") {
            replace("MenuScreens.register(type.get(), screen);",
                "net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.MENU_SCREEN, net.minecraft.core.registries.BuiltInRegistries.MENU.getKey(type.get()), screen);")
            replace("BlockEntityRenderers.register(type.get(), provider);",
                "net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type.get()), provider);")
        }
    }
    // 26.1 renamed these, and drew the GUI as render states extracted each frame (`extract*` in place of `render*`)
    replacements {
        string(current.parsed >= "26.1") {
            replace("ClickType", "ContainerInput")
            replace("DisplayInfo::getTitle", "DisplayInfo::title")
            replace(".orElseThrow().getTitle()", ".orElseThrow().title()")
            replace("import net.minecraft.advancements.CriteriaTriggers;", "import net.minecraft.advancements.triggers.CriteriaTriggers;")
            replace("import net.minecraft.client.renderer.LevelRenderer;", "import net.minecraft.util.LightCoordsUtil;")
            replace("LevelRenderer.getLightColor(", "LightCoordsUtil.getLightCoords(")
            replace(".mulPose(Axis.", ".rotate(Axis.")
            replace("net.minecraft.client.renderer.state.CameraRenderState", "net.minecraft.client.renderer.state.level.CameraRenderState")
            replace("net.minecraft.client.renderer.state.ParticleGroupRenderState", "net.minecraft.client.renderer.state.level.ParticleGroupRenderState")
            replace("GuiGraphics", "GuiGraphicsExtractor")
            replace("graphics.drawString(", "graphics.text(")
            replace("graphics.drawWordWrap(", "graphics.textWithWordWrap(")
            replace("graphics.renderFakeItem(", "graphics.fakeItem(")
            replace("graphics.renderItem(", "graphics.item(")
            replace("graphics.renderOutline(", "graphics.outline(")
            replace("renderLabels(", "extractLabels(")
            replace("renderSlot(", "extractSlot(")
            replace("renderTooltip(", "extractTooltip(")
        }
    }
}

// The version only moves at a release (mod_version, tagged v<mod_version>). A build of a later commit gets
// <mod_version>.<k>-main, k the commits of main since the tag, so no two jars share a name. A branch's jar names the
// main it is built on: <mod_version>.<k>-<branch>.<N> for its N-th test jar (its own mod_version, used as it is),
// <mod_version>.<k>-<branch>.dev for any other build, k counted at the branch's merge base with main.
// -PcommitsSinceRelease=<k> sets k: a build made before its commit.
fun gitOutput(vararg args: String): String? {
    val result = providers.exec {
        commandLine(listOf("git") + args)
        isIgnoreExitValue = true
    }
    val text = result.standardOutput.asText.get().trim()
    return if (result.result.get().exitValue == 0) text else null
}

fun buildVersion(): String {
    val release = property("mod_version").toString()
    if (!Regex("""\d+\.\d+\.\d+""").matches(release)) return release
    val branch = gitOutput("symbolic-ref", "--short", "-q", "HEAD")
    val onMain = branch == null || branch == "main"
    // a branch's builds count main's commits only, up to where the branch left it (origin/main in a CI clone)
    val base = if (onMain) "HEAD" else (gitOutput("merge-base", "HEAD", "main") ?: gitOutput("merge-base", "HEAD", "origin/main"))
    val count = findProperty("commitsSinceRelease")?.toString()
        ?: base?.let { gitOutput("rev-list", "--count", "v$release..$it") }
    val suffix = if (onMain) "main" else "${branch!!.replace('/', '-')}.dev"
    if (count == null) {
        val fallback = "$release.0-${if (onMain) "dev" else suffix}"
        logger.warn("no tag v$release or main in this clone (shallow?): the jar is named $fallback")
        return fallback
    }
    if (onMain && count.toInt() == 0) return release
    return "$release.$count-$suffix"
}

// The source the jars are built from, as a git tree id: the tracked files as they are, uncommitted changes included,
// so it is also the tree of the commit a test jar or merge makes after its build. Logged at startup (the mod class).
fun sourceTree(): String {
    val index = gitOutput("rev-parse", "--git-path", "index") ?: return "unknown"
    if (!file(index).isFile) return "unknown"
    val copy = layout.buildDirectory.file("tmp/source-tree.index").get().asFile
    copy.parentFile.mkdirs()
    copy.writeBytes(file(index).readBytes())
    fun git(vararg args: String) = providers.exec {
        commandLine(listOf("git") + args)
        environment("GIT_INDEX_FILE", copy.absolutePath)
        isIgnoreExitValue = true
    }
    if (git("add", "-u").result.get().exitValue != 0) return "unknown"
    val tree = git("write-tree")
    return if (tree.result.get().exitValue == 0) tree.standardOutput.asText.get().trim().take(12) else "unknown"
}

val builtVersion = buildVersion()
version = builtVersion
extra["builtVersion"] = builtVersion
extra["builtFromTree"] = sourceTree()

// Our integrations with other mods, by key: the sources (under src/main/java/com/alexguha/masterwork/) that need that mod
// to compile. A node names the integrations it has in its gradle.properties, `compat.<key>=<coordinates>[,...]`, the mod's
// compile-only jars for that node (`file:<path>` for a jar in the checkout); a node without a key leaves its sources
// out. The code reaches them only when the mod is loaded, by class name (compat.claims.Claims, client.compat.Ships).
extra["compatSources"] = mapOf(
    "jei" to listOf("compat/jei/**"),
    "emi" to listOf("compat/emi/**"),
    "rei" to listOf("compat/rei/**"),
    "rrv" to listOf("compat/rrv/**"),
    "kubejs" to listOf("neoforge/compat/kubejs/**"),
    "opac" to listOf("compat/claims/OpenPartiesAndClaims.java"),
    "ftbchunks" to listOf("compat/claims/FtbChunks.java"),
    "flan" to listOf("compat/claims/Flan.java"),
    "yawp" to listOf("compat/claims/Yawp.java"),
    "twilightforest" to listOf("compat/claims/TwilightForest.java"),
    "mffs" to listOf("compat/claims/Mffs.java"),
    "structures_tweaker" to listOf("compat/claims/StructuresTweaker.java"),
    "cpa" to listOf("fabric/compat/claims/CommonProtectionCheck.java"),
    "htm" to listOf("fabric/compat/claims/HtmLocks.java"),
    "sable" to listOf("client/compat/SableShips.java"),
    "modmenu" to listOf("fabric/compat/ModMenuEntry.java"),
)

// Sources that exist only from (`since:<version>`) or only before (`before:<version>`) a Minecraft version, under
// src/main/java/com/alexguha/masterwork/: whole files whose subject changed too much for a Stonecutter comment
extra["versionSources"] = mapOf(
    // the 1.20.1 stand-ins for vanilla classes of later versions (stonecutter replacements above), and 1.20.1's own
    // advancement triggers (legacy/advancement: the same classes, written for triggers that read JSON)
    "before:1.21" to listOf("legacy/**"),
    "since:1.21" to listOf("advancement/OpenedTableTrigger.java", "advancement/CraftedAtTableTrigger.java",
        "gametest/neoforge/GameTestServerProfiles.java"),
    // NeoForge's transfer API (1.21.9), particles drawn by groups that submit render states (1.21.9), and GameTests
    // registered as functions and instances (1.21.5)
    "since:1.21.11" to listOf("neoforge/ResourceHandlerSource.java", "neoforge/mixin/**", "client/DrawInParticleGroup.java",
        "gametest/neoforge/GameTestRegistrar.java"),
    // NeoForge's item handlers; the profile cache our claim GameTests gave vanilla's GameTest server; the protection mods'
    // refusal GameTests, written against those mods' 1.21.1 APIs
    "before:1.21.11" to listOf("neoforge/ItemHandlerSource.java", "gametest/neoforge/GameTestServerProfiles.java",
        "gametest/neoforge/ProtectionTests.java"),
    // slots drawn by widgets of their own (26.4)
    "since:26.4" to listOf("client/GhostSlotWidget.java"),
)
// Resource folders read before src/<set>/resources from a Minecraft version on (`since:<version>`): a file there stands
// in for the one of the same path, for data in vanilla's formats that changed (1.21.2: ingredients, item components;
// 26.1: advancements' recipe conditions). Newest first: of two folders with the same file, the first listed wins
extra["versionResources"] = mapOf(
    "since:26.1" to "resources-26.1",
    "since:1.21.11" to "resources-1.21.2",
    "before:1.21" to "resources-1.20.1",
)
// Mixin configs a node has only from or before a Minecraft version, under src/main/resources
extra["versionMixinConfigs"] = mapOf(
    "since:1.21.11" to listOf("masterwork.neoforge.mixins.json"),
)

// The version this build gave the jars, for the scripts that look for them (every node's jar task runs it)
tasks.register("writeBuildVersion") {
    val out = layout.buildDirectory.file("checks/version.txt")
    val built = builtVersion   // a local: the action must not reach into the script (configuration cache)
    inputs.property("version", built)
    outputs.file(out)
    doLast { out.get().asFile.writeText(built + "\n") }
}
