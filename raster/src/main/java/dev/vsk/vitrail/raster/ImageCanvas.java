package dev.vsk.vitrail.raster;

import dev.vsk.vitrail.geometry.Box;
import dev.vsk.vitrail.geometry.Edges;
import dev.vsk.vitrail.geometry.Size;
import dev.vsk.vitrail.paint.Canvas;
import dev.vsk.vitrail.paint.Stroke;
import dev.vsk.vitrail.style.Colour;
import dev.vsk.vitrail.style.Font;
import dev.vsk.vitrail.style.Gradient;
import dev.vsk.vitrail.style.Shadow;
import dev.vsk.vitrail.style.Value;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Function;

/** A canvas that draws into an image, several image pixels for one interface pixel. */
public final class ImageCanvas implements Canvas {
    private static final double UPRIGHT = 90;
    private static final int MOST_RINGS = 24;

    private final BufferedImage image;
    private final Graphics2D pen;
    private final Letters letters;
    private final Function<String, BufferedImage> pictures;
    private final Deque<Shape> clips = new ArrayDeque<>();
    private final Deque<Composite> fades = new ArrayDeque<>();

    /** What the canvas needs besides its size: the letters and where images come from. */
    public record Supplies(Letters letters, Function<String, BufferedImage> pictures) {}

    /** An empty canvas for an interface of this size. */
    public ImageCanvas(Size size, double scale, Supplies supplies) {
        this.image =
                new BufferedImage(
                        (int) Math.ceil(size.width() * scale),
                        (int) Math.ceil(size.height() * scale),
                        BufferedImage.TYPE_INT_ARGB);
        this.letters = supplies.letters;
        this.pictures = supplies.pictures;
        this.pen = image.createGraphics();
        pen.scale(scale, scale);
        pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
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
    public void fill(Box box, double radius, Value paint) {
        switch (paint) {
            case Colour colour -> pen.setPaint(color(colour));
            case Gradient gradient -> pen.setPaint(blend(box, gradient));
            default -> {
                return;
            }
        }
        pen.fill(shape(box, radius));
    }

    @Override
    public void border(Box box, double radius, Stroke stroke) {
        pen.setPaint(color(stroke.colour()));
        pen.setStroke(new BasicStroke((float) stroke.width()));
        double half = stroke.width() / 2;
        pen.draw(shape(box.within(Edges.all(half)), Math.max(0, radius - half)));
    }

    @Override
    public void shadow(Box box, double radius, Shadow shadow) {
        Box moved = box.shifted(shadow.right(), shadow.down());
        int rings = Math.clamp((int) Math.ceil(shadow.blur() * 2), 1, MOST_RINGS);
        Colour colour = shadow.colour();
        Colour thin =
                new Colour(
                        colour.red(),
                        colour.green(),
                        colour.blue(),
                        (int) Math.ceil(colour.alpha() / (double) rings));
        pen.setPaint(color(thin));
        for (int ring = 0; ring < rings; ring++) {
            double grown = shadow.blur() * (ring + 1 - rings / 2.0) / rings;
            pen.fill(shape(moved.within(Edges.all(-grown)), Math.max(0, radius + grown)));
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
        BufferedImage picture = pictures.apply(source);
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

    private Shape everything() {
        return new Rectangle2D.Double(0, 0, image.getWidth(), image.getHeight());
    }

    private static Shape shape(Box box, double radius) {
        return new RoundRectangle2D.Double(
                box.x(), box.y(), box.width(), box.height(), radius * 2, radius * 2);
    }

    private static Color color(Colour colour) {
        return new Color(colour.red(), colour.green(), colour.blue(), colour.alpha());
    }

    private static GradientPaint blend(Box box, Gradient gradient) {
        double angle = Math.toRadians(gradient.degrees() - UPRIGHT);
        double alongX = Math.cos(angle);
        double alongY = Math.sin(angle);
        double half = (Math.abs(alongX) * box.width() + Math.abs(alongY) * box.height()) / 2;
        double middleX = box.x() + box.width() / 2;
        double middleY = box.y() + box.height() / 2;
        return new GradientPaint(
                new Point2D.Double(middleX - alongX * half, middleY - alongY * half),
                color(gradient.from()),
                new Point2D.Double(middleX + alongX * half, middleY + alongY * half),
                color(gradient.to()));
    }
}
