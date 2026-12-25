package com.topher.originsitems.paste;

import com.topher.originsitems.OriginsItems;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** Sends the pasted blocks from the server to players, so their game can draw the outline. */
public final class PasteNetwork {
    /** Change this when a message changes, so mismatched versions refuse to connect. */
    private static final String VERSION = "1";

    // Newer Forge builds suggest ResourceLocation.fromNamespaceAndPath, but older 47.x servers don't have it.
    @SuppressWarnings("removal")
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(OriginsItems.MOD_ID, "phantom_paste"), () -> VERSION, VERSION::equals, VERSION::equals);

    private PasteNetwork() {}

    public static void register() {
        CHANNEL.messageBuilder(SyncAll.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncAll::encode).decoder(SyncAll::decode).consumerMainThread(SyncAll::handle).add();
        CHANNEL.messageBuilder(Change.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Change::encode).decoder(Change::decode).consumerMainThread(Change::handle).add();
    }

    /** Sends every pasted block in the player's current dimension, replacing what their game had. */
    public static void sendAll(ServerPlayer player) {
        long[] positions = PhantomPasteData.get(player.serverLevel()).toArray();
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncAll(positions));
    }

    static void sendChange(ServerLevel level, BlockPos pos, boolean added) {
        CHANNEL.send(PacketDistributor.DIMENSION.with(level::dimension), new Change(pos, added));
    }

    record SyncAll(long[] positions) {
        void encode(FriendlyByteBuf buf) {
            buf.writeLongArray(positions);
        }

        static SyncAll decode(FriendlyByteBuf buf) {
            return new SyncAll(buf.readLongArray());
        }

        void handle(Supplier<NetworkEvent.Context> context) {
            ClientPasteData.setAll(positions);
        }
    }

    record Change(BlockPos pos, boolean added) {
        void encode(FriendlyByteBuf buf) {
            buf.writeBlockPos(pos);
            buf.writeBoolean(added);
        }

        static Change decode(FriendlyByteBuf buf) {
            return new Change(buf.readBlockPos(), buf.readBoolean());
        }

        void handle(Supplier<NetworkEvent.Context> context) {
            ClientPasteData.change(pos, added);
        }
    }
}
