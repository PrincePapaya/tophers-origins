package com.topher.originsitems.paste;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import it.unimi.dsi.fastutil.longs.LongSets;
import net.minecraft.core.BlockPos;

/**
 * The player's own copy of the pasted blocks in the dimension they are in, sent by the server.
 * Only used on the player's game. It uses no client-only classes, so servers can load it safely.
 */
public final class ClientPasteData {
    private static final LongSet POSITIONS = new LongOpenHashSet();
    /** Goes up on every change, so the outline knows when to rebuild. */
    private static int version;

    private ClientPasteData() {}

    public static boolean isPasted(BlockPos pos) {
        return POSITIONS.contains(pos.asLong());
    }

    public static LongSet positions() {
        return LongSets.unmodifiable(POSITIONS);
    }

    public static int version() {
        return version;
    }

    static void setAll(long[] positions) {
        POSITIONS.clear();
        for (long pos : positions) {
            POSITIONS.add(pos);
        }
        version++;
    }

    static void change(BlockPos pos, boolean added) {
        boolean changed = added ? POSITIONS.add(pos.asLong()) : POSITIONS.remove(pos.asLong());
        if (changed) {
            version++;
        }
    }

    public static void clear() {
        POSITIONS.clear();
        version++;
    }
}
