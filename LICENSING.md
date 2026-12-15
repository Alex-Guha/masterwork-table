# Licensing

For anyone who redistributes this mod, includes it in a pack, or contributes to it: which works it is built from, which part is under which licence, and how each file says where it comes from. It is not legal advice.

## Chain of works

| # | Work | Licence | What this project took |
|---|---|---|---|
| 1 | [NeoForge MDK](https://github.com/NeoForged/MDK) (the NeoForged project) | MIT ([TEMPLATE_LICENSE.txt](TEMPLATE_LICENSE.txt)) | The build files, ported to Kotlin: `build.neoforge.gradle.kts` (and `build.forge.gradle.kts`, made from it), `gradle.properties`, `versions/*/gradle.properties`, `neoforge.mods.toml` (and Forge's `mods.toml`, made from it) |
| 2 | [Stonecutter multi-loader template](https://codeberg.org/stonecutter/template-multiloader) | CC0 1.0 (no conditions) | The layout of `settings.gradle.kts`, `stonecutter.gradle.kts` and the per-loader build scripts |
| 3 | [Gradle](https://gradle.org) wrapper | Apache-2.0 | `gradlew`, `gradlew.bat`, `gradle/wrapper/` |

<!-- Add a row for every work code is copied or ported from, with its licence and what was taken. -->

## Which part is under which licence

- Everything written for this mod, in `src/`, `scripts/` and elsewhere, is under the [PolyForm Shield License 1.0.0](LICENSE), except its art. Its licensor is Alex Guha; the `Required Notice:` line is in [NOTICE](NOTICE).
- Its art is All Rights Reserved, copyright Alex Guha: the textures, models and sounds made for this mod, their sources (such as Blockbench `.bbmodel` files) and the images of its mod pages (`page/`), wherever they are in the repository; in the jar, the textures, models and sounds under `assets/masterwork/`. One permission comes with it, so that the mod can be shared at all: the art may be copied and distributed unmodified, as part of this mod's jar or of a build of it that the PolyForm Shield License lets you distribute (in a modpack, for instance). Anything else, such as using it in another mod, in a resource pack or in an edited form, needs the copyright holder's permission. Language files, blockstates, recipes, tags and other data are code, not art.
- The build files of the MDK keep its MIT licence, and the Gradle wrapper its Apache License 2.0, as far as they are not this project's changes.

Both `LICENSE` and `NOTICE` go into every jar's `META-INF`.

## How each file is marked

Every Java file starts with a comment naming its origin and licence. A file written for this mod:

```java
/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
```

`python3 scripts/stamp-headers.py` adds it to files without a header, and `--check` (part of `scripts/check.sh`) reports files without one. Code copied from another work keeps that work's header and notices, adds a line naming this project's changes, and gets a row in the table above.

Every model that has elements of its own carries the art's notice in its `credit` field, which the game ignores:

```json
"credit": "Masterwork Table, Copyright 2026 Alex Guha. All Rights Reserved."
```

`stamp-headers.py` stamps and checks it too, replacing the "Made with Blockbench" a Blockbench export writes there. Textures and sounds carry no notice of their own: this file and `NOTICE` cover them.

## Things that are not code

- No third-party library is bundled in the jar: other mods are dependencies the player installs.
- Textures, models and sounds are this project's own art, All Rights Reserved (above), unless a file next to them says otherwise.

## Contributions

Contributions are accepted under the terms in [CONTRIBUTING.md](CONTRIBUTING.md), "Licence of contributions".
