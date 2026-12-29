# Changelog

All notable changes to Item Restrictions are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

Versions before 1.1.2 have no git tag; they are reconstructed from `gradle.properties` and the changelog kept at the time.

## [23.3.0] - 2026-12-29

### Changed
- Requires Arc `23.4.0` or later.

### Fixed
- A condition that throws while it is checked no longer breaks the guarded action or restricts the item. The rule is disabled with a warning that names it and the condition, and stays inactive until the next reload. `ItemRestriction.hasFailed()` reports it.
- A client that cannot read a synced rule, for example because one of its condition types is only registered on the server, now drops that rule with a warning instead of disconnecting. The rule list packet now length-prefixes each rule, so update clients and servers together.

## [23.2.0] - 2026-12-29

### Added
- Indexed restrictions by item and by item tag, using live tags, with an ordered fallback for rules that match items dynamically. The snapshot is rebuilt on every reload.
- Query API on `ItemRestrictionManager`: applicable restrictions for an action, requirements and unlocks for an item, rules unlocked by a reference, and visible rules for a player. `ItemRestriction.getTargets` lists the items a rule names. Requirement previews use Arc's `ConditionEvaluator` and have no side effects. See the [integration guide](INTEGRATION.md).
- `RestrictionUnlocks`, through which optional integrations such as Questlines can hide restrictions and supply references to whatever unlocks them, without a dependency in either direction.
- Item tooltips that list the restricted actions, what unlocks the item and, with Shift, its conditions. Extension hooks and per-kind openers are in `RestrictionTooltips`, and the "Open What Unlocks the Hovered Item" key (default `O`) opens a reference. A new client config can turn the tooltips off.
- Unit and in-game tests for unknown conditions, the index, visibility, the queries, tooltips, resync and reload, on both loaders.

### Changed
- Each player is now sent only the restrictions they may see. Rules with `"client_side": false` are no longer sent to clients at all. The integrated server keeps its own index, separate from the one the client receives.
- Restriction results are merged without changing the rules they come from, and each condition is evaluated once per check.
- Requires Arc `23.3.0` or later, Knot `23.4.0`, UILib `23.2.0`, and YAMLConfig `23.3.0`.

### Fixed
- A rule with an unknown condition type, including one nested in an `arc:or` or `arc:and` group, no longer applies to every player. The whole rule is disabled with a warning that names the rule and the condition, and the other rules stay active. A rule with an explicitly empty `conditions` list still applies unconditionally.
- Client-side restrictions are cleared when leaving a server.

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

## [20.1.4] - 2026-12-13

Minecraft 26.1, 26.1.1, and 26.1.2.

Version 20.1.3 has the same fix, but was only published to the DAQEM Maven repository.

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
