// The root project (Stonecutter's controller): the active node, the comment constants, and what every node shares: the
// build's version and source tree, and build/checks/version.txt for the scripts.
stonecutter active "1.21.1-neoforge"

stonecutter parameters {
    val loader = current.project.substringAfter('-')
    // `//? if neoforge {` ... `//?}` and `//? if fabric {` ... `//?}`
    constants { match(loader, "neoforge", "fabric") }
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

// The version this build gave the jars, for the scripts that look for them (every node's jar task runs it)
tasks.register("writeBuildVersion") {
    val out = layout.buildDirectory.file("checks/version.txt")
    val built = builtVersion   // a local: the action must not reach into the script (configuration cache)
    inputs.property("version", built)
    outputs.file(out)
    doLast { out.get().asFile.writeText(built + "\n") }
}
