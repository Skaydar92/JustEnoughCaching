# JustEnoughCaching 0.20.0-alpha.1

Experimental GTCEu build for ATM9 Expert, Minecraft 1.20.1 Forge and JEI 15.75.0.244. The [ThinkPad comparison](../../benchmarks/thinkpad-0.19.0-alpha.1.md) recorded 44.916 seconds after restart and 30.819 seconds on average across six reconnects. Gameplay performance for 0.20 remains unmeasured.

GTCEu reused 65,875 suppliers on the previous disk hit. Each cached supplier now holds its own weak recipe reference, eliminating the second hash table and its rebuild. Only detached ingredient data is written to disk. A new recipe instance still requires an identity check against the live recipe manager. Unusable entries fall back to JEI.

The client log reports GTCEu lookup and validation, ingredient restoration, and time inside JEI's fallback supplier call. These are parts of the JEI batch total. The batch total is distinct from the full GTCEu plugin time in the benchmark JSON. The new timers introduce some overhead.

## Testing

Use one matching JAR on both sides, with the server in normal mode. Keep the ThinkPad arguments `-Djec.benchmark=enabled -Djec.machine=ThinkPad`. The version change invalidates the previous snapshot. Wait for `JEI disk saved`, exit Minecraft, restart and verify `JEI snapshot DISK HIT`. Repeat for three independent restart joins and record a separate reconnect. Open inventory on each join and check GTCEu machine recipes and uses, including fluid inputs and outputs. Keep the matching client log and JSON files.

For troubleshooting set `noGT=true` in config/jeicache.properties and restart to disable GTCEu supplier caching. To roll back, stop both sides and replace the JAR with 0.19. Expect a cache rebuild.
