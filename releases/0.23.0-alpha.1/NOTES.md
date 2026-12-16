# JustEnoughCaching 0.23.0-alpha.1

This experimental client compatibility change addresses a render thread sampled in WCWT’s craftable ingredient preview during JEI anvil browsing. The sample showed repeated AE2 key and nested tag comparisons. It does not establish that this was the only source of the freeze.

## Scope

The client checks Forge’s mod list for WCWT 1.20.1.12 and AE2 15.4.12. Missing or unsupported versions and benchmark baseline mode skip the hooks. Dedicated servers never apply the client mixins. The JEC JAR contains neither mod.

For each stored or craftable repository scan started by the JEI pull button preview, JEC builds an index of alternative AE2 keys and item identities on first use. Matching checks exact keys first, respects WCWT’s strict matching rule, then allows the original ingredient predicate and item fallback. If index construction fails, matching falls back to WCWT. The index lives only for that scan. The optimization assumes the alternatives stay stable within a synchronous scan. No network inventory, crafting results or terminal state are cached. Normal transfers use the original matching logic.

## Testing

Keep the existing WCWT and AE2 versions. Replace the old JEC JAR with this one and restart. The preview optimization runs on the client. No WCWT installation is needed for other players using JEC. The JEC version change can trigger a cold cache rebuild.

Open WCWT, show uses of an anvil and switch recipe tabs several times. Look for `WCWT preview index active` in the client log after viewing a recipe with a repository check. Check the preview for a stored item, a craftable item, a missing item and an item with specific NBT. Repeat after reconnect. Compare against regular inventory JEI.

To bypass indexing add `-Djeioptimizer.noWcwt=true` to client Java arguments or set `noWcwt=true` in config/jeioptimizer.properties and restart. To remove the hooks entirely, roll back to 0.22.0-alpha.1.

## Validation

The isolated transformation test loads the two WCWT mixins directly against the supplied binaries. Version selection and the index are tested separately. The standard transformation suite runs without WCWT. These checks do not reproduce the live terminal or confirm that the freeze is resolved.

For developers, pass the WCWT and AE2 JAR paths as arguments 10 and 11 to validation/transform.sh to add the isolated transformation test. Run `bash validation/preview.sh /path/to/forge/libraries` after building to exercise the index and version checks.
