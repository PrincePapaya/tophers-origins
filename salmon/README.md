# Salmon origin

A small, fast fish that breathes underwater and slowly runs out of air on land.

| Power | What it does |
| --- | --- |
| Gills | Breathe with your Water meter instead of air (no air bubbles). Water drains on land (full meter = 10 seconds) and refills in water. At 0 you take 1 heart of drowning damage per second. Water Breathing or Conduit Power stop the drain. |
| Fast Swimmer | Swim faster. |
| Tiny | About 0.8 blocks tall and 0.27 wide (uses Pehkui). |
| Fragile | 7 hearts. |
| Water / Air Swim | The Water meter (shows when not full) is shared by breathing and Air Swim. Toggle Air Swim with the primary ability key, then sprint out of water to swim through the air. Air swimming uses Water twice as fast as breathing and leaves a trail of water particles. |

## Requirements
Minecraft 1.20.1, Forge 47.1.43 or newer, Origins (Forge), Pehkui.
Put the jar in the `mods` folder on the server and on every client.

## Files
- `dist/` – the built mod jar.
- `src/main/resources/data/salmon/` – the origin and power JSON files.
- `src/main/java/com/topher/salmon/SalmonOrigin.java` – the breathing code. It hooks Forge's
  `LivingBreatheEvent` and adds the `salmon:breathe_with_water` power type, which keeps vanilla air
  full. Breathing drain is in `powers/breathing.json`, damage in `powers/dry_out.json`.
- `stubs/` – compile-only stand-ins for Forge/Apoli classes, used by `build.sh`.

## Building
Run `./build.sh` (needs a Java 17+ JDK and `zip`). The jar lands in `dist/`.
