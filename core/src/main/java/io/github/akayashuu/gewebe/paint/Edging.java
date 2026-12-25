package io.github.akayashuu.gewebe.paint;

import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Edges;
import io.github.akayashuu.gewebe.geometry.Point;
import io.github.akayashuu.gewebe.style.Colour;
import io.github.akayashuu.gewebe.style.Keyword;
import java.util.List;

final class Edging {
    private static final int SIDES = 4;
    private static final double THIRD = 3;

    record Side(double width, Colour colour, Keyword line) {
        private Side with(Colour other) {
            return new Side(width, other, line);
        }

        private Side thin(double thinner) {
            return new Side(thinner, colour, line);
        }

        private boolean shows() {
            return width > 0 && !colour.invisible();
        }

        private boolean split() {
            return line == Keyword.DOUBLE || line == Keyword.GROOVE || line == Keyword.RIDGE;
        }

        private boolean broken() {
            return line == Keyword.DASHED || line == Keyword.DOTTED;
        }
    }

    private interface Change {
        Side of(Side side, int at);
    }

    private final Canvas canvas;

    Edging(Canvas canvas) {
        this.canvas = canvas;
    }

    void draw(Outline outline, List<Side> sides) {
        if (sides.stream().noneMatch(Side::shows)) {
            return;
        }
        if (sides.stream().allMatch(side -> side.line == Keyword.SOLID || !side.shows())) {
            canvas.border(outline, stroke(sides));
            return;
        }
        whole(outline, sides);
        halves(outline, sides);
        if (sides.stream().anyMatch(side -> side.broken() && side.shows())) {
            broken(outline, sides);
        }
    }

    private void whole(Outline outline, List<Side> sides) {
        border(
                outline,
                changed(
                        sides,
                        (side, at) ->
                                side.split() || side.broken()
                                        ? side.with(Colour.CLEAR)
                                        : side.with(shaded(side, at, Keyword.INSET))));
    }

    private void halves(Outline outline, List<Side> sides) {
        if (sides.stream().noneMatch(Side::split)) {
            return;
        }
        List<Side> outer =
                changed(sides, (side, at) -> half(side).with(shaded(side, at, Keyword.GROOVE)));
        List<Side> inner =
                changed(sides, (side, at) -> half(side).with(shaded(side, at + 2, Keyword.GROOVE)));
        List<Side> before = changed(sides, (side, at) -> side.thin(side.width - half(side).width));
        border(outline, outer);
        border(outline.within(stroke(before).widths()), inner);
    }

    private void border(Outline outline, List<Side> sides) {
        if (sides.stream().anyMatch(Side::shows)) {
            canvas.border(outline, stroke(sides));
        }
    }

    private void broken(Outline outline, List<Side> sides) {
        Side first = sides.getFirst();
        Edges half = halved(sides);
        Outline middle =
                new Outline(outline.box().within(half), outline.corners().grown(-first.width / 2));
        if (outline.corners().square()) {
            for (int at = 0; at < sides.size(); at++) {
                line(sides.get(at), straight(outline.box(), sides.get(at), at), Dashes.Ends.OPEN);
            }
        } else if (sides.stream().allMatch(first::equals)) {
            line(first, Trail.around(middle), Dashes.Ends.JOINED);
        } else {
            for (int at = 0; at < sides.size(); at++) {
                line(sides.get(at), Trail.along(middle, at), Dashes.Ends.OPEN);
            }
        }
    }

    private void line(Side side, Trail trail, Dashes.Ends ends) {
        if (!side.broken() || !side.shows()) {
            return;
        }
        Dashes dashes = new Dashes(canvas, side.width, side.colour);
        if (side.line == Keyword.DASHED) {
            dashes.dashed(trail, ends);
        } else {
            dashes.dotted(trail, ends);
        }
    }

    private static Trail straight(Box box, Side side, int at) {
        double half = side.width / 2;
        return switch (at) {
            case 0 -> Trail.straight(new Point(box.x(), box.y() + half), at, box.width());
            case 1 -> Trail.straight(new Point(box.right() - half, box.y()), at, box.height());
            case 2 -> Trail.straight(new Point(box.right(), box.bottom() - half), at, box.width());
            default -> Trail.straight(new Point(box.x() + half, box.bottom()), at, box.height());
        };
    }

    private static Side half(Side side) {
        double whole = side.width;
        return side.thin(side.line == Keyword.DOUBLE ? Math.ceil(whole / THIRD) : whole / 2);
    }

    private static Colour shaded(Side side, int at, Keyword sunk) {
        Keyword raised = sunk == Keyword.INSET ? Keyword.OUTSET : Keyword.RIDGE;
        if (side.line != sunk && side.line != raised) {
            boolean kept = sunk == Keyword.INSET || side.line == Keyword.DOUBLE;
            return kept ? side.colour : Colour.CLEAR;
        }
        int corner = at % SIDES;
        boolean before = corner == 0 || corner == SIDES - 1;
        return before == (side.line == sunk) ? side.colour.darker() : side.colour.lighter();
    }

    private static List<Side> changed(List<Side> sides, Change change) {
        return List.of(
                change.of(sides.get(0), 0),
                change.of(sides.get(1), 1),
                change.of(sides.get(2), 2),
                change.of(sides.getLast(), SIDES - 1));
    }

    private static Edges halved(List<Side> sides) {
        Edges widths = stroke(sides).widths();
        return new Edges(
                widths.top() / 2, widths.right() / 2, widths.bottom() / 2, widths.left() / 2);
    }

    private static Stroke stroke(List<Side> sides) {
        Side top = sides.get(0);
        Side right = sides.get(1);
        Side bottom = sides.get(2);
        Side left = sides.getLast();
        return new Stroke(
                new Edges(top.width, right.width, bottom.width, left.width),
                new Stroke.Sides(top.colour, right.colour, bottom.colour, left.colour));
    }
}
