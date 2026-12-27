# Trains

A **Train Station** hauls big loads between two places in the same dimension. It is cheap, it needs no power, and it works
without a single piece of track. Lay **Freight Track** between two stations and a **Freight Train** carries the load
instead: twice the cargo, twice as fast, and you can watch it go.

![A Freight Train on its track](https://raw.githubusercontent.com/Neroland/nerologistics/main/art/demo/nerologistics_demo_trains.png)

## Your first haul

1. Craft two **Train Stations** (two iron ingots, a chest and three rails each). To pair them, give both station items the
   same name in an **anvil** before you place them, for example "Ore Line".
2. Place one where the goods are and one where you want them.
3. **Sneak and right-click** the second station to set it to **unload**. A new station is set to **load**.
4. Fill the load station's 54 slots by hand, hopper or duct. Every 5 seconds it sends what it holds to the unload station.
5. Empty the unload station with a duct or a hopper.

A load station without a name ships to any unload station. Right-click a station to open its buffer.

## Lay track

1. Craft **Freight Track**: four iron ingots, two copper ingots and one redstone give 16 pieces.
2. Start at one of the four sides of a station, at the station's own height, and place track as you walk. It shapes its own
   curves and slopes.
3. Finish at a side of the other station. The next load leaves by train.

![Track running over a hill and around a curve](https://raw.githubusercontent.com/Neroland/nerologistics/main/art/gallery/nerologistics_gallery_09_freight_train.png)

| | Without track | With track |
| --- | --- | --- |
| Cargo per trip | 27 stacks | 54 stacks |
| Speed | 10 blocks a second | 20 blocks a second |
| Reach | 2,048 blocks in a straight line | 8,192 blocks of track |

If track reaches more than one unload station on the line, the train goes to the one with the shortest way there.

**Slopes and curves.** Track climbs one block at a time. A slope runs straight, so a curve and a climb cannot share a
block. Track needs a solid top to lie on, and it pops off as an item when you take the ground away.

**Track Junctions** let lines branch and cross. Track joins all four sides of a junction, and each train takes the
shortest way through. Four pieces of Freight Track and a copper ingot make four junctions.

![A junction where two lines meet](https://raw.githubusercontent.com/Neroland/nerologistics/main/art/demo/nerologistics_demo_junction.png)

## Freight Trains

A train is a locomotive and up to three cargo cars. The crates on the cars show how full it is.

- The train is a picture of the haul. The cargo is saved by itself, so a train can never lose or copy an item.
- Trains appear while a player is within 96 blocks. When nobody is near, the haul runs on a timer and arrives at the same
  moment. Trains load no chunks.
- Trains pass through each other, and you cannot ride one.

## When the track is broken

A train stops at the gap and waits for up to 2 minutes. Lay the missing piece and it goes on. If nobody does, the train
leaves the track and its cargo finishes the trip by timer, at the slower speed. Until the track is whole again, the
station sends its loads the way it does without track.

## Colony trade

With NeroColonies 1.10.0 or newer, a trade lane between two colonies can go by train.

1. Place a **Train Station** on the ground of each colony, in the same dimension.
2. Join them with track for the faster trip, or leave the track out and stay within 2,048 blocks.
3. Leave both stations without a name, or give both the same name. A station without a name sends to every station; a
   station with a name sends only to its own line.

That is all. The colonies find the stations and load the goods themselves.

- A station serves colonies in both directions, whether it is set to load or to unload. That setting is for its own
  buffer, and colony goods never go through the buffer or into your storage.
- A trip takes the same time and holds as many stacks as an ordinary haul, and it needs no power. On track you see a
  Freight Train, and it waits at a gap like any other.
- The goods wait at the far end until the colony there collects them. If the station at either end is gone when the train
  would arrive, they go back to the colony that sent them.
- A station is known from the first time it is loaded, and from then on trade continues while nobody is near.
- Use the Track Gauge on a station to see how many colony loads are on their way from or to it.

Server owners can turn this off with `colonyFreight`. Loads already under way still finish their trip.

## Track Gauge

The **Track Gauge** (three copper ingots, a compass and a piece of Freight Track) tells you what a line is doing.

- **Use it on a station** to read the way to its partner. It gives the length and the travel time and lights up the route,
  or it gives the spot where the track ends.
- **Use it on two pieces of track** to measure between them.

## Create trains

If you run **Create**, the [Train Cargo Interface](Terminals.md) lets a NeroLogistics network load and unload Create
trains. Freight Track and Create track do not join.

## On the map

With a Neroland map mod installed, a train near you is drawn along its track, and a waiting train shows as stalled. See
[Maps](Maps.md).

## Configuration

| Key | Default | Meaning |
| --- | --- | --- |
| `enableTrains` | `true` | Turns train stations on or off. |
| `trainStationIntervalTicks` | `100` | Ticks between a load station's departures. |
| `trainMinTransitTicks` | `40` | Shortest travel time for a haul. |
| `trainTicksPerBlock` | `2` | Ticks per block without track. |
| `trainMaxRange` | `2048` | Longest distance without track. |
| `trainBulkPerTrip` | `27` | Most stacks per trip without track. |
| `trackedTicksPerBlock` | `1` | Ticks per block of track. |
| `trackedBulkPerTrip` | `54` | Most stacks per trip by train. |
| `trainWaitTicks` | `2400` | How long a train waits at broken track. |
| `colonyFreight` | `true` | Lets colonies trade by train between stations on their own ground. |
| `showTrains` | `true` | Draws trains near players. Hauls run the same without them. |
| `maxVisibleTrains` | `16` | Most trains drawn at once in one dimension. |

A dimension holds up to 65,536 pieces of track.

## See also

- [Universal Duct & Native Storage](Universal-Duct-and-Storage.md) · [Drone Ports](Drone-Ports.md) ·
  [Cross-Dimension Shipping](Cross-Dimension-Shipping.md)
