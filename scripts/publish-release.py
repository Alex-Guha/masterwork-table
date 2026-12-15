#!/usr/bin/env python3
# Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
"""Uploads a published GitHub release to Modrinth and CurseForge: every node's jar, each with the release's notes as its
changelog.

    python3 scripts/publish-release.py <tag> [--site modrinth|curseforge] [--dry-run] [--pages <mod-pages.json>]

A release has one jar per node, masterwork-<loader>-<minecraft>-<version>.jar; each goes up as its own Modrinth version
(numbered <version>+<minecraft>-<loader>) and its own CurseForge file, tagged with that loader and Minecraft version,
as a release, or as a beta when the GitHub release is a pre-release. What each site is told besides (projects, each
loader's related mods, extra game versions) is in scripts/mod-pages.json (docs/scripts/enable-ci.sh --publish writes
it), as of the release's tag. A jar a site already has is skipped, so a rerun uploads only what is missing.
--dry-run checks the tokens and prints what would be sent, uploading nothing.

Needs gh (GH_TOKEN), MODRINTH_TOKEN (a Modrinth personal access token with the "Create versions", "Read versions" and
"Read projects" scopes) and CURSEFORGE_TOKEN (a CurseForge upload API token). .github/workflows/publish.yml runs it
when a release is published, one release at a time in the order they were published.
"""
import argparse
import json
import os
import pathlib
import re
import subprocess
import sys
import tempfile
import urllib.error
import urllib.request
import uuid

ROOT = pathlib.Path(__file__).resolve().parent.parent
MOD_ID = "masterwork"
USER_AGENT = "Alex-Guha/masterwork-table release workflow (github.com/Alex-Guha/masterwork-table)"
MODRINTH = "https://api.modrinth.com/v2/"
CURSEFORGE = "https://minecraft.curseforge.com/api/"
# CurseForge's game version types a file can be tagged with: Minecraft versions, loaders, client/server, Java
CURSEFORGE_TYPES = ("minecraft-", "modloader", "environment", "java")
# How each site names the loaders (Modrinth: its loader ids; CurseForge: its game version names)
LOADER_NAMES = {"neoforge": "NeoForge", "fabric": "Fabric", "forge": "Forge"}


def http(method, url, headers=None, body=None):
    request = urllib.request.Request(url, data=body, method=method, headers={"User-Agent": USER_AGENT, **(headers or {})})
    try:
        with urllib.request.urlopen(request, timeout=120) as response:
            text = response.read().decode()
    except urllib.error.HTTPError as error:
        sys.exit(f"{method} {url}: HTTP {error.code}: {error.read().decode(errors='replace')[:2000]}")
    return json.loads(text) if text.strip() else None


def multipart(fields, file_field, file_path):
    """(content type, body): JSON fields, then the file"""
    boundary = uuid.uuid4().hex
    parts = []
    for name, value in fields.items():
        parts.append(f'--{boundary}\r\nContent-Disposition: form-data; name="{name}"\r\n'
                     f'Content-Type: application/json\r\n\r\n{json.dumps(value)}\r\n'.encode())
    parts.append(f'--{boundary}\r\nContent-Disposition: form-data; name="{file_field}"; filename="{file_path.name}"\r\n'
                 f'Content-Type: application/java-archive\r\n\r\n'.encode())
    parts.append(file_path.read_bytes())
    parts.append(f"\r\n--{boundary}--\r\n".encode())
    return f"multipart/form-data; boundary={boundary}", b"".join(parts)


def token(name):
    value = os.environ.get(name, "").strip()
    if not value:
        sys.exit(f"the {name} secret is not set")
    return value


def minecraft_key(minecraft):
    return tuple(int(part) for part in minecraft.split("."))


def jars_of(names, version):
    """The release's node jars, oldest Minecraft first (so the newest version is listed first on the sites), each as
    {"name", "loader", "minecraft"}; anything else among the assets is left out"""
    pattern = re.compile(rf"^{MOD_ID}-({'|'.join(LOADER_NAMES)})-(.+)-{re.escape(version)}\.jar$")
    jars = []
    for name in names:
        match = pattern.match(name)
        if match:
            jars.append({"name": name, "loader": match.group(1), "minecraft": match.group(2)})
    return sorted(jars, key=lambda j: (minecraft_key(j["minecraft"]), j["loader"]))


def release_of(tag, workdir):
    release = json.loads(subprocess.run(
        ["gh", "release", "view", tag, "--json", "name,body,isDraft,isPrerelease,assets,tagName"],
        check=True, capture_output=True, text=True).stdout)
    if release["isDraft"]:
        sys.exit(f"{tag} is a draft: publish it first")
    version = tag.removeprefix("v")
    names = [a["name"] for a in release["assets"]]
    jars = jars_of(names, version)
    if not jars:
        sys.exit(f"{tag} has no {MOD_ID}-<loader>-<minecraft>-{version}.jar among its assets: {names or 'none'}")
    if release["isPrerelease"] != version.endswith("-beta"):
        sys.exit(f"{tag}: a pre-release on GitHub must be a -beta version and the other way round")
    for jar in jars:
        subprocess.run(["gh", "release", "download", tag, "--pattern", jar["name"], "--dir", str(workdir)], check=True)
        jar["path"] = workdir / jar["name"]
    return {"version": version, "name": release["name"] or version, "notes": release["body"].replace("\r\n", "\n").strip(),
            "channel": "beta" if release["isPrerelease"] else "release", "jars": jars}


def pages_of(tag, fallback):
    """scripts/mod-pages.json as of the tag, or the checked-out one if the tag predates it"""
    shown = subprocess.run(["git", "show", f"{tag}:scripts/mod-pages.json"], cwd=ROOT, capture_output=True, text=True)
    if shown.returncode == 0:
        return json.loads(shown.stdout)
    print(f"{tag} has no scripts/mod-pages.json: using {fallback}")
    return json.loads(pathlib.Path(fallback).read_text())


def game_versions(pages, jar):
    """The Minecraft versions a jar is for: its node's, and any the pages add for that node"""
    extra = pages.get("extra_game_versions", {}).get(f"{jar['minecraft']}-{jar['loader']}", [])
    return [jar["minecraft"], *extra]


def without_names(entries):
    return [{k: v for k, v in e.items() if k != "name"} for e in entries]


def modrinth(release, pages, dry_run):
    auth = {"Authorization": token("MODRINTH_TOKEN")}
    project = pages["modrinth"]["project"]
    present = {v["version_number"] for v in http("GET", MODRINTH + f"project/{project}/version", auth)}  # checks the token
    for jar in release["jars"]:
        number = f"{release['version']}+{jar['minecraft']}-{jar['loader']}"
        if number in present and not dry_run:
            print(f"Modrinth: {number} is already there, skipped")
            continue
        data = {
            "project_id": project,
            "name": f"{release['name']} for {LOADER_NAMES[jar['loader']]} {jar['minecraft']}",
            "version_number": number,
            "changelog": release["notes"],
            "version_type": release["channel"],
            "game_versions": game_versions(pages, jar),
            "loaders": [jar["loader"]],
            "dependencies": without_names(pages["modrinth"]["dependencies"].get(jar["loader"], [])),
            "featured": False,
            "status": "listed",
            "file_parts": ["file"],
            "primary_file": "file",
        }
        if dry_run:
            print(f"Modrinth: {jar['name']}" + (" (already there: a real run skips it)" if number in present else "")
                  + f", would POST version:\n{json.dumps({**data, 'changelog': '...'}, indent=2)}")
            continue
        content_type, body = multipart({"data": data}, "file", jar["path"])
        created = http("POST", MODRINTH + "version", {**auth, "Content-Type": content_type}, body)
        print(f"Modrinth: uploaded {number} as {release['channel']}: "
              f"https://modrinth.com/mod/{project}/version/{created['id']}")


def curseforge_game_version_ids(auth):
    """{name: [ids]} of the game versions a file can be tagged with"""
    types = {t["id"]: t["slug"] for t in http("GET", CURSEFORGE + "game/version-types", auth)}
    ids = {}
    for v in http("GET", CURSEFORGE + "game/versions", auth):
        if types.get(v["gameVersionTypeID"], "").startswith(CURSEFORGE_TYPES):
            ids.setdefault(v["name"], []).append(v["id"])
    return ids


def curseforge_files(project):
    """the names of the files the project lists (cfwidget's public listing, refreshed within hours)"""
    try:
        listing = http("GET", f"https://api.cfwidget.com/{project}")
    except SystemExit:
        return set()
    return {f["name"] for f in listing.get("files", [])}


def curseforge(release, pages, dry_run):
    auth = {"X-Api-Token": token("CURSEFORGE_TOKEN")}
    page = pages["curseforge"]
    known = curseforge_game_version_ids(auth)   # also checks the token
    present = curseforge_files(page["project"])
    for jar in release["jars"]:
        if jar["name"] in present and not dry_run:
            print(f"CurseForge: {jar['name']} is already there, skipped")
            continue
        names = [*game_versions(pages, jar), LOADER_NAMES[jar["loader"]], *page["environments"]]
        ids = []
        for name in names:
            if len(known.get(name, [])) != 1:
                sys.exit(f"CurseForge: game version {name!r} matches {len(known.get(name, []))} entries, not one")
            ids.append(known[name][0])
        metadata = {
            "changelog": release["notes"],
            "changelogType": "markdown",
            "displayName": f"{release['name']} for {LOADER_NAMES[jar['loader']]} {jar['minecraft']}",
            "gameVersions": ids,
            "releaseType": release["channel"],
            "relations": {"projects": without_names(page["relations"].get(jar["loader"], []))},
        }
        if dry_run:
            print(f"CurseForge: {jar['name']} ({', '.join(names)})"
                  + (" (already there: a real run skips it)" if jar["name"] in present else "")
                  + f", would upload:\n{json.dumps({**metadata, 'changelog': '...'}, indent=2)}")
            continue
        content_type, body = multipart({"metadata": metadata}, "file", jar["path"])
        created = http("POST", CURSEFORGE + f"projects/{page['project']}/upload-file",
                       {**auth, "Content-Type": content_type}, body)
        print(f"CurseForge: uploaded {jar['name']} as {release['channel']}, file id {created['id']}")


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("tag")
    parser.add_argument("--site", choices=("modrinth", "curseforge"))
    parser.add_argument("--dry-run", action="store_true")
    parser.add_argument("--pages", default=str(ROOT / "scripts" / "mod-pages.json"))
    args = parser.parse_args()
    with tempfile.TemporaryDirectory() as workdir:
        pages = pages_of(args.tag, args.pages)
        for site in ("modrinth", "curseforge"):
            if args.site in (None, site) and not pages[site]["project"]:
                sys.exit(f"scripts/mod-pages.json has no {site} project: fill it in, or upload with --site to the other")
        release = release_of(args.tag, pathlib.Path(workdir))
        print(f"{args.tag}: {len(release['jars'])} jars as {release['channel']}, "
              f"{len(release['notes'])} characters of notes")
        for jar in release["jars"]:
            print(f"  {jar['name']}: {LOADER_NAMES[jar['loader']]} {', '.join(game_versions(pages, jar))}")
        print(release["notes"])
        print()
        if args.site in (None, "modrinth"):
            modrinth(release, pages, args.dry_run)
        if args.site in (None, "curseforge"):
            curseforge(release, pages, args.dry_run)


if __name__ == "__main__":
    main()
