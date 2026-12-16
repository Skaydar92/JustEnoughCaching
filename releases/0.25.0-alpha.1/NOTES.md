# JustEnoughCaching 0.25.0-alpha.1

The [0.22 ThinkPad sample](../../benchmarks/thinkpad-0.22.0-alpha.1.md) averaged 44.19 seconds for two restart joins. GTCEu multiblock registration averaged 1.45 seconds. This build targets part of that cost. Live speedup is unmeasured.

GTCEu 7.5.3 builds a dummy world and controllers for its multiblock previews. During a single shape’s part count, JEC reuses plain, untagged single-item results for identical block states whose blocks inherit Minecraft’s default pick method. Custom pick methods and empty stacks use the original path. No preview world or item is persisted. This assumes the default pick result stays stable while GT counts that shape. Use `-Djeioptimizer.noPatternDrops=true` to disable reuse and retain timings. Baseline mode also disables reuse.

## Test on ATM9 Expert

Keep WCWT and the working terminal configuration unchanged. Use the same JEC release on client and server for comparisons. Keep `-Djec.benchmark=enabled -Djec.machine=ThinkPad` on the client. Let the new snapshot save before restarting. Collect three independent disk hits, then a RAM reconnect. Inspect a familiar GTCEu multiblock in JEI, including its part counts and alternate shapes. Keep the matching JSON exports and logs. A comparison with reuse disabled on the same release can isolate its effect.

The benchmark adds `gt_shapes_ms` and `gt_drops_ms`. Drop gathering is part of shape initialization, which is part of multiblock registration during JEI startup. Do not sum those fields. The new `gt_drop_calls` and `gt_drop_hits` counters track attempts and reuse when the shortcut is enabled. GTCEu can reuse an existing preview after reconnect, leaving no shape measurement.

The recipe update split uses the first highest-priority Forge RecipesUpdatedEvent observed by JEC inside a single handler. `packet_to_event_ms` and `event_to_jei_ms` divide the existing pre-JEI interval. Missing or ambiguous boundaries remain blank. Neither timer isolates network latency.

The synthetic check in validation/pattern.sh uses stand-in blocks. It verifies isolation and fallback behavior. The transformation harness checks injections against GTCEu bytecode without a full LowDragLib runtime. Gameplay and preview correctness require testing in the pack.
