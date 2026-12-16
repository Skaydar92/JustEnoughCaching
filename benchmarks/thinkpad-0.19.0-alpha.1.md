# ATM9 Expert on ThinkPad | 0.19.0-alpha.1

The disk-cache join took **44.916 s**, 4.916 s above the 40 s target. One first join per cache state and version, on LAN with Java 17.0.18 and a 16 GiB heap. These observations cannot establish a consistent speed change.

| Measurement | 0.18 alpha 1 | 0.19 alpha 1 |
|---|---:|---:|
| Cold join | 73.925 s | 71.196 s |
| Restart join | 43.601 s | 44.916 s |
| Restart connection to login | 5.415 s | 7.084 s |
| Restart login to frame | 38.187 s | 37.832 s |
| Restart JEI startup | 27.141 s | 27.163 s |
| Restart recipe registration | 18.93 s | 18.45 s |
| Restart Create | 4.129 s | 2.833 s |
| Restart vanilla | 3.976 s | 3.975 s |
| Restart GTCEu | 2.245 s | 2.472 s |
| Restart Iron’s Spells | 1.507 s | 2.365 s |
| Restart Industrial Foregoing | 1.218 s | 1.432 s |
| Restart first inventory | 629 ms | 369 ms |

Connection to login took 1.669 s longer while the remaining join took 0.355 s less. The timer includes login work and cannot isolate network latency. Even at the earlier connection time this run would have taken 43.247 s. Compare repeated restarts before attributing the difference to code.

Create matched 209 containers and skipped 304,985 candidate pairs. The cold audit passed and the restart matched the cached reference of 1,683 spout recipes. Both runs reported 92 anvil checks and 62,087 direct registrations. JEI logged a layout error for the Apotheosis smithing recipe `apotheosis:socketing` in both runs. Its cause remains unconfirmed.

The restart inventory took 237.6 ms before rendering and 131.4 ms to render. [Comparison CSV](thinkpad-0.19.0-alpha.1.csv) uses the final inventory observation per join. Blank fields are unavailable or inapplicable. JER explicitly reported zero remaining wait. Search restore sums the three logged disk hits. ModernFix has separate timing boundaries. Plugin durations are part of registration, which is part of JEI startup.
