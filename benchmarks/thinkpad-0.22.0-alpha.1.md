# ATM9 Expert on ThinkPad | 0.22.0-alpha.1

Five CSV and JSON pairs matched three client logs. Each join recorded one recipe update with one JEI startup inside it. The six phases below sum to the join time before rounding. [Detailed measurements](thinkpad-0.22.0-alpha.1.csv) use milliseconds. Blank fields represent unavailable measurements, including bedrock ore and one inventory opening.

| LAN run | Join | JEI | GTCEu multiblocks | Inventory |
|---|---:|---:|---:|---:|
| Cold | 78.901 s | 49.108 s | 1.290 s | 353 ms |
| Restart A | 43.451 s | 26.104 s | 1.287 s | 365 ms |
| Restart B | 44.927 s | 27.756 s | 1.604 s | 352 ms |
| Reconnect after B | 36.060 s | 19.957 s | 0.028 s | — |
| Second reconnect after B | 31.814 s | 18.893 s | 0.027 s | 236 ms |

## Mean join phases

| Phase | Two restarts | Two reconnects |
|---|---:|---:|
| Connect to login | 6.049 s | 5.618 s |
| Login to recipe handler | 3.301 s | 4.319 s |
| Handler before JEI | 4.312 s | 3.392 s |
| JEI startup | 26.930 s | 19.425 s |
| Handler after JEI | 1.42 ms | 0.52 ms |
| Handler return to playable frame | 3.596 s | 1.182 s |
| Total | 44.189 s | 33.937 s |

The [0.21 restart](thinkpad-0.21.0-alpha.1.md) took 44.703 s, within the new range. The sample is too small to infer an improvement. The cold join spent 8.795 s before handler entry after login and 10.339 s after handler return. Keep it separate from disk hits.

GTCEu registration averaged 2.443 s after restart and 0.714 s on reconnect. Multiblocks account for 1.418 s of this 1.729 s gap. Machine registration accounts for 0.279 s. Both are already included in JEI. Investigate multiblock initialization first, then profile the 2.414 s difference between handler return and the playable frame. The latter is elapsed time and does not identify a rendering or network cause. Even matching reconnect multiblock timings alone would leave the restart mean around 42.77 s.
