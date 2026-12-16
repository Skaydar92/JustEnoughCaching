# ATM9 Expert on ThinkPad | 0.25.0-alpha.1

Three independent disk hits averaged **42.235 s**. The median was 42.202 s. The fastest join missed the 40 s target by 1.526 s. A single reconnect after A took 32.058 s. No cold join was supplied.

| Run | JEC join | JEI startup | Recipe registration | GTCEu plugin | First inventory |
|---|---:|---:|---:|---:|---:|
| Restart A | 41.526 s | 25.03 s | 17.04 s | 2.326 s | 478 ms |
| Restart B | 42.202 s | 25.01 s | 16.53 s | 2.169 s | 470 ms |
| Restart C | 42.977 s | 26.18 s | 18.12 s | 2.263 s | 513 ms |
| Reconnect A2 | 32.058 s | 19.81 s | 14.75 s | 0.810 s | 236 ms |

Compared with [0.22](thinkpad-0.22.0-alpha.1.md), the restart mean fell by 1.954 s (4.4%). JEI startup fell by 1.523 s, including a 0.190 s decrease in GTCEu registration. First inventory opening rose from 358 to 487 ms. These small samples cannot isolate the new cache's contribution.

All four joins reused 65,875 GTCEu suppliers and matched the cached reference for 1,683 Create spout recipes. JEI still logged the Apotheosis socketing layout error on every join.

The [comparison CSV](thinkpad-0.25.0-alpha.1.csv) uses the final inventory observation per join from three client logs. ModernFix has different timing boundaries. Replay can overlap other work. Missing export-only values remain blank and are excluded from calculations.
