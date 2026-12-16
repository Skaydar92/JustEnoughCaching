# JustEnoughCaching

[ThinkPad 0.25 restart and reconnect timings](benchmarks/thinkpad-0.25.0-alpha.1.md)

[0.25.0-alpha.1 GTCEu preview caching and join timings](releases/0.25.0-alpha.1/NOTES.md)

[0.24.0-alpha.1 deferred WCWT previews](releases/0.24.0-alpha.1/NOTES.md)

[0.23.0-alpha.1 optional WCWT preview optimization](releases/0.23.0-alpha.1/NOTES.md)

[ThinkPad 0.22 join phases and GTCEu timings](benchmarks/thinkpad-0.22.0-alpha.1.md)

[0.22.0-alpha.1 join and GTCEu profiling](releases/0.22.0-alpha.1/NOTES.md)

[ThinkPad 0.21 join timings and GTCEu breakdown](benchmarks/thinkpad-0.21.0-alpha.1.md)

[0.21.0-alpha.1 changes and allocation results](releases/0.21.0-alpha.1/NOTES.md)

[0.20.0-alpha.1 changes and test instructions](releases/0.20.0-alpha.1/NOTES.md)

[0.19.0-alpha.1 changes and test instructions](releases/0.19.0-alpha.1/NOTES.md)

[Compare ATM9 Expert timings for 0.18 and 0.19](benchmarks/thinkpad-0.19.0-alpha.1.md)

[Compare ATM9 Expert timings for 0.17 and 0.18](benchmarks/thinkpad-0.18.0-alpha.1.md)

[0.18.0-alpha.1 changes and test instructions](releases/0.18.0-alpha.1/NOTES.md)

[Compare ATM9 Expert timings for 0.16 and 0.17](benchmarks/thinkpad-0.17.0-alpha.1.md)

[Read the ATM9 Expert ThinkPad benchmark report for 0.16.0-alpha.1](benchmarks/thinkpad-0.16.0-alpha.1.md)

One Forge mod for Minecraft 1.20.1. RecipeWire caches the server recipe packet and handles client replay. JEICache reuses eligible JEI data across joins and restarts. JEIOptimizer targets recipe registration in Create, Just Enough Resources, ElementalCraft and Iron’s Spells.

## Install

Stop Minecraft and the server. Remove older RecipeWire jars and install the same JustEnoughCaching jar in each mods folder. The Forge ID remains `recipewire`. Clients require JEI 15.75.0.244 for this alpha. Dedicated servers do not require JEI. Leave the individual Gradle module jars out of the mods folder.

Allow the first join to populate the cache. Compare a repeat join and a join after restarting the client on the same machine and server. Changes to recipes, tags or configuration can force a rebuild. Check the item list and recipes before relying on this experimental build. To roll back, stop the game and server and swap back to the previous jar.

## Configuration

Each component reads its own properties file in config on startup. Servers use recipewire.properties. Clients also use jeicache.properties and jeioptimizer.properties. Restart after editing. Existing recipewire JVM switches still take precedence over file defaults.

## Build

Use a JDK with Java 17 support. Install a Forge 47.3.0 server and copy its libraries directory to local/libraries. Put jei-1.20.1-forge-15.75.0.244.jar, irons_spellbooks-1.20.1-3.16.4.jar and appliedenergistics2-forge-15.4.12.jar in local/. These dependencies are not redistributed.

Run `./gradlew clean build`. The distributable jar is under build/libs at the root. The build runs packet, cache, restart and optimizer checks. For additional validation run the following from the root with paths to the corresponding jars.

```sh
bash validation/lifecycle.sh "$LIBRARIES" "$JEI"
bash validation/transform.sh "$LIBRARIES" "$JEI" "$MEZZCONFIG" "$LAUNCHWRAPPER" "$CREATE" "$ELEMENTALCRAFT" "$JER" "$IRON" "$GTCEU"
```

## LAN benchmarks for ATM9 Expert

Benchmarking is off by default. Replace the old jar on both ends. Use a separate test instance and one machine per comparison. Keep Java, RAM, graphics settings, power mode, server load and location in the world consistent. Keep each experiment in its own folder.

For a full baseline, launch both server and client with `-Djec.benchmark=baseline`. This skips network caching, JEI cache startup and optimization mixins. Leave the client timers active. For optimized measurements remove the server flag and restart the server. Use `-Djec.benchmark=enabled` on the client. Include `-Djec.machine=ThinkPad` or `-Djec.machine=GamingPC` on the client in both modes. Network defaults to LAN. Override with `-Djec.network=VPN` for separate remote tests. A client-only baseline leaves any server optimizations active and must be analyzed separately.

Use the multiplayer menu to join. After the world appears, open the player inventory once, then disconnect and rejoin. Wait for the second benchmark log entry before quitting. Repeat with five fresh Minecraft launches per mode. To measure a cold cache, rename the client recipewire-cache directory while Minecraft is closed. Let the cache save before restarting for a disk hit. Check the recorded cache state. Keep failed attempts and singleplayer sessions out of the comparison. Cross-check join times manually on an instance without JEC before publishing results.

Each completed join writes one CSV and JSON pair in jec-benchmarks in the game directory. The inventory measurement updates the same pair. Run `python3 benchmark.py /path/to/jec-benchmarks > summary.csv` for per-version, machine, network, JVM, heap, first/repeat and cache-state counts, medians, ranges and percentage changes. Compare the same modpack and benchmark version only.

Join time spans ConnectScreen opening through the first end-of-render tick after login with a player and no active screen. This approximates playability. The login split includes handshake and server work. Inventory time starts at screen opening and ends at the first post-render event, excluding input and screen construction. Packet time covers the main-thread recipe handler. JEI startup, Lucene refresh and per-plugin recipe registration can overlap. Do not sum those durations. Missing measurements are blank or null. Heap and garbage collection are JVM-wide. Cache bytes reflect files present at export and may precede an asynchronous save. No server address or player identity is exported.

Run `bash validation/benchmark.sh "$LIBRARIES" "$JEI"` for simulated exports. The transform test checks enabled, baseline and default modes.
