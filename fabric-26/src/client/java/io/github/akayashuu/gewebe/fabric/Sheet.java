package io.github.akayashuu.gewebe.fabric;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.textures.FilterMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.jspecify.annotations.Nullable;

final class Sheet {
    private final GuiRenderState content = new GuiRenderState();
    private final List<ScreenRectangle> taken = new ArrayList<>();
    private @Nullable GuiRenderer renderer;
    private @Nullable RenderTarget target;
    private @Nullable TextureSetup drawn;

    GuiRenderState content() {
        return content;
    }

    boolean take(ScreenRectangle area) {
        if (taken.stream().anyMatch(area::intersects)) {
            return false;
        }
        taken.add(area);
        return true;
    }

    boolean unused() {
        return taken.isEmpty();
    }

    void clear() {
        content.reset();
        taken.clear();
        drawn = null;
    }

    void close() {
        if (renderer != null) {
            renderer.close();
        }
        if (target != null) {
            target.destroyBuffers();
        }
    }

    TextureSetup draw(FeatureRenderDispatcher features) {
        TextureSetup ready = drawn;
        if (ready == null) {
            ready = drawnOn(cleared(), features);
            drawn = ready;
        }
        return ready;
    }

    private TextureSetup drawnOn(RenderTarget sheet, FeatureRenderDispatcher features) {
        GuiRenderer own = renderer;
        if (own == null) {
            own = new GuiRenderer(content, features, List.of());
            renderer = own;
        }
        var game = Minecraft.getInstance().gameRenderer;
        RenderTarget screen = game.mainRenderTarget;
        game.mainRenderTarget = sheet;
        try {
            own.render();
        } finally {
            game.mainRenderTarget = screen;
        }
        own.endFrame();
        return TextureSetup.singleTexture(
                Objects.requireNonNull(sheet.getColorTextureView()),
                RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
    }

    private RenderTarget cleared() {
        RenderTarget screen = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        RenderTarget sheet = target;
        if (sheet == null) {
            sheet =
                    new TextureTarget(
                            "Gewebe sheet",
                            screen.width,
                            screen.height,
                            GpuFormat.RGBA8_UNORM,
                            GpuFormat.D32_FLOAT);
            target = sheet;
        } else if (sheet.width != screen.width || sheet.height != screen.height) {
            sheet.resize(screen.width, screen.height);
        }
        RenderSystem.getDevice()
                .createCommandEncoder()
                .clearColorTexture(
                        Objects.requireNonNull(sheet.getColorTexture()), GuiRenderer.CLEAR_COLOR);
        return sheet;
    }
}
