// The build of every Fabric node (versions/<minecraft>-fabric). Based on the Stonecutter multi-loader template (CC0),
// with this project's additions as in build.neoforge.gradle.kts. Runs in versions/<node>/: files of the repository
// are reached through rootProject.

plugins {
    // the remapping Loom on obfuscated Minecraft, the plain one from 26.1 (settings.gradle.kts)
    id("dev.kikugie.loom-back-compat")
}

val modId = property("mod_id").toString()
// This node's property as a list: comma-separated, blanks dropped
fun nodeList(key: String): List<String> =
    findProperty(key)?.toString()?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()
// Our integrations this node has (compat.<key>), their compile-only jars, and the sources of those it hasn't
@Suppress("UNCHECKED_CAST")
val compatSources = rootProject.extra["compatSources"] as Map<String, List<String>>
val compatKeys = compatSources.keys.filter { findProperty("compat.$it") != null }
val compatDependencies = compatKeys.flatMap { nodeList("compat.$it") }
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
val node = project.name                                 // e.g. 1.21.1-fabric
val minecraftVersion = property("minecraft_version").toString()
// The jar's name: masterwork-fabric-1.21.1-<version>.jar, so a node's jars are told apart by their prefix
val jarPrefix = "$modId-fabric-$minecraftVersion"
// The version and source tree, worked out once for every node (stonecutter.gradle.kts)
val builtVersion = rootProject.extra["builtVersion"].toString()
val builtFromTree = rootProject.extra["builtFromTree"].toString()

version = builtVersion
group = property("mod_group_id").toString()
base.archivesName = jarPrefix

val javaVersion = property("java_version").toString().toInt()
java {
    toolchain.languageVersion = JavaLanguageVersion.of(javaVersion)
    sourceCompatibility = JavaVersion.toVersion(javaVersion)
    targetCompatibility = JavaVersion.toVersion(javaVersion)
}

sourceSets.main {
    java {
        // other loaders' code, and integrations with mods this node doesn't have
        exclude("com/alexguha/masterwork/neoforge/**")
        exclude("com/alexguha/masterwork/forge/**")
        compatExcluded.forEach { exclude("com/alexguha/masterwork/$it") }
        versionExcluded.forEach { exclude("com/alexguha/masterwork/$it") }
    }
    resources {
        srcDir(rootProject.file("src/generated/resources"))
        exclude("**/*.bbmodel")
        exclude("README.md")   // the version resource folders' notes (versionResources)
        exclude("src/generated/**/.cache")
        // KubeJS is not on Fabric; NeoForge's own mixins
        exclude("kubejs.plugins.txt")
        exclude("masterwork.neoforge.mixins.json")
        // mixins into an integrated mod, on the nodes that build it
        if ("rrv" !in compatKeys) {
            exclude("masterwork.rrv.mixins.json")
        }
    }
}

// GameTests (src/gametest), run by runGameTestServer: a source set of their own, so they never ship in the jar
val gametest: SourceSet = sourceSets.create("gametest") {
    compileClasspath += sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().output
    java {
        exclude("com/alexguha/masterwork/gametest/neoforge/**")
        exclude("com/alexguha/masterwork/gametest/forge/**")
        versionExcluded.forEach { exclude("com/alexguha/masterwork/$it") }
    }
}
configurations.named(gametest.compileClasspathConfigurationName) { extendsFrom(configurations.compileClasspath.get()) }
configurations.named(gametest.runtimeClasspathConfigurationName) { extendsFrom(configurations.runtimeClasspath.get()) }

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
    // Mods only on CurseForge (Twilight Forest's Fabric build)
    exclusiveContent {
        forRepository { maven("https://www.cursemaven.com") { name = "CurseMaven" } }
        filter { includeGroup("curse.maven") }
    }
    // Common Protection API (Patbox's mods)
    exclusiveContent {
        forRepository { maven("https://maven.nucleoid.xyz") { name = "Nucleoid" } }
        filter { includeGroup("eu.pb4") }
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

dependencies {
    minecraft("com.mojang:minecraft:$minecraftVersion")
    // Mojang's names on obfuscated versions (the same names the NeoForge nodes compile with)
    loomx.applyMojangMappings()
    modImplementation("net.fabricmc:fabric-loader:${property("fabric_loader_version")}")
    // Fabric API, which every Fabric mod pack has: a required dependency (fabric.mod.json)
    modImplementation("net.fabricmc.fabric-api:fabric-api:${property("fabric_api_version")}")

    // Other mods: compile-only, from this node's `compat.<key>` properties (stonecutter.gradle.kts, compatSources), their
    // Fabric builds remapped by Loom; `plain:` marks a jar that is no mod (an API in Mojang's names), `alone:` one whose
    // own dependencies stay out
    compatDependencies.forEach {
        val alone = "alone:" in it
        val coordinates = it.replace("plain:", "").replace("alone:", "")
        if ("plain:" in it) compileOnly(coordinates) { isTransitive = !alone } else modCompileOnly(coordinates) { isTransitive = !alone }
    }

    // Claim mods ClaimTests compiles against where the node has no integration of its own with them (a newer Minecraft
    // than their builds): never in the mod, nor in a run. Only on unobfuscated nodes (plain jars, nothing to remap)
    nodeList("gametest.claim_mods").forEach { "gametestCompileOnly"(it.replace("alone:", "")) { isTransitive = "alone:" !in it } }

    // ./gradlew runGameTestServer -PprotectionMods: the protection mods in the run, to check their calls link. Not YAWP
    // (its Forge Config API Port nests libraries a dev run doesn't load) nor Twilight Forest (a dozen libraries)
    if (providers.gradleProperty("protectionMods").isPresent) {
        nodeList("gametest.protection_mods").forEach {
            modLocalRuntime(it.replace("alone:", "")) { isTransitive = "alone:" !in it }
        }
    }

    // Unit tests (./gradlew test, part of build): plain JUnit on classes that need no running game
    testImplementation("org.junit.jupiter:junit-jupiter:5.10.2")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.named<Test>("test") { useJUnitPlatform() }

loom {
    // the access our code needs that Minecraft keeps private, for this loader (accessors are mixins, in common code)
    mods {
        register(modId) { sourceSet(sourceSets.main.get()) }
        // the GameTests are a mod of their own (src/gametest/resources/fabric.mod.json), loaded in GameTest runs only
        register("${modId}_gametest") { sourceSet(gametest) }
    }
    runs {
        configureEach {
            runDir("../../run/$node")
            ideConfigGenerated(false)
        }
        named("client") { client() }
        named("server") { server() }
        // ./gradlew runGameTestServer: Fabric API's GameTest runner on a server, which exits when the tests end
        register("gameTestServer") {
            server()
            source(gametest)
            vmArg("-Dfabric-api.gametest")
            vmArg("-Dfabric-api.gametest.report-file=${rootProject.file("build/gametest/$node.xml").absolutePath}")
        }
    }
}

// This project: what scripts/check.sh needs of this node, in the root's build/checks/nodes/ (build.neoforge.gradle.kts)
val writeNodeChecks = tasks.register("writeNodeChecks") {
    val dir = rootProject.layout.buildDirectory.dir("checks/nodes")
    val classpath = sourceSets.main.get().compileClasspath
    val jarPath = "build/libs/$jarPrefix-$builtVersion.jar"
    val nodeName = node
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

// This project: every node's jar is copied to the root's build/libs (build.neoforge.gradle.kts)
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
    from(loomx.modJar.flatMap { it.archiveFile })
    into(rootProject.layout.buildDirectory.dir("libs"))
}
tasks.named("jar") { dependsOn(removeOldJars) }
loomx.modJar.configure { finalizedBy(collectJar, writeNodeChecks, ":writeBuildVersion") }

// Expands the properties below in src/main/templates (fabric.mod.json) on every build
val metadataProperties = mapOf(
    "minecraft_version_range" to property("minecraft_version_range").toString(),
    "fabric_loader_range" to property("fabric_loader_range").toString(),
    "mod_name" to property("mod_name").toString(),
    "mod_license" to property("mod_license").toString(),
    "mod_authors" to property("mod_authors").toString(),
    "mod_description" to property("mod_description").toString(),
    "issue_tracker_url" to property("issue_tracker_url").toString(),
    "minecraft_version" to minecraftVersion,
    "mod_id" to modId,
    "mod_version" to builtVersion,
    "source_tree" to builtFromTree,
    // mixins into integrated mods, for the integrations this node builds (compat.rrv)
    "compat_mixins" to if ("rrv" in compatKeys) ",\n    \"${modId}.rrv.mixins.json\"" else "",
    // the entrypoints of the integrations this node builds: recipe viewers (compat.jei, compat.emi), Mod Menu's
    // config screen (compat.modmenu)
    "viewer_entrypoints" to listOfNotNull(
        if ("jei" in compatKeys) "\"jei_mod_plugin\": [\"com.alexguha.masterwork.compat.jei.MasterworkJeiPlugin\"]" else null,
        if ("emi" in compatKeys) "\"emi\": [\"com.alexguha.masterwork.compat.emi.MasterworkEmiPlugin\"]" else null,
        if ("rei" in compatKeys) "\"rei_client\": [\"com.alexguha.masterwork.compat.rei.MasterworkReiPlugin\"]" else null,
        if ("rrv" in compatKeys) "\"rrv_client\": [\"com.alexguha.masterwork.compat.rrv.MasterworkRrvPlugin\"]" else null,
        if ("modmenu" in compatKeys) "\"modmenu\": [\"com.alexguha.masterwork.fabric.compat.ModMenuEntry\"]" else null,
    ).joinToString("") { ",\n    $it" },
)
val generateModMetadata = tasks.register<ProcessResources>("generateModMetadata") {
    inputs.properties(metadataProperties)
    expand(metadataProperties)
    from(rootProject.file("src/main/templates")) { include("fabric.mod.json") }
    into(layout.buildDirectory.dir("generated/sources/modMetadata"))
}
sourceSets.main { resources.srcDir(generateModMetadata) }

// This project: the licence and its required notice inside every jar (PolyForm Shield "Notices")
tasks.withType<Jar>().configureEach {
    from(rootProject.file("LICENSE")) { into("META-INF") }
    from(rootProject.file("NOTICE")) { into("META-INF") }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    // every error at once: a new node's first compile lists hundreds
    options.compilerArgs.addAll(listOf("-Xmaxerrs", "2000"))
    options.release = javaVersion
}

// This project: this node's version resource folders before the shared ones (versionResources), once every source
// directory is set
afterEvaluate {
    sourceSets.main.get().versionResourcesFirst("main")
    gametest.versionResourcesFirst("gametest")
}
