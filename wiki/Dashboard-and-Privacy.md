# Dashboard & Privacy

## Logistics Dashboard

Right-click the **Logistics Dashboard** block to read a summary in chat:

- the adjacent network's **node and endpoint counts**;
- this dimension's aggregate **throughput** (items, fluid mB, energy NE moved);
- **shipping** — launched, delivered and in-transit counts, plus, with Nerospace, how many flights were
  **held** at their destination and how many were **crated**;
- **drones dispatched**;
- the **shipping report** for everything within 128 blocks of the dashboard (below);
- a cosmetic **badge line**, if a quest reward granted you one (only you see it).

Throughput, shipping and drone totals are saved with the world (per dimension) and survive restarts. When a
dimension's total first passes a milestone, NeroLogistics publishes an anonymous world event on Neroland
Core's bus — `shipments_delivered` (1 / 10 / 100 / 1000), `drones_dispatched` (100 / 1000), `items_moved`
(10k / 1M / 100M) — scoped by dimension id, which quest packs can follow for server-wide "world log"
quests.

The same shipping report is available anywhere with **`/nerologistics shipping`**, centred on you.

### Shipping report

- **In transit** — each shipment launched from a nearby port: flight number, origin → destination,
  state (in flight, waiting for the destination to load, holding, unloading) and ETA, or how long it
  has been holding.
- **Ports** — how many rocket cargo ports are nearby, and every one that is **not launching**, with
  the reason (no rocket, not enough fuel, no destination, …).
- **Crated cargo** — with Nerospace, a flight that could not be delivered in time ends as a Cargo Crate
  at the destination pad. The report names the pad, and shows where it is only if you are allowed to
  ship to that pad anyway.

The report is **proximity-scoped** (your dimension, 128 blocks), never a server-wide list, so it cannot
be used to map other players' bases.

All dashboard figures are **aggregate world figures keyed by dimension or block** — never by player.
They are fully useful with per-player attribution off.

## Privacy (POPIA / GDPR)

NeroLogistics is built to store as little personal data as possible:

- Networks, terminals, drones, dashboards and in-transit shipments are keyed by **block position /
  dimension**, never by player identity.
- **Crafting orders** hold items and counts only. Who placed an order is never stored, shown or logged.
- **Per-player attribution is opt-in and off by default** (`perPlayerThroughputAttribution`). With it
  off, no analytics data about a player is stored.
- When turned on, it records only the placing player's **UUID** (never a name) against their cargo
  port's shipments. That record is **retention-pruned** daily (`attributionRetentionDays`) and is
  purged through Core's shared **data-erasure** hook — both on an explicit erase request and by Core's
  inactivity sweep. The opt-in flag doubles as the server toggle to disable personal-data logging.
- **Any player can opt out** of attribution for themselves: **`/nerologistics privacy optout`** (and
  `optin` to undo, or no argument to see your setting). While opted out, your shipments count only in
  the anonymous per-dimension totals; your existing attribution record and the owner UUID on your
  loaded ports are dropped at once, and unloaded ports drop it when they next load. The opt-out list is
  UUIDs only; a data-erasure request removes you from it along with everything else, so run the command
  again afterwards if you want to stay opted out.
- **Quest perks.** NeroLogistics ships a quest pack (chapter "Supply Lines") that a quest mod can show;
  without one it is inert. Two rewards unlock perks stored per player (UUID only): the dashboard badge
  above and a saved **cell preset** slot (see [Storage Network](Storage-Network.md)). Both are cosmetic
  convenience, gate nothing, are never logged or shown to others, and are removed in full by a
  data-erasure request. The "First Delivery" quest reads a progression gate that NeroLogistics opens for the
  player a rocket port's accepted launch is attributed to; that gate lives in Neroland Core's store.

### The port's dispatcher (Nerospace routing only)

Nerospace only launches a cargo flight **on behalf of a player**, so with Nerospace routing a rocket
cargo port stores one UUID that is needed for the port to work at all — its **dispatcher**:

| | |
| --- | --- |
| What | the UUID of the player who last picked a Nerospace destination on the port — never a name |
| Why | Nerospace needs someone to launch as (performing the shipping that player set up) |
| Where | on the port block only; never logged, never in telemetry |
| Shown as | "you", "someone else" or "nobody" — never the player's identity |
| Kept for | the life of the port; breaking it deletes the UUID, and the next player to configure the port replaces it |
| Erased by | Core's shared data-erasure hook — loaded ports at once, unloaded ports when they next load |

This is separate from attribution: it is stored whatever `perPlayerThroughputAttribution` says, because
it is functionally necessary rather than analytics. A port whose dispatcher was erased lists public
pads only and does not launch until someone right-clicks it.

This mirrors the ecosystem-wide pattern: any mod that stores player data routes erasure through Core
so a single request clears a player everywhere.

Map layers: with a Neroland map installed, drone ports and train stations within 64 blocks of you show on the map while you stand there, with the drone runs and train hauls under way between them (only when both ends are within those 64 blocks); NeroLogistics records no owners, so nothing farther away, no names and no storage are ever listed. See [Maps](Maps.md).

### Crash reporting

NeroLogistics sends anonymous crash reports to the developers via Sentry (EU servers): the stack trace
of an error in NeroLogistics' own code plus mod, loader, Minecraft, OS and Java versions. No names,
UUIDs, IP addresses, chat, coordinates or world data are sent, file paths are scrubbed of your account
name, and reports are capped at 10 per session. It is **on by default** and **opt-out**: set
`telemetryEnabled=false` in `config/nerologistics.properties` (client-local, takes effect on next
launch). Full disclosure in `PRIVACY.md` in the source repository.

## See also

- [Configuration](Configuration.md) · [Cross-Dimension Shipping](Cross-Dimension-Shipping.md)
