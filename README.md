# JustEnoughCaching
Caches JEI Recipes on the server-side to take load off of the client

The mod currently builds as RecipeWire. The server caches recipe synchronization packets, and the client caches JEI data and search indexes.

# Recipe Wire Cache 0.14.0 alpha · Forge 1.20.1

Replace the 0.13.0 client jar in a copy of the pack. Keep RecipeWire 0.6.1 on the server. Targets JEI 15.75.0.244, Create 6.0.8, Iron’s Spells 1.20.1-3.16.4 and JER 1.4.0.247. No server update is required. Restore 0.13.0 to roll back. The previous v6 file stays separate.

## First launch

Join once, wait for JEI disk saved and check for Create spout audit PASS. Create now handles all draining itself. Spout results still undergo the original-generator comparison on the initial build and a digest check on cache hits. Only one result set is published. A different result triggers a new reference run and the original output is used. Use -Drecipewire.verifyFluids=true to force comparison or -Drecipewire.noFluidPlan=true to disable both spout verification and shortcuts.

Restart the client completely, keep the same server running, then join and reconnect twice. Check JEI searches, arcane anvil scroll levels, vanilla enchanted books and spout recipes. Compare ModernFix menu-to-game time, JEI ready, JEI search PATCH and Arcane anvil reused. No network timing adjustment is applied.

## Client changes

A v7 snapshot in recipewire-cache/jei-v7.bin now stores SHA-256 fingerprints of complete search-key groups with their slot numbers. A fresh value table is populated only after validating a private copy of the Lucene index. Small changes reuse unchanged groups and delete or write affected groups, including slots moved when the table shrinks. Large changes or failed validation use the normal JEI rebuild. Patches are in memory. The original disk snapshot stays unchanged. Use -Drecipewire.noSearchPatch=true for exact matches only, or -Drecipewire.noSearch=true to disable search reuse.

Iron’s Spells immutable scroll containers are reused by spell identity and level during one JEI startup. Each item still receives the mod’s own setter. Use -Drecipewire.noArcane=true to disable. Up to 32 MiB of extra vanilla anvil data can be decompressed during background snapshot preparation within the existing recipe budget. Item reconstruction stays on the client thread. Use -Drecipewire.noAnvilPrep=true to disable.

If any result looks stale, exit the client and remove only the local jei-v7.bin file. Use -Drecipewire.noDiskJei=true to disable JEI persistence. Use a trusted local instance. Recipe and tag changes still invalidate the cache.

## Build and tests

Run bash build.sh LIBRARIES JEI_JAR IRON_JAR and bash test/lifecycle.sh LIBRARIES JEI_JAR. For bytecode checks use bash validation/transform.sh LIBRARIES JEI_JAR MEZZCONFIG_JAR LAUNCHWRAPPER_JAR CREATE_JAR ELEMENTALCRAFT_JAR JER_JAR IRON_JAR. The standalone LaunchWrapper harness logs a Mixin bootstrap error and a Java compatibility warning. The checks still applied all 11 targets and ran ASM analysis. They do not measure performance or verify a live Forge launch.

## Historical implementation notes through 0.9.3

## 0.9.3 configuration comparison

For the three files reported by 0.9.2, compare settings instead of raw formatting. The two root files packetfixer.properties and oculus.properties are read as Java properties. This assumes ordinary Java properties semantics, including last value wins for repeated keys. Powah's powah.json5 is read as a UTF-8 object with Gson's lenient reader. Object member order, whitespace and comments do not matter. Array order and string contents still matter. The reader does not support every JSON5 extension. Duplicate JSON keys, parsing failures and files over 4 MiB fall back to byte comparisons. No config files are modified. Actual changes to settings can still result in a miss.

Upgrade on the client only. One cold join after updating is expected. Check for JEI disk saved, then close Minecraft and relaunch. Check the first join in the new process for JEI snapshot DISK HIT or JEI disk change. Reconnecting within the same process tests only the RAM cache. This change assumes key order is irrelevant in these specific files. Restore 0.9.2 if any recipe lookups differ.

## 0.9.2 disk diagnostics

This version reports the reason for a disk mismatch. It preserves the same validation criteria. Version 0.9.1 saved a single combined digest so older misses cannot be attributed retrospectively. The new snapshot contains a manifest with separate hashes. It lives alongside the previous jei-v1.bin and leaves it intact.

Before the first run, remove -Drecipewire.noSearch=true and -Drecipewire.noTips=true from the launcher if they were added for troubleshooting. The first run creates a v2 snapshot. Wait for JEI disk saved before closing the game. Keep settings, player, server, instance and mods unchanged for the following restart. Search latest.log for JEI snapshot DISK HIT or JEI disk change. The change report shows up to 30 differences. It distinguishes player, endpoint, mods, recipe packet, registry/tags, selected game options, scripts, resource directories and cache flags. For added or changed configs it logs relative paths, which may contain identifying information. Review logs before sharing. Removed config names are hashed.

## Background loading introduced in 0.9.1

When the login profile arrives, a background worker decompresses and decodes the stored JEI snapshot while other login work continues. It creates detached records only. The client attaches those records to the current session only after input validation. The new key includes the login profile UUID. If no profile ID is available the warm path is skipped. The account list at `config/authagain/accounts.json` and graphics settings at `config/sodiumextras-client.toml` no longer invalidate the snapshot. Other config checks are unchanged.

The first join after updating rebuilds once because the build and key changed. On later launches, compare `JEI disk prepared` with `JEI disk validated on login`. Preparation alone is not a cache hit. The validation timer excludes the registry and config scan. Once inputs are ready the client waits up to 1.5 seconds for background decoding, then falls back to fresh generation. There is also a separate five-second timeout for the startup mod hash. A mismatched cache may use temporary memory before it is discarded. This release does not change item visibility or world data.

## First launch and restart test

Join the usual server once and look for `JEI disk saved` in logs/latest.log before closing Minecraft. The first launch builds the snapshot and can take longer. Exit Minecraft completely, relaunch the same instance and join the same server. Look for `JEI snapshot DISK HIT` on this first join. Check JEI ready, GTCEu seen, tooltip hits and ModernFix's time from main menu to in-game. Check inventory, JEI searches, R and U for known recipes, anvil and grindstone results, and GTCEu fluids. A same-process reconnect should show `JEI snapshot MATCH`. A disk hit confirms the file was accepted. Actual ingredient reuse depends on current recipes.

Compare repeated fresh-launch first joins with the previous 67.24 seconds on the same laptop and power setting. Record launcher-to-main-menu time too because startup now reads additional files. No live modpack speedup has been measured.

## Persistent data

One local compressed snapshot in `recipewire-cache/jei-v2.bin` contains anvil and grindstone records, tooltip search terms and eligible ingredient supplier data. It contains no runtime objects or weak recipe references. GTCEu entries must match the current manager on a new launch. Lucene indexes stay in RAM. JEI still initializes during login.

The client reads mod JAR contents under mods and preloads the disk file in a background task. The first eligible login checks the format, checksum, server endpoint, verified packet hash, registry IDs, tags, selected configs, common scripts and resource pack directories, selected packs and language. This can take extra time on slow storage. The snapshot is attempted once per process. Changes including unrelated resource packs can cause a conservative miss. Missing, mismatched or damaged files trigger normal rebuilding. A cold eligible login queues a temporary file and atomic replacement after JEI startup. A failed write leaves the prior file intact. Closing early can prevent saving.

Only use on trusted instances. The checksum detects accidental damage. Local cache files can contain mod data, item NBT and tooltip strings. The key cannot detect every dynamic input, custom mod path, server-side progression or account change. If multiple accounts share an instance or recipe visibility varies per player, disable disk reuse. For stale results close the game and remove jei-v2.bin. Use -Drecipewire.noDiskJei=true to disable JEI persistence while keeping the network cache. Use -Drecipewire.memoryOnly=true to bypass both disk caches. Restore 0.9.2 to roll back.

Estimated budgets are 160 MiB for recipes and tooltips, 128 MiB for suppliers and 64 MiB for search. The compressed JEI file is capped at 192 MiB. Preload, hashing and save copies add temporary memory. Use -Drecipewire.smallCache=true for a 96 MiB supplier budget. Use -Drecipewire.noTips=true to bypass tooltip reuse or -Drecipewire.noWarm=true to disable the JEI warm caches including Create indexing.

## Mod-specific changes

Targets ElementalCraft 6.0.1, Create 6.0.8 and GTCEu 7.5.3 with the versions listed above. Leave those JARs installed unchanged. These hooks are specific to those builds. No changes are required on the dedicated server.

ElementalCraft cooking and grinding scans on the render thread use an index of the first ingredient. It resets at injector initialization. Create uses a temporary index for two exclusion loops during JEI startup. Standard ingredients use item identity, while custom ingredients stay in the candidate list. Both mods still run their original matching checks on candidates. ElementalCraft's Mekanism and IE integration filters share one probe stack per item query. These filters must treat the stack as read only. The indexes assume recipe lists and ingredients are stable during generation. Mods changing them in place may produce inconsistent results.

GTCEu can hold a recipe object across reconnects even when the Minecraft recipe manager now has a different instance. This build checks a weak reference to the original object before allowing that additional reuse. Objects that have been replaced or collected cannot qualify through that check. The main snapshot checks still apply. The actual number retained is unknown.

Look for ElementalCraft indexed, Pure ore generation ended, Create indexed, GTCEu seen and JEI snapshot MATCH in latest.log. Compare pure ore conversions, Create exclusions and GTCEu inputs and outputs against the original client. To isolate changes, restart with -Drecipewire.noOre=true for ElementalCraft, -Drecipewire.noCreate=true for the Create exclusion index or -Drecipewire.noGT=true for GTCEu supplier reuse. Restore 0.9.2 to undo this patch. The test target is 45 seconds. Reconnects averaged 57.89 seconds with 0.7.0.

## Ingredient reuse

This client build targets Forge 1.20.1 with JEI 15.75.0.244. It adds a separate estimated 128 MiB budget for ingredient data alongside the existing 160 MiB recipe and tooltip budget and 64 MiB search budget. Actual heap use can be higher. The first login can cost more CPU and memory.

It handles GTCEu categories, Minecraft crafting and Create automatic shaped crafting when the current recipe manager contains the same recipe object under its ID. It keys stored rows by category, recipe ID, implementation classes and roles within the validated session snapshot. It skips recipes with focus links or unsupported ingredient types. JEI still runs plugin callbacks and builds current lookup tables. The GTCEu exception above requires an object previously cached through the manager. Scripts that alter recipe data without changing packet bytes, tags or config can leave incorrect lookup results. Use the client JVM flag -Drecipewire.noSuppliers=true to bypass this optimization or restore the 0.6.1 client JAR.

## Reading the network logs


During login the client waits for the profile packet. With compression enabled, look for decompress before recipewire_capture before decoder in "Recipe capture installed". For split transfers, the first and last fragments appear by default. Set -Drecipewire.traceParts=true on the client for every fragment. A verification failure reports expected and received hash prefixes. A changed hash causes a miss. Version 0.3.0 starts with a new cache file.

ModernFix Forge 5.28.9 can send tags before recipes and use its own ingredient encoding. The server checks its thread-local mode during the actual send and can build a separate snapshot on the first enhanced transfer. The two formats have separate SHA-256 digests and can differ in size. The server never changes ModernFix's flag. The client stores one packet, so switching formats can cause a miss. The extra snapshot uses server memory. Check "Recipe encoding" and "ModernFix variant ready" to see which path was used. ModernFix was inspected but the full modpack has not been run.

JEI registration builds ingredient suppliers and connects the current recipes to the current session's ingredient manager, role maps and focus links. Reusing these objects across connections could expose stale recipes. Registration still runs. Look for "JEI registration" lines for batches taking at least 100 ms. These timings cover addRecipes calls, not recipe creation by each plugin. Search index hits do not eliminate plugin registration.

## Scope

The server snapshots the ordered recipe update before compression at startup and global datapack sync. SHA-256 confirms identical bytes. Changed object identities or order cause a fall back to Forge. The first large transfer uses Forge split framing when the Forge splitter is present. The client observes these fragments, verifies their combined digest and retains the most recent packet in RAM and recipewire-cache/last-v3.bin. A matching login can use a short reference. Normal recipe decoding, plugin registration, tags and recipe links still run. The server skips caching above 128 MiB. Multiple copies can be live during processing, so allow additional heap on both ends. Disk reads and hashing can delay the login thread.

The client Mixin targets JEI's first Lucene refresh per storage instance. It copies in-memory index files only for the same set of (search key, numeric ID) pairs, including duplicate counts, in any order. It retains no old ingredient value tables. It skips groups below 1,000 entries and limits the pool to 24 snapshots with an estimated 64 MiB budget. Actual heap use varies. A different search backend or changed inputs may yield no hits. Search snapshots expire at client exit. No JEI runtime or plugin registration is skipped.

Avoid this alpha for mods that modify recipes in place outside normal reloads or serialize player-specific data. These changes can escape identity checks. Network pipeline mods may interfere. A server can query whether the client holds a particular recipe hash. Test trusted servers only.

Use JVM arguments -Drecipewire.noSearch=true on the client to bypass search reuse, -Drecipewire.memoryOnly=true to avoid disk caching, or -Drecipewire.serverOnly=true on the server to disable queries. Remove the JAR on both sides to uninstall. The client cache directory can be deleted while closed.

## Reproduction

Use Bash, Python 3 and a JDK with the Java compiler module. Run from a clean source extraction.

    bash build.sh /path/to/forge-server/libraries /path/to/jei-1.20.1-forge-15.75.0.244.jar

The build uses production SRG names from installed Forge 47.3.0 and Java 17 bytecode. The 47.4.10 splitter source was checked for matching framing. See tests.txt for synthetic embedded Netty and direct JEI storage tests. The search test calls the cache helpers directly and emulates the Mixin with reflection. It checks a changed input and fresh value objects. Timings cover different operations and do not estimate join savings. Neither a live client Mixin injection nor multiplayer login was tested.

Run bash validation/transform.sh with six paths in order, Forge libraries, JEI JAR, MezzConfig JAR, LaunchWrapper 1.12 JAR, Create JAR and ElementalCraft JAR. The isolated legacy harness emits bootstrap diagnostics. APPLIED lines show transformation and bytecode checks only. The row test uses real JEI classes with empty stack lists. It does not validate modded item serialization.

Run bash test/lifecycle.sh with the same two arguments as build.sh after building. Separate JVMs exercise disk writes, restore, a changed synthetic mod file, memory-only mode and invalid data. Restart.java also tests synthetic supplier IDs, tooltip text, NBT and packed bytes. These checks do not exercise live inventory or modded recipe correctness.
