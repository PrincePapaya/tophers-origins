# Origins Items

A Forge 1.20.1 mod that adds new items to Origins.

| Item | Recipe | Notes |
| --- | --- | --- |
| Phantom Paste | 2 phantom membranes, 1 iron nugget and 1 iron plate (`AS` / `NA`). Iron plates come from Create. Unlocked in the recipe book when you pick up a phantom membrane. | Right-click a block to paste it. Has 64 durability: each pasted block uses 1, and it breaks when it runs out. Left-click a pasted block while holding paste to remove it. Blocks can't be broken while holding paste in your main hand. Placing a block with paste in your off hand pastes that block too. Holding paste, or being a phantomized Phantom, outlines every pasted block within 64 blocks in thick purple lines; touching pasted blocks share one outline. Phantomized Phantoms can't phase through pasted blocks, as with obsidian. Looks like an enchanted glow ink sac for now. |
| Sacrifice Dagger | None: creative mode or `/give` only. | Right-click to give up your origin: you become Human and the dagger breaks with the elder guardian's curse sound (it's kept in creative). Does nothing if you're already Human or haven't chosen an origin. Only changes the main Origin layer. Looks like an enchanted ghast tear for now. |

## Opening it in VS Code
1. Install the **Extension Pack for Java** and **Gradle for Java** extensions (VS Code suggests them when you open the folder).
2. Choose **File > Open Folder** and pick this `items` folder, not the whole repository.
3. Wait for the Java import to finish. The first time downloads Minecraft, Forge and Origins, so it can take several minutes.

## Running it
Use the terminal in VS Code. On Windows write `.\gradlew` instead of `./gradlew`.

| Command | What it does |
| --- | --- |
| `./gradlew runClient` | Starts Minecraft with Forge, Origins and this mod |
| `./gradlew runServer` | Starts a test server (the first run asks you to accept the EULA in `run-server/eula.txt`) |
| `./gradlew build` | Makes the mod jar in `build/libs/` |
| `./gradlew genVSCodeRuns` | Adds client and server entries to VS Code's Run and Debug panel |

The jar goes in the `mods` folder on the server and on every client, next to Origins.

## Where things are
- `gradle.properties`: the mod's name and version, and the Forge and Origins versions.
- `src/main/java/com/topher/originsitems/ModItems.java`: the list of items.
- `src/main/java/com/topher/originsitems/OriginsItems.java`: the mod's starting point, and the creative tab entry.
- `src/main/java/com/topher/originsitems/paste/`: Phantom Paste: the item, the saved list of pasted blocks (one per dimension), and syncing it to players.
- `src/main/java/com/topher/originsitems/client/PhantomPasteOutline.java`: draws the outline while you hold paste or are phantomized.
- `src/main/java/com/topher/originsitems/dagger/`: the Sacrifice Dagger.
- `src/main/java/com/topher/originsitems/mixin/`: changes to other mods' code. `PhasingPowerMixin` stops phasing through pasted blocks.
- `src/main/resources/data/origins_items/recipes/`: crafting recipes.
- `src/main/resources/data/origins_items/advancements/recipes/`: when each recipe appears in the recipe book.
- `src/main/resources/assets/origins_items/`: item names and models.

To give Phantom Paste its own texture, save a 16x16 PNG as
`src/main/resources/assets/origins_items/textures/item/phantom_paste.png`, then change `layer0` in
`models/item/phantom_paste.json` (now the glow ink sac) to `origins_items:item/phantom_paste`.
