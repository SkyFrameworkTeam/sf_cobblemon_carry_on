# Design — Cobblemon: Carry On

This file only contains what is recorded in the code and in my project notes. Sections marked TODO are for me to write.

## Why this mod exists (the problem it solves on my server)

TODO(Javi): explain what was missing on your server and why you wanted it.

## Key design decisions

- Lets Carry On pick up your own Pokémon (and optionally wild ones) and some Cobblemon blocks, which Carry On blacklists by default.
- Your own Pokémon is never recreated from NBT on drop: the real party Pokémon is sent out again, so it can't be duplicated.
- Client fix: Carry On recreated the entity from NBT every frame and Cobblemon's client codec failed, showing a random species; the mod now builds it with the server codec and caches it.
- Hug pose (2026-12): the carried Pokémon is held against the chest with both arms; purely visual and configurable.

## Permissions

No commands. TODO(Javi): describe any other permission rules (owner checks, claims, config).

## Naming and versioning

- Naming: every SkyFramework mod starts with `sf_` (project folder, mod id and jar name). Rule set on 2026-10-28.
- Versioning: every real build (`build`/`jar`/`remapJar`) bumps the patch number of `mod_version` in `gradle.properties` before compiling, so every jar has a unique version.
- Jar names follow `sf_<id>-<loader>-<minecraft>-<version>.jar` in the newer mods.

## More detailed notes

- [NOTAS.md](NOTAS.md) (working notes, in Spanish)
- [README.md](README.md)
