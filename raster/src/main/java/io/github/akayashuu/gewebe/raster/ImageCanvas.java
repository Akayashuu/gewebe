package io.github.akayashuu.gewebe.raster;

import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Edges;
import io.github.akayashuu.gewebe.geometry.Matrix;
import io.github.akayashuu.gewebe.geometry.Point;
import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.paint.Canvas;
import io.github.akayashuu.gewebe.paint.Outline;
import io.github.akayashuu.gewebe.paint.Stroke;
import io.github.akayashuu.gewebe.style.Colour;
import io.github.akayashuu.gewebe.style.Corners;
import io.github.akayashuu.gewebe.style.Font;
import io.github.akayashuu.gewebe.style.Gradient;
import io.github.akayashuu.gewebe.style.Paint;
import io.github.akayashuu.gewebe.style.Shadows;
import io.github.akayashuu.gewebe.vector.Sprite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.font.LineMetrics;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/** A canvas that draws into an image, several image pixels for one interface pixel. */
public final class ImageCanvas implements Canvas {
    private static final double THICK = 8;

    private final BufferedImage image;
    private final double scale;
    private final Pixels pixels;
    private final Graphics2D pen;
    private final Letters letters;
    private final Deque<Clip> clips = new ArrayDeque<>();
    private final Deque<Carving> fades = new ArrayDeque<>();
    private final Deque<AffineTransform> bends = new ArrayDeque<>();
    private final Map<java.awt.Font, LineMetrics> lines = new HashMap<>();
    private boolean smooth = true;

    /** An empty canvas for an interface of this size. */
    public ImageCanvas(Size size, double scale, Letters letters) {
        this.image =
                new BufferedImage(
                        (int) Math.ceil(size.width() * scale),
                        (int) Math.ceil(size.height() * scale),
                        BufferedImage.TYPE_INT_ARGB);
        this.letters = letters;
        this.scale = scale;
        this.pixels = new Pixels(scale);
        this.pen = image.createGraphics();
        pen.scale(scale, scale);
        pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        pen.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        pen.setRenderingHint(
                RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        pen.setRenderingHint(
                RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
    }

    /** What was drawn so far. */
    public BufferedImage image() {
        return image;
    }

    @Override
    public void fill(Outline wanted, Paint paint) {
        Outline outline = snapped(wanted);
        Box box = outline.box();
        pen.setPaint(
                switch (paint) {
                    case Colour colour -> color(colour);
                    case Gradient gradient -> new Ramp(box, gradient, letters.blend(gradient));
                });
        if (outline.corners().square() && sharp(box)) {
            smooth(false);
            pen.fill(Shapes.of(outline));
            return;
        }
        Optional<Box> band = band(outline, box);
        if (band.isEmpty()) {
            smooth(true);
            pen.fill(Shapes.of(outline));
            return;
        }
        Box middle = band.orElseThrow();
        smooth(false);
        pen.fill(Shapes.of(Outline.square(middle)));
        smooth(true);
        pen.fill(Shapes.of(Shapes.above(outline, middle.y())));
        pen.fill(Shapes.of(Shapes.below(outline, middle.bottom())));
    }

    @Override
    public void border(Outline wanted, Stroke asked) {
        Outline outline = snapped(wanted);
        Stroke stroke = snapped(asked);
        Optional<Colour> only = Shapes.only(stroke);
        if (only.isPresent()) {
            pen.setPaint(color(only.orElseThrow()));
            ring(outline, stroke.widths());
            return;
        }
        smooth(!(outline.corners().square() && sharp(outline.box())));
        for (Shapes.Side side : Shapes.Side.values()) {
            Colour colour = side.colour(stroke);
            if (side.width(stroke) > 0 && !colour.invisible()) {
                pen.setPaint(color(colour));
                pen.fill(Shapes.side(outline, stroke, side));
            }
        }
    }

    @Override
    public void ribbon(List<Point> above, List<Point> below, Colour colour) {
        smooth(true);
        pen.setPaint(color(colour));
        pen.fill(Shapes.ribbon(above, below));
    }

    private void ring(Outline outline, Edges widths) {
        Box outer = outline.box();
        Box inner = outer.within(widths);
        boolean plain = outline.corners().square() && sharp(outer) && sharp(inner);
        if (!plain) {
            curved(outline, widths);
            return;
        }
        smooth(false);
        around(outer, inner);
    }

    private Box core(Outline cast, double reach) {
        Corners round = cast.corners();
        double corner =
                Math.max(
                        Math.max(round.topLeft(), round.topRight()),
                        Math.max(round.bottomLeft(), round.bottomRight()));
        Box inner = cast.box().within(Edges.all(reach + corner));
        double left = Math.ceil(inner.x() * scale) / scale;
        double top = Math.ceil(inner.y() * scale) / scale;
        double right = Math.floor(inner.right() * scale) / scale;
        double bottom = Math.floor(inner.bottom() * scale) / scale;
        boolean plain = bends.isEmpty() && right > left && bottom > top;
        return plain
                ? new Box(left, top, right - left, bottom - top)
                : new Box(cast.box().x(), cast.box().y(), 0, 0);
    }

    private void around(Box outer, Box inner) {
        strip(outer.x(), outer.y(), outer.right(), inner.y());
        strip(outer.x(), inner.bottom(), outer.right(), outer.bottom());
        strip(outer.x(), inner.y(), inner.x(), inner.bottom());
        strip(inner.right(), inner.y(), outer.right(), inner.bottom());
    }

    private void curved(Outline outline, Edges widths) {
        Outline inner = outline.within(widths);
        Optional<Box> band = band(outline, inner.box());
        boolean plain =
                band.isPresent()
                        && pixels.whole(inner.box().x())
                        && pixels.whole(inner.box().right());
        smooth(true);
        if (!plain) {
            pen.fill(Shapes.ring(outline, inner));
            return;
        }
        Box middle = band.orElseThrow();
        double top = middle.y();
        double bottom = middle.bottom();
        pen.fill(Shapes.ring(Shapes.above(outline, top), Shapes.above(inner, top)));
        pen.fill(Shapes.ring(Shapes.below(outline, bottom), Shapes.below(inner, bottom)));
        smooth(false);
        strip(middle.x(), top, inner.box().x(), bottom);
        strip(inner.box().right(), top, middle.right(), bottom);
    }

    private Optional<Box> band(Outline outline, Box inner) {
        Box box = outline.box();
        Corners round = outline.corners();
        double first = Math.max(inner.y(), box.y() + Math.max(round.topLeft(), round.topRight()));
        double last =
                Math.min(
                        inner.bottom(),
                        box.bottom() - Math.max(round.bottomLeft(), round.bottomRight()));
        double top = Math.ceil((first + 1) * scale) / scale;
        double bottom = Math.floor((last - 1) * scale) / scale;
        boolean plain = bends.isEmpty() && pixels.whole(box.x()) && pixels.whole(box.right());
        return plain && (bottom - top) * scale >= THICK
                ? Optional.of(new Box(box.x(), top, box.width(), bottom - top))
                : Optional.empty();
    }

    private void strip(double left, double top, double right, double bottom) {
        if (right > left && bottom > top) {
            pen.fill(new Rectangle2D.Double(left, top, right - left, bottom - top));
        }
    }

    private Outline snapped(Outline outline) {
        return bends.isEmpty() ? pixels.snapped(outline) : outline;
    }

    private Stroke snapped(Stroke stroke) {
        return bends.isEmpty()
                ? new Stroke(pixels.snapped(stroke.widths()), stroke.colours())
                : stroke;
    }

    private boolean sharp(Box box) {
        return bends.isEmpty() && pixels.whole(box);
    }

    private void smooth(boolean wanted) {
        if (smooth != wanted) {
            smooth = wanted;
            pen.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    wanted
                            ? RenderingHints.VALUE_ANTIALIAS_ON
                            : RenderingHints.VALUE_ANTIALIAS_OFF);
        }
    }

    @Override
    public void shadow(Outline outline, Shadows.Shadow shadow) {
        Box moved = outline.box().shifted(shadow.right(), shadow.down());
        Outline cast = new Outline(moved, outline.corners()).grown(shadow.spread());
        smooth(true);
        if (shadow.blur() <= 0) {
            pen.setPaint(color(shadow.colour()));
            pen.fill(Shapes.of(cast));
            return;
        }
        smooth(false);
        Box whole = cast.box().within(Edges.all(-shadow.blur() / 2));
        Box core = core(cast, shadow.blur() / 2);
        pen.setPaint(new Halo(cast, shadow.blur(), shadow.colour()));
        around(whole, core);
        pen.setPaint(color(shadow.colour()));
        strip(core.x(), core.y(), core.right(), core.bottom());
    }

    @Override
    public void words(String words, Box box, Font font, Colour colour) {
        java.awt.Font drawn = letters.drawn(font);
        if (!drawn.equals(pen.getFont())) {
            pen.setFont(drawn);
        }
        pen.setPaint(color(colour));
        LineMetrics line =
                lines.computeIfAbsent(
                        drawn, one -> one.getLineMetrics("", pen.getFontRenderContext()));
        double tall = line.getAscent() + line.getDescent();
        double baseline = box.y() + (box.height() - tall) / 2 + line.getAscent();
        pen.drawString(words, (float) box.x(), (float) baseline);
    }

    @Override
    public void picture(String source, Box box) {
        BufferedImage picture = letters.image(source);
        AffineTransform place = AffineTransform.getTranslateInstance(box.x(), box.y());
        place.scale(box.width() / picture.getWidth(), box.height() / picture.getHeight());
        pen.drawImage(picture, place, null);
    }

    @Override
    public void pixels(Sprite sprite, Box box) {
        AffineTransform place = AffineTransform.getTranslateInstance(box.x(), box.y());
        place.scale(box.width() / sprite.width(), box.height() / sprite.height());
        pen.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        pen.drawImage(Pixels.image(sprite), place, null);
        pen.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
    }

    @Override
    public double density() {
        return scale;
    }

    @Override
    public void clip(Outline wanted) {
        Outline outline = snapped(wanted);
        Shape before = pen.getClip();
        Shape all = before == null ? everything() : before;
        clips.push(new Clip(all, outline.corners().square() ? null : carving(outline)));
        pen.clip(Shapes.of(Outline.square(outline.box())));
    }

    private Carving carving(Outline outline) {
        AffineTransform place = pen.getTransform();
        List<Box> spots = bends.isEmpty() ? Shapes.rounded(outline) : List.of(outline.box());
        List<Rectangle> places =
                spots.stream()
                        .map(spot -> Shapes.of(Outline.square(spot)))
                        .map(spot -> place.createTransformedShape(spot).getBounds())
                        .toList();
        return new Carving(image, place.createTransformedShape(Shapes.of(outline)), places);
    }

    private record Clip(Shape before, @Nullable Carving carving) {}

    @Override
    public void release() {
        Clip clip = clips.pop();
        Carving carving = clip.carving;
        if (carving != null) {
            carving.finish();
        }
        pen.setClip(clip.before);
    }

    @Override
    public void fade(double opacity, Box area) {
        Shape kept = pen.getTransform().createTransformedShape(Shapes.of(Outline.square(area)));
        Rectangle place = kept.getBounds();
        Shape clip = pen.getClip();
        if (clip != null) {
            place = place.intersection(outside(clip));
        }
        fades.push(new Carving(image, place, List.of(place)).faded(opacity));
    }

    private Rectangle outside(Shape clip) {
        return pen.getTransform().createTransformedShape(clip).getBounds();
    }

    @Override
    public void restore() {
        fades.pop().finish();
    }

    @Override
    public void bend(Matrix matrix) {
        bends.push(pen.getTransform());
        pen.transform(
                new AffineTransform(
                        new double[] {
                            matrix.xx(),
                            matrix.xy(),
                            matrix.yx(),
                            matrix.yy(),
                            matrix.x(),
                            matrix.y()
                        }));
    }

    @Override
    public void straighten() {
        pen.setTransform(bends.pop());
    }

    private Shape everything() {
        return new Rectangle2D.Double(0, 0, image.getWidth(), image.getHeight());
    }

    static Color color(Colour colour) {
        return new Color(colour.red(), colour.green(), colour.blue(), colour.alpha());
    }
}
