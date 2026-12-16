# JustEnoughCaching 0.22.0-alpha.1

This profiling build investigates the [0.21 ThinkPad restart](../../benchmarks/thinkpad-0.21.0-alpha.1.md). It retains the existing caching behavior. No speed improvement has been measured. The extra instrumentation runs only in baseline or enabled benchmark mode.

## Reading the CSV and JSON

For one complete recipe update, add `login_to_packet_ms`, `packet_ms` and `packet_to_frame_ms` to obtain the login-to-playable interval. These measure time before handler entry, inside the handler and after its return. The first interval includes any client work before the handler runs. It cannot isolate network latency.

If a single JEI startup occurs entirely within that packet, `packet_before_jei_ms`, `jei_ms` and `packet_after_jei_ms` sum to handler time. Do not add JEI to the packet total. Check `packet_calls` and `jei_calls` if splits are missing. Ambiguous or unavailable splits are blank in CSV and null in JSON.

GTCEu 7.5.3 registration now has six stage timers for multiblocks, machine recipes, ore processing, ore veins, bedrock fluids and bedrock ores. Search for fields beginning with `gt_`. Stages include JEI registration work and may include class initialization. Conditional stages can be absent. Plugin setup and programmed circuit registration remain outside these six stages. Compare their sum with GTJEIPlugin in the JSON. Supplier and batch totals in the log overlap these stages.

## Testing on ATM9 Expert

Replace the previous JAR on both sides while stopped. Leave server arguments unchanged. Keep `-Djec.benchmark=enabled -Djec.machine=ThinkPad` on the client. The version change invalidates the previous disk snapshot.

After the first join, wait for `JEI disk saved`. Fully restart the client and confirm `JEI snapshot DISK HIT`. Open the inventory and check GTCEu recipes and uses. Save the JSON and matching client log. Repeat for three restart joins if possible and record a separate reconnect. To roll back, restore the 0.21 JAR on both sides and allow the cache to rebuild.
