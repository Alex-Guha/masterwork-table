<div align="center">

# Masterwork Table

![Minecraft 1.21.1](https://img.shields.io/badge/Minecraft-1.21.1-62B47A?style=flat-square)
![NeoForge](https://img.shields.io/badge/Loader-NeoForge-D7742F?style=flat-square)
![License](https://img.shields.io/badge/License-PolyForm%20Shield%201.0.0-blue?style=flat-square)

</div>

An advanced crafting table for recipes that are meant to be earned: it draws ingredients from nearby storage, takes recipes calling for thousands of items, and lets pack makers gate recipes behind in-game progress.

## Highlights

- 

### Good to know

- 

### Compatibility

Works with:
- 

Not compatible:
- 

## How it works

<!-- A few paragraphs for players and newcomers: what the mod changes and how, in game terms. -->

## Building from source

You need JDK 21 (Minecraft 1.21.1 and the mod) and JDK 25 (Gradle itself runs on it, for Stonecutter: `gradle/gradle-daemon-jvm.properties`; Gradle finds an installed one, or downloads it), and Python 3.

```bash
export JAVA_HOME=/path/to/jdk-21
./gradlew downloadModJars --no-daemon --console=plain   # downloads the mods we compile against
scripts/extract-nested-deps.sh      # unpacks the libraries nested inside their jars into deps/
./gradlew build --no-daemon --console=plain
scripts/check.sh                    # the static checks
```

The build makes a jar for every node (one Minecraft version for one loader; `settings.gradle.kts`), `build/libs/masterwork-<loader>-<minecraft>-<version>.jar`, such as `masterwork-neoforge-1.21.1-0.1.0.jar`. The version is the release version at a release tag, `<release>.<commits since>-main` after it (`CONTRIBUTING.md`, "Versions"). The build also runs the unit tests (`-x test` skips them). If the build reports a class from another mod as missing, run `scripts/extract-nested-deps.sh` again.

## Contributing and reporting bugs

Report bugs through [GitHub issues](../../issues/new/choose). Pull requests are welcome: see [CONTRIBUTING.md](CONTRIBUTING.md). Changes in each release are in [changelog/](changelog/).

## Credits and licence

This mod's code is under the [PolyForm Shield License 1.0.0](LICENSE). You may include it in modpacks, patch it and build add-ons for it, but not republish it or a fork of it as a competing mod. If this mod stops being maintained, that restriction no longer applies. Its art (textures, models, sounds) is All Rights Reserved: it ships with the mod, in modpacks too, but may not be used elsewhere or edited without permission. [LICENSING.md](LICENSING.md) says which part is under which licence, and [NOTICE](NOTICE) credits every project it builds on.
