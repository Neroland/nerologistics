# Maps

With a Neroland map mod (NeroMaps) installed, NeroLogistics adds two layers and their flow lines to the
map. NeroLogistics draws nothing itself: it answers Neroland Core's map API, and the map mod decides how to
show the answer. Without a map mod none of this does anything.

## How it works

NeroLogistics records no owner for a port, a station, a drone or a haul, so everything on its layers is
**nearby only**: you see it while you are online, in that dimension, and within 64 blocks of where you
stand. Panning the map elsewhere does not show more, and nothing is shown while you are offline.

### Layers

| Layer | Markers | Lines |
| --- | --- | --- |
| **Drone ports nearby** | [Drone Ports](Drone-Ports.md) within 64 blocks of you | **Drone runs**: a delivery drone in the air, from its home port or [drone hub](Drones.md) to its target |
| **Train stations nearby** | [Train Stations](Trains.md) within 64 blocks of you | **Train hauls**: a haul in transit, from its load station to its unload station, along the track when a [Freight Train](Trains.md) carries it |

### Flow lines

Since 0.12.0 a route that is under way is drawn as a line pointing the way the goods go. A line is drawn
only when **both** of its ends are within 64 blocks of you, so it never points at a station or port farther
away than the markers would show. Several drones flying the same run draw one line.

Colony trade by train is drawn the same way.

A line is **flowing** while something moves along it, and **stalled** while a Freight Train waits at broken track.
NeroLogistics only knows a route while it is in use. A load station
or an export port picks its destination afresh for each haul or dispatch, so there is no idle or stalled
route to show. A drone run and a haul without track are straight lines; a Freight Train's line follows the curves of its
track.

Not on the map: port names and line names (free text a player typed), modes, drone counts, storage, conduit
networks, Drive Bays and rocket cargo flights (a flight points at a distant destination pad).

## Configuration

There are no map settings in NeroLogistics. Turning off drones (`enableDrones`) or trains (`enableTrains`)
means no runs or hauls happen, so none are drawn.

## Privacy

Nothing is stored for the map, and no player name, UUID or position is sent. The lines describe blocks and
drones, never a person's movement. See [Dashboard & Privacy](Dashboard-and-Privacy.md).
