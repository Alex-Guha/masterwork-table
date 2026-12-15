<div align="center">

![Masterwork Table](https://raw.githubusercontent.com/Alex-Guha/masterwork-table/main/page/banner.webp)

[![CurseForge Downloads](https://img.shields.io/curseforge/dt/1876903?style=flat-square&logo=curseforge&label=CurseForge&color=%23EB622B)](https://www.curseforge.com/minecraft/mc-mods/masterwork-table)
![License](https://img.shields.io/badge/License-PolyForm%20Shield%201.0.0-blue?style=flat-square)
[![Build](https://img.shields.io/github/actions/workflow/status/Alex-Guha/masterwork-table/build.yml?branch=main&style=flat-square&logo=github&label=Build)](https://github.com/Alex-Guha/masterwork-table/actions/workflows/build.yml)
[![Discord](https://img.shields.io/discord/1558244213487829002?style=flat-square&logo=discord)](https://discord.gg/R6jjbqnThA)

<!-- After the CurseForge badge, once the Modrinth page is approved (an HTML comment between badges splits their row):
[![Modrinth Downloads](https://img.shields.io/modrinth/dt/rPLNJJZu?style=flat-square&logo=modrinth&label=Modrinth&color=%2300AF5C)](https://modrinth.com/mod/masterwork-table)
-->

</div>

A high-quality, modpack-first crafting table for recipes that are meant to be earned: it draws ingredients from nearby storage, allows recipes calling for thousands of items, and lets pack makers gate recipes behind in-game progress.

### Compatibility

Works with...everything? See [the wiki](https://github.com/Alex-Guha/masterwork-table/wiki) for a comprehensive list of what has added support or has been checked.

## For pack makers

### Recipes

Masterwork recipes are datapack recipes of type `masterwork:crafting`, in `data/<namespace>/recipe/`:

```json
{
  "type": "masterwork:crafting",
  "ingredients": [
    {}, {"ingredient": {"item": "minecraft:nether_star"}}, {},
    {"ingredient": {"tag": "c:ingots/iron"}, "count": 10000}
  ],
  "result": {"id": "minecraft:beacon"},
  "requirements": [{"type": "advancement", "advancement": "minecraft:end/kill_dragon"}],
  "requirements_description": "Free the End first",
  "exclusive": true,
  "xp_cost": 5
}
```

- `ingredients`: the grid's cells in reading order, at most 9. Each is an ingredient (in either of vanilla's forms, whichever Minecraft version the recipe was written for: `{"item": "minecraft:glass"}` or `"minecraft:glass"`, `{"tag": "c:ingots/iron"}` or `"#c:ingots/iron"`, or a list of them; the table reads both on every version) with a `count` (1 if left out, up to 2,147,483,647), or `{}` for an empty cell. The cells only lay the recipe out in the table's book and in recipe viewers (JEI, EMI, REI, RRV): players may place the ingredients in any cell. List an item once per cell it should fill, as vanilla's recipes do.
- `result`: an item stack, components included. A result over the item's stack size, or with components the item can't have, keeps the recipe from loading.
- `requirements` (optional): all must be met to craft. Recipes that a player doesn't meet yet still show, locked, with the requirements listed.
  - `{"type": "advancement", "advancement": "minecraft:story/enter_the_end"}`
  - `{"type": "stat", "stat_type": "minecraft:custom", "stat": "minecraft:play_time", "min": 72000}`
  - `{"type": "dimension", "dimension": "minecraft:the_nether"}`
  - `{"type": "xp_level", "min": 30}`
  - `{"type": "predicate", "predicate": {...}, "description": "Stand in the rain"}`: a predicate on the player, as an advancement trigger's `player` is written: an entity predicate or a list of loot conditions, or from Minecraft 26.1 one loot condition or a predicate file's id. Either form loads on every version; what is inside the predicate follows the format of the version it loads on.
- `requirements_description` (optional): a text component shown instead of the requirements' own lines.
- `exclusive` (optional, default `true`): every other recipe that makes the result (crafting, smelting, other mods' machines) is removed when recipes load, so the table is the only way to make it. Set `false` to add the table as one more way. When the result has components, only recipes for exactly that item are removed. `/masterwork exclusive` lists what was removed. Best effort: secondary outputs, recipes a mod makes on the fly or adds after every datapack and script has loaded (Create Dragons Plus's sandpaper recipes), and crafting outside the recipe system are out of its reach.
- `copy_components_from` (optional): a cell, counted as in `ingredients` (from 0, empty cells included), whose item's components carry over to the result: contents, energy, enchantments, damage, name, as vanilla's smithing upgrades do. The result's own components are applied on top. That cell must hold an ingredient of count 1, and it takes the item as it is (the table otherwise never draws enchanted, damaged, renamed or filled items). The item is drawn from the player's inventory first. For example, a diamond sword in cell 1 and a netherite ingot in cell 4, `"copy_components_from": 1`, make a netherite sword that keeps the sword's enchantments.
- `xp_cost` (optional, default 0): experience levels spent when the craft starts, as at the anvil (nothing in creative), and given back if the craft is cancelled.

Load conditions work as for any recipe (`neoforge:conditions` on NeoForge, `fabric:load_conditions` on Fabric, `conditions` on Forge; a recipe may carry several). `{"type": "masterwork:config", "conversion": "beacon"}` (on Fabric `{"condition": "masterwork:config", "conversion": "beacon"}`) follows one of the config's conversion switches.

A recipe that fails to load is named in the log with what to change. Before Minecraft 26.1 it is left out and everything else loads; from 26.1, as for vanilla's own recipes, one recipe that fails to load stops the world or server from loading (but for a result over its stack size, which is left out).

### Config

`config/masterwork-common.toml`, also under the Config button in the Mods list (on Fabric, Mod Menu's):
- `exclusive_mode`: `PER_RECIPE` (the default, as each recipe's `exclusive` says), `ALWAYS` or `NEVER`.
- `max_radius`: how far around the table storage counts, 8 blocks by default, up to 16.
- `[conversions]`: `beacon`, `conduit` and `mace`, on by default. Each moves that vanilla recipe, unchanged, from the crafting table to the Masterwork Table (Minecraft 1.20.1 has no mace: that switch does nothing there).

The recipe settings take effect at the next world load or `/reload`.

### Storage

The table draws from the crafting player's inventory first, then from any block around it that holds items and that the player could open themselves (claims from Open Parties and Claims and FTB Chunks included). The block tag `masterwork:not_a_source` lists blocks never drawn from, such as furnaces, storage mods' controllers and machines; add to it in a datapack. A block that says per face what it lets out (a safe, a furnace-like machine) gives, on Fabric and Forge, only what a hopper below it could pull. Unless an ingredient tests components itself, the table leaves out damaged, enchanted and renamed items, and items holding something that would be lost with them: a filled shulker box, bundle or crossbow, a written book, a block's or entity's data, and any component of another mod, where mods keep contents (storage cells, backpacks, stored energy or fluids). A mod's component that holds nothing of the kind goes in the data component type tag `masterwork:not_contents`, and items carrying it are drawn again.

### Advancements

Two triggers:
- `masterwork:opened_table`, with an optional `player` predicate.
- `masterwork:crafted_at_table`, with optional `player`, `recipe` (a recipe id) and `item` (an item predicate for the result).

```json
{
  "display": {"icon": {"id": "masterwork:masterwork_table"}, "title": "Masterwork", "description": "Open a Masterwork Table"},
  "criteria": {"opened": {"trigger": "masterwork:opened_table"}}
}
```

```json
{
  "display": {"icon": {"id": "minecraft:beacon"}, "title": "Earned", "description": "Craft a beacon at the Masterwork Table"},
  "criteria": {"crafted": {"trigger": "masterwork:crafted_at_table", "conditions": {"item": {"items": "minecraft:beacon"}}}}
}
```

### On Minecraft 1.20.1

The same recipes, triggers and tags, in 1.20.1's formats: recipes in `data/<namespace>/recipes/` and tags in `tags/blocks/`, Forge's common tags under `forge:` (`#forge:ingots/iron`, not `#c:ingots/iron`), an advancement's icon `{"item": ...}`; a result is `{"item": "minecraft:beacon", "count": 1, "nbt": "{...}"}` (an `id` works too, components don't); predicates (`predicate` requirements, the triggers' `player` and `item`) are 1.20.1's. Items keep their data in NBT there, not components: `copy_components_from` carries the item's NBT over, an item with NBT of another mod counts as holding something (but for a few keys known to hold nothing, those of the mods `masterwork:not_contents` names elsewhere), and that tag has no effect. There is no mace, so no mace conversion, and no KubeJS integration (KubeJS 6).

### KubeJS and CraftTweaker

KubeJS (on NeoForge 1.21.1 only):

```js
ServerEvents.recipes(event => {
  event.recipes.masterwork.crafting('minecraft:beacon', [{}, 'minecraft:nether_star', {}, '10000x #c:ingots/iron'])
    .requirements([{type: 'advancement', advancement: 'minecraft:end/kill_dragon'}])
    .exclusive(true)
    .xpCost(5)
})
```

An empty cell is `{}`, `null` or `''`. KubeJS's filters (`event.remove`, `event.replaceInput`) work on the table's recipes, and exclusivity also removes recipes that scripts add. A `predicate` requirement goes through `.merge({...})` or `event.custom({...})`.

CraftTweaker, with the same JSON as a datapack recipe:

```zenscript
<recipetype:masterwork:crafting>.addJsonRecipe("beacon", {
  ingredients: [{ingredient: {item: "minecraft:nether_star"}}, {ingredient: {tag: "c:ingots/iron"}, count: 10000}],
  result: {id: "minecraft:beacon"}
});
```

## Building from source

You need JDK 17 (Minecraft 1.20.1), JDK 21 (Minecraft 1.21.1 to 1.21.11 and the mod there) and JDK 25 (Minecraft 26.1 and later, and Gradle itself, for Stonecutter: `gradle/gradle-daemon-jvm.properties`; Gradle finds an installed one, or downloads it), and Python 3.

```bash
export JAVA_HOME=/path/to/jdk-21
./gradlew downloadModJars --no-daemon --console=plain   # downloads the mods we compile against
scripts/extract-nested-deps.sh      # unpacks the libraries nested inside their jars into deps/nested/
./gradlew build --no-daemon --console=plain
scripts/check.sh                    # the static checks
```

The build makes a jar for every node (one Minecraft version for one loader; `settings.gradle.kts`), `build/libs/masterwork-<loader>-<minecraft>-<version>.jar`, such as `masterwork-neoforge-1.21.1-0.1.0.jar`. The version is the release version at a release tag, `<release>.<commits since>-main` after it (`CONTRIBUTING.md`, "Versions"). The build also runs the unit tests (`-x test` skips them). If the build reports a class from another mod as missing, run `scripts/extract-nested-deps.sh` again.

## Contributing and reporting bugs

Report bugs through [GitHub issues](../../issues/new/choose). Pull requests are welcome: see [CONTRIBUTING.md](CONTRIBUTING.md). Changes in each release are in [changelog/](changelog/).

## Credits and licence

This mod's code is under the [PolyForm Shield License 1.0.0](LICENSE). You may include it in modpacks, patch it and build add-ons for it, but not republish it or a fork of it as a competing mod. If this mod stops being maintained, that restriction no longer applies. Its art (textures, models, sounds) is All Rights Reserved: it ships with the mod, in modpacks too, but may not be used elsewhere or edited without permission. [LICENSING.md](LICENSING.md) says which part is under which licence, and [NOTICE](NOTICE) credits every project it builds on.
