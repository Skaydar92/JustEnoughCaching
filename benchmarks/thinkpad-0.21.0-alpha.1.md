# ATM9 Expert on ThinkPad | 0.21.0-alpha.1

Two client logs with a 16 GiB maximum heap contain four distinct joins. Each join uses the final inventory observation. [Measured data](thinkpad-0.21.0-alpha.1.csv) leaves unavailable login splits blank. Cold restore and reuse were explicitly logged as zero.

| Cache | Join | JEI startup | Recipe registration | GTCEu plugin | Inventory |
|---|---:|---:|---:|---:|---:|
| Cold | 73.136 s | 50.23 s | 35.29 s | 7.709 s | 434 ms |
| Restart | 44.703 s | 25.56 s | 17.42 s | 2.281 s | 417 ms |
| RAM 1 | 32.983 s | 20.30 s | 15.09 s | 0.779 s | 259 ms |
| RAM 2 | 31.426 s | 19.57 s | 14.67 s | 0.679 s | 231 ms |

Against [0.19](thinkpad-0.19.0-alpha.1.md), the restart was 0.212 s faster and JEI finished 1.603 s sooner. The remainder of the join increased by about 1.39 s. One restart per version cannot establish a trend or isolate the impact of 0.21. The two reconnects averaged 32.204 s versus 30.819 s across six earlier reconnects.

## GTCEu

The restart reused 65,875 of 69,248 suppliers. Lookup and validation took 67 ms, restoration 93 ms and fallback 464 ms. These timings overlap the 1,000 ms of GTCEu JEI batches. The plugin timer exceeded the batch total by about 1,281 ms after restart and just 49 and 44 ms on reconnect. These timers cover different scopes. Time individual plugin stages before attributing the gap to a particular operation.

All three cached joins matched the 1,683-recipe Create spout reference. JEI still reported the Apotheosis socketing layout error on these joins.
