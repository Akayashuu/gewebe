package dev.vsk.vitrail.fabric;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.vsk.vitrail.geometry.Box;
import dev.vsk.vitrail.paint.Canvas;
import dev.vsk.vitrail.paint.Stroke;
import dev.vsk.vitrail.style.Colour;
import dev.vsk.vitrail.style.Font;
import dev.vsk.vitrail.style.Shadow;
import dev.vsk.vitrail.style.Value;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

/** A canvas that draws on the screen of the game. */
public final class GameCanvas implements Canvas {
    private static final String ITEM = "item:";
    private static final int SPRITE = 16;
    private static final double ITEM_DEPTH = 150;
    private static final int SHADOW_RINGS = 6;
    private static final int FAINTEST = 4;
    private static final boolean SHADED = false;

    private final DrawContext context;
    private final GameLetters letters;
    private final Deque<Double> fades = new ArrayDeque<>();
    private double depth;

    /** A canvas over what the game is drawing now. */
    public GameCanvas(DrawContext context, GameLetters letters) {
        this.context = context;
        this.letters = letters;
    }

    @Override
    public void fill(Box box, double radius, Value paint) {
        Mesh mesh = mesh();
        Mesh.Ink ink = Mesh.ink(box, paint);
        double soft = radius > 0 ? pixel() / 2 : 0;
        Contour inner = new Contour(box, radius).grown(-soft);
        mesh.solid(inner, ink);
        if (soft > 0) {
            mesh.band(new Contour(box, radius).grown(soft), Mesh.faded(ink, 0), inner, ink);
        }
    }

    @Override
    public void border(Box box, double radius, Stroke stroke) {
        Mesh mesh = mesh();
        Mesh.Ink ink = Mesh.ink(box, stroke.colour());
        Mesh.Ink clear = Mesh.faded(ink, 0);
        double soft = radius > 0 ? pixel() / 2 : 0;
        Contour edge = new Contour(box, radius);
        Contour outer = edge.grown(-soft);
        Contour inner = edge.grown(soft - stroke.width());
        mesh.band(outer, ink, inner, ink);
        if (soft > 0) {
            mesh.band(edge.grown(soft), clear, outer, ink);
            mesh.band(inner, ink, edge.grown(-soft - stroke.width()), clear);
        }
    }

    @Override
    public void shadow(Box box, double radius, Shadow shadow) {
        Mesh mesh = mesh();
        Box moved = box.shifted(shadow.right(), shadow.down());
        Mesh.Ink ink = Mesh.ink(moved, shadow.colour());
        double half = Math.min(shadow.blur() / 2, Math.min(box.width(), box.height()) / 2);
        Contour edge = new Contour(moved, Math.max(radius, half));
        mesh.solid(edge.grown(-half), ink);
        for (int ring = 0; ring < SHADOW_RINGS; ring++) {
            double from = (double) ring / SHADOW_RINGS;
            double to = (double) (ring + 1) / SHADOW_RINGS;
            mesh.band(
                    edge.grown(2 * half * to - half),
                    Mesh.faded(ink, (1 - to) * (1 - to)),
                    edge.grown(2 * half * from - half),
                    Mesh.faded(ink, (1 - from) * (1 - from)));
        }
    }

    @Override
    public void words(String words, Box box, Font font, Colour colour) {
        if (colour.alpha() < FAINTEST) {
            return;
        }
        MatrixStack place = context.getMatrices();
        float scale = (float) letters.scale(font);
        place.push();
        place.translate(box.x(), box.y() + scale / 2, depth);
        place.scale(scale, scale, 1);
        context.drawText(
                letters.renderer(), letters.written(words, font), 0, 0, colour.packed(), SHADED);
        place.pop();
    }

    @Override
    public void picture(String source, Box box) {
        MatrixStack place = context.getMatrices();
        float wide = (float) box.width() / SPRITE;
        float tall = (float) box.height() / SPRITE;
        context.draw();
        place.push();
        if (source.startsWith(ITEM)) {
            Identifier name = Identifier.of(source.substring(ITEM.length()));
            place.translate(box.x(), box.y(), depth + (SPRITE - ITEM_DEPTH) * wide);
            place.scale(wide, tall, wide);
            context.drawItem(new ItemStack(Registries.ITEM.get(name)), 0, 0);
            depth += 2 * SPRITE * wide;
        } else {
            place.translate(box.x(), box.y(), depth);
            place.scale(wide, tall, 1);
            RenderSystem.enableBlend();
            context.drawTexture(Identifier.of(source), 0, 0, 0, 0, SPRITE, SPRITE, SPRITE, SPRITE);
        }
        place.pop();
        context.draw();
    }

    @Override
    public void clip(Box box) {
        context.draw();
        context.enableScissor(
                (int) Math.floor(box.x()),
                (int) Math.floor(box.y()),
                (int) Math.ceil(box.x() + box.width()),
                (int) Math.ceil(box.y() + box.height()));
    }

    @Override
    public void release() {
        context.draw();
        context.disableScissor();
    }

    @Override
    public void fade(double opacity) {
        context.draw();
        fades.push(opacity * strength());
        dim();
    }

    @Override
    public void restore() {
        context.draw();
        fades.pop();
        dim();
    }

    private void dim() {
        RenderSystem.setShaderColor(1, 1, 1, (float) strength());
    }

    private double strength() {
        return fades.isEmpty() ? 1 : fades.peek();
    }

    private static double pixel() {
        return 1 / MinecraftClient.getInstance().getWindow().getScaleFactor();
    }

    private Mesh mesh() {
        return new Mesh(
                context.getVertexConsumers().getBuffer(RenderLayer.getGui()),
                context.getMatrices().peek().getPositionMatrix(),
                depth);
    }
}
