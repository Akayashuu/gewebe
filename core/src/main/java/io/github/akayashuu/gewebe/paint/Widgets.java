package io.github.akayashuu.gewebe.paint;

import io.github.akayashuu.gewebe.dom.Control;
import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Edges;
import io.github.akayashuu.gewebe.geometry.Matrix;
import io.github.akayashuu.gewebe.style.Colour;
import io.github.akayashuu.gewebe.style.Corners;
import io.github.akayashuu.gewebe.style.Property;
import io.github.akayashuu.gewebe.style.Style;

final class Widgets {
    private static final double TRACK = 3;
    private static final double SLANT = 45;
    private static final double SHORT_ARM = 0.3;
    private static final double LONG_ARM = 0.65;
    private static final double ELBOW_ACROSS = 0.42;
    private static final double ELBOW_DOWN = 0.8;
    private static final double THIN = 0.14;
    private static final double DOT = 0.25;
    private static final double ARROW = 3.5;
    private static final double ARROW_RIGHT = 7;
    private static final Colour TICK = new Colour(255, 255, 255, 255);

    private final Canvas canvas;
    private final Colour accent;
    private final Style style;

    Widgets(Canvas canvas, Style style) {
        this.canvas = canvas;
        this.accent = style.colour(Property.ACCENT_COLOR);
        this.style = style;
    }

    void draw(Element element, Box box) {
        Control control = new Control(element);
        switch (element.role()) {
            case CHECK -> check(control, box);
            case RADIO -> radio(control, box);
            case RANGE -> range(control, box);
            case PROGRESS -> progress(control, box);
            case SELECT -> arrow(box);
            case PLAIN,
                    IMAGE,
                    DRAWING,
                    SHAPE,
                    CANVAS,
                    BREAK,
                    ENTRY,
                    SECRET,
                    NUMBER,
                    AREA,
                    HIDDEN,
                    BUTTON -> {}
            case OPTION, LABEL, LINK, FORM, DETAILS, SUMMARY -> {}
        }
    }

    private void check(Control control, Box box) {
        if (!control.checked()) {
            return;
        }
        canvas.fill(new Outline(box, style.corners(box.size())), accent);
        double side = Math.min(box.width(), box.height());
        double x = box.x() + side * ELBOW_ACROSS;
        double y = box.y() + side * ELBOW_DOWN;
        arm(x, y, new Arm(side * SHORT_ARM, side * THIN, -SLANT), TICK);
        arm(x, y, new Arm(side * LONG_ARM, side * THIN, SLANT), TICK);
    }

    private record Arm(double length, double thickness, double degrees) {}

    private void arm(double x, double y, Arm arm, Colour colour) {
        canvas.bend(Matrix.turn(arm.degrees).about(x, y));
        Box box =
                new Box(
                        x - arm.thickness / 2,
                        y - arm.length,
                        arm.thickness,
                        arm.length + arm.thickness / 2);
        canvas.fill(Outline.square(box), colour);
        canvas.straighten();
    }

    private void radio(Control control, Box box) {
        if (control.checked()) {
            Box dot = box.within(Edges.all(box.width() * DOT));
            canvas.fill(new Outline(dot, round(dot.width() / 2)), accent);
        }
    }

    private void range(Control control, Box box) {
        double knob = box.height();
        double middle = box.y() + (box.height() - TRACK) / 2;
        double filled = (box.width() - knob) * control.share();
        Box track = new Box(box.x(), middle, box.width(), TRACK);
        Colour quiet =
                style.colour(Property.COLOR).strength((int) Math.round(accent.alpha() * DOT));
        canvas.fill(new Outline(track, round(TRACK / 2)), quiet);
        Box done = new Box(box.x(), middle, filled + knob / 2, TRACK);
        canvas.fill(new Outline(done, round(TRACK / 2)), accent);
        Box hand = new Box(box.x() + filled, box.y(), knob, knob);
        canvas.fill(new Outline(hand, round(knob / 2)), accent);
    }

    private void progress(Control control, Box box) {
        Box done = new Box(box.x(), box.y(), box.width() * control.share(), box.height());
        if (done.width() > 0) {
            Corners corners = style.corners(box.size()).fitting(done.width(), done.height());
            canvas.fill(new Outline(done, corners), accent);
        }
    }

    private void arrow(Box box) {
        double x = box.right() - ARROW_RIGHT;
        double y = box.y() + box.height() / 2 + ARROW / 2;
        Colour colour = style.colour(Property.COLOR);
        arm(x, y, new Arm(ARROW, 1, -SLANT), colour);
        arm(x, y, new Arm(ARROW, 1, SLANT), colour);
    }

    private static Corners round(double radius) {
        return new Corners(radius, radius, radius, radius);
    }
}
