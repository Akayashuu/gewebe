package io.github.akayashuu.gewebe.fabric;

import com.mojang.blaze3d.platform.Window;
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
import java.util.Deque;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fStack;
import org.joml.Vector2f;

/** A canvas that draws with the interface renderer of the game. */
public final class GameCanvas implements Canvas {
    private static final int SPRITE = 16;
    private static final int FAINTEST = 4;
    private static final int WHITE = 0xFFFFFFFF;
    private static final double WHOLE = 1.0E-3;
    private static final Sheets SHEETS = new Sheets();
    private static final Sprites SPRITES = new Sprites();

    private enum Shade {
        NONE;

        boolean dark() {
            return this != NONE;
        }
    }

    private final GameLetters letters;
    private final Window window;
    private final double pixel;
    private final Deque<Pane> panes = new ArrayDeque<>();
    private final Deque<Group> groups = new ArrayDeque<>();
    private final Deque<Matrix> bends = new ArrayDeque<>();

    private GameCanvas(GuiGraphicsExtractor target, GameLetters letters) {
        this.letters = letters;
        this.window = Minecraft.getInstance().getWindow();
        this.pixel = 1.0 / window.getGuiScale();
        panes.push(new Pane(target));
    }

    /** Draws a view over what the game is drawing now. */
    public static void draw(GuiGraphicsExtractor target, GameLetters letters, View view) {
        SPRITES.forget();
        GameCanvas canvas = new GameCanvas(target, letters);
        view.draw(canvas);
        canvas.pane().flush();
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
    public void ribbon(List<Point> above, List<Point> below, Colour colour) {
        shapes().ribbon(above, below, colour);
    }

    @Override
    public void words(String words, Box box, Font font, Colour colour) {
        if (colour.alpha() < FAINTEST) {
            return;
        }
        var renderer = letters.renderer();
        double scale = letters.scale(font);
        double above = (box.height() - (renderer.lineHeight - 1) * scale) / 2;
        GuiGraphicsExtractor target = pane().target();
        target.pose().pushMatrix();
        target.pose().translate(crisp(box.x()), crisp(box.y() + above));
        target.pose().scale((float) scale);
        target.text(
                renderer, letters.written(words, font), 0, 0, colour.packed(), Shade.NONE.dark());
        target.pose().popMatrix();
    }

    @Override
    public void picture(String source, Box box) {
        GuiGraphicsExtractor target = pane().target();
        target.pose().pushMatrix();
        target.pose().translate((float) box.x(), (float) box.y());
        if (source.startsWith(Pictures.ITEM)) {
            item(source.substring(Pictures.ITEM.length()), box);
        } else {
            letters.texture(source).ifPresent(texture -> texture(target, texture, box));
        }
        target.pose().popMatrix();
    }

    @Override
    public void pixels(Sprite sprite, Box box) {
        Pane pane = pane();
        Vertices vertices = new Vertices();
        vertices.add(pane.placed(new Point(box.x(), box.y())), new Vector2f(0, 0), WHITE);
        vertices.add(pane.placed(new Point(box.x(), box.bottom())), new Vector2f(0, 1), WHITE);
        vertices.add(pane.placed(new Point(box.right(), box.bottom())), new Vector2f(1, 1), WHITE);
        vertices.add(pane.placed(new Point(box.right(), box.y())), new Vector2f(1, 0), WHITE);
        pane.show(
                Drawn.pictures(
                        GuiPipeline.TEXTURED, SPRITES.texture(sprite), vertices, pane.scissor()));
    }

    @Override
    public double density() {
        return 1 / pixel;
    }

    @Override
    public void clip(Outline outline) {
        Matrix bent = bent();
        Box seen = sharp(bent.around(outline.box()));
        boolean plain = outline.corners().square() && bent.xy() == 0 && bent.yx() == 0;
        if (plain && whole(seen)) {
            pane().cut(Pane.around(seen));
            groups.push(Group.CUT);
            return;
        }
        begin(seen, plain ? new Group.Straight(seen, 1) : new Group.Curved(outline));
    }

    @Override
    public void release() {
        end();
    }

    @Override
    public void fade(double opacity, Box area) {
        Box seen = sharp(bent().around(area));
        begin(seen, new Group.Straight(seen, opacity));
    }

    @Override
    public void restore() {
        end();
    }

    @Override
    public void bend(Matrix matrix) {
        bends.push(bent().around(matrix));
        Matrix3x2fStack pose = pane().pose();
        pose.pushMatrix();
        pose.mul(
                new Matrix3x2f(
                        (float) matrix.xx(),
                        (float) matrix.xy(),
                        (float) matrix.yx(),
                        (float) matrix.yy(),
                        (float) matrix.x(),
                        (float) matrix.y()));
    }

    @Override
    public void straighten() {
        bends.pop();
        pane().pose().popMatrix();
    }

    private void begin(Box seen, Group.Shape shape) {
        ScreenRectangle around = Pane.around(seen);
        ScreenRectangle above = pane().scissor();
        ScreenRectangle area = above == null ? around : above.intersection(around);
        if (area == null) {
            pane().cut(ScreenRectangle.empty());
            groups.push(Group.CUT);
            return;
        }
        Sheet sheet = SHEETS.take(panes.size() - 1, area);
        groups.push(new Group.Laid(sheet, shape));
        panes.push(pane().on(sheet, area));
    }

    private void end() {
        if (!(groups.pop() instanceof Group.Laid laid)) {
            pane().uncut();
            return;
        }
        panes.pop().flush();
        Pane pane = pane();
        Vertices vertices = new Vertices();
        Group.Lens lens =
                new Group.Lens(vertices, window.getWidth() * pixel, window.getHeight() * pixel);
        switch (laid.shape()) {
            case Group.Straight straight -> lens.rectangle(straight.box(), straight.opacity());
            case Group.Curved curved -> {
                Mesh mesh = new Mesh((point, colour) -> lens.add(pane.placed(point), colour));
                new Shapes(mesh, bent(), pixel).fill(curved.outline(), Group.SEEN);
            }
        }
        pane.show(
                new SheetState(
                        SHEETS,
                        laid.sheet(),
                        vertices,
                        pane.scissor(),
                        Drawn.seen(vertices, pane.scissor())));
    }

    private void item(String name, Box box) {
        Identifier wanted = Identifier.tryParse(name);
        if (wanted == null) {
            return;
        }
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.getValue(wanted));
        Pane pane = pane();
        if (box.width() <= SPRITE) {
            pane.pose().scale((float) box.width() / SPRITE, (float) box.height() / SPRITE);
            pane.target().fakeItem(stack, 0, 0);
            return;
        }
        Minecraft game = Minecraft.getInstance();
        TrackingItemStackRenderState shown = new TrackingItemStackRenderState();
        game.getItemModelResolver()
                .updateForTopItem(shown, stack, ItemDisplayContext.GUI, game.level, null, 0);
        int size = (int) Math.ceil(box.width());
        pane.pose().scale((float) box.width() / size, (float) box.height() / size);
        pane.show(IconState.of(shown, size, new Matrix3x2f(pane.pose()), pane.scissor()));
    }

    private static void texture(GuiGraphicsExtractor target, Identifier wanted, Box box) {
        target.pose().scale((float) box.width() / SPRITE, (float) box.height() / SPRITE);
        target.blit(GuiPipeline.TEXTURED, wanted, 0, 0, 0, 0, SPRITE, SPRITE, SPRITE, SPRITE);
    }

    private float crisp(double place) {
        return (float) (bends.isEmpty() ? Math.round(place / pixel) * pixel : place);
    }

    private Box sharp(Box box) {
        double left = Math.round(box.x() / pixel) * pixel;
        double top = Math.round(box.y() / pixel) * pixel;
        double right = Math.round(box.right() / pixel) * pixel;
        double bottom = Math.round(box.bottom() / pixel) * pixel;
        return new Box(left, top, right - left, bottom - top);
    }

    private static boolean whole(Box box) {
        return whole(box.x()) && whole(box.y()) && whole(box.right()) && whole(box.bottom());
    }

    private static boolean whole(double place) {
        return Math.abs(place - Math.rint(place)) < WHOLE;
    }

    private Matrix bent() {
        return bends.isEmpty() ? Matrix.NONE : bends.element();
    }

    private Pane pane() {
        return panes.element();
    }

    private Shapes shapes() {
        return new Shapes(pane().mesh(), bent(), pixel);
    }
}
