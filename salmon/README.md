# Salmon origin

A small, fast fish that breathes underwater and slowly runs out of air on land.

| Power | What it does |
| --- | --- |
| Gills | Breathe underwater, suffocate on land (one air bubble every 2 seconds). |
| Fast Swimmer | Swim faster. |
| Tiny | About 0.8 blocks tall and 0.27 wide (uses Pehkui). |
| Fragile | 7 hearts. |
| Water / Air Swim | A Water meter (shows when not full) refills in water. Toggle Air Swim with the primary ability key, then sprint out of water to swim through the air. Uses 1 Water every 2 ticks (full meter = 10 seconds) and leaves a trail of water particles. |

## Requirements
Minecraft 1.20.1, Forge 47.1.43 or newer, Origins (Forge), Pehkui.
Put the jar in the `mods` folder on the server and on every client.

## Files
- `dist/` – the built mod jar.
- `src/main/resources/data/salmon/` – the origin and power JSON files.
- `src/main/java/com/topher/salmon/SalmonOrigin.java` – the breathing code. It hooks Forge's
  `LivingBreatheEvent` and adds two power types, `salmon:breathe_underwater` and
  `salmon:suffocate_in_air`. Drain speed is `TICKS_PER_BUBBLE` in that file.
- `stubs/` – compile-only stand-ins for Forge/Apoli classes, used by `build.sh`.

## Building
Run `./build.sh` (needs a Java 17+ JDK and `zip`). The jar lands in `dist/`.
