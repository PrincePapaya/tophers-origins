# Salmon origin

A small, fast fish that breathes underwater and slowly runs out of air on land.

| Power | What it does |
| --- | --- |
| Gills | Breathe with Water instead of air (no bubbles). Water drains on land (full meter = 10 s), refills in water (1 s). At 0 you take 1 heart of drowning damage every half second. Water Breathing or Conduit Power stop the drain. |
| Fast Swimmer | Swim faster. |
| Tiny | About 0.8 blocks tall and 0.27 wide (uses Pehkui). |
| Fragile | 7 hearts. |
| Water / Air Swim | One Water bar, shown where the air bubbles normally are; refills in water, and anywhere in creative. Double jump out of water to air swim (normal water movement: sprint to swim, hold jump to rise) until you land, touch water or run out. Air swimming costs extra Water, tints the screen edges blue and swirls water around you. |

## Requirements
Minecraft 1.20.1, Forge 47.1.43 or newer, Origins (Forge), Pehkui.
Put the jar in the `mods` folder on the server and on every client.

## Files
- `dist/` – the built mod jar.
- `src/main/resources/data/salmon/` – the origin and power JSON files.
- `src/main/java/com/topher/salmon/` – Java code. Water is stored in the vanilla air value so it syncs
  smoothly; tuning numbers are at the top of `SalmonOrigin.java`. `SalmonClient.java` hides the bubbles.
  Minecraft methods are called by SRG names (see `stubs/net/minecraft/world/entity/Entity.java`), and
  `META-INF/accesstransformer.cfg` opens two Entity fields.
- `stubs/` – compile-only stand-ins for Forge/Apoli classes, used by `build.sh`.

## Building
Run `./build.sh` (needs a Java 17+ JDK and `zip`). The jar lands in `dist/`.
