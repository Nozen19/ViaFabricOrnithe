# Third-Party Notices

ViaFabricPlus for Minecraft Beta 1.7.3, 1.8.9 and 1.12.2 (Ornithe) is licensed under GPL-3.0-only. See `LICENSE` for the full license text. Each jar also contains `LICENSE_viafabricplus`.

The Beta 1.7.3 jar bundles the ViaProxyBeta2Release plugin and the Backport Everything texture pack and uses OSL. The 1.8.9 and 1.12.2 jars do not bundle those works and do not use OSL.

The project includes or uses the following third-party works:

## ViaFabricPlus

- Project: ViaFabricPlus
- Source: https://github.com/ViaVersion/ViaFabricPlus
- License: GPL-3.0-only
- Use in these ports: project identity, mod id and package conventions, version metadata (`version-metadata.json`), language strings (`en_us.json`), icon (`icon.png`), and the design of the version selection and settings screens.

## ViaProxyBeta2Release (Beta 1.7.3 jar only)

- Project: ViaProxyBeta2Release
- Source: https://github.com/ViaVersionAddons/ViaProxyBeta2Release
- Authors: RK_01 and outofmem13
- License: GPL-3.0 (see the project's `LICENSE`)
- Use in this port: built from upstream source and embedded at `assets/viafabricplus/bridge/ViaProxyBeta2Release-1.0.0.jar`.
- SHA-256: `a532015b631d08d340ca63f809ba97a0162ef52c7d6b8ba0c6ecd3fbed81e71a`
- The project implements the Beta2Release proxy concept by DirtPowered: https://github.com/DirtPowered/Beta2Release

## Backport Everything (Beta 1.7.3 jar only)

- Project: Backport Everything
- Source: https://github.com/backporteverything/Backport-Everything
- Author: samfortyseven
- License: Creative Commons Attribution-ShareAlike 4.0 International (CC BY-SA 4.0) for original content. Vanilla Minecraft assets remain © Mojang Studios and are not licensed under CC BY-SA 4.0. Files from Qwuiblington's "actually correct 1.14 texture backport" are public domain; OptiFine model files are included with permission (see the pack's `CREDITS.txt`).
- Use in this port: the Beta 1.7.3 pack (`Backport Everything b1.7-b1.7.3.zip`, 1.21.11 textures) is bundled at `assets/viafabricplus/textures/BackportEverything-b1.7-b1.7.3.zip` and copied at runtime into the instance's `texturepacks` folder as `ViaFabricPlus-Modern-Textures.zip`.
- SHA-256: `f6b890b76e740eba0efbe241f4fa8ae545665a074afea80b52c374e17a367062`
- License and credits are also bundled at `assets/viafabricplus/textures/LICENSE_BackportEverything.txt` and `assets/viafabricplus/textures/CREDITS_BackportEverything.txt`.

## ViaProxy

- Project: ViaProxy
- Source: https://github.com/ViaVersion/ViaProxy
- Release used: v3.5.1, https://github.com/ViaVersion/ViaProxy/releases/download/v3.5.1/ViaProxy-3.5.1.jar
- License: GPL-3.0
- Use in these ports: not bundled. Downloaded at runtime from the official GitHub release into the user's config directory, after which its SHA-256 is checked. It translates connections between the native client version (Beta 1.7.3, 1.8.x, or 1.12.2) and the selected server version.
- SHA-256 of ViaProxy-3.5.1.jar: `d2e5a69bea90e3b5d9e1c8be182070f9af22b008d1ba2ddae998bd3961be660c`
- ViaProxy bundles ViaVersion, ViaBackwards, ViaRewind, ViaLegacy, ViaBedrock, ViaAprilFools, and their dependencies under their respective licenses.

## Ornithe Standard Libraries (OSL, Beta 1.7.3 jar only)

- Project: Ornithe Standard Libraries
- Source: https://github.com/OrnitheMC/ornithe-standard-libraries
- License: Apache-2.0
- Use in this port: runtime dependency, not bundled. The mod uses the OSL entrypoints API (`osl-entrypoints`).

## Fabric Loader (1.8.9 and 1.12.2 jars)

- Project: Fabric Loader
- Source: https://github.com/FabricMC/fabric-loader
- License: Apache-2.0
- Use in these ports: runtime dependency, not bundled. The mod declares a dependency on Fabric Loader and uses its `ClientModInitializer` entrypoint and config directory API.

## Ornithe Gen2 toolchain and mappings

- Project: OrnitheMC Ploceus / Ornithe Maven
- Source: https://github.com/OrnitheMC/ploceus and https://github.com/OrnitheMC/ornithe-maven
- License: toolchain and mappings under their respective licenses (including Apache-2.0 and the Minecraft mappings terms)
- Use in these ports: build-time toolchain and mappings only; not redistributed in the mod jar. Minecraft is © Mojang Studios and is not included.

## Test-only dependencies

- JUnit Jupiter 5.11.4 (Eclipse Public License 2.0) and JUnit Platform Launcher 1.11.4 are used only for the test suite and are not included in the mod jar.
