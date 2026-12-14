// The Stonecutter layout follows the official multi-loader template (CC0: https://codeberg.org/stonecutter/template-multiloader).
// One source tree (src/) builds every node: a node is one Minecraft version for one loader, `<minecraft>-<loader>`, in
// versions/<node>/ with its own gradle.properties, built by build.<loader>.gradle.kts. Code that differs by loader or
// version is marked with Stonecutter comments (`//? if neoforge {`, `//? if >=1.21.4 {`).
pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
        maven("https://maven.neoforged.net/releases/") { name = "NeoForged" }
        maven("https://maven.kikugie.dev/releases") { name = "KikuGie Releases" }
        maven("https://maven.fabricmc.net/") { name = "FabricMC" }
    }
}

plugins {
    id("dev.kikugie.stonecutter") version "0.10"
    // Fabric's Loom for every fabric node: the remapping Loom before 26.1, the plain one after
    // (https://codeberg.org/KikuGie/loom-back-compat)
    id("dev.kikugie.loom-back-compat") version "0.4.3"
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

stonecutter {
    create(rootProject) {
        // match("1.21.1", "neoforge", "fabric") makes the nodes 1.21.1-neoforge and 1.21.1-fabric
        fun match(minecraft: String, vararg loaders: String) {
            for (loader in loaders) version("$minecraft-$loader", minecraft).buildscript("build.$loader.gradle.kts")
        }

        match("1.20.1", "forge")
        match("1.21.1", "neoforge", "fabric")
        match("1.21.11", "neoforge", "fabric")
        match("26.3", "neoforge", "fabric")
        match("26.4", "neoforge", "fabric")
        // The node src/ is written for in git: switch back to it before committing (`stonecutter active` below)
        vcsVersion = "1.21.1-neoforge"
    }
}

rootProject.name = "masterwork"
