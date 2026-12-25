package io.github.akayashuu.gewebe.fabric;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.state.gui.GuiRenderState;

final class SheetRenderer extends PictureInPictureRenderer<SheetState> {
    @Override
    public void prepare(
            SheetState state, GuiRenderState above, FeatureRenderDispatcher features, int scale) {
        TextureSetup texture = state.sheets().draw(state.sheet(), features);
        above.addGlyphToCurrentLayer(
                new Drawn(
                        GuiPipeline.TEXTURED_PREMULTIPLIED_ALPHA,
                        texture,
                        state.vertices(),
                        state.scissorArea(),
                        state.bounds()));
    }

    @Override
    public Class<SheetState> getRenderStateClass() {
        return SheetState.class;
    }

    @Override
    protected void renderToTexture(
            SheetState state, PoseStack place, SubmitNodeCollector collector) {}

    @Override
    protected String getTextureLabel() {
        return "gewebe_sheet";
    }
}
