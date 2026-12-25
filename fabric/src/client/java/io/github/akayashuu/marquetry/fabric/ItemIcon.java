package io.github.akayashuu.marquetry.fabric;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.TexturedRenderLayers;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;

record ItemIcon(ItemStack stack) {
    private static final int SIZE = 16;
    private static final boolean LEFT_HANDED = false;

    void draw(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        BakedModel model = client.getItemRenderer().getModel(stack, client.world, client.player, 0);
        VertexConsumerProvider buffers = context.getVertexConsumers();
        MatrixStack place = context.getMatrices();
        place.push();
        place.translate(SIZE / 2f, SIZE / 2f, 0);
        place.scale(SIZE, -SIZE, SIZE);
        if (!model.isSideLit()) {
            DiffuseLighting.disableGuiDepthLighting();
        }
        client.getItemRenderer()
                .renderItem(
                        stack,
                        ModelTransformationMode.GUI,
                        LEFT_HANDED,
                        place,
                        layer -> buffers.getBuffer(fading(layer)),
                        LightmapTextureManager.MAX_LIGHT_COORDINATE,
                        OverlayTexture.DEFAULT_UV,
                        model);
        context.draw();
        DiffuseLighting.enableGuiDepthLighting();
        place.pop();
    }

    private static RenderLayer fading(RenderLayer layer) {
        return layer.equals(TexturedRenderLayers.getEntityCutout())
                ? TexturedRenderLayers.getEntityTranslucentCull()
                : layer;
    }
}
