# JustEnoughCaching 0.17.0-alpha.1

This experimental build starts Just Enough Resources 1.4.0.247 loot loading at multiplayer login so it can overlap recipe processing. The existing wait still runs before JER reads loot data. The recipe update hook remains available when the login hook is skipped. JEI search validation reuses a byte buffer for SHA-256 input, preserving the previous encoding.

Install the same jar on both ends for a controlled comparison. Leave the server in normal mode. On the ThinkPad use `-Djec.benchmark=enabled -Djec.machine=ThinkPad`. Expect one cache rebuild after the update. Wait for "JEI disk saved", quit Minecraft, relaunch and check for "JEI snapshot DISK HIT". Compare the JER remaining wait and total join time with the [previous report](../../benchmarks/thinkpad-0.16.0-alpha.1.md). Check mob loot and ore entries in JEI.

To revert only the earlier JER start, append `noLoginJer=true` to config/jeioptimizer.properties and restart. This configuration change may require another cache rebuild. Live gameplay timings are pending.
