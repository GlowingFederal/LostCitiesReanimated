# Changelog

## Unreleased

- Superflat worlds open and generate normally when a Lost Cities overlay is configured or the `lc_flat` world type is selected.
- Added `spotlessCities` to generate intact cities without ruins, rubble, explosion craters or debris across all profiles.
- With `spotlessCities` enabled, caves, ravines and lakes no longer cut into newly generated city structures or transportation routes.
- Added `permanentNight` to keep dedicated Lost Cities dimensions at midnight while the Overworld and other dimensions keep their usual cycles.
- Building vines use valid wall attachments and cover the full building edge. Spotless Cities skips this vine pass.

### 2026-12-12 03:40 — Legacy world generation and architectural palettes

- Biosphere and Space generate solid ground, biome surfaces and glass shells without using part-carving markers as terrain. [#6](https://github.com/GlowingFederal/LostCitiesReanimated/issues/6)
- Minecraft 1.12.2 resolves the native mansion and monument placement query by its mapped name, including under Cleanroom. [#5](https://github.com/GlowingFederal/LostCitiesReanimated/issues/5)
- The Chisel profile uses concrete and finished marble from legacy Chisel and GTNH Chisel on 1.7.10. It retains the original colored concrete patterns on 1.12.2. [#4](https://github.com/GlowingFederal/LostCitiesReanimated/issues/4)
- Added an opt-in Underground Biomes Constructs masonry palette for 1.7.10 with matching blocks, slabs, stairs and walls. [#3](https://github.com/GlowingFederal/LostCitiesReanimated/issues/3)
