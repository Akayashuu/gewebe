package io.github.akayashuu.marquetry.raster;

import io.github.akayashuu.marquetry.geometry.Box;
import io.github.akayashuu.marquetry.geometry.Matrix;
import io.github.akayashuu.marquetry.geometry.Size;
import io.github.akayashuu.marquetry.paint.Canvas;
import io.github.akayashuu.marquetry.paint.Outline;
import io.github.akayashuu.marquetry.paint.Stroke;
import io.github.akayashuu.marquetry.style.Colour;
import io.github.akayashuu.marquetry.style.Font;
import io.github.akayashuu.marquetry.style.Gradient;
import io.github.akayashuu.marquetry.style.Paint;
import io.github.akayashuu.marquetry.style.Shadows;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayDeque;
import java.util.Deque;

/** A canvas that draws into an image, several image pixels for one interface pixel. */
public final class ImageCanvas implements Canvas {
    private static final int MOST_RINGS = 24;

    private final BufferedImage image;
    private final Graphics2D pen;
    private final Letters letters;
    private final Deque<Shape> clips = new ArrayDeque<>();
    private final Deque<Composite> fades = new ArrayDeque<>();
    private final Deque<AffineTransform> bends = new ArrayDeque<>();

    /** An empty canvas for an interface of this size. */
    public ImageCanvas(Size size, double scale, Letters letters) {
        this.image =
                new BufferedImage(
                        (int) Math.ceil(size.width() * scale),
                        (int) Math.ceil(size.height() * scale),
                        BufferedImage.TYPE_INT_ARGB);
        this.letters = letters;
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
    public void fill(Outline outline, Paint paint) {
        pen.setPaint(
                switch (paint) {
                    case Colour colour -> color(colour);
                    case Gradient gradient -> Blends.of(outline.box(), gradient);
                });
        pen.fill(Shapes.of(outline));
    }

    @Override
    public void border(Outline outline, Stroke stroke) {
        if (stroke.even()) {
            pen.setPaint(color(stroke.colours().top()));
            pen.fill(Shapes.ring(outline, stroke.widths()));
            return;
        }
        for (Shapes.Side side : Shapes.sides(outline, stroke)) {
            pen.setPaint(color(side.colour()));
            pen.fill(side.shape());
        }
    }

    @Override
    public void shadow(Outline outline, Shadows.Shadow shadow) {
        Box moved = outline.box().shifted(shadow.right(), shadow.down());
        Outline cast = new Outline(moved, outline.corners()).grown(shadow.spread());
        int rings = Math.clamp((int) Math.ceil(shadow.blur() * 2), 1, MOST_RINGS);
        double part = 1 - Math.pow(1 - strength(shadow.colour()), 1.0 / rings);
        pen.setPaint(color(shadow.colour().strength((int) Math.round(part * Shapes.OPAQUE))));
        for (int ring = 0; ring < rings; ring++) {
            pen.fill(Shapes.of(cast.grown(shadow.blur() * (ring + 1 - rings / 2.0) / rings)));
        }
    }

    @Override
    public void words(String words, Box box, Font font, Colour colour) {
        java.awt.Font drawn = letters.drawn(font);
        pen.setFont(drawn);
        pen.setPaint(color(colour));
        var lines = drawn.getLineMetrics(words, pen.getFontRenderContext());
        double tall = lines.getAscent() + lines.getDescent();
        double baseline = box.y() + (box.height() - tall) / 2 + lines.getAscent();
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
    public void clip(Box box) {
        Shape before = pen.getClip();
        clips.push(before == null ? everything() : before);
        pen.clip(new Rectangle2D.Double(box.x(), box.y(), box.width(), box.height()));
    }

    @Override
    public void release() {
        pen.setClip(clips.pop());
    }

    @Override
    public void fade(double opacity) {
        Composite before = pen.getComposite();
        fades.push(before);
        float above = before instanceof AlphaComposite alpha ? alpha.getAlpha() : 1;
        pen.setComposite(
                AlphaComposite.getInstance(AlphaComposite.SRC_OVER, above * (float) opacity));
    }

    @Override
    public void restore() {
        pen.setComposite(fades.pop());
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

    private static double strength(Colour colour) {
        return colour.alpha() / (double) Shapes.OPAQUE;
    }

    static Color color(Colour colour) {
        return new Color(colour.red(), colour.green(), colour.blue(), colour.alpha());
    }
}
