# Mob Griefing Controls

A small Forge 1.20.1 mod that sets the `mobGriefing` gamerule for one kind of mob at a time.
Put `dist/mob_griefing-1.0.0.jar` in the server's `mods` folder. Players don't need it.

| Command | What it does |
| --- | --- |
| `/mobgriefing enderman false` | Stops endermen griefing |
| `/mobgriefing wither true` | Lets withers grief, even if the gamerule is off |
| `/mobgriefing enderman default` | Endermen follow the gamerule again |
| `/mobgriefing enderman` | Shows the setting for endermen |
| `/mobgriefing` | Shows the gamerule and every mob that has its own setting |

- A mob with no setting follows `/gamerule mobGriefing`.
- It needs the same permission as `/gamerule` (level 2), and works in command blocks and datapack functions.
- Settings are saved with the world, in `data/mob_griefing.dat`.
- Mobs from other mods work too, with their full id (`/mobgriefing somemod:some_mob false`), as long as
  that mod asks Forge before griefing. One that reads the gamerule directly ignores these settings.
- Fireballs and wither skulls count as the mob that fired them.
- Turning griefing off also stops the useful things the gamerule covers, such as villagers farming,
  sheep eating grass, and piglins picking up gold.

## Why this isn't a datapack
A datapack can only switch `mobGriefing` for the whole server at once. Forge asks about each mob separately
(`EntityMobGriefingEvent`), and only a mod can answer.

## Building
`./gradlew build` makes the jar in `build/libs/`. Copy it to `dist/`.
