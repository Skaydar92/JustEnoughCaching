# JustEnoughCaching 0.24.0-alpha.1

This client test build addresses a long stall while browsing anvil uses from WCWT. The 0.23 index reduced repeated key conversions during a single scan. JEI can still construct many candidate layouts, each triggering another WCWT preview. The latest client log confirms activation and a subsequent disconnect. It contains no render-thread sample during the second stall, so the cause remains unconfirmed.

With WCWT 1.20.1.12 and AE2 15.4.12, JEC lets WCWT check menu and input eligibility, then defers the initial pull preview until JEI ticks the layout. The button occupies its normal position but stays inactive until its first update. The original preview and transfer logic handles subsequent updates and clicks. The change covers WCWT pull buttons across JEI categories. Ordinary clients without WCWT skip these hooks.

## Test on the affected client

Replace the previous JEC JAR in Prism and restart. Keep the existing server running. In WCWT, show anvil uses, switch tabs and check a known craftable recipe. Look for `WCWT preview deferred until JEI tick` once an eligible button is created. Check that the pull button updates and remains usable. The older index message may also appear.

If browsing still stalls, add `-Djeioptimizer.noWcwtButton=true` to the client JVM arguments and restart. This hides the WCWT pull button across JEI and bypasses its previews, including tick updates. It leaves the terminal installed. To restore original WCWT behavior, remove that flag and set `-Djeioptimizer.noWcwt=true`. These settings also work as properties in config/jeioptimizer.properties without the prefix.

The transformation harness verifies injection points in the supplied WCWT binary. Run `bash validation/preview.sh "$LIBRARIES" "$JEI"` for the index and controller state tests. A live AE2 network and actual server disconnect were not reproduced by these tests.
