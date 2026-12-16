# ATM9 Expert on a ThinkPad · 0.16 vs 0.17

16 December 2026 · [Measurements](thinkpad-0.17.0-alpha.1.csv) · [Earlier baseline and rejoins](thinkpad-0.16.0-alpha.1.md) · [Build notes](../releases/0.17.0-alpha.1/NOTES.md)

The **cold join took 73.26 seconds**, down 10.06 seconds (12.1%) from 0.16. With the disk cache restored after a client restart, JEI startup took **28.26 seconds**, down 2.28 seconds (7.5%). The full restart timer recorded **159.78 seconds**, well above the 45-second target. The logs do not explain the gap after JEI finished.

| Measurement | 0.16 cold | 0.17 cold | 0.16 restart | 0.17 restart |
|---|---:|---:|---:|---:|
| Full join | 83.32 s | 73.26 s | 49.43 s | 159.78 s |
| JEI startup | 55.37 s | 51.36 s | 30.54 s | 28.26 s |
| Recipe registration | 35.87 s | 35.61 s | 19.05 s | 19.46 s |
| Remaining JER wait | 3,358 ms | 0 ms | 2,870 ms | 0 ms |
| Three search index restores | — | — | 590 ms | 377 ms |
| Inventory opening | 377.4 ms | 387.7 ms | 376.9 ms | 407.3 ms |

## What changed

Just Enough Resources started loading loot at multiplayer login in 0.17. Its work overlapped other startup tasks for 16.10 seconds on the cold join and 11.40 seconds on restart. JEI had no measurable wait left when it needed the data. Loading still took time.

The first run rebuilt and saved a 24 MiB JEI snapshot. After restart the client restored the recipe packet, validated the JEI snapshot in 239 ms and reused 8,810 of 8,814 anvil inputs. Recipe registration still occupied about 69% of JEI startup on restart.

## Why the restart needs a repeat

The export measured 5.99 seconds to login and 153.79 seconds from login until a rendered frame with a player and no active screen. The client log shows about 42 seconds from connecting to JEI startup completion. It ends before the timer stopped. Roughly 118 seconds remain unexplained. An open screen or suspended rendering could delay that endpoint. A genuine stall is also possible. Recorded garbage collection totaled 1.14 seconds.

For a repeat, keep the game in the foreground with menus closed until the first benchmark export. Then open the inventory and save the complete log and matching JSON. The export format omits the mod version. We matched the restart using the JEI time, cache state and exact anvil and tooltip hit counts.

## Recipe registration after restart

| Plugin | 0.16 | 0.17 |
|---|---:|---:|
| Create | 4.15 s | 4.05 s |
| Vanilla | 4.00 s | 4.05 s |
| GregTech CEu | 2.25 s | 2.41 s |
| Iron’s Spells | 1.64 s | 1.52 s |
| Industrial Foregoing | 1.39 s | 1.49 s |

Create and Vanilla accounted for 8.10 seconds together, about 42% of measured plugin registration time. These callbacks run during JEI startup.

## Reading the results

Each column represents one observation on an alpha build. The cold run reported changes to mods, recipes, registry data or tags, and version. The search indexes also differed slightly in size. These results cannot isolate how much of the overall change came from each optimization.

The same [timing definitions](thinkpad-0.16.0-alpha.1.md#how-to-interpret-the-timings) apply throughout. JEI startup uses JEI's own timer. Component timings overlap. A dash or empty CSV field means no measurement or an inapplicable metric. The 0.17 logs contain no same-process rejoin.
