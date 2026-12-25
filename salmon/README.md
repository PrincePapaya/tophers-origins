# Salmon origin

A small, fast fish that breathes water, carries a limited supply of it on land, and can swim through the air.
The mod is JSON only: an Origins datapack packaged as a Forge mod.

| Power | What it does |
| --- | --- |
| Gills | Breathe with Water instead of air (no bubbles). At 0 Water you take 1 heart of drowning damage every second. Water Breathing, or a Create diving helmet with a backtank, stops it. |
| Water | A Water bar from 0 to 300. Refills by 15 a tick under water, drains by 1 every 2 ticks out of it (not with Water Breathing), and refills on respawn. Drinking a potion, a milk bucket or a Potion Bundles potion gives 200. |
| Fast Swimmer | Swim 1.5 times as fast. |
| Tiny | Half height and width (Pehkui), and 7 hearts instead of 10. |
| Air Swim | Keep swimming out of the water while you have Water, which costs 3 more a tick. Hold jump to rise and sneak to sink. |
| Water Trail | Drips water behind you while you air swim. |
| Water Jet | Hold the primary power key to spray water: 3 Water a use. Puts out fire, hurts blazes, endermen, snow golems, striders and origins that are hurt by water, and pushes mobs back. |
| Fish Eyes | No fog under water; the screen is tinted blue out of it. |

It also has Origins' Aqua Affinity, Aquatic and Like Water powers.

## Requirements
Minecraft 1.20.1, Forge 47.1.43 or newer, Origins (Forge) and Pehkui.
Put the jar in the `mods` folder on the server and on every client.

Optional: Create with Create Origins Compat (backtank breathing), and Potion Bundles (bundles restore Water).

## Files
- `src/main/resources/data/salmon/origins/salmon.json`: the origin and its list of powers.
- `src/main/resources/data/salmon/powers/`: one file per power. Water's numbers are in `water.json`.
- `src/main/resources/data/salmon/tags/`: mobs hurt by the Water Jet, and drinks that restore Water.
- `dist/`: the built mod jar.

## Building
Run `./build.sh` in Git Bash. It zips the resources into `dist/salmon_origin-<version>.jar`, using the version
in `src/main/resources/META-INF/mods.toml`.
