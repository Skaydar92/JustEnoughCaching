# ATM9 Expert on ThinkPad | 0.21.0-alpha.1

Two client logs with a 16 GiB maximum heap contain four distinct joins. Each join uses the final inventory observation. [Measured data](thinkpad-0.21.0-alpha.1.csv) includes the login and inventory splits cross-checked against all four JSON and CSV pairs. Cold restore and reuse were explicitly logged as zero.

| Cache | Join | JEI startup | Recipe registration | GTCEu plugin | Inventory |
|---|---:|---:|---:|---:|---:|
| Cold | 73.136 s | 50.23 s | 35.29 s | 7.709 s | 434 ms |
| Restart | 44.703 s | 25.56 s | 17.42 s | 2.281 s | 417 ms |
| RAM 1 | 32.983 s | 20.30 s | 15.09 s | 0.779 s | 259 ms |
| RAM 2 | 31.426 s | 19.57 s | 14.67 s | 0.679 s | 231 ms |

Against [0.19](thinkpad-0.19.0-alpha.1.md), the restart was 0.212 s faster and JEI finished 1.601 s sooner. The remainder of the join increased by about 1.39 s. One restart per version cannot establish a trend or isolate the impact of 0.21. The two reconnects averaged 32.204 s versus 30.819 s across six earlier reconnects.

## Where the restart time changed

| ThinkPad restart | 0.19 (s) | 0.21 (s) | Change (s) |
|---|---:|---:|---:|
| Connection to login | 7.084 | 7.438 | +0.354 |
| Login to playable frame | 37.832 | 37.265 | −0.566 |
| Total join | 44.916 | 44.703 | −0.212 |

JEI startup fell by 1.601 s. Subtracting JEI from the post-login interval leaves 10.669 s in 0.19 and 11.704 s in 0.21, an increase of 1.035 s. Together with the 0.354 s before login, this accounts for the 1.389 s increase outside JEI.

The recipe update handler fell from 31.309 s to 29.668 s. Its timer can include JEI work. Subtracting handler time from login-to-frame leaves 6.522 s and 7.597 s respectively. The 1.075 s increase in this remainder warrants finer timing around handler entry, return and screen dismissal. This is a separate breakdown of the same interval. The available timers cannot identify a specific mod or network cause.

## GTCEu

The restart reused 65,875 of 69,248 suppliers. Lookup and validation took 67 ms, restoration 93 ms and fallback 464 ms. These timings overlap the 1,000 ms of GTCEu JEI batches. The plugin timer exceeded the batch total by about 1,281 ms after restart and just 49 and 44 ms on reconnect. These timers cover different scopes. Time individual plugin stages before attributing the gap to a particular operation.

All three cached joins matched the 1,683-recipe Create spout reference. JEI still reported the Apotheosis socketing layout error on these joins.
