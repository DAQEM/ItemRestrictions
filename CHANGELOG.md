# Changelog

All notable changes to Item Restrictions are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

Versions before 1.1.2 have no git tag; they are reconstructed from `gradle.properties` and the changelog kept at the time.

## [2.0.0-PR1] - 2026-12-16

Minecraft 1.20.1. Snapshot build, published to `https://maven.daqem.com/snapshots` only.

A restriction can declare a top-level `"required_mod": "jobsplus"` field. The loader skips the entire restriction when that mod is absent, before it parses any conditions.

### Added
- Added unit tests for merging restriction results, for skipping invalid restrictions one by one, for the restrictions in the config folder, and for syncing restrictions to the client.

### Changed
- Backported Item Restrictions `9.1.0-PR2` and `testmod` from Minecraft 1.21.1 to Minecraft 1.20.1 across Fabric and Forge (Java 17, Fabric API `0.92.13+1.20.1`, Fabric Loader `0.20.1`, Forge `47.4.29`, Parchment `2023.09.03`, Fabric Loom `1.10.5`, ModDevGradle `2.0.150`, Gradle `8.14.9`). All restriction types of 9.1.0-PR2 are kept.
- Forge replaces NeoForge: `itemrestrictions-forge` takes the place of `itemrestrictions-neoforge`, and the `com.daqem.itemrestrictions.neoforge` package is now `com.daqem.itemrestrictions.forge`.
- Updated upstream DAQEM library dependencies to Knot `2.0.0-PR2`, UILib `2.0.0-PR1`, YAMLConfig `2.0.0-PR1`, and Arc `2.0.0-PR1`.
- **Datapacks:** Minecraft 1.20.1 has no item components, so the items in `icon` and in conditions have a `tag` instead of `components`, such as `"tag": {"Potion": "minecraft:swiftness"}`. Restrictions stay in `data/<namespace>/itemrestrictions/restrictions`.
- Brewing restrictions also apply to the brewing recipes that other mods add through Forge's own registry.
- **Breaking for addons:** `ItemRestriction.Serializer` uses `FriendlyByteBuf` instead of `RegistryFriendlyByteBuf`, and the `StreamCodec` of Knot.
- **Breaking for addons:** `ItemRestrictionsFurnaceBlockEntity#itemrestrictions$getRecipe` returns a `Recipe` instead of a `RecipeHolder`, and its recipe check takes a `Container`.

## [9.1.0-PR2] - 2026-12-15

Minecraft 1.21.1. Snapshot build, published to `https://maven.daqem.com/snapshots` only.

### Changed
- Updated upstream DAQEM library dependencies to Knot `9.2.0-PR2`, YAMLConfig `9.1.0-PR3`, and Arc `9.2.0-PR3`.
- **Breaking for addons:** `RestrictionResult#merge` returns a new result instead of changing the result it is called on. Use its return value.

### Fixed
- Fixed restrictions taking over the types of other restrictions that matched at the same time, until the next reload.
- Fixed furnaces and brewing stands forgetting the player that last used them, when nothing else changed before the chunk was saved. Their smelting and brewing restrictions stopped working until a player opened them again.
- Fixed restrictions with an unknown condition type loading without that condition, which made them apply to more than they should. Such a restriction is now skipped with an error in the log.
- Fixed one restriction with a malformed condition stopping all data packs from reloading. Only that restriction is skipped now.

## [9.1.0-PR1] - 2026-12-15

Minecraft 1.21.1. Snapshot build, published to `https://maven.daqem.com/snapshots` only.

### Added
- Added a `publish-snapshot.yml` workflow, which publishes `-PR` versions from the `1.21.1-snapshot` branch to the DAQEM snapshot Maven.

### Changed
- Backported Item Restrictions `23.1.0` and `testmod` from Minecraft 26.4 to Minecraft 1.21.1 across Fabric and NeoForge (Java 21, Fabric API `0.116.19+1.21.1`, Fabric Loader `0.20.1`, NeoForge `21.1.268`, Parchment `2024.11.17`, Fabric Loom Remap `1.17.21`, Gradle `9.9.4`). All restriction types of 26.4 are kept, and restrictions without an `icon` still load.
- Updated upstream DAQEM library dependencies to Knot `9.2.0-PR1`, UILib `9.1.0-PR2`, YAMLConfig `9.1.0-PR2`, and Arc `9.2.0-PR2`.
- Brewing restrictions use the potion brewing of the level, as Minecraft 1.21.1 has no brewing recipes.
- The restriction message is drawn from `Screen#renderWithTooltip`, as NeoForge 21.1 does not call `Screen#render` for container screens.
- **Breaking for addons:** `Identifier` is `ResourceLocation` on Minecraft 1.21.1. Item Restrictions' own method names, such as `getIdentifier`, are unchanged.
- **Breaking for addons:** Minecraft 1.21.1 has no `ItemStackTemplate`, so the `ItemRestriction` constructor takes a nullable `ItemStack` as icon.
- **Breaking for addons:** `ItemRestrictionsScreen#renderCantCraftMessage` takes a `GuiGraphics`.

### Removed
- Removed `ItemRestriction#getIconTemplate`. Use `getIcon`, which returns an empty stack when the restriction has no icon.
- Removed `ItemRestrictionsBrewingStandBlockEntity#itemrestrictions$getQuickCheck`, as Minecraft 1.21.1 has no brewing recipes.

## [23.1.0] - 2026-12-13

### Added
- Added in-game tests (`mc-test`) for crafting, smelting, anvil, grindstone, enchanting, and smithing restrictions, for restrictions without an icon, for the restriction message shown on container screens, and for reloading restrictions with `/reload`.

### Changed
- Ported Item Restrictions and `testmod` from Minecraft 26.3 to Minecraft 26.4 across Fabric and NeoForge (Fabric API `0.169.4+26.4`, Fabric Loader `0.20.1`, NeoForge `26.4.0.31-beta`, NeoForm `26.4-1`, Fabric Loom `1.20.2`, Gradle `9.9.4`).
- Updated upstream DAQEM library dependencies to Knot `23.2.12`, UILib `23.1.0`, YAMLConfig `23.1.0`, and Arc `23.2.0`.
- Updated the `Screen` mixin that draws the restriction message for the new `extractRenderState` signature, which no longer takes the mouse position and partial ticks.
- Updated GitHub Actions branch triggers (`publish.yml` → `26.4`, `test.yml` → `26.4-dev`) and `settings.gradle` project name (`ItemRestrictions 26.4`).

### Fixed
- Fixed restrictions not being reloaded by `/reload` on NeoForge, through the Knot update.
- Fixed restrictions without an `icon` not being loaded. The icon is optional again.

## [22.1.1] - 2026-12-13

Minecraft 26.3.

### Fixed
- Fixed restrictions without an `icon` not being loaded. The icon is optional again.

## [22.1.0] - 2026-12-13

Minecraft 26.3.

### Added
- Added the missing GUI translations for the entity interaction restriction in all languages.
- Added an in-game test suite (`mc-test`) for Fabric and NeoForge.

### Changed
- Ported to Minecraft 26.3, including the brewing stand restriction, which now uses the brewing recipes Minecraft 26.3 introduced.
- Changed how lists of restriction types and conditions are written when restrictions are synced to the client.

### Fixed
- Fixed the translation keys of the messages for the entity and block interaction restrictions.

## [21.1.1] - 2026-12-13

Minecraft 26.2.

### Changed
- Updated Fabric Loom to `1.16.3` and Gradle to `9.6.1`, as Loom `1.15.5` can no longer resolve the Minecraft 26.2 libraries.

### Fixed
- Fixed restrictions without an `icon` not being loaded. The icon is optional again.

## [21.1.0] - 2026-07-30

Minecraft 26.2.

### Changed
- Ported to Minecraft 26.2.

## [20.1.3] - 2026-12-13

Minecraft 26.1, 26.1.1, and 26.1.2.

### Fixed
- Fixed restrictions without an `icon` not being loaded. The icon is optional again.

## [20.1.2] - 2026-06-15

Minecraft 26.1, 26.1.1, and 26.1.2.

### Changed
- Added Minecraft 26.1.2 to the supported versions.

### Fixed
- Fixed restriction types not being recognized when the system language is Turkish.

## [9.0.0] - 2026-05-22

Minecraft 1.21 and 1.21.1.

### Changed
- Switched the Minecraft 1.21 builds to the new version numbering.
- The Minecraft 1.21 builds are now also published to the DAQEM Maven repository.

## [20.1.1] - 2026-04-10

### Changed
- Updated Knot to `20.1.2` and Arc to `20.1.1`.

## [20.1.0] - 2026-04-08

### Changed
- Ported to Minecraft 26.1 and 26.1.1.
- Replaced Architectury with Knot.

## [19.1.0] - 2026-02-19

Minecraft 1.21.11.

### Changed
- Updated UILib, YAMLConfig, and Arc to `19.1.0`.
- Reworked the Gradle setup.

## [19.0.1] - 2025-12-21

### Fixed
- Fixed a server crash caused by a mixin loading a client-only class.

## [19.0.0] - 2025-12-20

### Added
- Added the `interact_entity` and `interact_block` restriction types.
- Added the `client_side` option to restrictions.
- Restrictions can now be added as JSON files in `config/itemrestrictions/restrictions`.
- Added the `excluded_restrictions` config option, which disables restrictions by their ID.
- Translations can now be added in `config/itemrestrictions/lang`.
- Added German, Spanish, French, Russian, and Simplified Chinese translations.
- Added GUI translations for every restriction type.

### Changed
- Ported to Minecraft 1.21.11.

### Removed
- Removed the debug config option.

## [1.3.5-1.21.6] - 2025-11-23

### Added
- Added GUI translations for every restriction type.

## [1.3.4] - 2025-10-10

Minecraft 1.21.6 to 1.21.8 (`1.3.4-1.21.6`) and Minecraft 1.21.9 (`1.3.4-1.21.9`).

### Fixed
- Fixed a server crash caused by network packets loading client-only classes.

## [1.3.3-1.21.9] - 2025-10-03

### Changed
- Ported to Minecraft 1.21.9.

## [1.3.3-1.21.6] - 2025-09-07

### Changed
- Ported to Minecraft 1.21.6, 1.21.7, and 1.21.8.

## [1.3.3-1.21.5] - 2025-07-11

### Changed
- Maintenance release without changes to the mod itself. The same release was made as `1.3.2-1.21.1` for Minecraft 1.21.1 and as `1.2.1` for Minecraft 1.20.1.

## [1.3.2-1.21.5] - 2025-03-29

### Fixed
- Fixed the IDs of restrictions, which included the folder and the `.json` file extension.

## [1.3.1-1.21.5] - 2025-03-28

### Changed
- Ported to Minecraft 1.21.5.

## [1.3.1-1.21.1] - 2025-02-23

### Fixed
- Fixed a `ClassNotFoundException` on NeoForge.

## [1.3-1.21.1] - 2025-02-18

### Changed
- Migrated the config to YAMLConfig.

## [1.2.3-1.21.1] - 2025-02-17

### Changed
- Replaced the access wideners with mixins.

## [1.2.2-1.21.1] - 2025-01-22

### Changed
- Added Minecraft 1.21.1 to the supported versions.

## [1.2.2-1.21] - 2024-09-14

### Added
- Restrictions are now synced from the server to the client.

## [1.2.1-1.21] - 2024-06-24

### Changed
- Ported to Minecraft 1.21.
- Disabled debug mode.

## [1.2] - 2024-03-24

Minecraft 1.20.1.

### Changed
- Updated Arc to `1.6`.
- The `icon` of a restriction is now optional.
- Restrictions in the `debug` namespace are only loaded when the debug option is enabled.

## [1.1.2] - 2023-12-31

### Changed
- Updated Arc to `1.4.1`.

### Removed
- Removed unused access wideners.

## [1.1] - 2023-10-31

### Added
- Added a config with a debug option.

### Changed
- Ported to Minecraft 1.20.1.

### Fixed
- Fixed a restriction applying when only one of its conditions was met, instead of all of them.

## [1.0] - 2023-09-20

Minecraft 1.19.2.

### Changed
- Updated Arc.

### Fixed
- Fixed a crash when a recipe is null.

## [0.2.2] - 2023-08-22

### Changed
- Updated Arc.

### Fixed
- Fixed the mixins not being loaded on Forge.

## [0.2.1] - 2023-07-20

### Fixed
- Fixed condition checking.

## [0.2] - 2023-07-13

### Added
- Added item icons to restrictions.

## [0.1] - 2023-07-12

### Added
- Initial version for Minecraft 1.19.2 on Fabric and Forge.
