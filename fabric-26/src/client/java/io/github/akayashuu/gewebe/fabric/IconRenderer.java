package io.github.akayashuu.gewebe.fabric;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.jspecify.annotations.Nullable;

final class IconRenderer extends PictureInPictureRenderer<IconState> {
    private static final int BRIGHT = 0xF000F0;

    private @Nullable Object shown;

    @Override
    public Class<IconState> getRenderStateClass() {
        return IconState.class;
    }

    @Override
    protected void renderToTexture(
            IconState state, PoseStack place, SubmitNodeCollector collector) {
        place.scale(1, -1, -1);
        Minecraft.getInstance()
                .gameRenderer
                .lighting()
                .setupFor(
                        state.item().usesBlockLight()
                                ? Lighting.Entry.ITEMS_3D
                                : Lighting.Entry.ITEMS_FLAT);
        state.item().submit(place, collector, BRIGHT, OverlayTexture.NO_OVERLAY, 0);
        shown = state.item().getModelIdentity();
    }

    @Override
    protected boolean textureIsReadyToBlit(IconState state) {
        return !state.item().isAnimated() && state.item().getModelIdentity().equals(shown);
    }

    @Override
    protected float getTranslateY(int height, int scale) {
        return height / 2F;
    }

    @Override
    protected String getTextureLabel() {
        return "gewebe_icon";
    }
}
