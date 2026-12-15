# JustEnoughCaching

One Forge mod for Minecraft 1.20.1. RecipeWire caches the server recipe packet and handles client replay. JEICache reuses eligible JEI data across joins and restarts. JEIOptimizer targets recipe registration in Create, Just Enough Resources, ElementalCraft and Iron’s Spells.

## Install

Stop Minecraft and the server. Remove older RecipeWire jars and install the same JustEnoughCaching jar in each mods folder. The Forge ID remains `recipewire`. Clients require JEI 15.75.0.244 for this alpha. Dedicated servers do not require JEI. Leave the individual Gradle module jars out of the mods folder.

Allow the first join to populate the cache. Compare a repeat join and a join after restarting the client on the same machine and server. Changes to recipes, tags or configuration can force a rebuild. Check the item list and recipes before relying on this experimental build. To roll back, stop the game and server and swap back to the previous jar.

## Configuration

Each component reads its own properties file in config on startup. Servers use recipewire.properties. Clients also use jeicache.properties and jeioptimizer.properties. Restart after editing. Existing recipewire JVM switches still take precedence over file defaults.

## Build

Use a JDK with Java 17 support. Install a Forge 47.3.0 server and copy its libraries directory to local/libraries. Put jei-1.20.1-forge-15.75.0.244.jar and irons_spellbooks-1.20.1-3.16.4.jar in local/. These dependencies are not redistributed.

Run `./gradlew clean build`. The distributable jar is under build/libs at the root. The build runs packet, cache, restart and optimizer checks. For additional validation run the following from the root with paths to the corresponding jars.

```sh
bash validation/lifecycle.sh "$LIBRARIES" "$JEI"
bash validation/transform.sh "$LIBRARIES" "$JEI" "$MEZZCONFIG" "$LAUNCHWRAPPER" "$CREATE" "$ELEMENTALCRAFT" "$JER" "$IRON"
```
