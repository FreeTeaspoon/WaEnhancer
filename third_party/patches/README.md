# Local Miuix patches

The `miuix` submodule is pinned to `5c732e1181e5d7d1d19b36fcd1c93fdc6cc5014e`,
the upstream v0.9.5-rc06 release. UI, icons, preferences,
blur and navigation modules all resolve from this checkout.

`miuix-held-swipe.patch` fixes pointer ownership and includes regression tests.
`miuix-dialog-navigation.patch` fixes interrupted-navigation scrim ownership,
locked-dialog Back handling and dialog accessibility semantics.
`miuix-toolchain.patch` supports source archives without Git history and keeps
unused demo and documentation apps out of the app build.
`miuix-os4-ux.patch` adds live `enablePredictiveBack` + declined-pop settlement
in `miuix-nav`, closed initial state + `onDismissFinished` + closing tap release
for `GlassIconDropdownMenu`, pixel settle threshold for `GlassNavigationBar`,
and `enabled` / `showSuccessOnCompletion` controls on `PullToRefresh`.
Apply these patches after a fresh recursive checkout with `./scripts/apply-miuix-patches.sh`.
The script checks each patch independently and refuses conflicting source.
