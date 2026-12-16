# ATM9 Expert on a ThinkPad · 0.16 vs 0.17

16 December 2026 · [Measurements](thinkpad-0.17.0-alpha.1.csv) · [Earlier baseline and rejoins](thinkpad-0.16.0-alpha.1.md) · [Build notes](../releases/0.17.0-alpha.1/NOTES.md)

The repeat disk-cache run took **45.27 seconds** on JEC and **46.18 seconds** on ModernFix. JEC measured 4.16 seconds less than on 0.16, while ModernFix measured 0.40 seconds more. JEI startup fell by 2.96 seconds. With one comparable run per version and different timer endpoints, an overall restart speedup remains uncertain. Both measurements exceeded the 45-second target.

| Measurement | 0.16 cold | 0.17 cold | 0.16 restart | 0.17 restart |
|---|---:|---:|---:|---:|
| ModernFix menu to in-game | 84.30 s | 74.04 s | 45.78 s | 46.18 s |
| JEC join timer | 83.32 s | 73.26 s | 49.43 s | 45.27 s |
| JEI startup | 55.37 s | 51.36 s | 30.54 s | 27.58 s |
| Recipe registration | 35.87 s | 35.61 s | 19.05 s | 18.93 s |
| Remaining JER wait | 3,358 ms | 0 ms | 2,870 ms | 0 ms |
| Three search index restores | — | — | 590 ms | 531 ms |
| Inventory opening | 377.4 ms | 387.7 ms | 376.9 ms | 390.4 ms |

## What changed

Just Enough Resources started loading loot at multiplayer login in 0.17. Its work overlapped other startup tasks for 16.10 seconds on the cold join and 11.49 seconds on restart. JEI had no measurable wait left when it needed the data. Loading still took time.

The first run rebuilt and saved a 24 MiB JEI snapshot. After restart the client restored the recipe packet, validated the JEI snapshot in 225 ms and reused 8,808 of 8,816 anvil inputs. Recipe registration still occupied about 69% of JEI startup on restart.

## Reconciling the two restart timers

On the original flagged run, the 0.17 connection began at 10:15:35.439. JEI finished at 10:16:17.416. ModernFix marked the world in-game at 10:16:21.608, and the first JEC benchmark export appeared at 10:18:15.220, about 114 seconds later.

JEC waits for an end-of-render tick with a player and no active screen. ModernFix uses a separate in-game marker. The log does not establish whether the game was responsive during the gap or why JEC waited. The raw JEC measurement remains in the CSV with an exclusion flag. Compare ModernFix to ModernFix across versions. The comparison table uses the repeat run throughout. The repeat ModernFix time was within 0.02 seconds of the original 46.17 seconds, while the two timers on the repeat differed by 0.91 seconds.

## Follow-up restart with a configuration change

The follow-up took **69.76 seconds** on the JEC timer and **70.70 seconds** on ModernFix. RecipeWire restored the recipe packet, but JEI rejected its disk snapshot after detecting a change in `jei/client/jei-client.ini`. JEI startup took 51.33 seconds and the client saved a new 24 MiB snapshot.

The CSV marks this run as `config_rebuild`. It is excluded from the disk-hit comparison and from the original cold-start comparison because it reused the recipe packet. A subsequent restart restored both caches and supplied the replacement measurement above.

## Recipe registration after restart

| Plugin | 0.16 | 0.17 |
|---|---:|---:|
| Create | 4.15 s | 3.91 s |
| Vanilla | 4.00 s | 3.99 s |
| GregTech CEu | 2.25 s | 2.27 s |
| Iron’s Spells | 1.64 s | 1.52 s |
| Industrial Foregoing | 1.39 s | 1.53 s |

Create and Vanilla accounted for 7.90 seconds together, about 42% of measured plugin registration time. These callbacks run during JEI startup.

## Reading the results

Each column represents one observation on an alpha build. The cold run reported changes to mods, recipes, registry data or tags, and version. The search indexes also differed slightly in size. These results cannot isolate how much of the overall change came from each optimization.

The same [timing definitions](thinkpad-0.16.0-alpha.1.md#how-to-interpret-the-timings) apply throughout. JEI startup uses JEI's own timer. Component timings overlap. A dash or empty CSV field means no measurement or an inapplicable metric. The 0.17 logs contain no same-process rejoin.
