# Auto-Crafting

Your storage network can make things for you in two ways:

- **On request.** You ask for an item on the **Craft** tab of a [Storage Terminal](Storage-Network.md#storage-terminal).
  The network works out every step, makes the parts it lacks and leaves the result in storage.
- **All the time.** A **Pattern Crafter** keeps one recipe running for as long as the ingredients last.

![Pattern Encoder, Pattern Crafter and a Machine Link clamped on a furnace](https://raw.githubusercontent.com/Neroland/nerologistics/main/art/demo/nerologistics_demo_crafting.png)

## What you need

| Block or item | What it is for |
| --- | --- |
| **Pattern Card** | Holds one recipe: up to nine ingredients and one result. |
| **Pattern Encoder** | Writes a recipe onto a Blank Pattern Card. |
| **Pattern Crafter** | Runs cards with crafting table recipes. Needs power. |
| **Machine Link** | Runs cards on another machine, such as a furnace. Needs no power of its own. |
| **[Network Controller](Controller.md)** | Keeps the list of orders. Without one the network takes no orders. |
| **Storage Terminal** | Where you place an order and watch it. |

## Writing a Pattern Card

![The Pattern Encoder screen](https://raw.githubusercontent.com/Neroland/nerologistics/main/art/demo/nerologistics_demo_encoder.png)

1. Put **Blank Pattern Cards** in the encoder.
2. Lay out the recipe in the 3×3 grid by clicking its slots with items. The items are only copied, never used up.
3. Choose what the card is for:
   - **Crafting**: a crafting table recipe. The encoder looks up the result for you. This card goes in a Pattern Crafter.
   - **Machine**: a recipe for another machine. You set the result and the amounts yourself. This card goes in a
     Machine Link.
4. Press **Write card** and take the finished card.

A Pattern Card or a container full of items cannot be part of a recipe.

Hover a card to read its recipe. Put a written card alone in a crafting grid to get a blank one back.

A Pattern Crafter only takes crafting table recipes, so a card can never make something from nothing. For a machine
card, set exactly what the machine really does: the link hands over the ingredients and waits for the result.

## Pattern Crafter

Place it against a [duct](Universal-Duct-and-Storage.md) line and power it with an [Energy Cable](Conduits.md).

- The **card slots** take up to nine Pattern Cards. They run only when an order needs them. Ingredients come out of
  storage and results go back in.
- The **pattern grid** is the standing order. Click its nine slots with items to lay out a crafting
  table recipe. The crafter shows the result by itself and keeps making it into its output row, from where ducts and
  hoppers carry it away. It uses exactly the items you laid out, and gives back what the recipe leaves, such as
  empty buckets. Click with an empty
  cursor to clear a slot. Leave the grid empty if you only want orders.

Orders go first; the standing order gets what is left of each pass. Crafters from older versions keep
their pattern as long as it is a real crafting recipe. If a crafter stands still after the update, lay out its recipe again.

The crafter runs `autoCraftsPerInterval` crafts per pass, multiplied by the managing
[Network Controller](Controller.md)'s capacity, so network modules speed up crafting as well as transport. Each craft
costs energy.

## Machine Link

![The Machine Link screen](https://raw.githubusercontent.com/Neroland/nerologistics/main/art/demo/nerologistics_demo_link.png)

The link clamps onto the machine it faces. Place it on a furnace or any other machine that has an inventory, touch it
with a duct, and put machine cards in it.

- While an order needs one of its cards, the link puts the ingredients of whole runs into the machine.
- When the machine holds something one of the cards makes, the link brings it into storage.
- What an ingredient leaves behind, such as the bucket of a lava bucket, comes back to storage too.
- Its screen names the machine and says whether it is ready.

A furnace needs its fuel on the card as well. One coal smelts eight items, so a good iron card is 8 Raw Iron and
1 Coal for 8 Iron Ingots.

Keep ducts from feeding the same machine: set the duct face that touches it to disabled, or the duct may fill the machine
with something else.

## Ordering something

![A plan for 16 hoppers](https://raw.githubusercontent.com/Neroland/nerologistics/main/art/demo/nerologistics_demo_order.png)

1. Open a Storage Terminal or Wireless Terminal and press **Craft**. You see everything the cards on this network can
   make; the search box works here too.
2. Click an item and choose how many you want.
3. Read the plan. It lists every step, and in red anything storage does not have and no card can make.
4. Press **Start**.

![A running order](https://raw.githubusercontent.com/Neroland/nerologistics/main/art/demo/nerologistics_demo_progress.png)

**Orders** shows what is running, how far it is and what it is waiting for. The **x** cancels an order.

The parts are made for you. If you order a hopper with cards for hoppers, chests, planks and iron ingots, the network can
start from logs and raw iron.

## Good to know

- You can start an order with parts missing. It waits, and goes on as soon as they reach storage. An order that gets
  nowhere for five minutes is dropped.
- Whatever was already made stays in storage when an order is cancelled or dropped.
- Orders do not reserve stock. If you take the ingredients out, the order waits for more.
- A plan goes up to 8 levels deep and 256 steps long, and one order is for at most 4,096 items. A network runs up to
  8 orders at once.
- Orders are saved with the Network Controller. They hold items and counts, never who asked.
- With the NeroLink app you can place orders from your phone while you are in the game and near the network. See
  [Companion Link Module](Link-Module.md).

## Configuration

| Key | Default | Meaning |
| --- | --- | --- |
| `enableAutoCrafting` | `true` | Master toggle for the Pattern Crafter and for orders. |
| `enableCraftingRequests` | `true` | Whether the network takes orders. |
| `craftingMaxJobs` | `8` | Orders one network runs at once (1 to 64). |
| `craftingJobTimeoutTicks` | `6000` | How long an order may wait without progress (200 to 72000; 6000 is five minutes). |
| `craftIntervalTicks` | `20` | Ticks between crafting passes. |
| `autoCraftEnergyPerCraft` | `200` | NE charged per craft. |
| `autoCraftsPerInterval` | `4` | Base crafts per pass (scaled by the controller's capacity). |

## See also

- [Network Controller](Controller.md) · [Storage Network](Storage-Network.md) ·
  [Universal Duct & Native Storage](Universal-Duct-and-Storage.md) · [Terminals](Terminals.md)
