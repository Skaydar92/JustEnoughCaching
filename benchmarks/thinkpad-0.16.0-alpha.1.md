# ATM9 Expert join times on a ThinkPad

**16 December 2026 · [JustEnoughCaching 0.16.0-alpha.1](../releases/0.16.0-alpha.1/) · [Download measurements](thinkpad-0.16.0-alpha.1.csv)**

The first join after restarting Minecraft took **49.43 seconds** with a valid disk cache. That saved **31.53 seconds** compared with the first baseline join. Building the cache initially cost an extra **2.36 seconds**. Within the same Minecraft process, all four cached rejoins finished in 33–36 seconds.

| Scenario | Baseline | JEC enabled | Change in join time | Samples, baseline / enabled |
|---|---:|---:|---:|---:|
| First join, build cache | 80.97 s | 83.32 s | 2.91% longer | 1 / 1 |
| First join, restore from disk | 80.97 s | 49.43 s | 38.95% shorter | 1 / 1 |
| Rejoin, median | 66.33 s | 33.59 s | 49.36% shorter | 2 / 4 |

Both first-join comparisons use the same baseline observation. Percentages use unrounded times. The rejoin comparison uses the median within each group. These nine joins across three launches describe one machine on one LAN. More independent launches are needed to estimate typical performance.

## Measurements

| Run | Cache | Join (s) | JEI startup (s) | Inventory (ms) |
|---|---|---:|---:|---:|
| A1 | disabled | 80.97 | 49.22 | 303.9 |
| A2 | disabled | 69.33 | 36.68 | — |
| A3 | disabled | 63.33 | 36.04 | — |
| B1 | cold | 83.32 | 55.37 | 377.4 |
| B2 | ram | 35.02 | 21.53 | — |
| B3 | ram | 33.46 | 20.54 | 176.5 |
| B4 | ram | 33.42 | 20.25 | 261.3 |
| B5 | ram | 33.73 | 20.19 | 180.1 |
| C1 | disk | 49.43 | 30.54 | 376.9 |

Session A used baseline mode on the client and server. Session B enabled both sides, built a 24 MiB JEI snapshot and reused RAM on four rejoins. Session C restarted the client and restored the snapshot from disk. Dashes indicate missing inventory readings. The two first inventory readings with caching were slower than the single baseline reading. There are too few samples to establish an inventory benefit.

## How to interpret the timings

The ThinkPad ran Linux, Minecraft 1.20.1, Forge 47.4.10, JEI 15.75.0.244 and Java 17.0.18 with an 8 GiB initial heap and a 16 GiB maximum. The client and dedicated server shared a local network. See the [benchmark procedure](../README.md#lan-benchmarks-for-atm9-expert).

Join time starts when the connection screen opens and ends at the first render tick after login with a player and no active screen. It includes network and server delays. JEI startup comes from JEI's own "Starting JEI took" log entry and falls within join time. Inventory timing covers the first screen opening event through its first post-render event. It excludes key handling and screen construction.

We kept the final export per join to include any inventory update. We excluded a separate session where the client was enabled while the server remained in baseline mode. The comparison uses the same instrumented mod with optimizations disabled for the baseline. A completely unmodified pack has yet to be timed independently.

## Where the restart spent time

In C1, recipe replay took 3.14 seconds. JEI reported 30.54 seconds of startup, including 19.05 seconds registering recipes. Just Enough Resources still waited 2.87 seconds for loot loading. Restoring the three search indexes took 0.59 seconds combined. These steps can overlap.

This report measures **0.16.0-alpha.1 only**. It provides a reference for testing later builds.
