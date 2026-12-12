# Changelog — Cobblemon: Carry On

## Fabric 1.0.7 / NeoForge 1.1.0 (Minecraft 1.21.1)

### Added
- **Hug pose**: carried Pokémon are now held in a hug against the chest, with both arms around them, instead of at
  waist height with straight arms.
  - Third person and other players: both arms reach forward and bend inwards, and the sleeve layer follows.
  - First person: both arms are drawn holding the Pokémon at the bottom of the screen (Carry On hides the hands by
    default).
  - The Pokémon is centred on the chest, slightly raised and facing outwards.
- **Automatic scale**: large Pokémon are shrunk so they fit between the arms. They no longer clip into the player,
  block the camera or reach the shoulders. The limit is lower when a shoulder Pokémon is present.
- **Walk sway** (optional): a light bob and roll of the carried Pokémon and the arms while walking.
- **Breathing** (optional): a subtle breathing animation on the carried Pokémon.
- New client options in `config/sf_cobblemon_carry_on.json`: `hugPose`, `hugOffsetX`, `hugOffsetY`, `hugOffsetZ`,
  `hugMaxScale` (0.05–2), `hugWalkSway`, `hugBreathing`.

### Changed
- The config file is now rewritten on load with every key and its comment. Existing values are kept, so older configs
  get the new options automatically. If the file can't be parsed, defaults are used and the file is left untouched.

### Compatibility
- Only applies to Pokémon. Other entities, blocks, and Carry On scripts with their own render keep Carry On's
  original look.
- Swimming, elytra flight and sleeping fall back to Carry On's pose.
- Purely visual and client-side. No new packets; server behaviour (owner lock, pickup and drop, no duplication) is
  unchanged.

## Earlier versions
- Carry your own Pokémon (and optionally wild ones) and selected Cobblemon blocks with Carry On, without duplication.
- Fixed carried Pokémon rendering as the wrong species, form or shiny state.
