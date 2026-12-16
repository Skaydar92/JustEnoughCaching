# ATM9 Expert on ThinkPad | 0.25.0-alpha.1

Three independent disk hits averaged **42.235 s**. The median was 42.202 s. The fastest join missed the 40 s target by 1.526 s. A single reconnect after A took 32.058 s. The separate cold join took 71.820 s.

| Run | JEC join | JEI startup | Recipe registration | GTCEu plugin | First inventory |
|---|---:|---:|---:|---:|---:|
| Restart A | 41.526 s | 25.03 s | 17.04 s | 2.326 s | 478 ms |
| Restart B | 42.202 s | 25.01 s | 16.53 s | 2.169 s | 470 ms |
| Restart C | 42.977 s | 26.18 s | 18.12 s | 2.263 s | 513 ms |
| Reconnect A2 | 32.058 s | 19.81 s | 14.75 s | 0.810 s | 236 ms |

Compared with [0.22](thinkpad-0.22.0-alpha.1.md), the restart mean fell by 1.954 s (4.4%). JEI startup fell by 1.522 s, including a 0.190 s decrease in GTCEu registration. First inventory opening rose from 358 to 487 ms. These small samples cannot isolate the new cache's contribution.

All four logged cached joins reused 65,875 GTCEu suppliers and matched the cached reference for 1,683 Create spout recipes. JEI still logged the Apotheosis socketing layout error on those four joins.

## What the seven benchmark pairs show

The [comparison CSV](thinkpad-0.25.0-alpha.1.csv) includes five 0.25 runs and two 0.24 reference runs. All seven JSON files matched their CSV counterparts. The four logged runs matched by join time and inventory observation. Unavailable fields are blank. ModernFix has different timing boundaries.

| Restart phase | Mean over three 0.25 runs |
|---|---:|
| Connection to login | 5.919 s |
| Login to recipe handler | 3.351 s |
| Handler to Forge recipe event | 0.295 s |
| Forge recipe event to JEI start | 3.977 s |
| JEI startup | 25.408 s |
| Handler return to playable frame | 3.284 s |

The short post-JEI remainder inside the handler is in the CSV. The event-to-JEI interval includes other work on the client thread. Instrument individual listeners and JEI preparation to attribute it.

GTCEu multiblocks averaged 1.227 s, including 0.455 s in shape initialization and 0.157 s gathering drops. Each restart reused 40,053 of 243,058 lookups (16.48%). The hit count confirms activity. It cannot measure time saved without a same-version run with reuse disabled.

The single 0.24 disk hit took 42.450 s and the cold join took 72.358 s. The 0.25 restart mean was 0.215 s faster than that one disk hit. Inventory opening rose from 48 ms on that reference run to a 487 ms mean on 0.25. Both pre-render and render times increased. Repeat under matched conditions before assigning a cause.
