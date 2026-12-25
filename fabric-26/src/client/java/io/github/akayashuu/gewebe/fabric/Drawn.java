package io.github.akayashuu.gewebe.fabric;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.jspecify.annotations.Nullable;

record Drawn(
        GuiPipeline pipeline,
        TextureSetup textureSetup,
        Vertices vertices,
        @Nullable ScreenRectangle scissorArea,
        @Nullable ScreenRectangle bounds)
        implements GuiElementRenderState {
    static Drawn colours(Vertices vertices, @Nullable ScreenRectangle scissor) {
        return new Drawn(
                GuiPipeline.DEFAULT,
                TextureSetup.noTexture(),
                vertices,
                scissor,
                seen(vertices, scissor));
    }

    static Drawn pictures(
            GuiPipeline pipeline,
            TextureSetup texture,
            Vertices vertices,
            @Nullable ScreenRectangle scissor) {
        return new Drawn(pipeline, texture, vertices, scissor, seen(vertices, scissor));
    }

    static @Nullable ScreenRectangle seen(Vertices vertices, @Nullable ScreenRectangle scissor) {
        ScreenRectangle around = vertices.around();
        return scissor == null ? around : scissor.intersection(around);
    }

    @Override
    public void buildVertices(VertexConsumer out) {
        if (textureSetup.texure0() == null) {
            vertices.colours(out);
        } else {
            vertices.pictures(out);
        }
    }
}
