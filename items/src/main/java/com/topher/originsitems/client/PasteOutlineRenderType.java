package com.topher.originsitems.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.topher.originsitems.OriginsItems;
import java.util.OptionalDouble;
import net.minecraft.client.renderer.RenderType;

/**
 * How the Phantom Paste outline is drawn: thick lines, hidden behind blocks like Minecraft's own block outline.
 * It extends RenderType only to reach the drawing settings Minecraft keeps for its own render types.
 */
final class PasteOutlineRenderType extends RenderType {
    /** Line thickness in pixels. Minecraft's own block outline is about 2.5. */
    private static final double LINE_WIDTH = 4.0;

    static final RenderType OUTLINE = create(
            OriginsItems.MOD_ID + ":phantom_paste_outline",
            DefaultVertexFormat.POSITION_COLOR_NORMAL,
            VertexFormat.Mode.LINES,
            256,
            false,
            false,
            CompositeState.builder()
                    .setShaderState(RENDERTYPE_LINES_SHADER)
                    .setLineState(new LineStateShard(OptionalDouble.of(LINE_WIDTH)))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    // Pulled slightly towards the camera so the lines aren't lost in the block faces they sit on.
                    .setLayeringState(VIEW_OFFSET_Z_LAYERING)
                    .setDepthTestState(LEQUAL_DEPTH_TEST)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false));

    private PasteOutlineRenderType(String name, VertexFormat format, VertexFormat.Mode mode, int bufferSize,
                                   boolean affectsCrumbling, boolean sortOnUpload, Runnable setup, Runnable clear) {
        super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setup, clear);
    }
}
