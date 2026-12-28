# Changelog

## 1.0.0

First release of the merged ViaFabricPlus Ornithe ports. One Gradle build now produces three mod jars:

- `viafabricplus-1.0.0+mcb1.7.3.jar` for Minecraft Beta 1.7.3
- `viafabricplus-1.0.0+mc1.8.9.jar` for Minecraft 1.8.9
- `viafabricplus-1.0.0+mc1.12.2.jar` for Minecraft 1.12.2

### Added

- Online mode for older server versions: the "Online mode" setting sends connections through ViaProxy with the saved Microsoft account. Native Beta 1.7.3 connections use the ViaProxy bridge too when online mode is on.
- "BetaCraft authentication" setting (on by default): ViaProxy uses BetaCraft authentication for online-mode Classic servers.
- Automatic Modrinth publishing with GitHub Actions when a GitHub Release is published, plus a manual workflow with an optional dry run.

### Changed

- Merged the 1.8.9 and 1.12.2 Ornithe subprojects into the root multi-project build. Their shared core and UI code lives in `shared/` and `shared-ui/`.
- The version picker footer shows that native Beta 1.7.3 uses the ViaProxy bridge when online mode is on.
