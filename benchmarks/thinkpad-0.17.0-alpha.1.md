# ATM9 Expert on a ThinkPad · 0.16 vs 0.17

16 December 2026 · [Measurements](thinkpad-0.17.0-alpha.1.csv) · [Earlier baseline and rejoins](thinkpad-0.16.0-alpha.1.md) · [Build notes](../releases/0.17.0-alpha.1/NOTES.md)

The **cold join took 73.26 seconds**, down 10.06 seconds (12.1%) from 0.16. With the disk cache restored after a client restart, JEI startup took **28.26 seconds**, down 2.28 seconds (7.5%). The restart log lacks the final frame measurement, so the 45-second join target remains unverified.

| Measurement | 0.16 cold | 0.17 cold | 0.16 restart | 0.17 restart |
|---|---:|---:|---:|---:|
| Full join | 83.32 s | 73.26 s | 49.43 s | — |
| JEI startup | 55.37 s | 51.36 s | 30.54 s | 28.26 s |
| Recipe registration | 35.87 s | 35.61 s | 19.05 s | 19.46 s |
| Remaining JER wait | 3,358 ms | 0 ms | 2,870 ms | 0 ms |
| Three search index restores | — | — | 590 ms | 377 ms |
| Inventory opening | 377.4 ms | 387.7 ms | 376.9 ms | — |

## What changed

Just Enough Resources started loading loot at multiplayer login in 0.17. Its work overlapped other startup tasks for 16.10 seconds on the cold join and 11.40 seconds on restart. JEI had no measurable wait left when it needed the data. Loading still took time.

The first run rebuilt and saved a 24 MiB JEI snapshot. After restart the client restored the recipe packet, validated the JEI snapshot in 239 ms and reused 8,810 of 8,814 anvil inputs. Recipe registration still occupied about 69% of JEI startup on restart.

## Reading the results

Each column represents one observation on an alpha build. The cold run reported changes to mods, recipes, registry data or tags, and version. The search indexes also differed slightly in size. These results cannot isolate how much of the overall change came from each optimization.

The same [timing definitions](thinkpad-0.16.0-alpha.1.md#how-to-interpret-the-timings) apply throughout. JEI startup uses JEI's own timer. Component timings overlap. A dash or empty CSV field means no measurement or an inapplicable metric. The 0.17 logs contain no same-process rejoin. The restart inventory time and total join time need confirmation from the benchmark export.
