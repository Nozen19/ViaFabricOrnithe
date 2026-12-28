# ViaFabricPlus for Minecraft Beta 1.7.3, 1.8.9 and 1.12.2 (Ornithe)

Unofficial ports of [ViaFabricPlus](https://github.com/ViaVersion/ViaFabricPlus) to legacy Minecraft versions on the Ornithe Gen2 toolchain. The repository is one Gradle build with three mod jars that share the `viafabricplus` mod id and `com.viaversion.viafabricplus` package:

- **Beta 1.7.3** (root project): `viafabricplus-1.0.0+mcb1.7.3.jar`. Brings version selection, settings, a saved-server screen, per-server version overrides, a modern texture pack, and online mode to Beta 1.7.3.
- **1.8.9** (`:1.8.9`): `viafabricplus-1.0.0+mc1.8.9.jar`. Works with the vanilla saved-server list and per-server version overrides.
- **1.12.2** (`:1.12.2`): `viafabricplus-1.0.0+mc1.12.2.jar`. Works with the vanilla saved-server list and per-server version overrides.

The 1.8.9 and 1.12.2 subprojects share their core and UI code in `shared/` and `shared-ui/`. They do not bundle Beta2Release or the Beta 1.7.3 texture pack and do not need OSL.

None of the ports translate protocols inside the game. Each one runs a local [ViaProxy](https://github.com/ViaVersion/ViaProxy) 3.5.1 process for every non-native version. The Beta 1.7.3 port also embeds the [ViaProxyBeta2Release](https://github.com/ViaVersionAddons/ViaProxyBeta2Release) plugin so the Beta 1.7.3 client can reach 1.12.2, and from there the other ViaProxy add-ons reach the target version.

## Features

- Version selection screen with tabs for Favorites, Modern, Legacy, Beta, Alpha, Classic, and April Fools versions, plus Auto (95 versions on Beta 1.7.3, 96 on 1.8.9/1.12.2, from the upstream ViaFabricPlus metadata).
- Favorites, persisted target version, and a `Favorite` button.
- `VFP` button on the Title screen and `VFP` and `Version` buttons on the Multiplayer screen. On Beta 1.7.3 the `VFP` and `Servers` buttons are on the Multiplayer screen, and the `Servers` screen adds, edits, deletes, and joins saved servers.
- Per-server version overrides stored in `config/viafabricplus/servers.json`, keyed by host and port. On 1.8.9/1.12.2 the vanilla `servers.dat` stays untouched, and overridden server rows show a `VFP: <version>` badge (yellow for bridged, green for native) plus a footer line with the selected server's effective version.
- Settings in three tabs:
  - General: save selected version, automatic ViaProxy download, online mode via Microsoft account, BetaCraft authentication, packet translation error handling, bridge start timeout, and the Microsoft Account screen.
  - Visual: force modern textures (Beta 1.7.3 only), target version on the Multiplayer screen, ViaFabricPlus button on the Title screen, bridge status on the Connect screen.
  - Advanced: keep the bridge running between connections, ViaProxy memory limit, print ViaProxy output to the game log.
- Bridge status (download progress, startup, ready state, errors) on the vanilla Connect screen and in the game log.
- Microsoft device-code login from the in-game account screen. When online mode is enabled, ViaProxy uses the saved Microsoft account for backend authentication.
- Beta 1.7.3 modern texture pack: the mod bundles Backport Everything b1.7-b1.7.3 (modern textures converted to the Beta 1.7.3 atlas format), writes it to `texturepacks/ViaFabricPlus-Modern-Textures.zip`, and forces Beta 1.7.3 to use it. Toggle "Force modern textures" in Visual settings.
- ViaProxy 3.5.1 is downloaded from the official GitHub release on first bridge use and checked against a pinned SHA-256 checksum. The Beta2Release plugin is embedded in the Beta 1.7.3 jar and extracted at runtime.

## Requirements

- **Beta 1.7.3 jar:** Java 21 for the game (compiled with `--release 21`; tested on Temurin 21.0.13.1). Minecraft Beta 1.7.3 with Ornithe Gen2 and Fabric Loader 0.19.3 or compatible (`>=0.17.3` declared). OSL is required: the mod depends on `osl-entrypoints >=0.4.0` (built and tested with OSL 0.20.3).
- **1.8.9 and 1.12.2 jars:** Java 8 or newer for the game (the jars target Java 8; tested on Temurin 8u514, and also run on Java 21). Minecraft 1.8.9 or 1.12.2 with Ornithe Gen2 and Fabric Loader (`>=0.14.19` declared; built and tested with 0.16.14). OSL is not needed.
- **ViaProxy runtime:** ViaProxy 3.5.1 needs Java 17 or newer. The ports look for a modern runtime automatically: the current JVM when it is 17+, `VFP_VIA_PROXY_JAVA`, `JAVA_HOME`, Prism Launcher and MultiMC runtimes, and common JDK folders. Set `VFP_VIA_PROXY_JAVA` to a Java executable or home directory to force one.
- Client side only. Internet access is needed on first bridge use, or put `ViaProxy-3.5.1.jar` manually in `config/viafabricplus/bridge/`.

## Build

The Gradle wrapper is included. Gradle runs on Java 21. The 1.8.9/1.12.2 subprojects compile with a Java 8 toolchain, which Gradle finds through its toolchain detection or through the `JAVA_HOME_8_X64` environment variable (configured in `gradle.properties` for CI). Set `JAVA_HOME` to a JDK 21 installation, then run from the repository root:

```bash
./gradlew build
```

Output jars:

- `build/libs/viafabricplus-1.0.0+mcb1.7.3.jar` (Beta 1.7.3)
- `1.8.9/build/libs/viafabricplus-1.0.0+mc1.8.9.jar`
- `1.12.2/build/libs/viafabricplus-1.0.0+mc1.12.2.jar`

Useful tasks:

```bash
./gradlew test                     # unit tests; network/process tests stay skipped
./gradlew runClient                # development client, Beta 1.7.3
./gradlew :1.8.9:runClient         # development client, Minecraft 1.8.9
./gradlew :1.12.2:runClient        # development client, Minecraft 1.12.2
```

Optional integration tests (skipped by default so normal builds stay offline):

```bash
# Download ViaProxy from GitHub, verify SHA-256, extract the plugin.
VFP_TEST_DOWNLOAD=true ./gradlew test

# Start the real ViaProxy jar and wait for its port; also requests a Microsoft
# device-code link and cancels it.
VFP_VIAPROXY_JAR=/path/to/ViaProxy-3.5.1.jar ./gradlew test
```

## Install

Put the jar for your Minecraft version in the `mods` folder of the matching Ornithe Gen2 Fabric profile:

- Beta 1.7.3: `viafabricplus-1.0.0+mcb1.7.3.jar`, plus OSL entrypoints and its OSL core dependency if your profile does not already include them.
- 1.8.9: `viafabricplus-1.0.0+mc1.8.9.jar`.
- 1.12.2: `viafabricplus-1.0.0+mc1.12.2.jar`.

Start the game. A `VFP` button appears on the Title screen. On 1.8.9 and 1.12.2, `VFP` and `Version` appear at the top right of the vanilla Multiplayer screen. On Beta 1.7.3, `VFP` and `Servers` appear on the Multiplayer screen.

## Usage

### Choosing a target version

Open `VFP` from the Title or Multiplayer screen. Pick a version to make it the global target. Versions marked with `*` are favorites. The line above the footer shows whether the current choice connects directly or needs the ViaProxy bridge. Use the mouse wheel, Page Up, or Page Down to scroll. The target version can only be changed outside a world.

### Saved servers and overrides

- **Beta 1.7.3:** Open `Servers` from the VFP screen or the Multiplayer screen. `Add` opens a form for name, address, port, and an optional per-server version. Select a row and use `Edit`, `Delete`, `Version`, or `Join` (double-click also joins). `Version` opens the picker for that server; `Reset` clears the override.
- **1.8.9 and 1.12.2:** In the vanilla Multiplayer screen, select a saved server and press `Version`. Pick a version to save an override for that server's host and port. Press `Reset` in that picker to clear it.

If a server has no override, or its saved override name is unknown, the global target version is used.

### Native connections

- **1.8.9 / 1.12.2:** Native `1.8.x` (1.8.9 jar) and `1.12.2` (1.12.2 jar) connect directly to the requested address and port without ViaProxy. They use the vanilla client's normal authentication, including online-mode servers.
- **Beta 1.7.3:** Native `b1.7-b1.7.3` connects directly when online mode is off (the default). When online mode is on, the connection goes through the ViaProxy bridge so ViaProxy can authenticate to the backend with the saved Microsoft account.

### Bridge connections

For every other version, the connection thread prepares the bridge before the client opens its socket:

1. (Beta 1.7.3 only) Extract the embedded `ViaProxyBeta2Release-1.0.0.jar` into `config/viafabricplus/bridge/plugins/`.
2. Reuse a verified `ViaProxy-3.5.1.jar` or download it from GitHub and verify its SHA-256.
3. Start a local ViaProxy process bound to `127.0.0.1` on a free port, with `--frontend-online-mode=false` and IP logging disabled.
4. Pass `--backend-address <host>:<port>` and, unless the target is `auto`, `--backend-version <name>`.
5. If online mode is on, pass `--auth-method account --minecraft-account-index <n>` and, when the BetaCraft authentication setting is on, `--betacraft-auth`.
6. Wait until the local port accepts connections, then redirect the game's socket to the bridge.

ViaProxy translates between the native client version and the target server version with ViaVersion, ViaBackwards, ViaRewind, ViaLegacy, and the other add-ons bundled in ViaProxy. On Beta 1.7.3, Beta2Release first translates Beta 1.7.3 to 1.12.2. The bridge is reused for the same server, target version, and auth settings. It stops and restarts when any of them changes. Disable "Keep bridge running between connections" in Advanced settings to stop it before each connection.

### Online mode and older versions

Online mode is off by default. To join online-mode servers through the bridge:

1. Open Settings, then Microsoft Account. Press `Log in with Microsoft`, then `Open Link`, and sign in. The account is stored by ViaProxy in `config/viafabricplus/bridge/saves.json`.
2. Turn on "Online mode" in General settings. Press `VFP` (or open Multiplayer) and join the server.

Notes:

- The client-to-ViaProxy connection is offline. ViaProxy handles backend authentication with your Microsoft account, so the game version in use (including Beta 1.7.3 and 1.8.9) does not need modern session support.
- **BetaCraft authentication** (General settings, on by default) passes `--betacraft-auth` to ViaProxy when online mode uses an account. In ViaProxy 3.5.1 this flag affects Classic servers only: ViaProxy uses BetaCraft's mppass for Classic 0.28-0.30 online-mode servers. It does not add legacy authentication for Beta, Alpha, or release-era servers.
- **Bridged servers (all game versions):** When online mode is on, ViaProxy authenticates to the backend with modern Microsoft session authentication (`joinServer`). This works with servers that accept modern sessions, including through a proxy. Vanilla old servers that check the old official legacy authentication endpoints are not expected to work, because those endpoints are no longer available.
- **Native Beta 1.7.3:** With online mode on, the connection goes through ViaProxy with backend version `b1.7-b1.7.3` and the same modern session authentication. A vanilla Beta 1.7.3 online-mode server is not expected to accept it. Use offline-mode servers for native Beta 1.7.3 play.
- **Native 1.8.9 / 1.12.2:** These connections stay direct and use the vanilla client's own session, regardless of the online mode setting. Online-mode 1.8.9 and 1.12.2 servers work through the vanilla client's normal session.
- Online mode applies to all connections, including offline-mode servers. If you join offline-mode servers and do not need authenticated joins, turn online mode off. In particular, with online mode on, a Beta 1.7.3 native connection needs a logged-in Microsoft account.

## Files

The ports store their files under Fabric's config directory:

- `config/viafabricplus/settings.json` - global target version, favorites, and settings. The layout follows the overlapping parts of ViaFabricPlus (`general`, `visual`, `advanced`, `selected_protocol_version`, `favorite_protocol_versions`, `native_protocol_version`, and `beta_craft_authentication` in `general`).
- `config/viafabricplus/servers.json` - saved servers or per-server overrides with name, address, port, and optional version override.
- `config/viafabricplus/bridge/` - ViaProxy jar, extracted plugin (Beta 1.7.3), ViaProxy configs, its `logs` directory, and `viaproxy.log`.
- `config/viafabricplus/bridge/viaproxy.log` - latest ViaProxy console output.
- `config/viafabricplus/bridge/saves.json` - ViaProxy saves, including Microsoft accounts added from the in-game account screen.
- `texturepacks/ViaFabricPlus-Modern-Textures.zip` (Beta 1.7.3 only) - the generated modern texture pack. The mod replaces it when the bundled pack changes.

If settings JSON is corrupt, the port falls back to defaults. A saved target version is ignored when "Save selected protocol version" is off.

## Limitations

- These are unofficial ports and are not affiliated with the ViaFabricPlus, ViaProxy, or Ornithe teams.
- The ports do not contain ViaVersion or ViaFabricPlus's in-process translators. Cross-version play depends entirely on the external ViaProxy process and its add-ons, so their supported version behavior and bugs apply.
- Beta 1.7.3 has no vanilla saved-server list. Its `Servers` screen replaces it, and its entries are not shared with modern Minecraft server lists.
- Online mode requires a successful Microsoft device-code login. Native 1.8.9/1.12.2 connections are not affected and use the vanilla client's own session.
- Online-mode support for bridged old servers uses modern Microsoft session authentication in ViaProxy. Vanilla Beta, Alpha, and early-release servers that check the old official authentication endpoints are not expected to work, and the native Beta 1.7.3 online route has the same limit. BetaCraft authentication in ViaProxy 3.5.1 only covers Classic servers. None of these online joins was tested against a real remote server.
- `auto` lets ViaProxy detect the server version. Use an explicit version for servers that ViaProxy cannot auto-detect, especially old servers.
- Bedrock is not offered in the version list. April Fools versions are listed from the upstream metadata and depend on ViaProxy for actual translation.
- First-time download needs internet access to GitHub. If GitHub is unreachable, put `ViaProxy-3.5.1.jar` manually in `config/viafabricplus/bridge/`. The checksum must match, otherwise the jar is rejected.
- ViaProxy 3.5.1 logs a warning asking for Java 25. It worked on Java 21 in tests, but newer versions may require a newer runtime.
- The UI is written for the default small game windows. Very small windows will clip some list rows and labels.

## GitHub Actions and Modrinth publishing

Two workflows are included:

- `.github/workflows/build.yml` builds and tests all three ports on every push and pull request, and uploads the three jars as workflow artifacts.
- `.github/workflows/publish-modrinth.yml` publishes the three jars to Modrinth when a GitHub Release is published. It can also be started manually from the Actions tab.

To enable automatic Modrinth publishing:

1. Create a Modrinth personal access token with the `PROJECT_CREATE`, `PROJECT_WRITE`, `VERSION_CREATE`, and `PROJECT_READ` scopes. (`USER_READ` lets the workflow find the token's account when `MODRINTH_PROJECT_ID` is not set.)
2. Add the repository secret `MODRINTH_TOKEN` under Settings, Secrets and variables, Actions.
3. The workflow looks for a project with slug `viafabricornithe` on the token's account. If the account has no Modrinth project yet, run Actions, Publish to Modrinth, Run workflow with `create_project=true`: this creates the draft project from `MODRINTH.md` with source links, then the version uploads add the `ornithe` loader, the game versions, and the jars. To publish to a different project, or when the account has other projects, set the repository secret `MODRINTH_PROJECT_ID` (or the manual `project_id` input) to the project ID or slug.
4. After a live run uploads the versions, the workflow submits a draft project for Modrinth review.
5. Bump `version` in `gradle.properties`, add a `## <version>` section at the top of `CHANGELOG.md`, commit, and publish a GitHub Release.

Manual run inputs:

- `dry_run=true` builds the upload files and does not upload versions or change Modrinth. If `MODRINTH_TOKEN` is set, the log lists the token account and its projects.
- `create_project=true` creates the draft Modrinth project from `MODRINTH.md` when the token account has no project yet (live runs only).
- `project_id=<id-or-slug>` publishes to that Modrinth project for this run.

The publish workflow runs `./gradlew publishModrinthAll`, which uploads in order:

- Beta 1.7.3: version `1.0.0-mcb1.7.3`, game version `b1.7.3`, loader `ornithe`.
- 1.8.9: version `1.0.0-mc1.8.9`, game version `1.8.9`, loader `ornithe`.
- 1.12.2: version `1.0.0-mc1.12.2`, game version `1.12.2`, loader `ornithe`.

Each version also includes the matching sources jar, and is marked client-only. The version number comes from the Gradle `version` plus the Minecraft version, and the changelog comes from the first `## ` section of `CHANGELOG.md`. If the Modrinth token is missing, the publish tasks only dry-run and copy the upload files into `build/publishMods/`.

To publish from a local machine instead:

```bash
MODRINTH_TOKEN=... MODRINTH_PROJECT_ID=... ./gradlew publishModrinthAll
```

## Verified behavior

Checks run on this project:

- Unit tests on the merged build for all three ports: version loading/classification/order, settings persistence and fallback (including the online mode and BetaCraft authentication settings), saved-server storage and override lookup, host/port parsing (including IPv6), bridge arguments (including `--betacraft-auth`), address formatting, checksums, plugin extraction, Microsoft account index parsing, texture pack checksum handling, and runtime locator behavior.
- Integration tests that start real ViaProxy 3.5.1 (Beta 1.7.3 with the embedded Beta2Release plugin, and the 1.8.9/1.12.2 shared core), confirm the local bridge port becomes reachable, request a Microsoft device-code link and code, and cancel login. A live download test of ViaProxy 3.5.1 from GitHub passed with SHA-256 verification and reusable cache.
- A unit test confirming that with online mode on, native Beta 1.7.3 resolves through the bridge and reports a missing Microsoft account instead of connecting directly.
- Inspection of the built jars: accessor field names, redirect targets, and mixin method names are remapped to Ornithe Gen2 intermediary names; `fabric.mod.json` carries `1.0.0+mcb1.7.3`, `1.0.0+mc1.8.9`, and `1.0.0+mc1.12.2`; metadata, language files, license, and notices are included; the Beta 1.7.3 jar contains the embedded plugin and texture pack and the 1.8.9/1.12.2 jars do not.
- Beta 1.7.3 development client check at the default window size (854x480 window, GUI scale 2, 427x240) with online mode on and saved servers for `b1.7-b1.7.3` and `1.20.3-1.20.4`:
  - the General settings tab showed all six rows ("Save selected protocol version", "Auto-download ViaProxy bridge", "Online mode (Microsoft account)" On, "BetaCraft authentication" On, "Ignore packet translation errors", "Bridge start timeout"), the "Microsoft Account: Not Logged In" button, and the "Done" button, with no overlap or clipping;
  - the version selection screen footer showed "ViaProxy bridge: b1.7-b1.7.3", both globally and in the per-server picker for Native Beta;
  - the Servers screen showed the native `b1.7-b1.7.3` override in yellow as "Server version: b1.7-b1.7.3", and the Edit Server screen showed the yellow "ViaProxy bridge: b1.7-b1.7.3" hint.
- Other development client runs from earlier work on the same code base (before the General settings row, version-picker footer, compact settings layout, and native badge color changes in this release):
  - Beta 1.7.3: Title, version, settings, and servers screens rendered; a saved server with override `1.20.3-1.20.4` joined through the bridge; Beta2Release accepted the Beta 1.7.3 client and translated to 1.12.2 and then 1.20.3-1.20.4; a local dummy backend received a 1.20.3-1.20.4 handshake and login start; the Connect screen showed the ViaProxy ready status; the modern texture pack was installed and toggled in the resource manager; Microsoft login started and Cancel Login ended it.
  - 1.8.9 and 1.12.2 (Java 8 game runtime): Title, version, settings, and Multiplayer screens rendered with the `VFP`/`Version` buttons, footer version, and `VFP: 1.20.3-1.20.4` badge; joining a saved server with that override started ViaProxy on Java 21 and logged `[1.8.x <-> 1.20.3-1.20.4]` and `[1.12.2 <-> 1.20.3-1.20.4]`; a local dummy backend received a protocol 765 handshake and login start for both ports.
- The Modrinth publish tasks ran in dry-run mode without credentials, and again with dummy `MODRINTH_TOKEN`/`MODRINTH_PROJECT_ID` values plus `-PmodrinthDryRun=true`. Both runs produced the upload files (release jars identical to `build/libs`, plus sources jars) for all three versions, in order.
- The GitHub Actions Build workflow builds, tests, and uploads all three jars on pushes to `main`.

Not verified interactively: saving a server with text input in the running client, a full join and play session on a real remote server, completing Microsoft sign-in and joining a real online-mode server (including a BetaCraft-authenticated Classic server or a native Beta 1.7.3 online-mode server), the built production jars in an external launcher instance, and platforms other than Windows.

## License

GPL-3.0-only. See `LICENSE` and `THIRD_PARTY_NOTICES.md`. The ports keep the ViaFabricPlus license and attribution; version metadata, translations, and icon come from ViaFabricPlus. The Beta 1.7.3 jar embeds the Beta2Release plugin built from the GPL-3.0 ViaProxyBeta2Release project and the Backport Everything texture pack under its own license. ViaProxy is downloaded separately at runtime under its own GPL-3.0 license.
