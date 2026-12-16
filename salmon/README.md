# Salmon origin

A small, fast fish that breathes underwater and slowly runs out of air on land.

| Power | What it does |
| --- | --- |
| Gills | Breathe with Water instead of air (no bubbles). Water drains on land and refills in water (rates and capacity are at the top of `WaterMeter.java`). At 0 you take 1 heart of drowning damage every half second, counted from when you run out. Water Breathing or Conduit Power stop the drain. |
| Fast Swimmer | Swim faster. |
| Crawler | Always crawls out of water, but jumps full height and can sprint while crawling (hold sprint). |
| Tiny | About 0.8 blocks tall and 0.27 wide (Pehkui), set once when you pick the origin and again on respawn (no repeating check). |
| Fragile | 7 hearts. |
| Water / Air Swim | One Water bar, shown where the air bubbles normally are; refills in water, and anywhere in creative. Swim out of the water and you keep swimming through the air, or double jump on land to start. Air swimming works like swimming in water (move forward to swim at full speed, hold jump to rise, sneak to sink) until you land or run out of Water, and costs extra Water. You don't sink while idle in water or in the air. Out of water the screen edges are tinted blue. Air swimming also swirls dripstone water around you, which streams back along your path (or spirals down while you float). |

## Requirements
Minecraft 1.20.1, Forge 47.1.43 or newer, Origins (Forge), Pehkui.
Put the jar in the `mods` folder on the server and on every client.

## Files
- `dist/` – the built mod jar.
- `src/main/resources/data/salmon/` – the origin and power JSON files.
- `src/main/java/com/topher/salmon/` – Java code. Water is stored in the vanilla air value so it syncs
  smoothly; Water tuning numbers are at the top of `WaterMeter.java`. `SalmonClient.java` hides the bubbles.
  Minecraft methods are called by SRG names (see `stubs/net/minecraft/world/entity/Entity.java`), and
  `META-INF/accesstransformer.cfg` opens a few fields and one particle method.
- `stubs/` – compile-only stand-ins for Forge/Apoli classes, used by `build.sh`.

## Building
Run `./build.sh` (needs a Java 17+ JDK and `zip`). The jar lands in `dist/`.

## How the Water meter works
All of it is in `WaterMeter.java` (tuning numbers at the top). Once per game tick, on the server:
1. In water (or creative): Water goes up by `REFILL_PER_TICK`. Otherwise it goes down by `BREATH_PER_TICK`
   (unless Water Breathing / Conduit Power) plus `AIR_SWIM_PER_TICK` while air swimming.
2. Water is kept as a decimal between 0 and `CAPACITY`, rounded up and written into the vanilla air value,
   which Minecraft sends to the player. The Water bar draws exactly that value.
3. At 0 Water you take a 2-damage drowning hit every `DROWN_INTERVAL` ticks.

`/tag @s add salmon_debug` shows your Water and the current rate on the action bar
(`/tag @s remove salmon_debug` to turn it off).
