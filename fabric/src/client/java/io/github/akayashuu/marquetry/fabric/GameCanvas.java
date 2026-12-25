package io.github.akayashuu.marquetry.fabric;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.akayashuu.marquetry.geometry.Box;
import io.github.akayashuu.marquetry.geometry.Edges;
import io.github.akayashuu.marquetry.geometry.Matrix;
import io.github.akayashuu.marquetry.geometry.Point;
import io.github.akayashuu.marquetry.paint.Canvas;
import io.github.akayashuu.marquetry.paint.Outline;
import io.github.akayashuu.marquetry.paint.Stroke;
import io.github.akayashuu.marquetry.style.Colour;
import io.github.akayashuu.marquetry.style.Corners;
import io.github.akayashuu.marquetry.style.Font;
import io.github.akayashuu.marquetry.style.Gradient;
import io.github.akayashuu.marquetry.style.Paint;
import io.github.akayashuu.marquetry.style.Shadows;
import io.github.akayashuu.marquetry.view.View;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.function.IntFunction;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;

/** A canvas that draws with the renderer of the game. */
public final class GameCanvas implements Canvas {
    private static final int SPRITE = 16;
    private static final double DEEPEST = 4000;
    private static final int SHADOW_RINGS = 6;
    private static final int FAINTEST = 4;
    private static final int PARTS = 4;
    private static final int GL_DEPTH = 0x100;

    private enum Shade {
        NONE;

        boolean dark() {
            return this != NONE;
        }
    }

    private final DrawContext context;
    private final GameLetters letters;
    private final Clips clips;
    private final double pixel;
    private final Deque<Double> fades = new ArrayDeque<>();
    private final Deque<Matrix> bends = new ArrayDeque<>();
    private double depth;

    private GameCanvas(DrawContext context, GameLetters letters) {
        var window = MinecraftClient.getInstance().getWindow();
        this.context = context;
        this.letters = letters;
        this.clips = new Clips(window);
        this.pixel = 1 / window.getScaleFactor();
    }

    /** Draws a view over what the game is drawing now. */
    public static void draw(DrawContext context, GameLetters letters, View view) {
        context.draw();
        RenderSystem.disableCull();
        view.draw(new GameCanvas(context, letters));
        context.draw();
        RenderSystem.enableCull();
    }

    @Override
    public void fill(Outline outline, Paint paint) {
        double soft = soft(outline);
        int steps = outline.corners().square() ? Contour.SHARP : Contour.SMOOTH;
        List<Point> inner = Contour.of(outline.grown(-soft), steps);
        Mesh mesh = mesh();
        if (paint instanceof Gradient gradient) {
            Blend blend = new Blend(outline.box(), gradient);
            List<Point> fine = Contour.divided(inner, PARTS);
            for (Blend.Tile tile : blend.tiles(fine)) {
                mesh.solid(tile.points(), tile.colours()::get);
            }
            if (soft > 0) {
                List<Point> outer = Contour.divided(Contour.of(outline.grown(soft), steps), PARTS);
                mesh.band(outer, fine, at -> blend.faded(0), at -> blend);
            }
        } else if (paint instanceof Colour colour) {
            mesh.solid(inner, at -> colour);
            if (soft > 0) {
                List<Point> outer = Contour.of(outline.grown(soft), steps);
                mesh.band(outer, inner, at -> point -> colour.strength(0), at -> point -> colour);
            }
        }
    }

    @Override
    public void border(Outline outline, Stroke stroke) {
        double soft = soft(outline);
        int steps = outline.corners().square() ? Contour.SHARP : Contour.SMOOTH;
        List<Colour> around = around(stroke);
        int every = steps + 1;
        IntFunction<Ink> ink =
                at -> {
                    int side = Math.floorDiv(at + 1 + steps / 2, every);
                    Colour colour = around.get(side % Contour.CORNERS);
                    return point -> colour;
                };
        IntFunction<Ink> clear = at -> ink.apply(at).faded(0);
        Outline inside = inside(outline, stroke);
        List<Point> outer = Contour.of(outline.grown(-soft), steps);
        List<Point> inner = Contour.of(inside.grown(soft), steps);
        Mesh mesh = mesh();
        mesh.band(outer, inner, ink, ink);
        if (soft > 0) {
            mesh.band(Contour.of(outline.grown(soft), steps), outer, clear, ink);
            mesh.band(inner, Contour.of(inside.grown(-soft), steps), ink, clear);
        }
    }

    @Override
    public void shadow(Outline outline, Shadows.Shadow shadow) {
        Box moved = outline.box().shifted(shadow.right(), shadow.down());
        Outline cast = new Outline(moved, outline.corners()).grown(shadow.spread());
        Box box = cast.box();
        double half = Math.min(shadow.blur(), Math.min(box.width(), box.height())) / 2;
        Outline edge = new Outline(box, rounder(cast.corners(), half));
        Mesh mesh = mesh();
        Ink ink = point -> shadow.colour();
        List<Point> inner = Contour.of(edge.grown(-half), Contour.SMOOTH);
        mesh.solid(inner, at -> shadow.colour());
        Ink before = ink;
        for (int ring = 1; half > 0 && ring <= SHADOW_RINGS; ring++) {
            double share = (double) ring / SHADOW_RINGS;
            Ink near = before;
            Ink far = ink.faded((1 - share) * (1 - share) * (1 + 2 * share));
            List<Point> outer = Contour.of(edge.grown(2 * half * share - half), Contour.SMOOTH);
            mesh.band(outer, inner, at -> far, at -> near);
            inner = outer;
            before = far;
        }
    }

    @Override
    public void words(String words, Box box, Font font, Colour colour) {
        if (colour.alpha() < FAINTEST) {
            return;
        }
        MatrixStack place = context.getMatrices();
        TextRenderer renderer = letters.renderer();
        double scale = letters.scale(font);
        double above = (box.height() - (renderer.fontHeight - 1) * scale) / 2;
        place.push();
        place.translate(crisp(box.x()), crisp(box.y() + above), depth);
        place.scale((float) scale, (float) scale, 1);
        renderer.draw(
                letters.written(words, font),
                0,
                0,
                colour.packed(),
                Shade.NONE.dark(),
                place.peek().getPositionMatrix(),
                context.getVertexConsumers(),
                TextRenderer.TextLayerType.NORMAL,
                0,
                LightmapTextureManager.MAX_LIGHT_COORDINATE);
        place.pop();
    }

    @Override
    public void picture(String source, Box box) {
        context.draw();
        MatrixStack place = context.getMatrices();
        place.push();
        if (source.startsWith(Pictures.ITEM)) {
            item(source.substring(Pictures.ITEM.length()), box);
        } else {
            letters.texture(source).ifPresent(texture -> texture(texture, box));
        }
        place.pop();
        context.draw();
        RenderSystem.disableCull();
    }

    @Override
    public void clip(Box box) {
        context.draw();
        clips.enter(bent().around(box));
    }

    @Override
    public void release() {
        context.draw();
        clips.leave();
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

    @Override
    public void bend(Matrix matrix) {
        bends.push(bent().around(matrix));
        MatrixStack place = context.getMatrices();
        place.push();
        place.multiplyPositionMatrix(
                new Matrix4f()
                        .m00((float) matrix.xx())
                        .m01((float) matrix.xy())
                        .m10((float) matrix.yx())
                        .m11((float) matrix.yy())
                        .m30((float) matrix.x())
                        .m31((float) matrix.y()));
    }

    @Override
    public void straighten() {
        bends.pop();
        context.getMatrices().pop();
    }

    private void item(String name, Box box) {
        Identifier wanted = Identifier.tryParse(name);
        if (wanted == null) {
            return;
        }
        MatrixStack place = context.getMatrices();
        float wide = (float) box.width() / SPRITE;
        float tall = (float) box.height() / SPRITE;
        if (depth > DEEPEST) {
            RenderSystem.clear(GL_DEPTH, MinecraftClient.IS_SYSTEM_MAC);
            depth = 0;
        }
        place.translate(box.x(), box.y(), depth + SPRITE * wide);
        place.scale(wide, tall, wide);
        new ItemIcon(new ItemStack(Registries.ITEM.get(wanted))).draw(context);
        depth += 2 * SPRITE * wide;
    }

    private void texture(Identifier wanted, Box box) {
        MatrixStack place = context.getMatrices();
        place.translate(box.x(), box.y(), depth);
        place.scale((float) box.width() / SPRITE, (float) box.height() / SPRITE, 1);
        RenderSystem.enableBlend();
        context.drawTexture(wanted, 0, 0, 0, 0, SPRITE, SPRITE, SPRITE, SPRITE);
    }

    private double crisp(double place) {
        return bends.isEmpty() ? Math.round(place / pixel) * pixel : place;
    }

    private static Outline inside(Outline outline, Stroke stroke) {
        Edges widths = stroke.widths();
        double thinnest =
                Math.min(
                        Math.min(widths.top(), widths.bottom()),
                        Math.min(widths.left(), widths.right()));
        return new Outline(outline.box().within(widths), outline.corners().grown(-thinnest));
    }

    private static List<Colour> around(Stroke stroke) {
        Edges widths = stroke.widths();
        Stroke.Sides colours = stroke.colours();
        return List.of(
                shown(widths.top(), colours.top()),
                shown(widths.left(), colours.left()),
                shown(widths.bottom(), colours.bottom()),
                shown(widths.right(), colours.right()));
    }

    private static Colour shown(double width, Colour colour) {
        return width > 0 ? colour : Colour.CLEAR;
    }

    private static Corners rounder(Corners corners, double least) {
        return new Corners(
                Math.max(corners.topLeft(), least),
                Math.max(corners.topRight(), least),
                Math.max(corners.bottomRight(), least),
                Math.max(corners.bottomLeft(), least));
    }

    private double soft(Outline outline) {
        Matrix bent = bent();
        boolean straight = bent.xy() == 0 && bent.yx() == 0;
        return outline.corners().square() && straight ? 0 : pixel / 2;
    }

    private Matrix bent() {
        return bends.isEmpty() ? Matrix.NONE : bends.element();
    }

    private void dim() {
        RenderSystem.setShaderColor(1, 1, 1, (float) strength());
    }

    private double strength() {
        return fades.isEmpty() ? 1 : fades.element();
    }

    private Mesh mesh() {
        return new Mesh(
                context.getVertexConsumers().getBuffer(RenderLayer.getGui()),
                context.getMatrices().peek().getPositionMatrix(),
                depth);
    }
}
