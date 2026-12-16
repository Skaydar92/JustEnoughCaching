# JustEnoughCaching 0.21.0-alpha.1

This ATM9 Expert test build targets the ingredient suppliers restored during GTCEu and other cached JEI registrations. It retains the 0.20 identity checks and timers. It reuses a temporary role map and passes immutable ingredient lists to JEI 15.75.0.244, which copies the map and accepts immutable lists. The map is cleared on every exit. Nested calls use independent maps. Typed ingredients remain scoped to one registration session.

## Allocation test

| Inputs and one output | 0.20 bytes per supplier | 0.21 bytes per supplier | Reduction |
|---:|---:|---:|---:|
| 1 | 488 | 256 | 47.5% |
| 2 | 504 | 272 | 46.0% |
| 8 | 600 | 368 | 38.7% |
| 64 | 1,272 | 816 | 35.8% |

Each release ran in a separate Java 17 process using the same JEI library. Each row uses 100,000 warmup restores followed by five 100,000-restore batches. Values are median thread-allocated bytes per supplier, rounded down to whole bytes. The synthetic rows reuse already resolved ingredients. This excludes NBT decoding, live manager lookups, plugin work and world loading. No 0.21 gameplay timing is available.

After building test classes, run `bash validation/allocations.sh /path/to/forge/libraries /path/to/jei.jar` from the repository root with Java 17.

## ThinkPad test

Use the same JAR on both sides. Retain the existing client benchmark flags. Wait for `JEI disk saved` on the first join. Fully restart Minecraft for each of three disk hits. Open inventory, check GTCEu recipe inputs, outputs, fluid uses and search, then save the log and JSON. Keep reconnects separate. Compare against 0.20 on the same pack and machine. Roll back by restoring the previous JAR on both sides while stopped. Changing versions invalidates the snapshot.
