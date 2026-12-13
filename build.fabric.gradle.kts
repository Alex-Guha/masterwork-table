// The build of every Fabric node (versions/<minecraft>-fabric). Based on the Stonecutter multi-loader template (CC0),
// with this project's additions as in build.neoforge.gradle.kts. Runs in versions/<node>/: files of the repository
// are reached through rootProject.

plugins {
    // the remapping Loom on obfuscated Minecraft, the plain one from 26.1 (settings.gradle.kts)
    id("dev.kikugie.loom-back-compat")
}

val modId = property("mod_id").toString()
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
        // other loaders' code
        exclude("com/alexguha/masterwork/neoforge/**")
    }
    resources {
        srcDir(rootProject.file("src/generated/resources"))
        exclude("**/*.bbmodel")
        exclude("src/generated/**/.cache")
        // KubeJS is not on Fabric
        exclude("kubejs.plugins.txt")
    }
}

// GameTests (src/gametest), run by runGameTestServer: a source set of their own, so they never ship in the jar
val gametest: SourceSet = sourceSets.create("gametest") {
    compileClasspath += sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().output
    java {
        exclude("com/alexguha/masterwork/gametest/neoforge/**")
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
}

dependencies {
    minecraft("com.mojang:minecraft:$minecraftVersion")
    // Mojang's names on obfuscated versions (the same names the NeoForge nodes compile with)
    loomx.applyMojangMappings()
    modImplementation("net.fabricmc:fabric-loader:${property("fabric_loader_version")}")
    // Fabric API, which every Fabric mod pack has: a required dependency (fabric.mod.json)
    modImplementation("net.fabricmc.fabric-api:fabric-api:${property("fabric_api_version")}")

    // Other mods: modCompileOnly for optional compat, with their Fabric builds. Pin Modrinth version ids.
    // Claim mods, asked whether a player may use the storage around a table (compat.claims)
    modCompileOnly("maven.modrinth:open-parties-and-claims:FkGpTyjL")   // Open Parties and Claims fabric-1.21.1-0.34.1
    modCompileOnly("dev.ftb.mods:ftb-chunks-fabric:2101.1.24") { isTransitive = false }
    modCompileOnly("dev.ftb.mods:ftb-library-fabric:2101.1.40") { isTransitive = false }   // FTB Chunks' ChunkDimPos
    // Protection mods that guard storage only on a right-click, asked the same way (compat.claims)
    modCompileOnly("maven.modrinth:flan:OUFv1zwF")   // Flan 1.21.1-1.12.9-fabric
    modCompileOnly("maven.modrinth:yawp:RzUa033K")   // YAWP 1.21.1-0.6.3-beta3
    modCompileOnly("curse.maven:the-twilight-forest-227639:9348759")   // Twilight Forest fabric-1.21.1-4.8.796
    // Fabric's common protection API, which its claim mods implement (fabric.compat.claims)
    modCompileOnly("eu.pb4:common-protection-api:1.0.0") { isTransitive = false }
    // Recipe viewers (compat.jei, compat.emi)
    modCompileOnly("mezz.jei:jei-1.21.1-fabric-api:19.19.0.219")
    modCompileOnly("dev.emi:emi-fabric:1.1.24+1.21.1:api")   // EMI 1.1.24
    // Sable's ships (client.compat): the companion API Sable bundles, MIT; never in our jar
    compileOnly("dev.ryanhcode.sable-companion:sable-companion-common-1.21.1:1.6.0")

    // ./gradlew runGameTestServer -PprotectionMods: the protection mods in the run, to check their calls link. Not YAWP
    // (its Forge Config API Port nests libraries a dev run doesn't load) nor Twilight Forest (a dozen libraries)
    if (providers.gradleProperty("protectionMods").isPresent) {
        modLocalRuntime("maven.modrinth:flan:OUFv1zwF")
        modLocalRuntime("eu.pb4:common-protection-api:1.0.0") { isTransitive = false }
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
    options.release = javaVersion
}
