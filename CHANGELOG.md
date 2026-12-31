# Changelog

All notable changes to **NeroLogistics** are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Fixed

- For contributors: `tools/launch.py`, which the Run, Debug and Server tasks use, also starts on Python 3.8.

## [0.21.0] - 2026-12-28

### Changed

- Block textures have new, slightly brighter shading. Every block keeps its own colours. The clear
  tubes and glowing flow of ducts and cables, the glow of Freight Track and the Train Station's screen are unchanged.
- Requires Neroland Core 1.39.2.
- For contributors: block textures are finished by `tools/neroland_style.py` (`--check`).
- For contributors: the Run, Debug and Server tasks in the workspace now build the Neroland mods they need before the game
  starts, through `tools/launch.py`, and the Fabric jars Gradle asks for whichever loader you start. They also cover
  Minecraft 26.4.1.

## [0.20.0] - 2026-12-27

### Added

- Colonies can trade by train. When a Train Station stands on the ground of each of two colonies, a trade lane between
  them can send its goods from one station to the other, with Freight Track or without it. This needs a version of
  NeroColonies with trade lanes.
- On track, colony goods ride a Freight Train you can watch. It takes the same time and holds as much as any other train,
  and it waits at broken track the same way.
- Colony goods stay apart from yours. They never enter a station's buffer, and they wait at the other end until the colony
  collects them. If a station at either end is gone when the train arrives, the goods go back to the sender.
- With NeroColonies installed, the Train Station's tooltip mentions colony trade, and the Track Gauge shows how many colony
  loads are on their way to or from a station.
- The server setting `colonyFreight` turns this off. It is on by default.

### Changed

- Requires Neroland Core 1.39.0.
- Updated the Neroland build plugins to 0.6.3.
- Stations in worlds from older versions become known to colonies the first time someone is near them.

## [0.19.1] - 2026-12-26

### Changed

- Requires Neroland Core 1.38.1.
- Updated the Neroland build plugins to 0.6.2.
- Builds against Nerospace 2.23.1 and NeoForge 26.4.1.7-beta.

### Fixed

- The hint on the Drone Port screen no longer runs over the slots and out of the panel.
- The item, fluid and network hooks are looked up while the game starts. Before, the first lookup could happen in the
  middle of play and stop a server whose mod files had been replaced while it was running.

## [0.19.0] - 2026-12-26

### Added

- Freight Track, which shapes its own curves and slopes as you lay it, and Track Junctions, where lines branch and cross.
- Freight Trains. When track joins a load station to an unload station, a locomotive and its cargo cars carry the haul:
  up to 54 stacks a trip instead of 27, twice as fast, over up to 8,192 blocks of track. The crates on the cars show how
  full the train is.
- A train stops at broken track and waits up to 2 minutes for a repair, then its cargo finishes the trip by timer.
- The Track Gauge: use it on a station to read the length of its route or the spot where the track is broken, or on two
  pieces of track to measure between them.
- Server settings `trackedTicksPerBlock`, `trackedBulkPerTrip`, `trainWaitTicks`, `showTrains` and `maxVisibleTrains`.
- Trains on the map follow their track, and a waiting train shows as stalled.
- The NeroLink module shows the trains near you (schema 3).
- A railway in the demo world, and a train line in `/nerologistics gallery`.

### Changed

- The Train Station has a new model, with a loading arm that moves when a haul leaves. Stations and hauls without track
  work as before.
- Create's contraptions leave Freight Track and Track Junctions where they are.
- Requires Neroland Core 1.38.0.
- Builds against Nerospace 2.22.0.

### Fixed

- Delivery drones no longer have a white outline on Minecraft 26.3 and newer.
- Crash reports no longer blame NeroLogistics for another mod's broken mixin.

## [0.18.0] - 2026-12-25

### Added

- Crafting on request. The Storage Terminal and the Wireless Terminal have a Craft tab: pick an item, see the whole plan
  and what is missing, press Start, and the network makes it, parts included. Needs a Network Controller, which keeps
  up to 8 orders.
- Pattern Cards and the Pattern Encoder, which writes a recipe onto a card.
- The Machine Link: clamp it on a furnace or any machine with an inventory and orders can use that machine.
- Nine card slots in the Pattern Crafter. Its pattern stays as a standing order.
- Server settings `enableCraftingRequests`, `craftingMaxJobs` and `craftingJobTimeoutTicks`.
- The NeroLink module shows what nearby networks can make and their running orders, and lets you place an order while you are
  in the game and near the network (schema 2).
- A crafting stop in the demo world, and the new blocks and items in `/nerologistics gallery`.

### Changed

- A Pattern Crafter's standing order must now be a real crafting recipe. The crafter works out the result by itself, uses
  exactly the items in the grid, and gives back leftovers such as empty buckets. A crafter whose old pattern is not a
  real recipe stops.
- Requires Neroland Core 1.37.4.
- Builds against Nerospace 2.21.1 and NeroEconomy 0.15.0.

### Fixed

- Breaking a Drone Port drops its drones and upgrades.
- On Minecraft 1.21.4 and older, breaking a buffer, item storage, Pattern Crafter, drone, train or cargo block drops what
  it holds.

## [0.17.0] - 2026-12-24

### Added

- A NeroLogistics exhibit in Neroland Core's demo world (Singleplayer, Nero Mods Demo) on Minecraft 26.3 and newer:
  drone ports flying goods across the path, a storage network with a terminal, a Pattern Crafter workshop and sorting
  ducts, each with a short sign.

### Changed

- Requires Neroland Core 1.37.3.
- Builds against NeroEconomy 0.14.1.
- Updated the Neroland build plugins to 0.6.1.
- Updated NeoForge, Forge and Fabric API to their latest builds.
- Crash reports name two tags differently (mc_side and build), because Sentry reserves the old names.
- Rewritten store page description: shorter, current, with a first-hour guide.

### Fixed

- The NeroLink module reports the real mod version instead of 0.7.0-beta.1.
- The creative inventory no longer crashes when a Forge client joins a server without NeroLogistics.
- Item and fluid counts in the Storage Terminal no longer run into each other.

## [0.16.0] - 2026-12-20

### Added

- Minecraft 26.4.1 on NeoForge, Fabric and Forge.

### Changed

- The Minecraft 26.4 builds now declare 26.4 only; 26.4.1 has its own builds.
- Requires Neroland Core 1.37.0.
- Updated NeoForge for 26.4 to 26.4.0.34-beta and Forge for 26.4 to 26.4-67.0.8.
- Updated the Neroland build plugins to 0.6.0.

## [0.15.2] - 2026-12-17

### Added

- Gallery images in `art/gallery/`, taken by the new `captureGallery` Gradle task (a Fabric 26.4 client game test that
  builds the gallery scene and saves 1920x1080 screenshots; see `art/gallery/README.md`).

### Changed

- Builds against Neroland Core 1.35.2, NeroEconomy 0.13.2, Nerospace 2.19.3. Neroland Core 1.35.2 or newer is now required.

### Fixed

- Storage Terminal: the "Inventory" label has its own row under the sort buttons instead of overlapping them, and
  the search hint fits its box.

## [0.15.1] - 2026-12-14

### Changed

- Build: Gradle 9.9.4 and the Neroland convention plugins 0.5.0 (Stonecutter 0.10.1, Fabric Loom 1.20.2,
  ForgeGradle 7.0.42).
- Dependencies: NeoForge 26.4.0.31-beta, Forge 26.2-65.1.8, Neroland Core 1.35.1, Nerospace 2.19.0, Fabric API
  0.155.5+26.1.2, Fabric API 0.161.2+26.2, Fabric API 0.169.4+26.3, Fabric API 0.169.4+26.4, Sentry 8.68.0.
- CI: every GitHub Action now follows its latest major tag, so fixes and minor updates arrive without a change here.
- Tooling: markdownlint 0.42.2 for the local Gradle helper server.

## [0.15.0] - 2026-12-12

### Added

- Drone Port: hovering an empty upgrade slot shows which modules the machine accepts (the Hyperspeed Card).

### Changed

- Requires Neroland Core 1.35.0.
- Dependencies: NeoForge 26.4.0.24-beta, Nerospace 2.17.1 (optional), NeroEconomy 0.13.1 (optional).

## [0.14.1] - 2026-12-11

### Fixed

- Fabric 26.4: the game crashed while creating or loading a world, because the `/nerologistics` command used a check
  that Minecraft 26.4 no longer accepts. The command now checks that it was run by a player when it runs.

### Changed

- Dependencies: Nerospace 2.16.0 (optional), NeoForge 26.4.0.19-beta, Forge 26.4-67.0.4.

## [0.14.0] - 2026-12-11

### Changed

- The Configurator is now Neroland Core's shared one (`nerolandcore:configurator`), the same wrench every Nero mod's
  machines answer to. It still sets duct faces, opens the face panel, cycles a Rocket Cargo Port's shipping class and
  launch schedule and reads a device's power, exactly as before. NeroLogistics no longer registers its own
  Configurator item, recipe or texture. Existing NeroLogistics Configurators turn into Core's when the world loads.
- The Auto-Crafter is now called the **Pattern Crafter**. Its id (`nerologistics:auto_crafter`), recipe and
  behaviour are unchanged, so placed crafters and their patterns stay as they are.
- `/nerologistics gallery` shows Core's Configurator in the item row.
- Store page: drop the out-of-date alpha and beta labels.
- Store page: the NeroLink app is out of beta, so the description now links to the app instead of the beta sign-up.
- Dependencies: Neroland Core 1.33.0 (required for the shared Configurator), NeoForge 26.4.0.16-beta, Forge
  26.4-67.0.2; optional Nerospace 2.15.2 and NeroEconomy 0.12.1.

## [0.13.2] - 2026-12-10

### Fixed

- Crash reporting could crash the game. When another mod logged an error whose exception chain loops back on
  itself (an exception suppressed by its own cause), NeroLogistics' log listener followed the loop until the stack
  overflowed, and the logging call that should only have reported the error threw instead. The listener now walks
  each chain once, stops after 64 exceptions, and never lets a failure of its own reach the code that was logging.
- The check that skips other mods' mixin failures stops after 32 causes, so a looping cause chain cannot hang it.

### Changed

- Dependencies: Neroland Core 1.31.1.
- Build: the main development target is now Minecraft 26.4 (settings plugin 0.4.0); older lines are backports.

## [0.13.1] - 2026-12-10

### Fixed

- The 16B Fluid Cell recipe now has Redstone at the bottom centre, so it no longer clashes with the NeroTech Process Tank.

### Changed

- Optional NeroEconomy pin raised to 0.12.0.

## [0.13.0] - 2026-12-08

### Added

- Minecraft 26.4 on NeoForge, Fabric and Forge.
- The code is updated for the Minecraft 26.4 API (block sound sets, menu slot sections, the new screen, command permission and client registry calls).

### Changed

- Dependencies: Forge 26.4-67.0.0, NeoForge 26.4.0.4-beta, Fabric API 0.169.3+26.4, Neroland Core 1.31.0, Forge 26.2-65.1.7, Forge 26.3-66.1.11, JEI 29.54.0.123 (26.1.2), JEI 31.25.0.136
  (26.3), NeroEconomy 0.11.0, Nerospace 2.13.0, the Neroland convention plugins 0.3.0.

## [0.12.0] - 2026-12-05

"Flow Lines."

### Added

- **Flow lines on the map** (Neroland Core 1.27.0 map API; drawn by a map mod such as NeroMaps, nothing drawn by
  NeroLogistics itself). A train haul in transit is a directed line on the "Train stations nearby" layer, from its
  load station to its unload station; a delivery drone in the air is a directed line on the "Drone ports nearby"
  layer, from its home port or drone hub to its target. Both are flowing: NeroLogistics only holds a route while
  something moves along it, so there is no idle or stalled route to draw. Nearby only, like the layers: a line is
  drawn only when both of its ends are within 64 blocks of the online viewer, in their dimension. Several drones on
  one run draw one line. Read from the in-transit queue and the drones already loaded near the viewer; never loads
  a chunk, stores nothing and carries no name, UUID or player position. Wiki page `Maps.md`.
- Create compatibility (data only): ducts, cables, the Network Controller, Drive Bays, Drone Ports, Wireless Cargo
  Terminals, Train Stations and the Rocket Cargo Port are in Create's `create:non_movable` block tag
  (`data/create/tags/block/non_movable.json`), so a Create contraption cannot move a block that a network, channel
  or shipment knows by its position. No dependency on Create; the tag is only read when Create is installed (Create
  for Minecraft 1.20.1 on Forge and Fabric, 1.21.1 on NeoForge). Wiki page `Create-Compatibility.md`.

### Changed

- Dependencies: Neroland Core 1.27.0 (map lines); optional Nerospace 2.11.0 and NeroEconomy 0.10.0; NeoForge,
  Forge 26.3 and Fabric API patch updates on their Minecraft lines.

## [0.11.0] - 2026-12-04

"Sorting Depot."

### Added

- **The Sorting Depot**, a colony building for NeroColonies 1.0.0 or later (data only: NeroLogistics has no Java or
  manifest dependency on NeroColonies, and the files are read only when it is installed). Three levels under
  `data/nerologistics/nerocolonies/blueprints/` (`sorting_depot_1` to `_3`, Settled, Growing, Growing), built of
  Neroland Core metal and glass. A Universal Duct spine runs under the floor; a Network Controller, Storage
  Terminals and the colony's own storage boxes stand on it, so a terminal shows and moves the colony's goods.
  Level I: a controller, a terminal and a Colony Depot. Level II adds two Storage Crates, a Drive Bay and two
  Network Modules. Level III adds a third crate, a second Drive Bay, a second terminal and two more modules. A
  level's fittings stand on the same cells in the level above, so an upgrade keeps them.
- `tools/gen_colony_blueprints.py` (standard library only) writes and checks them; `--check` fails on drift.
- `ColonyBlueprintsTest` checks the files against NeroColonies' mod-building rules and the depot's network
  layout; `SharedBackingTest` covers the shared-window grouping below.
- Wiki page `Colony-Sorting-Depot.md`.

### Fixed

- Storage index: read-through containers (chests, warehouses, other mods' inventories) were only re-read after
  the network itself moved items in or out of them, so changes made by hoppers, players or machines never showed
  in a terminal until the conduit line changed. They are now re-read on the documented cooldown
  (`storageIndexRefreshTicks`, default 20). The first-scan check overflowed.
- Storage index: two blocks that are doors onto one shared store (for example two NeroColonies storage boxes of
  the same colony) are counted once, not twice, and simulated inserts and extracts ask only the first of them.
- Ducts: a source no longer "moves" items into another door onto its own goods, which reshuffled slots every
  tick; each source now resolves its container sinks once per pass instead of once per slot.
- Ducts: a chest, machine or storage placed beside an existing duct is indexed at once; before, the network's
  endpoint and storage-index caches were dropped only when the duct line itself changed.

### Notes

- Nothing gates a NeroLogistics block, recipe or item. The blocks in the building work exactly as they do
  anywhere else.
- `/nerologistics gallery` is unchanged: no block or item was added. The Sorting Depot is shown in NeroColonies'
  own gallery, in its mod-building district.

## [0.10.2] - 2026-12-03

### Changed

- Build: the Gradle scripts use neroland-gradle 0.2.0. Maven Central dependencies are fetched through Google's
  mirror first, so release builds stall less often when Maven Central is slow (`-Pneroland.centralMirror=false`
  turns the mirror off).
- The GitHub wiki copy of each page now opens with a link to the same page on nerolandmc.net (wiki publish workflow only; the mod is unchanged).

## [0.10.1] - 2026-12-02

### Changed

- Build: the Gradle scripts now apply the shared Neroland convention plugins (`za.co.neroland.*` from
  neroland-gradle) and keep only what NeroLogistics does differently.

### Fixed

- Minecraft 26.x jars now name an upper Minecraft bound (`[26.3,26.4)` on NeoForge, `>=26.3 <26.4` on Fabric), so a
  jar no longer loads on the next Minecraft line.
- Forge: the `forge` dependency in `mods.toml` is floored at the Forge build the jar compiles against, instead of
  the major version only.
- Forge: the bundled Sentry SDK is 8.64.0, the version the code compiles against (was 8.45.0).
- Forge 1.20.x: the mixin config is now named in the jar manifest and gets its refmap, as on the other loaders.

## [0.10.0]

### Added

- Minecraft 1.21.3, 26.1 and 26.1.1 on Fabric, Forge and NeoForge.
- Minecraft 1.20.2 and 1.20.3 on NeoForge (20.2.93 and 20.3.8-beta).

### Fixed

- Build: a comment-only root `build.gradle.kts` is back so Dependabot's Gradle updates work again; Gradle never
  evaluates it.

## [0.9.3] - 2026-12-01

### Changed

- Build: every Gradle script is now Kotlin DSL (`settings.gradle.kts`, `stonecutter.gradle.kts` and each loader's
  `build.gradle.kts`). The conversion is one to one: the jars, their contents and the build tasks are unchanged.
  The unused root `build.gradle` is gone.

## [0.9.2] - 2026-11-30

### Added

- Duct and cable tooltips say what each one carries and what it does not: the Universal Duct carries items and
  fluids, the Item Duct only items, the Fluid Duct only fluids, and the Energy Cable only power. They also point
  to the Configurator for setting faces. An Item Duct or Energy Cable placed against a fluid machine connects
  visually, but never moves fluid.

## [0.9.1]

### Added

- Fabric supports Minecraft 1.20 through 1.20.6. Forge supports 1.20 through 1.20.4 and 1.20.6. NeoForge supports 1.20.4 through 1.20.6, with the Forge jar for legacy NeoForge 1.20.1.
- Use the matching Neroland Core build at version 1.24.0 or newer (below 2.0).
- The Auto-Crafter recipe uses a dropper on Minecraft 1.20.x.

- A six-face configuration panel for ducts and Energy Cables. Right-click with an empty hand or
  sneak-use a Configurator to change any face while adjacent containers stay in place.
- Per-face fluid filters for Universal and Fluid Ducts. Use a filled bucket as a sample to allow
  its fluid through the face. The bucket and its contents stay in your inventory.
- Adjacent Nerospace Universal Pipes can exchange items and fluids with ducts and energy with
  Energy Cables. The connection respects the configured modes and filters.
- Energy Cables show recent network throughput in NE/t. Sneak-use a Configurator on a powered
  logistics device to see its stored energy and recent consumption.

### Changed

- Configurators from NeroLogistics, Nerospace and NeroTech can all configure logistics conduits.
  The NeroLogistics Configurator also handles basic pipe and machine face controls in those mods.
- Requires Neroland Core 1.24.0 or a newer 1.x release.

### Fixed

- Newly placed logistics devices turn their front texture toward the player.
- The Universal Duct has a distinct crafting recipe from the 1k Item Cell. It still yields eight ducts.

## [0.9.0] - 2026-11-24

### Added

- Minecraft 1.20.5 on Fabric and 1.20.6 on Fabric, Forge and NeoForge.

### Changed

- Requires Neroland Core 1.23.0 or newer.

## [0.8.0] - 2026-11-22

### Added

- NeroLogistics' data is part of Neroland Core's `/neroland data exportme`: your shipment attribution and opt-out, quest perks and saved cell preset, and loaded rocket cargo ports that name you. Built in memory, never written to disk. Requires Neroland Core 1.20.1.

### Fixed

- Error reporting no longer shares Sentry's global client with other mods. Every Neroland mod bundles the same Sentry library, so only the last mod to start kept reporting and its filter dropped everyone else's reports; NeroLogistics now reports through its own client. Nothing about what is sent changed.

## [0.7.6] - 2026-11-26

### Fixed

- Ducts now fill drive bays. A duct face set to **Input** pulls items (or fluids) from the block on it into the drive bay cells on the same network, highest priority first, and only spills into chests and tanks when the cells are full or refuse it. Before, duct transport only reached chests and tanks, so the cells never filled from a pipe. Faces on the default IO still only move things between chests and tanks, so the cells don't drain every chest on the line.

## [0.7.5] - 2026-11-26

### Added

- Public storage API for other mods, `za.co.neroland.nerologistics.api.NeroLogisticsStorage`: `insertAt` puts items into a drive bay, and `insertIntoNetwork` puts them into the item storage network reached from a position (a conduit, or a block next to one). Both are owner-free and stateless, and never load chunks. Use this instead of the internal `StorageNode` interface, whose insertion methods keep their signatures.
- Two progression gates for trophies and quest packs: `nerologistics:first_drone_dispatch` (the first drone sent by a drone hub or drone port you placed or configured) and `nerologistics:storage_network_online` (a network controller you placed or configured takes charge of a network). The player is remembered in memory only until they are credited; nothing new is saved.

### Fixed

- The Configurator now changes face modes on Item Ducts and Universal Ducts. Right-clicking one with the Configurator opened the filter screen instead, so their faces stayed on IO. Right-click with the Configurator cycles the face (Disabled → Input → Output → IO); a bare-hand right-click still opens the filter.

## [0.7.4] - 2026-11-21

### Changed

- Transitioning to stable versions: the alpha/beta label is dropped from the version number, so this release is **0.7.4** (previously 0.7.4-beta.1). Nothing else changes with the version label.

## [0.7.4-beta.1] - 2026-11-16

### Added

- Map layers for Neroland Core's map API (drawn by NeroMaps and the companion app): drone ports and train stations within 64 blocks of you, while you are online and in that dimension. No names, no storage, no networks and no rocket flights are listed.

### Changed

- The Fabric metadata now caps the Neroland Core dependency below 2.0.0, matching Forge and NeoForge.

### Dependencies

- Updated Neroland Core from 1.17.0 to 1.19.0 (map layer API).
- Updated NeroEconomy from 0.5.0-beta.1 to 0.5.1-beta.1.
- Updated Nerospace from 2.0.0-beta.1 to 2.2.0.
- Updated Fabric Loader from 0.19.5 to 0.20.1.
- Updated Fabric API (Minecraft 1.21.1) from 0.116.17+1.21.1 to 0.116.18+1.21.1.
- Updated Fabric API (Minecraft 26.3) from 0.162.0+26.3 to 0.166.2+26.3.
- Updated NeoForge (Minecraft 1.21.1) from 21.1.265 to 21.1.266.
- Updated NeoForge (Minecraft 26.1.2) from 26.1.2.116 to 26.1.2.126.
- Updated NeoForge (Minecraft 26.2) from 26.2.0.90 to 26.2.0.93.
- Updated NeoForge (Minecraft 26.3) from 26.3.0.76 to 26.3.0.103.
- Updated Forge (Minecraft 1.21.1) from 1.21.1-52.1.20 to 1.21.1-52.1.21.
- Updated Forge (Minecraft 1.21.11) from 1.21.11-61.2.4 to 1.21.11-61.2.5.
- Updated Forge (Minecraft 26.1.2) from 26.1.2-64.1.4 to 26.1.2-64.1.6.
- Updated Forge (Minecraft 26.2) from 26.2-65.1.4 to 26.2-65.1.6.
- Updated Forge (Minecraft 26.3) from 26.3-66.0.11 to 26.3-66.1.8.
- Updated JEI (Minecraft 26.1.2) from 29.47.0.109 to 29.53.0.115.
- Updated JEI (Minecraft 26.2) from 30.42.0.236 to 30.48.0.244.
- Updated JEI (Minecraft 26.3) from 31.12.0.65 to 31.17.0.113.
- Updated the EMI port for Minecraft 26.3 to build+62 on Fabric and NeoForge.
- Updated Stonecutter from 0.9.8 to 0.10.
- Updated the Gradle distribution from 9.8.1 to 9.9.1.
- Updated the Sentry Java SDK from 8.60.0 to 8.64.0.

## [0.7.3-beta.1] - 2026-11-07

Build-only release so 0.7.2-beta.1 can actually ship. Existing worlds load unchanged.

### Fixed

- **Release builds failed before compiling.** NeroLogistics was built against Nerospace 2.0.1, a
  version that was never published, so the release workflow could not download it and stopped. It
  now builds against Nerospace **2.0.0-beta.1**, the current published release, which has the same
  rocket-cargo API. 0.7.1-beta.1 and 0.7.2-beta.1 never reached players for this reason; this is
  the first release that carries their changes, including the Storage Terminal search fix.

### Changed

- The optional Nerospace integration now accepts Nerospace **2.0.0-beta.1** or later (was 2.0.1).

## [0.7.2-beta.1] - 2026-11-06

Bug-fix release. Existing worlds load unchanged; no new requirements.

### Fixed

- **Storage Terminal could trap you while searching.** On Minecraft 26.3, Escape did nothing while the
  search box had focus, and every other key went into the search, so the only way out was to quit the
  game. Escape now always closes the terminal. Click anywhere outside the search box to stop typing
  (the filter stays applied), or right-click the box to clear it. Hovering the box shows these controls.

## [0.7.1-beta.1] - 2026-10-31

First NeroLogistics builds for Minecraft 1.21.x. Existing worlds load unchanged. **Now requires Neroland
Core 1.17.0 or later** on every Minecraft version.

### Added

- **Minecraft 1.21.x builds.** NeroLogistics now also builds for Minecraft 1.21.1, 1.21.4, 1.21.5,
  1.21.8 (also runs on 1.21.7), 1.21.10 (also runs on 1.21.9) and 1.21.11, on NeoForge, Fabric and
  Forge, next to the 26.x jars. The 1.21.x jars need Java 21. Ducts, the storage network, terminals,
  auto-crafting, drones, trains, rocket cargo (with Nerospace 2.0.1 or later), the optional NeroEconomy
  freight fee, saved data and player-data export and erasure work the same as on 26.x. On 1.21.1 the
  recipes are converted to that version's format at build time.

### Changed

- **Now requires Neroland Core 1.17.0 or later.**
- The optional Nerospace integration now needs Nerospace 2.0.1 or later, and the optional NeroEconomy
  freight fee is built against NeroEconomy 0.5.0-beta.1.
- Release uploads now target CurseForge and GitHub Releases only.
- Removed automatic project description and gallery uploads.
- Renamed the website overview source to `art/description.md` and refreshed public documentation links.

### Fixed

- On Minecraft 26.3, left clicks in the Logistics Processor and Storage Terminal screens work again (they were read as right clicks), and Escape closes the Storage Terminal again.
- Crafting recipes now unlock in the recipe book the first time a player picks up one of their ingredients (32 recipe-unlock advancements, generated by `tools/gen_recipe_unlocks.py`; run it again after adding a recipe, `--check` verifies).

## [0.7.0-beta.1] - 2026-10-20

### Fixed

- **Block and loot drops work as intended on Minecraft 26.3** (NeoForge, Fabric and Forge). Minecraft
  26.3 changed the loot-table file format and silently ignores the old one, so conditions and drop
  modifiers (explosion survival, door/slab block-state checks, drop counts, random chances) were skipped.
  The 26.3 builds now ship every loot table in the new format. 26.1.2 and 26.2 were not affected.
- **Breaking a Drive Bay no longer deletes its storage cells.** The installed cells now drop as items
  when the bay is broken, keeping everything stored inside them, and the attached network forgets the
  bay straight away so the dropped contents can't also be pulled out through a terminal.

### Added

#### NeroLink companion module

- NeroLogistics now registers a **link module** with Neroland Core's link API, so a NeroLink
  companion client can see the mod at all — it previously reported `nerologistics: absent`, which
  left the app's drones screen with no data source.
- Four sections:
  - **`storage`** — the network storage index's aggregated item and fluid totals (searchable via
    `q`, paged via `limit`), plus every drive bay in range with its cells' kind, tier, capacity,
    fill, distinct types, priority and partition state.
  - **`network`** — per-network medium, conduit and endpoint counts, node-cap state, controller
    status/modules/charge and throughput multiplier, plus the dimension's persisted throughput
    counters and the configured per-tick budgets. Reports the three media explicitly, since there
    is no gas medium.
  - **`shipments`** — the same proximity-scoped view as the Logistics Dashboard and
    `/nerologistics shipping`, on whichever route is active (stub or Nerospace cargo flights):
    flights launched nearby with state and ETA, and the rocket cargo ports in range with shipping
    class, schedule, last refusal, fuel (stub route) and charge.
  - **`drones`** — drone ports (mode, routing name, lanes installed vs in flight, Hyperspeed, buffer,
    charge) and the delivery drones currently in the air.
- Two conservative actions: **`set_shipping_class`** (online- and reach-gated, owner-gated where a
  port records an opt-in owner, refused when `enableShippingQos=false` just like the Configurator)
  and **`acknowledge_alert`**. Nothing that moves items, cancels a shipment in flight, or touches
  another player's network.
- Three event topics — owner-scoped `shipments`, broadcast `shipment_state` (departed, and arrived on
  the stub route) and broadcast `network_fault` (the active route's in-transit count hit
  `maxPendingShipments`) — plus one rate-limited **shipment-queue-full** alert for a port's owner.
- New config key **`enableLinkModule`** (default `true`, server-authoritative): off = the module is
  never registered, no events are published and every action is refused.
- Documented in the new [Companion Link Module](wiki/Link-Module.md) wiki page.

**Scope and privacy.** NeroLogistics records no owner for a network, drive bay, cell, drone port,
drone or manifest, so the module does not invent one and does not answer with the server-wide
registries. Every section is scoped to what the requester could already see by standing where they
are: their own dimension, within 128 blocks, while online. A shipment's far side is reported only as
the label the game already shows, never a position. The only owner-scoped surfaces are the
`shipments` event and the queue-full alert, which therefore exist only on servers that opted into
`perPlayerThroughputAttribution`; that UUID is used solely for routing and gating and is never read
out into a snapshot. The Nerospace dispatcher is not used by the module at all. No new stored data;
alerts live in Core's per-player alert store and are erased by Core's `PlayerDataErasure`. See
[PRIVACY.md](PRIVACY.md).

### Changed

- `RocketCargoPortBlockEntity` gained `hasOwner()` / `isOwnedBy(UUID)` (deliberately questions rather
  than a UUID getter) and `setShippingClass(...)` (resets the launch backoff like the Configurator's
  cycle); `DronePortBlockEntity` gained `dronesInFlight()` and `NetworkManager` gained
  `networksIn(...)` — read-only accessors for status surfaces.
- `NeroLogisticsCommon.MOD_VERSION` mirrors `mod_version` for the link module's discovery entry.
- Publishing: CurseForge uploads now run strictly one at a time (`max-parallel: 1`) and retry a 5xx
  answer up to four attempts with a 30-second wait; a 4xx still fails at once.
- `PRIVACY.md` gained "What is NOT collected", "Legal basis and your rights" and "Changes to this
  policy" sections, the attribution opt-out command, and the companion-module disclosure.
- **Internal: saved-data crash recovery now comes from Neroland Core.** NeroLogistics' own copy of the
  corrupt-save guard was removed and all of its saved data (shipments, rocket flights, erased-owner
  records, attribution opt-outs, throughput counters and quest perks) now uses the shared guard that
  ships in Neroland Core 1.15.0. Existing last-known-good backup files keep the same names and are still
  used. The shared guard also catches save files that load silently empty or half-read, restoring the
  backup instead of overwriting it. Nothing changes in gameplay.

## [0.6.0-beta.1] - 2026-10-11

Quest-pack support and persisted throughput counters. **Requires Neroland Core 1.15.0** (player-scope
gates opened by UUID and sourced threshold crossings). No new required or optional mods.

### Added

- **NeroQuests quest pack.** Ships chapter `nerologistics:supply_lines` "Supply Lines" — 15 quests, from
  the first universal duct through controller, drive bay, cells, terminals, fluids, auto-crafting, drones,
  rail freight and the rocket cargo port, plus two server-wide "world log" quests — that appears in the
  quest book when NeroQuests is installed. Inert otherwise: plain data and lang keys in this jar, no
  dependency on NeroQuests in any form.
- **`nerologistics:first_shipment` gate** (player scope, record only). Opened through Core for the player a
  rocket cargo port's accepted launch can be attributed to — the dispatcher under Nerospace routing, else
  the opt-in owner, else the player who last picked the destination on that port. Gates nothing.
- **World-log threshold channels** on Core's event bus, scoped by **dimension id** (never a player or a
  position): `nerologistics:shipments_delivered` (rungs 1, 10, 100, 1000), `nerologistics:drones_dispatched`
  (100, 1000) and `nerologistics:items_moved` (10k, 1M, 100M). Each rung fires once per dimension for the
  life of the world.
- **Quest hooks** `nerologistics:hook/dashboard_badge` and `nerologistics:hook/cell_preset` (player-scope record
  gates a quest reward may open). The first adds a cosmetic badge line to that player's Logistics Dashboard
  read-out; the second unlocks **Save / Load** buttons in the cell configuration screen for one saved
  partition + priority preset the player can stamp onto any storage cell. Neither gates anything.

### Changed

- **Dashboard counters persist.** The per-dimension throughput, shipping and drone totals now live in the
  world's saved data (`nerologistics:logistics_counters`, overworld data folder, guarded by the saved-data
  recovery ladder) instead of resetting on every restart. Still world data keyed by dimension; the opt-in
  per-player attribution is unchanged and stays in memory.

Privacy: the two quest perks are the only new stored personal data — a UUID-keyed entry holding two flags and
the player's own cell preset, in `nerologistics:quest_perks`, never logged or shown to others, erased in full
through Core's `PlayerDataErasure`. The gate rows live in Core's progression store. The port's "last
operator" used for `first_shipment` is held in memory only and never written to disk. See
[PRIVACY.md](PRIVACY.md).

## [0.5.0-beta.1] - 2026-10-11

An optional per-launch freight fee for servers running **NeroEconomy** 0.3.0-beta.1 or later. Off by
default (`freightFee = 0`): without NeroEconomy, or with the fee left at 0, nothing changes.

### Added

- **Freight fee** (`freightFee`). Charged to a rocket cargo port's dispatcher per launch, after every
  other check on the port has passed; the credits go to NeroEconomy's Reserve. A port with no dispatcher
  (an automated port nobody configured) is never charged.
- **`CANNOT_PAY` launch refusal**, appended to the port's refusal list (existing names unchanged). Shown
  in the port status line; the dispatcher sees NeroEconomy's exact reason, other players the generic one.
  It matches the name of Nerospace 1.4.0's new launch/docking-fee refusal, so that maps here too.
- A fee paid for a launch that Nerospace then refuses (no rocket, not enough fuel, …) is kept for the
  retry, so a port is never charged twice for the same cargo.

### Changed

- NeroEconomy is declared as an optional dependency (Fabric `suggests`, NeoForge `optional`, Forge
  `mandatory = false`) and compiled `compileOnly`; it is never bundled or required. Builds resolve it from
  mavenLocal or, when credentials are present, its GitHub Packages feed.

Privacy: no new per-player data; the dispatcher UUID is never logged or used as a request key — see
[PRIVACY.md](PRIVACY.md).

## [0.4.0-beta.1] - 2026-09-27

Rocket cargo as real **Nerospace** cargo flights (Nerospace 1.3.0+, optional), shipping schedules,
port conditions for the Logistics Processor, a player attribution opt-out, and the first unit tests.

### Phase 1 — Nerospace route API (rocket cargo as real Nerospace flights)

Requires **Nerospace 1.3.0+** for rocket routing; without it (or with `nerospaceRouting=false`) the
standalone stub routes behave exactly as before.

#### Added

- **Real cargo flights.** With Nerospace 1.3.0+ a Rocket Cargo Port launches through Nerospace's
  semver-stable route API (`za.co.neroland.nerospace.api.route`): the port must touch a Cargo Pad with a
  docked, fuelled Cargo Rocket, destinations are the **Cargo Pads and stations** the player may ship to
  (stations prefixed "Station:"), and Nerospace flies, persists, holds and — after its timeout — crates
  the cargo. The port supplies the manifest and pays energy only; it no longer consumes
  `nerologistics:rocket_fuel` items on this path (no double fuel charge).
- **Dispatcher.** Under Nerospace routing a port stores the UUID of the player who last picked a
  destination on it, because Nerospace launches on behalf of a player. Functionally necessary (stored
  regardless of the attribution toggle), UUID only, never logged, shown only as "you" / "someone else" /
  "nobody", deleted with the block and erased through Core's `PlayerDataErasure` (tombstones for
  unloaded ports). Documented in `PRIVACY.md` and the wiki.
- **Port status.** Every destination click (and sneak-use with the Configurator) prints the destination,
  lane, origin pad, dispatcher (relative to you), return-empty setting and the **last refusal** with its
  retry countdown. Refused launches keep the cargo and back off exponentially, capped by
  `shipDenialBackoffMaxTicks`; interacting with the port resets the wait.
- **Return empty** per port (sneak-right-click under Nerospace routing, where channels do not apply),
  defaulting to the new `shipReturnEmpty` config.
- **Shipping report** in the Logistics Dashboard and the new **`/nerologistics shipping`** command:
  in-transit shipments with state and ETA, nearby ports that are not launching and why, held / crated
  counts, and a crate-recovery hint for dropped flights. Proximity-scoped (own dimension, 128 blocks).
- Config: `nerospaceRouting` (default `true`), `shipDenialBackoffMaxTicks` (default `2400`),
  `shipReturnEmpty` (default `false`).

#### Changed

- Shipping lanes under Nerospace routing trade **energy and priority** instead of fuel and time
  (Nerospace owns both): Express launches first when ports share a pad and pays `expressFuelFactor`%
  energy, Bulk waits for a full buffer and pays `bulkFuelFactor`%. Standalone lanes are unchanged.
- The `RouteProvider` seam now thinks in destinations with a stable identity (`pad:<id>` or
  `dim:<id>`) and owns the launch itself; the reflective binding against the dimension-level
  `NerospaceRoutes` facade is gone. Nerospace is a `compileOnly` dependency behind the existing
  `isModLoaded` guard, so no Nerospace class loads without Nerospace; a Nerospace older than the route
  API logs one warning and keeps the stub.
- Loader manifests floor the optional Nerospace dependency at the compiled version (`[1.3.0,2.0)` on
  NeoForge/Forge; `suggests >=1.3.0 <2.0.0` on Fabric).
- The Logistics Processor's *Ship above* rule no longer reports "no fuel" under Nerospace routing (the
  port holds no fuel there).

#### Migration

- Ports saved their destination as `DestIndex`, an index into a live list. They now save `Dest`
  (`pad:<id>` / `dim:<namespace:path>`). An old port resolves its index once against the standalone
  dimension list on first use and rewrites itself; nothing else changes. Under Nerospace routing an old
  dimension destination names no pad, so the port asks for a destination once.

#### Build

- `nerospace_version=1.3.0` in `gradle.properties`; `compileOnly` per loader node, resolved from
  `mavenLocal()` or Nerospace's GitHub Packages feed. **Until the Nerospace 1.3.0 tag publishes, run
  `./gradlew publishToMavenLocal` in `../nerospace` first** — CI resolves it only once that package
  exists. `-PwithNerospace` loads Nerospace in dev runs (default runs stay without it).

### Phase 2 — Shipping features

#### Added

- **In-transit liveness** (chat report, list form): the dashboard and `/nerologistics shipping` list each
  shipment launched nearby with its state — in flight (with ETA), waiting for the destination to load,
  holding (with how long), unloading — and flag crated cargo. No GUI yet; the chat report comes first.
- **Launch schedules** per port, cycled with the Configurator's sneak-use: **every interval** (the
  default and the old behaviour), **when full** (every slot holds a stack) and **manual** (one launch
  per redstone pulse, no interval work at all). Ports saved before this load as *every interval*.
- **Port conditions on Logistics Processor rules** (right-click a rule's action): *needs fuel*, *in
  transit*, *stalled*. A conditioned rule only acts while its condition holds; a conditioned rule with
  no item is an **alarm** that makes the processor emit a full redstone signal. Rules saved before this
  load with no condition.
- **`/nerologistics privacy optout|optin`**: any player can opt out of per-player attribution for
  themselves. Opted-out shipments count only in the anonymous totals; the player's attribution record
  and loaded ports' owner UUID are dropped at once (unloaded ports on next load). UUID-only SavedData,
  cleared by Core's `PlayerDataErasure` with everything else.
- **Crate-recovery hint**: when Nerospace crates a flight's cargo, the report names the destination pad —
  and its position when the viewer may ship to that pad anyway. Position only, no player data.
- **`/nerologistics gallery`** gains a live **Rocket shipping** row: a fed, powered Rocket Cargo Port with
  no destination yet (so it reports why it is not launching), a Logistics Processor on the same duct with a
  *port stalled* alarm rule driving a redstone lamp, and a Logistics Dashboard for the shipping report. The
  showcase hints for the port, processor, dashboard and Configurator describe the new controls, and the
  build message points at `/nerologistics shipping` and `/nerologistics privacy`.

### Conduit look

#### Changed

- **Conduits render like Nerospace's Universal Pipe**: a seamless translucent tube with a glowing,
  animated core line and thin dark edge lines — arms are open-ended, a core wall is only drawn on
  unconnected sides, and a core edge line only where both of its faces are walls, so a line reads as
  one continuous pipe with edges along its length and no joints or inner panes — tinted by medium (amber item duct, blue fluid duct, red
  energy cable, teal universal duct). A multipart model driven by six connection block-state properties
  shows an arm only towards a same-medium conduit or something the conduit can serve (inventory, drive
  bay, fluid or energy storage, network controller), and hides it on a **Disabled** face.
- Cosmetic only: transport never reads the connection properties, so networks, endpoints and
  throughput are unchanged. Connections are computed server-side on placement, neighbour change and
  face-mode change, plus a staggered 100-tick safety refresh; clients get ordinary block updates (no
  new packets, no block-entity renderer).
- The conduits no longer occlude neighbours, and their hitbox follows the tube (8×8 core plus arms)
  instead of a full cube. Existing worlds pick up their arms on the first tick after loading.

### Phase 3 — Optimisation and hygiene

No profiling session was run for this change (it needs an in-game world with ~50 ports); the changes
below are the cheap, pre-identified ones only.

#### Changed

- `ShipmentManager`'s port directory uses insertion-ordered sets instead of lists (O(1) register /
  unregister instead of O(n) `contains`/`remove`); `findPort` keeps first-registered order.
- A rocket cargo port's launch attempt scans its 10-slot buffer once (cargo, fullness and the fuel stack
  together) instead of up to three times. Stub fuel is paid from the largest fuel stack.
- The per-tick shipment driver reads the `ShipmentState` instance cached for the running server and
  runs the full guarded accessor (which also refreshes its recovery backup) once a second; the cache is
  dropped on server stop.

#### Removed

- The reflective `NerospaceRoutes` binding, its `MB_PER_FUEL_ITEM` item-fuel conversion and the unused
  `RouteProvider` overloads.

#### Tests

- First unit tests (`common/src/test/java`, JUnit 5, run on the NeoForge nodes like Nerospace's):
  destination keys and the `DestIndex` migration, retry backoff, lane maths, and contract tests that
  fail the build if Nerospace adds a denial, flight state or schedule mode the NeroLogistics mirrors do
  not know.

## [0.3.0-alpha.1] - 2026-09-24

EMI compatibility. No gameplay, id, tag or config change.

### Added

- **EMI support.** Every NeroLogistics recipe uses a vanilla recipe type, which EMI shows on its own, so
  nothing needed a plugin. The build now compiles against the community EMI Unofficial Port (Unstable),
  the only EMI build for Minecraft 26.x, and dev clients load it with `-PwithEmi` (default runs stay
  JEI-only). EMI stays optional.

## [0.2.0-alpha.1] - 2026-09-20

Minecraft **26.3** support, plus the changes previously listed under *Unreleased*.

_Nothing yet._

### Minecraft 26.3

- **Minecraft 26.3** as a new Stonecutter node on every loader — NeoForge `26.3.0.7-beta`,
  Forge `26.3-66.0.2` and Fabric (fabric-api `0.161.0+26.3`, NeoForm `26.3-1`) — built alongside
  26.1.2 and 26.2, so every release now ships **nine** loader × version jars.
- VS Code run/debug configurations (`.vscode/launch.json`, `.vscode/tasks.json`) gain the three
  26.3 cells; the "Build all" task now builds all nine.
- CI (`multiloader.yml`, `publish.yml`) builds, attaches and publishes the 26.3 jars.
- Requires **Neroland Core 1.13.0** (was `1.9.0`) — the first Core release with a 26.3
  build. The loader range still derives from the pin (`[${nerolandcore_version},2.0)`).
- JEI pins moved to the newest published builds on each Minecraft version: `29.40.0.101` (26.1.2), `30.35.0.223` (26.2) and `31.3.0.18` (26.3). Compile-time API only — JEI remains a soft dependency and the shipped jar gains no hard requirement.

### 26.3 port notes

- Block classes build their codecs through Core's `BlockCodecs` (26.3 removed block-type codecs); `codec()` is kept without `@Override` so one source compiles on every version.
- 26.3 API differences are handled with Stonecutter blocks: `PoseStack#rotate` (was `mulPose`), the new `Prediction` argument on `drop` / `placeItemBackInInventory`, `setPermanentlyInvulnerable`, and similar renames.
- Fixed: the Configurator recipe used the invalid category `tools`, so it failed to load on every version. It is now `equipment`.
- Build: the shared `common/` Java source is now preprocessed by Stonecutter for every non-active node (`stonecutterProcessCommon`), so common code can carry `//? if >=26.3 {` blocks, and `common/src/main/resources-<mc>` overlay folders are merged over the shared resources for matching nodes (`mergeCommonResources`). The active node still compiles the raw `common/` folder.
- Build plugins aligned with Neroland Core: ModDevGradle `2.0.147` (the older 2.0.141 cannot set up NeoForge 26.3), ForgeGradle `7.0.40`, Stonecutter `0.9.8`.
- NeoForge metadata: the deprecated `logoFile` property is replaced by `iconFile` on 26.2+ (the logo is a square 256x256 PNG) while 26.1.2, whose FML only understands the old key, still gets `logoFile` — the key is chosen per cell when the manifest is expanded. This clears NeoForge 26.2+'s dev-only "uses the deprecated `logoFile` property" warning screen. The Forge manifest is unchanged: `logoFile` is still the only key Forge supports.

## [0.1.0-alpha.1] - 2026-08-03

First release with a native digital storage network, rule-based logistics programming and
shipping quality-of-service lanes.

### Added

#### Storage network

- **Storage cells** — four item tiers (1k / 8k / 64k / 512k total items) and four fluid tiers
  (16 / 128 / 1024 / 8192 buckets). Pure count-based capacity, no byte/type math.
- Cell contents live **on the cell item**, so cells stay portable between bays.
- Per-cell **9-slot partition filter** and **signed priority**, edited via a sneak-use config menu.
- **Drive Bay** — six-slot block with comparator fill output. Digital-only: never exposed as a
  vanilla container, so ducts and hoppers cannot vacuum cells out of it.
- **Storage index** — lazily built and hard-capped per network, aggregating drive bays,
  read-through vanilla containers and Core fluid storages with priority-honouring insert/extract
  routing.

#### Terminals

- **Storage Terminal** — duct-attached block opening a live, scrollable window onto the whole
  index: abbreviated counts (`1.2k`), instant client-side search by name or mod id, count/name/mod
  sorting, click / right-click / shift-click extraction, carried-stack and shift-click insertion,
  and a fluids tab with bucket fill/drain. All transfers are server-validated against the exact
  item, never client slot indices. Re-syncs are change-driven and throttled to
  `terminalResyncTicks`.
- **Wireless Terminal** — sneak-use a Network Controller to bind, then open the same screen
  anywhere within `wirelessTerminalRange` of that controller (default 64, same dimension, `-1` =
  unlimited). Clear feedback when unbound, out of range or networkless.

#### Logistics programming

- **Logistics Processor** — duct-attached block holding up to 8 rule-based supply policies. Each
  rule pairs a ghost item (exact item + components), a BELOW/ABOVE comparator and a 1–1,000,000
  threshold with one of three actions:
  - keep the adjacent inventory **stocked** from the storage index,
  - **export** network excess into the adjacent inventory,
  - **ship** network excess via the nearest rocket cargo port on the same network.
- Threshold steppers support shift ×10, ctrl ×100 and shift+ctrl ×1000 increments.
- Evaluation is server-side on a staggered interval (never per-tick), with per-rule status dots
  (idle / acted / no network / no target / no port / no fuel / no energy / blocked), an NE cost per
  executed action, and rules persisted in block NBT.

#### Shipping QoS

- Every rocket cargo port now carries a **shipping class**, cycled by right-clicking with the
  Configurator:
  - **STANDARD** — unchanged.
  - **EXPRESS** — transit ×0.25 (min 20 ticks), fuel ×3.
  - **BULK** — transit ×2, fuel ×0.5 rounded up (min 1).
- Applied where the route's transit and fuel are priced, so Nerospace's per-route costs scale too.
- Manifests and pre-QoS worlds load unchanged (missing class = STANDARD).

#### Interop & tooling

- **Energized Power interop** — live Forge-Energy interop through Neroland Core's shared energy
  tags. Energized Power already targets MC 26.1+, so this integration is active rather than
  dormant.
- **Wiki sync workflow** — the in-repo `wiki/` folder now publishes automatically to the GitHub
  wiki.

#### New config keys

`enableStorageNetwork`, per-tier cell capacities, `storageIndexRefreshTicks`,
`enableStorageTerminal`, `terminalResyncTicks`, `wirelessTerminalRange`,
`enableLogisticsProcessor`, `logisticsRuleIntervalTicks`, `logisticsActionCapPerCycle`,
`logisticsEnergyPerAction`, `enableShippingQos`, `expressTransitFactor`, `expressFuelFactor`,
`bulkTransitFactor`, `bulkFuelFactor`.

### Changed

- `/nerologistics gallery` now teaches usage — every showcased block and item carries a one-line
  usage hint, the new storage blocks and items are included, and two new live demos show the
  digital storage network (Drive Bay with a preloaded cell + Storage Terminal) and the Logistics
  Processor with its adjacent target chest.
- Gallery labels are now `text_display` holograms (one two-line display per exhibit) instead of
  armor-stand name tags. Name tags rendered every label as a full LivingEntity with a two-pass text
  draw each frame regardless of distance; with usage hints doubling the count to ~60 that dropped
  clients to ~12 FPS (render-thread CPU-bound, GPU idle). `gallery clear` removes both the new
  displays and legacy armor-stand labels.
- **CurseForge upload** split into per-file direct uploads with client/server environment metadata,
  serialized with retry on transient 5xx responses.
- Bumped the Neroland Core dependency to **1.9.0**.

### Fixed

- **Core dependency version range** now floors at the compiled Core version instead of a broad
  `[1.0,2.0)`, preventing loads against a too-old Core.
- Audit remediation across the network core:
  - `SavedData` reads routed through a recovery guard — corrupt saves no longer crash the server.
  - Server-stop registry clearing — no state leaks between world loads.
  - Controller cache invalidation on network topology changes.
  - Filter persistence across save/reload.
  - Transfer anti-ping-pong — items no longer oscillate between equivalent endpoints.
  - Endpoint-cache reuse plus interval staggering — no synchronized full rescans.
  - Drone counter bookkeeping instead of per-dispatch AABB entity scans.
  - POPIA/GDPR owner-UUID erasure coverage — all owner records honour Core's
    `data.PlayerDataErasure` hook.
  - All menu-open sites routed through the `MenuOpener` guard (Paper-hybrid safety).
  - Chunk force-load correctness for cross-dimension arrivals — momentary loads only, always
    released.

## [0.0.1-alpha.2] - 2026-07-04

The controller-centric redesign, **Stages 7–13**, built on the 0.0.1-alpha.1 foundation.

### Added

- **Network Controller** — the optional single network brain, with module-driven capacity.
  Networks still form without one; attaching a controller manages automation and throughput.
- **Universal Duct** — one content-routed duct for items and fluids with per-face modes and
  filters, replacing the earlier item-duct / fluid-duct split.
- **Typed storage** and a controller-owned unified index spanning items and fluids.
- **Terminal redesign** and **native auto-crafting** from network stock using patterns.
- **Buffer blocks** — keep-stocked leveling and passive fixed-cache modes.
- **Drone-port redesign** — standalone RF-powered point-to-point transport, drones-as-lanes,
  network bridging, and the unrendered Hyperspeed upgrade.
- **Logistics trains** — native cheap bulk hauling between named stations.
- **Animated 3D models** for the redesigned blocks.
- **Configurator** item for in-world block configuration.
- **Nerospace compatibility** layer.
- Expanded `/nerologistics gallery` showcase with item displays.

### Changed

- Release metadata now sets the client/server environment on published versions.
- Bumped loader and API versions within the Minecraft line.

## [0.0.1-alpha.1] - 2026-06-30

Initial release — **Stages 1–6** of the original flat, ownership-scoped logistics network.

### Added

- Multiloader scaffold and CI automation: NeoForge, Forge and Fabric on MC 26.1.2 and 26.2.
- **Network model and local transport** — item and fluid ducts with per-face modes and filters.
- **Energy cables** on Neroland Core's shared power framework.
- **Item storage**, including the 54-slot warehouse storage block the network indexes.
- **Base-scale automation** — drone hub and the Create train interface.
- **Rocket cargo routes** for cross-dimension shipping (stub provider pending the Nerospace API).
- **Chat-report dashboards** and configuration via Core's shared config system.
- POPIA/GDPR compliance surface and opt-out Sentry crash reporting.
- Command palette, mod logo and store descriptions.
- In-repo wiki scaffold.

[Unreleased]: https://github.com/Neroland/nerologistics/compare/v0.7.3-beta.1...HEAD
[0.7.3-beta.1]: https://github.com/Neroland/nerologistics/compare/v0.7.0-beta.1...v0.7.3-beta.1
[0.3.0-alpha.1]: https://github.com/Neroland/nerologistics/compare/v0.2.0-alpha.1...v0.3.0-alpha.1
[0.2.0-alpha.1]: https://github.com/Neroland/nerologistics/releases/tag/v0.2.0-alpha.1
[0.1.0-alpha.1]: https://github.com/Neroland/nerologistics/compare/v0.0.1-alpha.2...v0.1.0-alpha.1
[0.0.1-alpha.2]: https://github.com/Neroland/nerologistics/compare/v0.0.1-alpha.1...v0.0.1-alpha.2
[0.0.1-alpha.1]: https://github.com/Neroland/nerologistics/releases/tag/v0.0.1-alpha.1
