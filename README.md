# Cobblemon: Carry On

Compatibilidad de Carry On con Cobblemon: carga tus propios Pokémon (sin duplicarlos) y bloques de Cobblemon permitidos.

## Supported versions

- Minecraft: 1.21.1
- Loaders: Fabric, NeoForge
- Mod id: `sf_cobblemon_carry_on`; current version(s): 1.0.7, 1.1.0

## Installation

1. Install the loader (and Fabric API on Fabric) for your Minecraft version.
2. Put the mod jar in the `mods` folder of the client and/or server.
3. TODO(Javi): list the required/optional dependency mods for this mod.

## Commands and permissions

No commands were found in the source.

## Building

Each loader folder is a Gradle project: run `./gradlew build` inside it. The jar is written to `build/libs/`.

Some of these projects compile against third-party jars kept outside the repository in `../../_libs/<loader>/`
(see the `files('../../_libs/...')` lines in `build.gradle`). They are not redistributed here: download the versions
named in `build.gradle` from Modrinth/CurseForge and put them in that folder before building.

## Links

- Issues and suggestions: https://github.com/SkyFrameworkTeam/SkyFrameworkMods-Issues/issues
- Discord: TODO(Javi): add the SkyFramework Discord invite.
- How this mod was made (AI assistance): [AI_DISCLOSURE.md](AI_DISCLOSURE.md)
- Design notes: [DESIGN.md](DESIGN.md)

