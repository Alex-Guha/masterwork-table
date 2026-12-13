// The build of every NeoForge node (versions/<minecraft>-neoforge). Based on NeoForge's MDK (MIT licence,
// TEMPLATE_LICENSE.txt) and the Stonecutter multi-loader template (CC0), with this project's additions marked below.
// Runs in versions/<node>/: files of the repository are reached through rootProject.
import dev.kikugie.stonecutter.controller.task.StonecutterTaskMutexService

plugins {
    `java-library`
    id("net.neoforged.moddev") version "2.0.148"
}

val modId = property("mod_id").toString()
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
        // other loaders' code
        exclude("com/alexguha/masterwork/fabric/**")
    }
    resources {
        // Resources made by the data generators
        srcDir(rootProject.file("src/generated/resources"))
        exclude("**/*.bbmodel")
        exclude("src/generated/**/.cache")
        // other loaders' mixins
        exclude("masterwork.fabric.mixins.json")
    }
}

// This project: GameTests (src/gametest), run by runGameTestServer against a real server with mock players. A source
// set of their own, so they never ship in the jar
val gametest: SourceSet = sourceSets.create("gametest") {
    compileClasspath += sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().output
    java {
        exclude("com/alexguha/masterwork/gametest/fabric/**")
    }
    resources {
        exclude("fabric.mod.json")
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
    // JEI's API
    exclusiveContent {
        forRepository { maven("https://maven.blamejared.com") { name = "BlameJared" } }
        filter { includeGroup("mezz.jei") }
    }
}

neoForge {
    version = property("neo_version").toString()

    parchment {
        mappingsVersion = property("parchment_mappings_version").toString()
        minecraftVersion = property("parchment_minecraft_version").toString()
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
    // Other mods: compileOnly for optional compat (mixins into them go through compat.OptionalModMixinPlugin),
    // implementation for a required dependency (also declare it in neoforge.mods.toml). Pin Modrinth version ids:
    // compileOnly("maven.modrinth:<slug>:<version id>")   // <mod> <version>
    // Claim mods, asked whether a player may use the storage around a table (compat.claims)
    compileOnly("maven.modrinth:open-parties-and-claims:ZekDWLzZ")   // Open Parties and Claims 0.34.1
    compileOnly("dev.ftb.mods:ftb-chunks-neoforge:2101.1.24") { isTransitive = false }
    compileOnly("dev.ftb.mods:ftb-library-neoforge:2101.1.39") { isTransitive = false }   // FTB Chunks' ChunkDimPos
    // Protection mods that guard storage only on a right-click, asked the same way (neoforge.compat.claims)
    compileOnly("maven.modrinth:mffs:MlUrp3xC")   // Modular Force Field System 5.4.44
    compileOnly("maven.modrinth:flan:LBSl6w7X")   // Flan 1.21.1-1.12.9
    compileOnly("maven.modrinth:yawp:HngBli00")   // YAWP 1.21.1-0.6.3-beta4
    compileOnly("maven.modrinth:structures-tweaker:swSpw8OQ")   // Structures Tweaker 2.1.7
    // Twilight Forest 4.8.3345 is on neither Modrinth nor a Maven repository: its jar in deps/ (below)
    // Recipe viewers (compat.jei): JEI's loader-independent API, the oldest JEI we support
    compileOnly("mezz.jei:jei-1.21.1-common-api:19.19.0.219")
    compileOnly("dev.emi:emi-neoforge:1.1.24+1.21.1:api")   // EMI 1.1.24 (compat.emi)
    // Sable's ships (client.compat): the companion API Sable bundles, MIT; never in our jar
    compileOnly("dev.ryanhcode.sable-companion:sable-companion-common-1.21.1:1.6.0")
    // Recipe scripting (neoforge.compat.kubejs): KubeJS's recipe components, for the grid's cell
    compileOnly("maven.modrinth:kubejs:GDXCpKlp")   // KubeJS 2101.7.2-build.381
    compileOnly("maven.modrinth:rhino:SqkDvOLG")   // Rhino 2101.2.8-build.91
    // ./gradlew runGameTestServer -PclaimMods: the claim mods in the run, for the claim GameTests (they pass trivially without)
    // FTB Chunks can't run there: it sends its data to the mock players as they join, and NeoForge refuses that (they have
    // no channel), failing every test that makes a player
    "gametestCompileOnly"("maven.modrinth:open-parties-and-claims:ZekDWLzZ")
    if (providers.gradleProperty("claimMods").isPresent) {
        "gametestRuntimeOnly"("maven.modrinth:open-parties-and-claims:ZekDWLzZ")
    }
    // -PprotectionMods: the protection mods in the run (neoforge.compat.claims), to check their calls link
    if (providers.gradleProperty("protectionMods").isPresent) {
        "gametestRuntimeOnly"("maven.modrinth:mffs:MlUrp3xC")
        "gametestRuntimeOnly"("maven.modrinth:flan:LBSl6w7X")
        "gametestRuntimeOnly"("maven.modrinth:yawp:HngBli00")
        "gametestRuntimeOnly"("maven.modrinth:structures-tweaker:swSpw8OQ")
        "gametestRuntimeOnly"("maven.modrinth:forge-config-api-port:tWlsPKJI")   // YAWP's: Forge Config API Port 21.1.6
        "gametestRuntimeOnly"("maven.modrinth:baguettelib:5RiJQA1Z")   // Structures Tweaker's: BaguetteLib 2.0.7
        // not Twilight Forest: it sends mock players a payload NeoForge refuses, failing every test that makes one
    }

    // Unit tests (./gradlew test, part of build): plain JUnit on classes that need no running game
    testImplementation("org.junit.jupiter:junit-jupiter:5.10.2")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

    // Jar-in-jar libraries of the mods above, extracted by scripts/extract-nested-deps.sh (deps/ is gitignored)
    compileOnly(fileTree(rootProject.file("deps")) { include("*.jar") })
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
    val replaceProperties = metadataProperties + mapOf(
        "minecraft_version" to minecraftVersion,
        "mod_id" to modId,
        "mod_version" to builtVersion,
        "source_tree" to builtFromTree,
    )
    inputs.properties(replaceProperties)
    expand(replaceProperties)
    from(rootProject.file("src/main/templates")) { exclude("fabric.mod.json") }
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
}
