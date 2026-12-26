package com.topher.originsitems.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.topher.originsitems.ModItems;
import com.topher.originsitems.OriginsItems;
import com.topher.originsitems.paste.ClientPasteData;
import io.github.edwinmindcraft.apoli.api.component.IPowerContainer;
import io.github.edwinmindcraft.apoli.common.registry.ApoliPowers;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * While the player holds Phantom Paste, or is phasing (a phantomized Phantom), outlines every pasted block near them.
 * Pasted blocks that touch share one outline: only the edges on the outside of the group are drawn.
 * The outline is thick and purple (see {@link PasteOutlineRenderType}).
 */
@Mod.EventBusSubscriber(modid = OriginsItems.MOD_ID, value = Dist.CLIENT)
public final class PhantomPasteOutline {
    /** Purple. */
    private static final float RED = 0.68F, GREEN = 0.28F, BLUE = 1.0F, ALPHA = 1.0F;
    /** Edges further than this many blocks from the camera aren't drawn. */
    private static final double RANGE = 64;

    /** Each edge is 4 numbers: the x, y, z of its lower end, then its axis (0 = x, 1 = y, 2 = z). */
    private static int[] edges = new int[0];
    private static int builtVersion = -1;

    private PhantomPasteOutline() {}

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || !canSeePaste(player)) {
            return;
        }
        if (builtVersion != ClientPasteData.version()) {
            edges = buildEdges(ClientPasteData.positions());
            builtVersion = ClientPasteData.version();
        }
        if (edges.length == 0) {
            return;
        }

        Vec3 camera = event.getCamera().getPosition();
        PoseStack.Pose pose = event.getPoseStack().last();
        Matrix4f matrix = pose.pose();
        Matrix3f normal = pose.normal();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(PasteOutlineRenderType.OUTLINE);

        for (int i = 0; i < edges.length; i += 4) {
            // Worked out relative to the camera in doubles, so lines stay steady far from the world's centre.
            double x = edges[i] - camera.x;
            double y = edges[i + 1] - camera.y;
            double z = edges[i + 2] - camera.z;
            if (x * x + y * y + z * z > RANGE * RANGE) {
                continue;
            }
            int axis = edges[i + 3];
            float dx = axis == 0 ? 1 : 0, dy = axis == 1 ? 1 : 0, dz = axis == 2 ? 1 : 0;
            lines.vertex(matrix, (float) x, (float) y, (float) z)
                    .color(RED, GREEN, BLUE, ALPHA).normal(normal, dx, dy, dz).endVertex();
            lines.vertex(matrix, (float) (x + dx), (float) (y + dy), (float) (z + dz))
                    .color(RED, GREEN, BLUE, ALPHA).normal(normal, dx, dy, dz).endVertex();
        }
        buffers.endBatch(PasteOutlineRenderType.OUTLINE);
    }

    @SubscribeEvent
    public static void onLogOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientPasteData.clear();
    }

    private static boolean canSeePaste(Player player) {
        return isHoldingPaste(player) || IPowerContainer.hasPower(player, ApoliPowers.PHASING.get());
    }

    private static boolean isHoldingPaste(Player player) {
        return player.getMainHandItem().is(ModItems.PHANTOM_PASTE.get())
                || player.getOffhandItem().is(ModItems.PHANTOM_PASTE.get());
    }

    /**
     * Finds the edges of the outline around the pasted blocks.
     * Every block edge is shared by 4 block spaces. The edge is drawn when the pasted ones among those 4 make a corner:
     * 1 or 3 of them, or 2 diagonal ones. 2 side by side make a flat surface, and 0 or 4 have nothing to outline.
     */
    private static int[] buildEdges(LongSet pasted) {
        IntArrayList out = new IntArrayList();
        // Edges already looked at, one set per axis, keyed by their lower end.
        LongSet[] seen = {new LongOpenHashSet(), new LongOpenHashSet(), new LongOpenHashSet()};
        int[] start = new int[3];
        int[] cell = new int[3];

        for (long packed : pasted) {
            BlockPos block = BlockPos.of(packed);
            for (int axis = 0; axis < 3; axis++) {
                int a = (axis + 1) % 3, b = (axis + 2) % 3;
                // The block's 4 edges along this axis.
                for (int i = 0; i < 2; i++) {
                    for (int j = 0; j < 2; j++) {
                        start[0] = block.getX();
                        start[1] = block.getY();
                        start[2] = block.getZ();
                        start[a] += i;
                        start[b] += j;
                        if (!seen[axis].add(BlockPos.asLong(start[0], start[1], start[2]))) {
                            continue;
                        }

                        // Which of the 4 spaces around the edge are pasted.
                        boolean[] around = new boolean[4];
                        int count = 0;
                        for (int k = 0; k < 4; k++) {
                            System.arraycopy(start, 0, cell, 0, 3);
                            cell[a] -= k & 1;
                            cell[b] -= k >> 1;
                            around[k] = pasted.contains(BlockPos.asLong(cell[0], cell[1], cell[2]));
                            if (around[k]) {
                                count++;
                            }
                        }
                        boolean diagonal = count == 2 && around[0] == around[3];
                        if (count == 1 || count == 3 || diagonal) {
                            out.add(start[0]);
                            out.add(start[1]);
                            out.add(start[2]);
                            out.add(axis);
                        }
                    }
                }
            }
        }
        return out.toIntArray();
    }
}
