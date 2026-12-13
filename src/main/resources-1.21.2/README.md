Data in vanilla's formats as Minecraft 1.21.2 and later write them (ingredients as ids, item components reworked), for
the nodes from 1.21.2 on: their build reads this folder before `src/main/resources`, so a file here stands in for the
one of the same path there (stonecutter.gradle.kts, versionResources). Masterwork recipes need no copy here: they read
ingredients in either form on every version.
