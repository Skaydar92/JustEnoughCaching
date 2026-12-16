# JustEnoughCaching 0.18.0-alpha.1

Experimental build for ATM9 Expert, Minecraft 1.20.1 Forge and JEI 15.75.0.244.

Vanilla anvil and grindstone snapshots can reference repeated NBT data within each input or output column. The decoder reconstructs independent stacks and limits expansion. The new snapshot uses recipewire-cache/jei-v8.bin. Allow the first join to rebuild it. Older builds keep their separate v7 file.

Create 6.0.8 spout registration skips additional combinations for Forge’s exact FluidBucketWrapper implementation when the bucket is occupied, contains milk or has a count other than one. The recipe audit remains enabled. For troubleshooting, set noFluidPlan=true in config/jeioptimizer.properties and restart to use the original generator.

The client treats blank lines, full-line # comments and line-ending changes in config/jei/client/jei-client.ini as equivalent. Setting lines, order and duplicates still affect validation. The previous miss identified the file but did not identify which setting changed.

## Test on the ThinkPad

Replace the jar on client and server. Leave the server in normal mode. Keep `-Djec.benchmark=enabled -Djec.machine=ThinkPad` on the client. Check the first join for the Create audit and JEI disk save. Inspect anvil, grindstone and spout recipes. Then fully restart the client and check for a disk hit. Repeat across three launches with the same settings. Keep the game focused. Open your inventory once after each join.

Compare join_ms with [the 0.17 reference](../../benchmarks/thinkpad-0.17.0-alpha.1.md). The new world_render_ms records the first completed level render after login, even behind a screen. It does not establish that the player could interact. The interval render_to_screen_clear_ms measures the remaining time until the original JEC endpoint. Missing events produce blank CSV cells and JSON nulls. The summary groups runs by version and omits unavailable measurements. Keep older unversioned runs in separate experiment folders.

The sub-40-second restart goal requires gameplay confirmation.
