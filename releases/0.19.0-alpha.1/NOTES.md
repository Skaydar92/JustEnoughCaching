# JustEnoughCaching 0.19.0-alpha.1

Experimental build for ATM9 Expert on Minecraft 1.20.1 Forge with JEI 15.75.0.244. The [0.18 comparison](../../benchmarks/thinkpad-0.18.0-alpha.1.md) is the reference. No 0.19 gameplay timings are available yet.

## What changed

Create 6.0.8 spout registration records successful fluid positions for large scans. The index is bounded and stored only after the output matches Create's original generator. Reuse requires a validated snapshot, matching item data, handler class and ordered fluid data. Create rebuilds the recipes and JEC checks their digest against the saved reference. A mismatch triggers the original generator. A previously unsuccessful combination whose behavior changes without changing any tracked inputs could still be missed. For an independent check, use the client JVM option `-Djeioptimizer.verifyFluids=true` to run a fresh comparison. Omit that option during timing runs.

Vanilla anvil recipes with one item in each of the three slots can bypass JEI layout construction during registration. JEC checks the first 32 eligible entries and every 1,024th entry against the original ingredient supplier, including linked slots. A mismatch disables the shortcut for that registration session. Custom categories and variable lists use JEI's builder.

Inventory benchmarks split the existing total into `inventory_before_render_ms` from screen opening to the render pre-event and `inventory_render_ms` from the pre-event to the post-event. Neither measures input latency or GPU completion. Missing events leave the split blank.

## Test and rollback

Use the same jar on both ends. Leave the server in normal mode. On the ThinkPad use `-Djec.benchmark=enabled -Djec.machine=ThinkPad`. The first join creates jei-v9.bin. Check for the spout audit and JEI disk save before quitting. After a full restart check for JEI snapshot DISK HIT, Spout index matched, and Anvil supplier checks. Inspect spout recipes and both anvil input uses and output recipes. Open inventory once per run and keep the JSON and matching log. Compare at least three independent disk hits with the 43.60-second reference.

For troubleshooting, add `noSpoutIndices=true` to config/jeioptimizer.properties or `noAnvilSuppliers=true` to config/jeicache.properties and restart. Changes to these files can invalidate the snapshot. To roll back, close the game and server and restore the old jar. The v8 cache file is separate.
