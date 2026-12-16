# ATM9 Expert on a ThinkPad · 0.17 vs 0.18

16 December 2026 · [Measurements](thinkpad-0.18.0-alpha.1.csv) · [Previous comparison](thinkpad-0.17.0-alpha.1.md) · [Build notes](../releases/0.18.0-alpha.1/NOTES.md)

The 0.18 disk-cache restart finished in **43.60 seconds** on JEC and **44.17 seconds** on ModernFix. Both came in under 45 seconds. The 40-second goal remains open. With only one observation per condition, these differences do not establish a repeatable speedup.

| Measurement | 0.17 cold | 0.18 cold | 0.17 disk hit | 0.18 disk hit |
|---|---:|---:|---:|---:|
| JEC join | 73.26 s | 73.92 s | 45.27 s | 43.60 s |
| ModernFix menu to in-game | 74.04 s | 72.58 s | 46.18 s | 44.17 s |
| Connect to login | 5.75 s | 5.92 s | 6.18 s | 5.41 s |
| JEI startup | 51.36 s | 49.46 s | 27.58 s | 27.14 s |
| Recipe registration | 35.61 s | 34.52 s | 18.93 s | 18.93 s |
| Three search index restores | — | — | 531 ms | 382 ms |
| Inventory opening | 388 ms | 354 ms | 390 ms | 629 ms |

## What changed on restart

Of the 1.67 seconds saved on the JEC timer, 0.77 seconds came before login. JEI startup fell by 0.44 seconds. Recipe registration still took about 70% of JEI startup. Create took 4.13 seconds compared with 3.91 seconds previously. Vanilla took 3.98 seconds compared with 3.99 seconds. Neither shows a clear improvement. Inventory opening took 238 ms longer using unrounded values, which warrants a repeat.

The first level render occurred at 6.14 seconds. Another 37.46 seconds elapsed before JEC recorded a rendered frame with a player and no active screen. The first render can occur behind a loading screen and does not indicate playability.

## Cache checks

The 0.18 cold run saved a 24 MiB snapshot. On restart both the recipe packet and JEI snapshot hit. The client reused 8,810 of 8,814 anvil inputs and restored 440 disenchantment rows. Create's spout audit matched 1,683 recipes on the cold run and verified the same count against the cached reference on restart. These checks do not establish that every item appears in the UI.

## Method

The ThinkPad used Java 17.0.18, a 16 GiB maximum heap and a LAN connection. Each 0.18 export matched its CSV and client log by join ID. The archived 0.17 disk hit was the same run used in the previous comparison. The flagged timer and separate configuration rebuild remain excluded. No 0.18 same-process rejoin was supplied. Blank CSV cells and dashes denote unavailable or inapplicable observations. Timers overlap and should not be added together.
