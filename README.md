# WaEnhancer

An Xposed module for WhatsApp and WhatsApp Business, with a Compose settings manager built on HyperKit and Miuix.

Download signed APKs from [GitHub Releases](https://github.com/FreeTeaspoon/WaEnhancer/releases/latest).

Requires Android 13 or later and an Xposed framework supporting libxposed API 101, such as Vector or LSPosed IT. The current supported WhatsApp and WhatsApp Business versions are 2.26.38.xx through 2.26.43.xx.

This fork preserves its own package IDs, signing identity, settings recovery, deleted-message backup workflows and update URLs. Upstream is [Waenhancer-Dev/WaEnhancer](https://github.com/Waenhancer-Dev/WaEnhancer).

For a fresh checkout, initialize submodules recursively and run `./scripts/apply-miuix-patches.sh` before building. The Miuix source profile is based on 0.9.5-rc06 with local navigation and dialog fixes. Signing properties belong in a private Gradle properties file.

The manager uses HyperKit 2.0.0 for shared controls, overlays, motion and module status. The checked-in Maven repository under `ui-packages/maven` includes the Android test helpers and bundled lint checks. It needs no sibling checkout or credentials. When updating the library, install the verified release with its installer, update `hyperOsUiVersion` in `app/build.gradle.kts`, and commit the matching repository and manifest together. Keep the Miuix composite build in sync with the library's Miuix version.

See [changelog.txt](changelog.txt) for release notes. Local documentation under `docs/` is ignored by Git. Required third-party notices remain in [third_party/licenses](third_party/licenses).
