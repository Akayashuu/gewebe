package io.github.akayashuu.gewebe.fabric;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.systems.RenderSystem;
import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Point;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.Window;
import org.joml.Matrix4f;

final class Snapshots {
    private static final int GL_TEXTURE = 0x0DE1;
    private static final int PLAIN = 0;

    record Corner(Point place, float alpha) {}

    private final List<Integer> textures = new ArrayList<>();
    private int wide;
    private int tall;
    private int depth;

    void take(Window window, Box box) {
        fit(window);
        if (depth == textures.size()) {
            int texture = TextureUtil.generateTextureId();
            TextureUtil.prepareImage(texture, wide, tall);
            textures.add(texture);
        }
        double scale = window.getScaleFactor();
        int left = Math.clamp((int) Math.floor(box.x() * scale), 0, wide);
        int right = Math.clamp((int) Math.ceil(box.right() * scale), 0, wide);
        int top = Math.clamp((int) Math.floor(box.y() * scale), 0, tall);
        int bottom = Math.clamp((int) Math.ceil(box.bottom() * scale), 0, tall);
        int low = tall - bottom;
        if (right > left && bottom > top) {
            GlStateManager._bindTexture(textures.get(depth));
            GlStateManager._glCopyTexSubImage2D(
                    GL_TEXTURE, PLAIN, left, low, left, low, right - left, bottom - top);
        }
        depth++;
    }

    void put(Window window, Matrix4f place, List<Corner> corners) {
        depth--;
        double scale = window.getScaleFactor();
        BufferBuilder mesh =
                Tessellator.getInstance()
                        .begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
        for (Corner corner : corners) {
            Point at = corner.place;
            mesh.vertex(place, (float) at.x(), (float) at.y(), 0)
                    .texture((float) (at.x() * scale / wide), (float) (1 - at.y() * scale / tall))
                    .color(1, 1, 1, corner.alpha);
        }
        RenderSystem.setShader(GameRenderer::getPositionTexColorProgram);
        RenderSystem.setShaderTexture(0, textures.get(depth));
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        BufferRenderer.drawWithGlobalProgram(mesh.end());
        RenderSystem.enableDepthTest();
    }

    private void fit(Window window) {
        if (depth > 0
                || (wide == window.getFramebufferWidth()
                        && tall == window.getFramebufferHeight())) {
            return;
        }
        textures.forEach(TextureUtil::releaseTextureId);
        textures.clear();
        wide = window.getFramebufferWidth();
        tall = window.getFramebufferHeight();
    }
}
