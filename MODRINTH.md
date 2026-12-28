# ViaFabricPlus Ornithe

Unofficial ports of [ViaFabricPlus](https://github.com/ViaVersion/ViaFabricPlus) for Minecraft Beta 1.7.3, 1.8.9, and 1.12.2 on the Ornithe Gen2 toolchain. Each Minecraft version has its own jar and uses the same `viafabricplus` mod id and package.

## Versions in this project

| Minecraft | Jar | Loader | Java |
| --- | --- | --- | --- |
| Beta 1.7.3 | `viafabricplus-1.0.0+mcb1.7.3.jar` | Ornithe Gen2, Fabric Loader, OSL | 21 |
| 1.8.9 | `viafabricplus-1.0.0+mc1.8.9.jar` | Ornithe Gen2, Fabric Loader | 8+ |
| 1.12.2 | `viafabricplus-1.0.0+mc1.12.2.jar` | Ornithe Gen2, Fabric Loader | 8+ |

Choose the Modrinth version entry for your Minecraft version.

## Features

- Version selection screen with favorites and tabs for Modern, Legacy, Beta, Alpha, Classic, April Fools, and Auto versions.
- Per-server version overrides: the Beta 1.7.3 port has its own saved-server screen; the 1.8.9 and 1.12.2 ports add a `Version` button to the vanilla multiplayer screen.
- Local [ViaProxy](https://github.com/ViaVersion/ViaProxy) 3.5.1 bridge for cross-version play. The Beta 1.7.3 jar embeds the ViaProxyBeta2Release plugin and a modern texture pack (Backport Everything).
- Online mode: log in with a Microsoft account in game and let ViaProxy authenticate bridged connections. A BetaCraft authentication setting handles online-mode Classic servers.
- Settings for bridge download, timeouts, memory, textures (Beta 1.7.3), and more.

## Requirements

- Ornithe Gen2 profile with Fabric Loader for the matching Minecraft version. Beta 1.7.3 also needs OSL.
- Java 21 for Beta 1.7.3, Java 8+ for 1.8.9 and 1.12.2.
- Java 17+ for ViaProxy. ViaProxy 3.5.1 is downloaded from its official GitHub release on first bridge use and verified by SHA-256, or can be placed in `config/viafabricplus/bridge/`.
- Client side only. Internet access on first bridge use.

## Online mode limits

- Bridged online-mode connections use modern Microsoft session authentication in ViaProxy. Old servers that only accept legacy authentication are not expected to work. BetaCraft authentication in ViaProxy 3.5.1 applies to Classic servers.
- Native 1.8.9 and 1.12.2 connections use the vanilla client session. Native Beta 1.7.3 connections use the bridge when online mode is on.

## Source and credits

- Source code, issues, and build instructions: [Nozen19/ViaFabricOrnithe](https://github.com/Nozen19/ViaFabricOrnithe)
- Based on [ViaFabricPlus](https://github.com/ViaVersion/ViaFabricPlus) by the ViaVersion team and contributors.
- Uses [ViaProxy](https://github.com/ViaVersion/ViaProxy), [ViaProxyBeta2Release](https://github.com/ViaVersionAddons/ViaProxyBeta2Release), and [Backport Everything](https://github.com/backporteverything/Backport-Everything).
- License: GPL-3.0-only. Third-party notices are in the repository (`THIRD_PARTY_NOTICES.md`).
