package io.github.akayashuu.gewebe.fabric;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Matrix;
import io.github.akayashuu.gewebe.geometry.Point;
import io.github.akayashuu.gewebe.paint.Canvas;
import io.github.akayashuu.gewebe.paint.Outline;
import io.github.akayashuu.gewebe.paint.Stroke;
import io.github.akayashuu.gewebe.style.Colour;
import io.github.akayashuu.gewebe.style.Font;
import io.github.akayashuu.gewebe.style.Paint;
import io.github.akayashuu.gewebe.style.Shadows;
import io.github.akayashuu.gewebe.vector.Sprite;
import io.github.akayashuu.gewebe.view.View;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.Window;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;

/** A canvas that draws with the renderer of the game. */
public final class GameCanvas implements Canvas {
    private static final int SPRITE = 16;
    private static final double DEEPEST = 4000;
    private static final int FAINTEST = 4;
    private static final int GL_DEPTH = 0x100;

    private static final double FAR = 3;
    private static final Snapshots SNAPSHOTS = new Snapshots();
    private static final Sprites SPRITES = new Sprites();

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
    private final Window window;
    private final Matrix4f base;
    private final Deque<Optional<Outline>> cuts = new ArrayDeque<>();
    private final Deque<Fade> fades = new ArrayDeque<>();
    private final Deque<Matrix> bends = new ArrayDeque<>();
    private double depth;

    private GameCanvas(DrawContext context, GameLetters letters) {
        this.window = MinecraftClient.getInstance().getWindow();
        this.base = new Matrix4f(context.getMatrices().peek().getPositionMatrix());
        this.context = context;
        this.letters = letters;
        this.clips = new Clips(window);
        this.pixel = 1 / window.getScaleFactor();
    }

    /** Draws a view over what the game is drawing now. */
    public static void draw(DrawContext context, GameLetters letters, View view) {
        context.draw();
        RenderSystem.disableCull();
        SPRITES.forget();
        view.draw(new GameCanvas(context, letters));
        context.draw();
        RenderSystem.enableCull();
    }

    @Override
    public void fill(Outline outline, Paint paint) {
        shapes().fill(outline, paint);
    }

    @Override
    public void border(Outline outline, Stroke stroke) {
        shapes().border(outline, stroke);
    }

    @Override
    public void shadow(Outline outline, Shadows.Shadow shadow) {
        shapes().shadow(outline, shadow);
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
    public void ribbon(List<Point> above, List<Point> below, Colour colour) {
        shapes().ribbon(above, below, colour);
    }

    @Override
    public void pixels(Sprite sprite, Box box) {
        context.draw();
        int texture = SPRITES.texture(sprite);
        Matrix4f place = context.getMatrices().peek().getPositionMatrix();
        BufferBuilder mesh =
                Tessellator.getInstance()
                        .begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE);
        float left = (float) box.x();
        float top = (float) box.y();
        float right = (float) box.right();
        float bottom = (float) box.bottom();
        mesh.vertex(place, left, top, (float) depth).texture(0, 0);
        mesh.vertex(place, left, bottom, (float) depth).texture(0, 1);
        mesh.vertex(place, right, bottom, (float) depth).texture(1, 1);
        mesh.vertex(place, right, top, (float) depth).texture(1, 0);
        RenderSystem.setShader(GameRenderer::getPositionTexProgram);
        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        BufferRenderer.drawWithGlobalProgram(mesh.end());
    }

    @Override
    public double density() {
        return 1 / pixel;
    }

    @Override
    public void clip(Outline outline) {
        context.draw();
        Matrix bent = bent();
        clips.enter(bent.around(outline.box()));
        boolean plain = outline.corners().square() && bent.xy() == 0 && bent.yx() == 0;
        cuts.push(plain ? Optional.empty() : Optional.of(outline));
        if (!plain) {
            SNAPSHOTS.take(window, clips.box());
        }
    }

    @Override
    public void release() {
        context.draw();
        cuts.pop().ifPresent(outline -> SNAPSHOTS.put(window, base, around(outline)));
        clips.leave();
    }

    private List<Snapshots.Corner> around(Outline outline) {
        Matrix bent = bent();
        Box box = outline.box();
        double soft = pixel / 2;
        List<Point> near = Contour.of(outline.grown(-soft), Contour.SMOOTH);
        List<Point> edge = Contour.of(outline.grown(soft), Contour.SMOOTH);
        Point middle = new Point(box.x() + box.width() / 2, box.y() + box.height() / 2);
        List<Point> far = edge.stream().map(point -> Contour.between(middle, point, FAR)).toList();
        List<Snapshots.Corner> corners = new ArrayList<>();
        for (int at = 0; at < edge.size(); at++) {
            int after = (at + 1) % edge.size();
            corners.add(new Snapshots.Corner(bent.apply(edge.get(at)), 1));
            corners.add(new Snapshots.Corner(bent.apply(edge.get(after)), 1));
            corners.add(new Snapshots.Corner(bent.apply(near.get(after)), 0));
            corners.add(new Snapshots.Corner(bent.apply(near.get(at)), 0));
            corners.add(new Snapshots.Corner(bent.apply(far.get(at)), 1));
            corners.add(new Snapshots.Corner(bent.apply(far.get(after)), 1));
            corners.add(new Snapshots.Corner(bent.apply(edge.get(after)), 1));
            corners.add(new Snapshots.Corner(bent.apply(edge.get(at)), 1));
        }
        return corners;
    }

    @Override
    public void fade(double opacity, Box area) {
        context.draw();
        Box seen = bent().around(area).shared(clips.box());
        fades.push(new Fade(opacity, seen));
        SNAPSHOTS.take(window, seen);
    }

    @Override
    public void restore() {
        context.draw();
        Fade fade = fades.pop();
        Box box = fade.area;
        float hidden = (float) (1 - fade.opacity);
        SNAPSHOTS.put(
                window,
                base,
                List.of(
                        new Snapshots.Corner(new Point(box.x(), box.y()), hidden),
                        new Snapshots.Corner(new Point(box.x(), box.bottom()), hidden),
                        new Snapshots.Corner(new Point(box.right(), box.bottom()), hidden),
                        new Snapshots.Corner(new Point(box.right(), box.y()), hidden)));
    }

    private record Fade(double opacity, Box area) {}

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

    private Matrix bent() {
        return bends.isEmpty() ? Matrix.NONE : bends.element();
    }

    private Shapes shapes() {
        VertexConsumer vertices = context.getVertexConsumers().getBuffer(RenderLayer.getGui());
        Matrix4f place = context.getMatrices().peek().getPositionMatrix();
        float deep = (float) depth;
        Mesh mesh =
                new Mesh((point, colour) ->
                        vertices.vertex(place, (float) point.x(), (float) point.y(), deep)
                                .color(colour.packed()));
        return new Shapes(mesh, bent(), pixel);
    }
}
