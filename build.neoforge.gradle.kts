// The build of every NeoForge node (versions/<minecraft>-neoforge). Based on NeoForge's MDK (MIT licence,
// TEMPLATE_LICENSE.txt) and the Stonecutter multi-loader template (CC0), with this project's additions marked below.
// Runs in versions/<node>/: files of the repository are reached through rootProject.
import dev.kikugie.stonecutter.controller.task.StonecutterTaskMutexService

plugins {
    `java-library`
    id("net.neoforged.moddev") version "2.0.148"
}

val modId = property("mod_id").toString()
// This node's property as a list: comma-separated, blanks dropped
fun nodeList(key: String): List<String> =
    findProperty(key)?.toString()?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()
// Our integrations this node has (compat.<key>), their compile-only jars, and the sources of those it hasn't
@Suppress("UNCHECKED_CAST")
val compatSources = rootProject.extra["compatSources"] as Map<String, List<String>>
val compatKeys = compatSources.keys.filter { findProperty("compat.$it") != null }
val compatDependencies = compatKeys.flatMap { nodeList("compat.$it") }.filter { !it.startsWith("file:") }
val compatFiles = compatKeys.flatMap { nodeList("compat.$it") }.filter { it.startsWith("file:") }
    .map { rootProject.file(it.removePrefix("file:")) }
val compatExcluded = compatSources.filterKeys { it !in compatKeys }.values.flatten()
// Sources and mixin configs of other Minecraft versions (stonecutter.gradle.kts, versionSources): a key is
// `since:<version>` or `before:<version>`
fun forThisVersion(key: String): Boolean {
    val (kind, version) = key.split(":")
    val atOrAfter = stonecutter.current.parsed >= version
    return if (kind == "since") atOrAfter else !atOrAfter
}
fun forOtherVersions(byVersion: Map<String, List<String>>): List<String> =
    byVersion.filterKeys { !forThisVersion(it) }.values.flatten()
@Suppress("UNCHECKED_CAST")
val versionExcluded = forOtherVersions(rootProject.extra["versionSources"] as Map<String, List<String>>)
@Suppress("UNCHECKED_CAST")
val versionMixinConfigs = rootProject.extra["versionMixinConfigs"] as Map<String, List<String>>
val mixinConfigsExcluded = forOtherVersions(versionMixinConfigs)
// This node's resource folders that stand in for files of src/<set>/resources (stonecutter.gradle.kts, versionResources)
@Suppress("UNCHECKED_CAST")
val versionResourceDirs = (rootProject.extra["versionResources"] as Map<String, String>).filterKeys { forThisVersion(it) }.values.toList()
/** Puts this node's version resource folders of the source set {@code set} first: their files win (processResources keeps the first) */
fun SourceSet.versionResourcesFirst(set: String) {
    val dirs = versionResourceDirs.map { rootProject.file("src/$set/$it") }.filter { it.isDirectory }
    if (dirs.isNotEmpty()) {
        resources.setSrcDirs(dirs + resources.srcDirs)
        // the folders Stonecutter and this build write stay among them, but the list no longer says which task writes them
        val generate = if (name == "main") "stonecutterGenerate" else "stonecutterGenerate" + name.replaceFirstChar { it.uppercase() }
        tasks.named<ProcessResources>(processResourcesTaskName) {
            duplicatesStrategy = DuplicatesStrategy.EXCLUDE
            dependsOn(generate)
            if (name == "processResources") {
                dependsOn(generateModMetadata)   // the mod's metadata, among the folders
            }
        }
    }
}
val node = project.name                                 // e.g. 1.21.1-neoforge
val minecraftVersion = property("minecraft_version").toString()
// The jar's name: masterwork-neoforge-1.21.1-<version>.jar, so a node's jars are told apart by their prefix
val jarPrefix = "$modId-neoforge-$minecraftVersion"
// The version and source tree, worked out once for every node (stonecutter.gradle.kts)
val builtVersion = rootProject.extra["builtVersion"].toString()
val builtFromTree = rootProject.extra["builtFromTree"].toString()

version = builtVersion
group = property("mod_group_id").toString()
base.archivesName = jarPrefix

val javaVersion = property("java_version").toString().toInt()
java.toolchain.languageVersion = JavaLanguageVersion.of(javaVersion)

sourceSets.main {
    java {
        // other loaders' code, and integrations with mods this node doesn't have
        exclude("com/alexguha/masterwork/fabric/**")
        exclude("com/alexguha/masterwork/forge/**")
        compatExcluded.forEach { exclude("com/alexguha/masterwork/$it") }
        versionExcluded.forEach { exclude("com/alexguha/masterwork/$it") }
    }
    resources {
        // Resources made by the data generators
        srcDir(rootProject.file("src/generated/resources"))
        exclude("**/*.bbmodel")
        exclude("README.md")   // the version resource folders' notes (versionResources)
        exclude("src/generated/**/.cache")
        // other loaders' mixins, and other Minecraft versions'
        exclude("masterwork.fabric.mixins.json")
        mixinConfigsExcluded.forEach { exclude(it) }
        // mixins into an integrated mod, on the nodes that build it
        if ("rrv" !in compatKeys) {
            exclude("masterwork.rrv.mixins.json")
        }
        if ("kubejs" !in compatKeys) {
            exclude("kubejs.plugins.txt")
        }
    }
}

// This project: GameTests (src/gametest), run by runGameTestServer against a real server with mock players. A source
// set of their own, so they never ship in the jar
val gametest: SourceSet = sourceSets.create("gametest") {
    compileClasspath += sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().output
    java {
        exclude("com/alexguha/masterwork/gametest/fabric/**")
        exclude("com/alexguha/masterwork/gametest/forge/**")
        versionExcluded.forEach { exclude("com/alexguha/masterwork/$it") }
    }
    resources {
        exclude("fabric.mod.json")
        // Fabric's GameTest environments (NeoForge's are registered: gametest.neoforge.GameTestRegistrar)
        exclude("data/masterwork/test_environment/**")
    }
}

repositories {
    // Mods from Modrinth: maven.modrinth:<slug>:<version id>, ids from https://api.modrinth.com/v2/project/<slug>/version
    exclusiveContent {
        forRepository { maven("https://api.modrinth.com/maven") { name = "Modrinth" } }
        filter { includeGroup("maven.modrinth") }
    }
    // FTB's mods, which are not on Modrinth
    exclusiveContent {
        forRepository { maven("https://maven.ftb.dev/releases") { name = "FTB" } }
        filter { includeGroup("dev.ftb.mods") }
    }
    // EMI's API
    exclusiveContent {
        forRepository { maven("https://maven.terraformersmc.com/releases") { name = "TerraformersMC" } }
        filter { includeGroup("dev.emi") }
    }
    // Sable Companion: Sable's API for mods that only look at ships
    exclusiveContent {
        forRepository { maven("https://maven.ryanhcode.dev/releases") { name = "ryanhcode" } }
        filter { includeGroup("dev.ryanhcode.sable-companion") }
    }
    // Mods only on CurseForge (Twilight Forest)
    exclusiveContent {
        forRepository { maven("https://www.cursemaven.com") { name = "CurseMaven" } }
        filter { includeGroup("curse.maven") }
    }
    // JEI's API
    exclusiveContent {
        forRepository { maven("https://maven.blamejared.com") { name = "BlameJared" } }
        filter { includeGroup("mezz.jei") }
    }
    // REI's API, and the libraries it names (Cloth Config, its math), and Architectury's
    exclusiveContent {
        forRepository { maven("https://maven.shedaniel.me/") { name = "shedaniel" } }
        filter { includeGroup("me.shedaniel"); includeGroup("me.shedaniel.cloth") }
    }
    exclusiveContent {
        forRepository { maven("https://maven.architectury.dev/") { name = "Architectury" } }
        filter { includeGroup("dev.architectury") }
    }
}

neoForge {
    version = property("neo_version").toString()

    // Parameter names on top of Mojang's, where Parchment has a release for this node's Minecraft
    if (findProperty("parchment_mappings_version") != null) {
        parchment {
            mappingsVersion = property("parchment_mappings_version").toString()
            minecraftVersion = property("parchment_minecraft_version").toString()
        }
    }

    runs {
        configureEach {
            gameDirectory = rootProject.file("run/$node")
            systemProperty("neoforge.enabledGameTestNamespaces", modId)
            systemProperty("forge.logging.markers", "REGISTRIES")
            logLevel = org.slf4j.event.Level.DEBUG
        }
        register("client") { client() }
        register("server") {
            server()
            programArgument("--nogui")
        }
        register("gameTestServer") {
            type = "gameTestServer"
            sourceSet = gametest
        }
        register("data") {
            data()
            programArguments.addAll(
                "--mod", modId, "--all",
                "--output", rootProject.file("src/generated/resources/").absolutePath,
                "--existing", rootProject.file("src/main/resources/").absolutePath,
            )
        }
    }

    mods {
        register(modId) {
            sourceSet(sourceSets.main.get())
            sourceSet(gametest)
        }
    }
    addModdingDependenciesTo(gametest)
    // unit tests of classes that use Minecraft's libraries (logging) without a running game
    addModdingDependenciesTo(sourceSets.test.get())
}

// localRuntime: present in dev runs, never published as a dependency of this mod
val localRuntime = configurations.create("localRuntime")
configurations.runtimeClasspath { extendsFrom(localRuntime) }

dependencies {
    // Other mods: compile-only, from this node's `compat.<key>` properties (stonecutter.gradle.kts, compatSources);
    // mixins into them go through compat.OptionalModMixinPlugin
    // (`alone:` marks one whose own dependencies stay out)
    compatDependencies.forEach { compileOnly(it.replace("alone:", "")) { isTransitive = "alone:" !in it } }
    compatFiles.forEach { compileOnly(files(it)) }
    // ./gradlew runGameTestServer -PclaimMods: the claim mods in the run, for the claim GameTests (they pass trivially
    // without). FTB Chunks can't run there: it sends its data to the mock players as they join, and NeoForge refuses
    // that (they have no channel), failing every test that makes a player
    nodeList("gametest.claim_mods").forEach { "gametestCompileOnly"(it) }
    if (providers.gradleProperty("claimMods").isPresent) {
        nodeList("gametest.claim_mods").forEach { "gametestRuntimeOnly"(it) }
    }
    // -PprotectionMods: the protection mods in the run (compat.claims), to check their calls link. Not Twilight Forest:
    // it sends mock players a payload NeoForge refuses, failing every test that makes one
    // their APIs for the refusal GameTests (gametest/neoforge/ProtectionTests.java, NeoForge 1.21.1 only)
    nodeList("gametest.protection_mods").forEach { "gametestCompileOnly"(it) }
    if (providers.gradleProperty("protectionMods").isPresent) {
        nodeList("gametest.protection_mods").forEach { "gametestRuntimeOnly"(it) }
    }

    // Unit tests (./gradlew test, part of build): plain JUnit on classes that need no running game
    testImplementation("org.junit.jupiter:junit-jupiter:5.10.2")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

    // Jar-in-jar libraries of the mods above, extracted by scripts/extract-nested-deps.sh into deps/nested/<node>/
    // (gitignored), on the nodes that ask for them
    if (findProperty("nested_deps") == "true") {
        compileOnly(fileTree(rootProject.file("deps/nested/$node")) { include("*.jar") })
    }
}

tasks.named<Test>("test") { useJUnitPlatform() }

// Stonecutter writes this node's copy of src/ before Minecraft's artifacts are made; one node at a time
tasks.named("createMinecraftArtifacts") {
    dependsOn("stonecutterGenerate")
    usesService(StonecutterTaskMutexService.create(gradle, name))
}

// This project: downloads the Modrinth mods we compile against into Gradle's cache, without the rest of the build, so
// that scripts/extract-nested-deps.sh finds their jars on a fresh machine (CI): `./gradlew downloadModJars`
tasks.register("downloadModJars") {
    notCompatibleWithConfigurationCache("resolves a detached configuration when it runs")
    doLast {
        val mods = configurations.compileClasspath.get().allDependencies.filter { it.group == "maven.modrinth" }.map { it.copy() }
        val jars = if (mods.isEmpty()) emptySet() else configurations.detachedConfiguration(*mods.toTypedArray()).apply { isTransitive = false }.files
        logger.lifecycle("${jars.size} mod jars in Gradle's cache")
    }
}

// This project: what scripts/check.sh needs of this node, in the root's build/checks/nodes/: <node>.classpath, the
// compile classpath as one colon-separated line (mixincheck.py checks our mixin targets against exactly these jars,
// Minecraft and NeoForge among them), and <node>.jar, the path of the node's jar in the root's build/libs. Written by
// every build, so check.sh needs no Gradle run of its own.
val writeNodeChecks = tasks.register("writeNodeChecks") {
    val dir = rootProject.layout.buildDirectory.dir("checks/nodes")
    val classpath = sourceSets.main.get().compileClasspath
    val jarPath = "build/libs/$jarPrefix-$builtVersion.jar"
    val nodeName = node        // locals: the action must not reach into the script (configuration cache)
    inputs.files(classpath)
    inputs.property("jar", jarPath)
    outputs.files(dir.map { it.file("$nodeName.classpath") }, dir.map { it.file("$nodeName.jar") })
    doLast {
        val out = dir.get().asFile
        out.mkdirs()
        out.resolve("$nodeName.classpath").writeText(classpath.files.filter { it.name.endsWith(".jar") }.joinToString(":") { it.absolutePath } + "\n")
        out.resolve("$nodeName.jar").writeText(jarPath + "\n")
    }
}

// This project: every node's jar is copied to the root's build/libs, where the scripts look for it; build/libs keeps
// only the jars of the version being built, so the newest jar of a prefix is the one just built
val removeOldJars = tasks.register<Delete>("removeOldJars") {
    delete(fileTree(rootProject.layout.buildDirectory.dir("libs")) {
        include("$jarPrefix-*.jar")
        exclude("$jarPrefix-$builtVersion.jar", "$jarPrefix-$builtVersion-*.jar")
    })
    delete(fileTree(layout.buildDirectory.dir("libs")) {
        include("$jarPrefix-*.jar")
        exclude("$jarPrefix-$builtVersion.jar", "$jarPrefix-$builtVersion-*.jar")
    })
}
val collectJar = tasks.register<Copy>("collectJar") {
    from(tasks.named<Jar>("jar").flatMap { it.archiveFile })
    into(rootProject.layout.buildDirectory.dir("libs"))
}
tasks.named("jar") {
    dependsOn(removeOldJars)
    finalizedBy(collectJar, writeNodeChecks, ":writeBuildVersion")
}

// Expands the properties below in src/main/templates (neoforge.mods.toml) on every build and IDE sync
val metadataProperties = listOf(
    "minecraft_version_range", "neo_version", "loader_version_range", "mod_name", "mod_license", "mod_authors",
    "mod_description", "issue_tracker_url",
).associateWith { property(it).toString() }
val generateModMetadata = tasks.register<ProcessResources>("generateModMetadata") {
    // the [[mixins]] entries of the version-only configs this node has
    val extraMixins = (versionMixinConfigs.values.flatten().filter { it !in mixinConfigsExcluded }
        + listOfNotNull(if ("rrv" in compatKeys) "$modId.rrv.mixins.json" else null))
        .joinToString("") { "\n[[mixins]]\nconfig=\"$it\"" }
    val replaceProperties = metadataProperties + mapOf(
        "extra_mixins" to extraMixins,
        // RRV finds its client plugin by a key in our [[mods]] table (compat.rrv)
        "viewer_properties" to if ("rrv" in compatKeys) "\nrrv_client=\"com.alexguha.masterwork.compat.rrv.MasterworkRrvPlugin\"" else "",
        "minecraft_version" to minecraftVersion,
        "mod_id" to modId,
        "mod_version" to builtVersion,
        "source_tree" to builtFromTree,
    )
    inputs.properties(replaceProperties)
    expand(replaceProperties)
    from(rootProject.file("src/main/templates")) { exclude("fabric.mod.json", "META-INF/mods.toml") }
    into(layout.buildDirectory.dir("generated/sources/modMetadata"))
}
sourceSets.main { resources.srcDir(generateModMetadata) }
neoForge.ideSyncTask(generateModMetadata)

// This project: the licence and its required notice inside every jar (PolyForm Shield "Notices")
tasks.withType<Jar>().configureEach {
    from(rootProject.file("LICENSE")) { into("META-INF") }
    from(rootProject.file("NOTICE")) { into("META-INF") }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    // every error at once: a new node's first compile lists hundreds
    options.compilerArgs.addAll(listOf("-Xmaxerrs", "2000"))
}

// This project: this node's version resource folders before the shared ones (versionResources), once every source
// directory is set
afterEvaluate {
    sourceSets.main.get().versionResourcesFirst("main")
    gametest.versionResourcesFirst("gametest")
}
