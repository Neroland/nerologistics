# Create Compatibility

NeroLogistics ships optional data for [Create](https://github.com/Creators-of-Create/Create): a block
tag that tells Create's contraptions (mechanical pistons, bearings, gantries, rope pulleys, carts and the like) which
NeroLogistics blocks they must leave where they are.

It is **data only**. NeroLogistics has no dependency on Create, adds no block, item or recipe for it, and changes
nothing when Create is not installed: the tag lives in Create's own namespace and is only read by Create.

## Which Create versions

Create ships for Minecraft 1.20.1 (Forge, and Create Fabric) and Minecraft 1.21.1 (NeoForge). The tag is in every
NeroLogistics build, so it takes effect wherever Create itself is installed; on every other Minecraft line it is
simply unused.

## Blocks a contraption will not move

A contraption lifts a block out of the world and puts it back somewhere else with a copy of its saved data.
NeroLogistics keeps its networks in memory by position: every duct and cable is a member of a conduit network keyed by
its position, each network caches the position of the controller and the drive bays it reads, and the drone, wireless
and train systems find their ports and stations through position lists. A contraption moves the block without going
through those lists, so the network would keep a member that is gone, miss the one that arrived, or ship to a position
that is now empty. These blocks are in `create:non_movable`, so Create will not move them:

| Block | Why it stays put |
| --- | --- |
| Item Duct, Fluid Duct, Energy Cable, Universal Duct | Members of a conduit network indexed by position; a moved duct would split or corrupt the network. |
| Network Controller | The networks it touches cache its position as their controller. |
| Drive Bay | The storage index caches each drive bay by position; a moved bay could be counted at the wrong place. |
| Drone Port, Wireless Cargo Terminal | Listed by position for drones and wireless channels; drones would fly to the old spot. |
| Train Station | Listed by position for its line; hauls in transit are delivered to the station's recorded position. |
| Freight Track, Track Junction | Part of the saved track map, which is keyed by position; a train would run towards track that is gone. |
| Rocket Cargo Port | Shipments record the port's position as their origin, and the port keeps its dispatcher and schedule for that place. |

Everything else moves with a contraption as normal: terminals, buffers, item storage, the Pattern Crafter, the Pattern Encoder, the Machine Link, the logistics
processor, the drone hub, the Train Cargo Interface (built for Create trains), Network Modules and the dashboard. When
a moved block lands next to a network again, the network finds it on its next look-up.

## Moving one anyway

Break the block and place it again where you want it, the same as without Create. Ducts and cables join the network
around them again when placed; set a port's or station's channel, line or destination again if it needs one.

## For pack makers

The tag file is `data/create/tags/block/non_movable.json` with `"replace": false`, so a data pack can add to it.
Removing a NeroLogistics block from it is not supported: the reasons above still apply.
