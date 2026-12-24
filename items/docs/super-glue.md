# How super glue works

Notes for a future feature. None of this is in the mod yet.

Super glue comes from the **Create** mod. Origins (Forge) 1.20.1 has no glue item; its only item is the
Orb of Origin. These notes are from Create's 1.20.1 code, in
[`content/contraptions/glue`](https://github.com/Creators-of-Create/Create/tree/588124239141029c5321afd38d20c2eaf872b32b/src/main/java/com/simibubi/create/content/contraptions/glue).

## What happens when you use it
1. **First click** picks a corner block. This is only remembered on the player's own game.
2. **Aiming at a second block** draws a box between the two and checks that the blocks inside connect.
   The corners can be up to 24 blocks apart. Sneak-clicking cancels.
3. **Second click** sends both corners to the server, which checks reach, distance, connection and glue again.
4. The server uses 1 durability (super glue has 99) and creates an invisible **glue entity** the size of the box.
5. **Left-clicking** a glue box while holding glue removes it.

Holding glue in the off hand also glues each block you place to the one you placed it against.

## The main pieces
| File | Job |
| --- | --- |
| `SuperGlueItem` | The item. Mostly stops the block you click from opening or being used. |
| `SuperGlueSelectionHandler` | Player's side: the two clicks, the outline and the messages. |
| `SuperGlueSelectionPacket` | Sends the two corners to the server, which checks them again. |
| `SuperGlueSelectionHelper` | Finds connected blocks and uses up glue. |
| `SuperGlueEntity` | The saved glue box. `isGlued` answers "are these two blocks glued together?" |
| `SuperGlueHandler` | The off-hand shortcut. |

## What to know before reusing it
- Glue does nothing to blocks by itself. Create's moving contraptions ask `isGlued` when deciding which blocks
  move together. Without Create, this mod would need its own reason for blocks to be glued.
- The selection box, packet and saved entity are the reusable ideas. The outlines and the connection check use
  Create's own helper code, so they would need replacing, or Create would have to be a dependency.
- Create's code is MIT licensed, so it can be reused if its license notice is kept. Its textures and other
  assets are All Rights Reserved, so they can't be copied.
