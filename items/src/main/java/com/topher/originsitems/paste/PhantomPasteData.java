package com.topher.originsitems.paste;

import com.topher.originsitems.OriginsItems;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * The pasted blocks of one dimension, kept on the server and saved with the world
 * (in the dimension's data folder, as origins_items_phantom_paste.dat).
 */
public class PhantomPasteData extends SavedData {
    private static final String FILE_NAME = OriginsItems.MOD_ID + "_phantom_paste";

    private final LongSet positions = new LongOpenHashSet();

    public static PhantomPasteData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(PhantomPasteData::load, PhantomPasteData::new, FILE_NAME);
    }

    private static PhantomPasteData load(CompoundTag tag) {
        PhantomPasteData data = new PhantomPasteData();
        for (long pos : tag.getLongArray("Positions")) {
            data.positions.add(pos);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putLongArray("Positions", positions.toLongArray());
        return tag;
    }

    /**
     * Whether a block is pasted, on either side: the server's saved list, or on a player's game, the copy it was sent.
     */
    public static boolean isPasted(Level level, BlockPos pos) {
        if (level instanceof ServerLevel serverLevel) {
            return get(serverLevel).isPasted(pos);
        }
        return level.isClientSide && ClientPasteData.isPasted(pos);
    }

    public boolean isPasted(BlockPos pos) {
        return positions.contains(pos.asLong());
    }

    /** Pastes a block and tells the players in this dimension. Returns false if it was already pasted. */
    public boolean add(ServerLevel level, BlockPos pos) {
        if (!positions.add(pos.asLong())) {
            return false;
        }
        setDirty();
        PasteNetwork.sendChange(level, pos, true);
        return true;
    }

    /** Removes the paste from a block and tells the players in this dimension. Returns false if it had none. */
    public boolean remove(ServerLevel level, BlockPos pos) {
        if (!positions.remove(pos.asLong())) {
            return false;
        }
        setDirty();
        PasteNetwork.sendChange(level, pos, false);
        return true;
    }

    public long[] toArray() {
        return positions.toLongArray();
    }
}
