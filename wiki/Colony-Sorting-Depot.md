# Colony Sorting Depot

With **NeroColonies** installed, a colony can build a **Sorting Depot**: a NeroLogistics storage network laid
into a colony building and joined to the colony's own storage. A Storage Terminal inside shows everything the
colony has in store, and anything you put in through it goes into colony storage.

The building is data only. NeroLogistics does not need NeroColonies, and without it nothing changes: no block,
recipe or item of NeroLogistics is locked behind the building.

## How the colony builds it

The Sorting Depot is a mod building, so the colony builds it only from supplied materials and only once its
whole bill is in colony storage at the same time. It never holds up the colony's own buildings. Like any other
building it is upgraded in place, and an upgrade keeps every duct, box and machine where it stands.

| Level | Stage | Footprint | What it holds |
| --- | --- | --- | --- |
| Sorting Depot I | Settled | 9 x 7 | A Network Controller, a Storage Terminal and a Colony Depot |
| Sorting Depot II | Growing | 11 x 9 | Adds two Storage Crates, a Drive Bay and two Network Modules |
| Sorting Depot III | Growing | 13 x 11 | Adds a third Storage Crate, a second Drive Bay, a second Storage Terminal and two more Network Modules |

The walls, roof and floor are Neroland Core metal blocks with Plasma Glass windows and Void Crystal lights set into
the floor, so no mob spawns inside.

### What each level costs

| Level | Bill |
| --- | --- |
| I | 69 Nero Alloy Blocks, 18 Starsteel Blocks, 7 Plasma Glass Blocks, 3 Universal Ducts, 2 Void Crystal Blocks, a Colony Depot, a Network Controller and a Storage Terminal |
| II | 105 Nero Alloy Blocks, 22 Starsteel Blocks, 10 Plasma Glass Blocks, 4 Void Crystal Blocks, 3 Universal Ducts, 2 Network Modules, 2 Storage Crates and a Drive Bay |
| III | 148 Nero Alloy Blocks, 26 Starsteel Blocks, 13 Plasma Glass Blocks, 7 Void Crystal Blocks, 3 Universal Ducts, 2 Network Modules, a Storage Crate, a Drive Bay and a Storage Terminal |

An upgrade pays only for the ducts, boxes and machines it adds; the ones already standing are kept.

## How it works

A line of [Universal Ducts](Universal-Duct-and-Storage.md) runs under the floor along the back row, and every
fitting in that row stands on it:

- **The colony's boxes** (the Colony Depot and the Storage Crates) are doors onto the colony's one shared
  stock. A duct reads a box like any other inventory, so the network's [storage index](Storage-Network.md) lists
  the colony's goods. Every box shows the same goods, and the network counts them once however many boxes
  touch it. Each box also adds room to colony storage, as it would anywhere in the claim.
- **Storage Terminals** browse, take and insert, exactly as described in [Storage Network](Storage-Network.md).
  What you take comes out of colony storage; what you put in goes into it (or into storage cells first, see
  below).
- **The Network Controller** manages the line, and the **Network Modules** beside it raise its throughput. See
  [Network Controller](Controller.md).
- **Drive Bays** are room for your own storage cells. Leave them empty and everything goes to the colony. Once
  you slot cells in, items you insert through a terminal fill the cells first, the same routing as on any
  network.

A Wireless Terminal bound to the depot's controller reaches the colony's goods from up to its usual range.

## Power

The Network Controller draws a small upkeep (8 NE per tick by default) to boost throughput. In a colony with a
power house that shares energy (NeroColonies' colony power sharing), the controller is topped up every colony
cycle like any other energy-using block in the colony's buildings. The Sorting Depot ships no generator of its own.

Without power nothing stops: the terminals, boxes and ducts all work, and the controller still manages the line,
only at base throughput. You can also run an Energy Cable to the controller yourself.

## Things to know

- **Colony goods are the colony's.** A terminal here takes goods the colony may be saving for a build or a
  machine. The colony then waits for them, as it would if you emptied a box by hand.
- **One controller per network.** If you join your own duct line to the depot's, the two controllers conflict and
  both fall back to base throughput. Keep one controller per line.
- **Keep other chests off the line.** Duct faces default to moving items between the inventories they touch, so a
  chest you add to the depot's line trades goods with colony storage. Set that duct face with the Configurator if
  you want something else.
- **Nothing about players is stored.** The building is ordinary blocks; the network keeps no record of who
  inserted or took what.

## In the gallery

NeroLogistics' own `/nerologistics gallery` is unchanged. NeroColonies' gallery shows the Sorting Depot in its
mod-building district.

## For pack makers

The blueprints live in `data/nerologistics/nerocolonies/blueprints/` (`sorting_depot_1` to `_3`) and are
generated by `tools/gen_colony_blueprints.py` in the
[NeroLogistics repository](https://github.com/Neroland/nerologistics/blob/main/tools/gen_colony_blueprints.py);
a datapack can override them like any other data file.

## See also

- [Storage Network](Storage-Network.md) — the storage index, terminals and drive bays
- [Network Controller](Controller.md) — throughput, modules and power
- [Universal Duct & Native Storage](Universal-Duct-and-Storage.md) — the ducts the spine is made of
