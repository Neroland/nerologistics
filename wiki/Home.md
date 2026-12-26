# NeroLogistics Wiki

Player- and contributor-facing documentation for **NeroLogistics**, part of the **Neroland**
sci-fi Minecraft mod ecosystem. Built on **Neroland Core**.

NeroLogistics moves items, fluids, energy and cargo within a base, wirelessly, by drone and between
dimensions. Use the matching Neroland Core build at version 1.38.0 or newer (below 2.0).

Fabric supports Minecraft 1.20 through 1.20.6. Forge supports 1.20 through 1.20.4 and 1.20.6. NeoForge supports 1.20.2 through 1.20.6, with the Forge jar for legacy NeoForge 1.20.1.
All three loaders also support Minecraft 1.21.1, 1.21.3, 1.21.4, 1.21.5, 1.21.7–1.21.8, 1.21.9–1.21.10, 1.21.11, 26.1,
26.1.1, 26.1.2, 26.2, 26.3, 26.4 and 26.4.1.

## Contents

- [Demo World](Demo-World.md) — a ready-built, running exhibit in Neroland Core's Nero Mods Demo world.
- [Network Controller](Controller.md) — the optional single brain that manages a network and scales
  its throughput with network modules.
- [Universal Duct & Native Storage](Universal-Duct-and-Storage.md) — one duct for items + fluids, and
  the native item storage block the network indexes.
- [Storage Network](Storage-Network.md) — portable storage cells, the six-bay Drive Bay, and the
  per-network storage index that aggregates cells, chests and tanks.
- [Auto-Crafting](Auto-Crafting.md) — order items on the terminal and let Pattern Cards, Pattern
  Crafters and Machine Links make them, or keep one recipe running all the time.
- [Buffers](Buffers.md) — keep-stocked and passive-cache reservoir blocks.
- [Drone Ports](Drone-Ports.md) — standalone RF ports that move items point-to-point and between
  networks; drones-as-lanes and the unrendered Hyperspeed upgrade.
- [Trains](Trains.md) — bulk hauling between train stations, and Freight Trains on track you lay yourself.
- [Conduits](Conduits.md) — legacy item ducts, fluid ducts and energy cables; per-face modes, filters,
  and how networks form.
- [Terminals](Terminals.md) — wireless cargo terminals, the storage request terminal, and the Create
  train cargo interface.
- [Drones](Drones.md) — the drone hub and delivery drones (capped pool, channels, energy cost).
- [Cross-Dimension Shipping](Cross-Dimension-Shipping.md) — the rocket cargo port: standalone routes or
  real Nerospace cargo flights, launch schedules, and the express/bulk shipping classes.
- [Logistics Programming](Logistics-Programming.md) — the logistics processor's rule-based supply
  policies (keep stocked, export excess, auto-ship), rocket-port conditions and redstone alarms.
- [Companion Link Module](Link-Module.md) — the storage, network, shipment, train, drone and crafting view a
  NeroLink companion client sees, its three actions, and why it is scoped by proximity.
- [Maps](Maps.md) — with a Neroland map mod installed, drone ports, train stations and the drone runs and
  train hauls under way near you.
- [Dashboard & Privacy](Dashboard-and-Privacy.md) — the logistics dashboard, the shipping report and
  the POPIA/GDPR data posture (attribution opt-out, the port dispatcher).
- [Colony Sorting Depot](Colony-Sorting-Depot.md) — with NeroColonies installed, a colony building that
  joins colony storage to a NeroLogistics storage network (data only, optional).
- [Create Compatibility](Create-Compatibility.md) — which blocks Create's contraptions leave in place, and why
  (data only, optional).
- [Configuration](Configuration.md) — every config key, with defaults.

NeroLogistics also ships a **quest pack** (chapter "Supply Lines", 15 quests) that appears in the quest book
when a compatible quest mod is installed and is inert otherwise; its rewards and the data they store are
described under [Dashboard & Privacy](Dashboard-and-Privacy.md).

Add one page per block, item, or system as it is built, and link it here. Keep this page as the index.

## How it fits together

Everything is built on **Neroland Core**: conduits and cables discover neighbours through Core's
energy/fluid surfaces and vanilla inventories, machine faces speak Core's **side-config** vocabulary,
config flows through Core's **config manager**, any player data routes through Core's
**data-erasure** hook, and companion apps read it through Core's **link API**. Core's **gates** are used
only as records a quest pack can read (such as the first accepted rocket launch) — nothing in
NeroLogistics is locked behind a gate; it is standalone-first and paced by its own recipes and
materials. NeroLogistics never hard-depends on Nerospace, Nerotech, Create or AE2 — it interoperates
through Core capabilities, tags and seams, so each of those is optional.

## See also

- [Build & contributor context](https://github.com/Neroland/nerologistics/blob/main/AGENTS.md)
- [Source repository](https://github.com/Neroland/nerologistics) ·
  [Issues](https://github.com/Neroland/nerologistics/issues)
