#!/usr/bin/env python3
# Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
"""Finds newer releases of the mods we build against or that hook into us, and tries each one.

    python3 scripts/dependency-check.py find              list newer releases on Modrinth, for each node's loader and
                                                          Minecraft version
    python3 scripts/dependency-check.py run <report.md>   for each, build that node's jar against it and run
                                                          scripts/check.sh --only mixins,hooks; write the report

The pins are the Modrinth coordinates (maven.modrinth:<project>:<version id or number>) in each node's
versions/<minecraft>-<loader>/gradle.properties and in build.<loader>.gradle.kts, and the "mod" lines of
scripts/hooks-into-us.txt (mods that hook into us, on NeoForge 1.21.1). run changes those files for each try and puts
them back after it, so the tree is as it was; it needs what a build needs (the JDKs, deps/ extracted).
Nothing is bumped for real: the report says which updates break a hook, and a maintainer bumps the pins.
.github/workflows/dependencies.yml runs it weekly and keeps one issue with the report open while there is anything new.
"""
import json
import pathlib
import re
import shutil
import subprocess
import sys
import urllib.parse
import urllib.request

ROOT = pathlib.Path(__file__).resolve().parent.parent
# One build script per loader (build.<loader>.gradle.kts), and each node's own properties (versions/<node>/)
BUILDS = sorted(ROOT.glob("build.*.gradle.kts"))
NODES = sorted(ROOT.glob("versions/*/gradle.properties"))
HOOKS = ROOT / "scripts" / "hooks-into-us.txt"
# The node the hooks are checked on, and the default for a build script's pins
DEFAULT_NODE = "1.21.1-neoforge"
COORDINATE = re.compile(r"maven\.modrinth:([\w.-]+):([\w.+-]+)")
# project -> a note shown with its update in the report (what to watch when bumping it)
NOTES = {
}


def api(path, **query):
    url = "https://api.modrinth.com/v2/" + path
    if query:
        url += "?" + urllib.parse.urlencode({k: json.dumps(v) for k, v in query.items()})
    request = urllib.request.Request(url, headers={"User-Agent": "dependency-check-script"})
    with urllib.request.urlopen(request, timeout=30) as response:
        return json.load(response)


def node_game(node):
    """a node's Minecraft version, from its gradle.properties"""
    text = (ROOT / "versions" / node / "gradle.properties").read_text()
    return re.search(r"^minecraft_version=(\S+)", text, flags=re.M).group(1)


def pins():
    """(project, pinned version id or number, where (a path from the root), node) of every pin, once per file"""
    found = []
    for path in NODES:
        node = path.parent.name
        for line in path.read_text().splitlines():
            if not line.lstrip().startswith("#"):
                found += [(project, version, str(path.relative_to(ROOT)), node)
                          for project, version in COORDINATE.findall(line)]
    for build in BUILDS:
        loader = build.name.split(".")[1]
        node = next((p.parent.name for p in NODES if p.parent.name.endswith("-" + loader)), DEFAULT_NODE)
        for project, version in re.findall(r'"maven\.modrinth:([\w.-]+):([^"<]+)"', build.read_text()):
            found.append((project, version, build.name, node))
    for line in HOOKS.read_text().splitlines():
        if line.startswith("mod "):
            _, project, version_id, *_ = line.split()
            found.append((project, version_id, "scripts/hooks-into-us.txt", DEFAULT_NODE))
    return list(dict.fromkeys(found))


def find():
    updates = []
    for project, pinned, where, node in pins():
        versions = api(f"project/{project}/version", loaders=[node.rsplit("-", 1)[1]], game_versions=[node_game(node)])
        if not versions:
            continue
        mine = next((v for v in versions if pinned in (v["id"], v["version_number"])), None)
        newest = versions[0]
        if mine and (newest["id"] == mine["id"] or newest["date_published"] <= mine["date_published"]):
            continue
        updates.append({"project": project, "where": where, "node": node, "pinned": pinned,
                        "pinned_number": mine["version_number"] if mine else "?",
                        "id": newest["id"], "number": newest["version_number"], "type": newest["version_type"],
                        "date": newest["date_published"][:10]})
    return updates


def run(command, log):
    result = subprocess.run(command, cwd=ROOT, capture_output=True, text=True)
    log.append(f"$ {' '.join(command)}\n{(result.stdout + result.stderr)[-6000:]}")
    return result.returncode == 0


def apply(update):
    if update["where"] != "scripts/hooks-into-us.txt":
        path = ROOT / update["where"]
        text = path.read_text()
        path.write_text(re.sub(rf'maven\.modrinth:{re.escape(update["project"])}:{re.escape(update["pinned"])}(?![\w.+-])',
                               f'maven.modrinth:{update["project"]}:{update["id"]}', text))
    else:
        text = HOOKS.read_text()
        HOOKS.write_text(re.sub(rf"^mod {re.escape(update['project'])} \S+ \S+ ",
                                f"mod {update['project']} {update['id']} {update['number']} ", text, flags=re.M))


def try_update(update):
    """(build ok, checks ok, log) with this one update applied"""
    saved = {path: path.read_text() for path in (*BUILDS, *NODES, HOOKS)}
    deps = ROOT / "deps"
    backup = ROOT / "build" / "deps-before-update"
    shutil.rmtree(backup, ignore_errors=True)
    if deps.exists():
        shutil.copytree(deps, backup)
    log = []
    try:
        apply(update)
        gradle = ["./gradlew", "--console=plain", "-q"]
        built = (run(gradle + ["downloadModJars"], log) and run(["scripts/extract-nested-deps.sh"], log)
                 and run(gradle + [f":{update['node']}:build", "-x", "test"], log))
        checked = built and run(["scripts/check.sh", "--only", "mixins,hooks"], log)
        return built, checked, log
    finally:
        for path, text in saved.items():
            path.write_text(text)
        if backup.exists():
            shutil.rmtree(deps, ignore_errors=True)
            backup.rename(deps)


def report(updates, results):
    lines = ["The weekly dependency check found newer releases on Modrinth of mods we build against or that hook into "
             "us, for each node's loader and Minecraft version. That node's jar was built against each one alone and the hooks were checked "
             "(`scripts/check.sh --only mixins,hooks`). Nothing was changed in the repository.", "",
             "| Mod | Pinned | Newest | Published | Builds | Hooks hold |", "|---|---|---|---|---|---|"]
    for update, (built, checked, _log) in zip(updates, results):
        lines.append(f"| {update['project']} ({update['node']}) | {update['pinned_number']} | {update['number']} "
                     f"({update['type']}, `{update['id']}`) | {update['date']} | {'yes' if built else '**no**'} | "
                     f"{'yes' if checked else '**no**' if built else '-'} |")
    for update, (built, checked, log) in zip(updates, results):
        note = NOTES.get(update["project"])
        lines += ["", f"<details><summary>{update['project']} {update['number']}: "
                  f"{'fine' if checked else 'breaks the build' if not built else 'breaks a hook'}</summary>", ""]
        if note:
            lines += [note, ""]
        lines += ["```", "\n\n".join(log)[-20000:], "```", "</details>"]
    return "\n".join(lines) + "\n"


def main():
    command = sys.argv[1] if len(sys.argv) > 1 else ""
    if command == "find":
        for update in find():
            print(f"{update['project']} on {update['node']}: {update['pinned_number']} -> {update['number']} "
                  f"({update['type']}, {update['date']}, {update['id']}) in {update['where']}")
    elif command == "run" and len(sys.argv) == 3:
        if (ROOT / "deps").is_symlink():
            sys.exit("deps/ is a link (a worktree shares it): run this in a clone of its own")
        updates = find()
        results = []
        for update in updates:
            print(f"== {update['project']} {update['number']}", flush=True)
            results.append(try_update(update))
            print("built" if results[-1][0] else "build failed", "/", "checks pass" if results[-1][1] else "checks fail")
        out = pathlib.Path(sys.argv[2])
        if updates:
            out.write_text(report(updates, results))
        elif out.exists():
            out.unlink()
        print(f"{len(updates)} update(s)")
    else:
        sys.exit(__doc__)


if __name__ == "__main__":
    main()
