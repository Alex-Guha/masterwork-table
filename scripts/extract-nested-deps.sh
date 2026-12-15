#!/usr/bin/env bash
# Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
# Many mods ship libraries (or their own classes) as jar-in-jar. Gradle sees only the outer jar, so for every node
# whose versions/<node>/gradle.properties sets nested_deps=true, this extracts the nested jars, recursively, of the
# Modrinth mods that file compiles against (compat.<key>=maven.modrinth:<slug>:<version id>, at exactly that version)
# into deps/nested/<node>/ (gitignored), where that node's build puts them on the compile classpath. On a fresh machine, run
# `./gradlew downloadModJars` first so the outer jars are in Gradle's cache.
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p deps
CACHE=${GRADLE_USER_HOME:-$HOME/.gradle}/caches/modules-2/files-2.1/maven.modrinth
JAR=${JAVA_HOME:+$JAVA_HOME/bin/}jar
command -v "$JAR" > /dev/null || { echo "no jar tool ($JAR): set JAVA_HOME to a JDK" >&2; exit 1; }

extract_nested() {  # $1 = jar to inspect, $2 = folder to put its nested jars in
    local tmp inner
    tmp=$(mktemp -d)
    # the JDK's jar tool (needed for the build anyway): unzip is not on every machine
    (cd "$tmp" && "$JAR" xf "$1" META-INF/jarjar)
    for inner in "$tmp"/META-INF/jarjar/*.jar; do
        [ -f "$inner" ] || continue
        cp "$inner" "$2/$(basename "$inner")"
        echo "  extracted $(basename "$inner")"
        extract_nested "$inner" "$2"
    done
    rm -rf "$tmp"
}

rm -rf deps/nested
nodes=$(grep -lxE 'nested_deps=true' versions/*/gradle.properties | cut -d/ -f2 || true)
[ -n "$nodes" ] || { echo "no node sets nested_deps=true: nothing to extract"; exit 0; }
for node in $nodes; do
    out="deps/nested/$node"
    mkdir -p "$out"
    echo "$node:"
    # the compile-time integrations only (compat.<key>): the gametest.* mods are runtime-only, and
    # `./gradlew downloadModJars` does not fetch them
    mods=$(grep -E '^compat\.' "versions/$node/gradle.properties" | grep -oE 'maven\.modrinth:[A-Za-z0-9_.-]+:[A-Za-z0-9]+' | sort -u || true)
    for mod in $mods; do
        slug=$(cut -d: -f2 <<< "$mod"); version=$(cut -d: -f3 <<< "$mod")
        [ -d "$CACHE/$slug/$version" ] || { echo "$slug $version is not in Gradle's cache: run ./gradlew downloadModJars" >&2; exit 1; }
        while IFS= read -r outer; do
            extract_nested "$outer" "$out"
        done < <(find "$CACHE/$slug/$version" -name '*.jar')
    done
    # Drop older duplicates of the same library (bundled by two mods)
    for prefix in $(ls "$out" | sed -E 's/-[0-9][^/]*\.jar$//' | sort | uniq -d); do
        for old in $(ls "$out/$prefix"-[0-9]*.jar | sort -V | head -n -1); do
            rm -f "$old"; echo "  removed duplicate $(basename "$old")"
        done
    done
done
