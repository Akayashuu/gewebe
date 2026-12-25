package io.github.akayashuu.gewebe.svg;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.dom.Node;
import io.github.akayashuu.gewebe.dom.Text;
import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Matrix;
import io.github.akayashuu.gewebe.geometry.Point;
import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.sheet.Cascade;
import io.github.akayashuu.gewebe.style.Colour;
import io.github.akayashuu.gewebe.style.Font;
import io.github.akayashuu.gewebe.style.Keyword;
import io.github.akayashuu.gewebe.style.Length;
import io.github.akayashuu.gewebe.style.Many;
import io.github.akayashuu.gewebe.style.Picture;
import io.github.akayashuu.gewebe.style.Property;
import io.github.akayashuu.gewebe.style.Style;
import io.github.akayashuu.gewebe.style.Transform;
import io.github.akayashuu.gewebe.style.Value;
import io.github.akayashuu.gewebe.vector.Board;
import io.github.akayashuu.gewebe.vector.Layer;
import io.github.akayashuu.gewebe.vector.Mask;
import io.github.akayashuu.gewebe.vector.Mode;
import io.github.akayashuu.gewebe.vector.Nib;
import io.github.akayashuu.gewebe.vector.Path;
import io.github.akayashuu.gewebe.vector.Rule;
import io.github.akayashuu.gewebe.vector.Shade;
import io.github.akayashuu.gewebe.vector.Sprite;
import io.github.akayashuu.gewebe.vector.Track;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/** Turns the elements of a drawing into pixels and words. */
public final class Drawing {
    private static final int DEEPEST = 24;
    private static final int LARGEST = 4096;
    private static final double CLOSE = 0.1;
    private static final Shade NOTHING = Shade.even(0);

    /** Measures words. */
    @FunctionalInterface
    public interface Widths {
        /** The width of the words. */
        double of(String words, Font font);
    }

    /** The size of the drawing, and how many pixels one unit of it covers. */
    public record Screen(Size size, double density) {}

    private record Pen(Matrix matrix, Function<Element, Style> styles, int depth) {
        Pen moved(Matrix inner) {
            return new Pen(matrix.around(inner), styles, depth + 1);
        }
    }

    private final Function<Element, Style> styles;
    private final Widths widths;
    private final Screen screen;
    private final double scale;
    private final List<Layer> layers = new ArrayList<>();
    private Board board;
    private Size view = new Size(0, 0);
    private Element root = Element.of("svg");
    private int groups;
    private double strong = 1;

    /** Draws elements that have these styles. */
    public Drawing(Function<Element, Style> styles, Widths widths, Screen screen) {
        this.styles = styles;
        this.widths = widths;
        this.screen = screen;
        double most = Math.max(screen.size.width(), screen.size.height()) * screen.density;
        this.scale = screen.density * Math.min(1, LARGEST / Math.max(1, most));
        this.board = board();
        layers.add(new Layer.Pixels(board.sprite()));
    }

    /** Everything the drawing is made of, from the back to the front. */
    public List<Layer> draw(Element drawing) {
        root = drawing;
        Box whole = new Box(0, 0, screen.size.width(), screen.size.height());
        Matrix fitted = fitted(drawing, whole);
        inside(drawing, new Pen(Matrix.grow(scale, scale).around(fitted), styles, 0));
        return List.copyOf(layers);
    }

    private Board board() {
        return new Board(
                new Sprite(
                        Math.max(1, (int) Math.ceil(screen.size.width() * scale)),
                        Math.max(1, (int) Math.ceil(screen.size.height() * scale))));
    }

    private Matrix fitted(Element element, Box place) {
        Box box = Svg.view(element).orElse(new Box(0, 0, place.width(), place.height()));
        view = box.size();
        String wanted = element.attribute("preserveaspectratio").orElse("xMidYMid");
        double across = place.width() / box.width();
        double down = place.height() / box.height();
        if (!wanted.startsWith("none")) {
            double even =
                    wanted.contains("slice") ? Math.max(across, down) : Math.min(across, down);
            across = even;
            down = even;
        }
        double right = place.width() - box.width() * across;
        double under = place.height() - box.height() * down;
        double x = wanted.contains("xMin") ? 0 : wanted.contains("xMax") ? right : right / 2;
        double y = wanted.contains("YMin") ? 0 : wanted.contains("YMax") ? under : under / 2;
        return new Matrix(
                across,
                0,
                0,
                down,
                place.x() + x - box.x() * across,
                place.y() + y - box.y() * down);
    }

    private void inside(Element element, Pen pen) {
        element.elements().forEach(child -> show(child, pen));
    }

    private void show(Element element, Pen pen) {
        if (pen.depth > DEEPEST) {
            return;
        }
        Style style = pen.styles.apply(element);
        if (style.keyword(Property.DISPLAY) == Keyword.NONE) {
            return;
        }
        Pen own = pen.moved(own(style));
        double opacity = Math.clamp(style.amount(Property.OPACITY), 0, 1);
        Optional<Mask> mask = cut(element, style, own);
        double around = strong;
        strong *= opacity;
        if (opacity >= 1 && mask.isEmpty()) {
            draw(element, style, own);
        } else {
            apart(
                    () -> draw(element, style, own),
                    new Board.Look(NOTHING, opacity, Mode.OVER, mask.orElse(null)));
        }
        strong = around;
    }

    private void apart(Runnable drawn, Board.Look look) {
        Board before = board;
        board = board();
        groups++;
        drawn.run();
        groups--;
        before.merge(board.sprite(), look);
        board = before;
    }

    private Matrix own(Style style) {
        Transform transform = style.as(Transform.class, Property.TRANSFORM);
        if (transform.steps().isEmpty()) {
            return Matrix.NONE;
        }
        return transform
                .matrix(view)
                .about(
                        style.length(Property.TRANSFORM_ORIGIN).within(view.width(), 0),
                        style.length(Property.TRANSFORM_ORIGIN_Y).within(view.height(), 0));
    }

    private void draw(Element element, Style style, Pen pen) {
        switch (element.tag()) {
            case "g", "a" -> inside(element, pen);
            case "svg" -> nested(element, element, pen);
            case "use" -> use(element, style, pen);
            case "text" -> write(element, pen);
            case "path", "rect", "circle", "ellipse", "line", "polyline", "polygon" -> {
                if (style.keyword(Property.VISIBILITY) != Keyword.HIDDEN) {
                    shape(Figures.of(element, view), style, pen.matrix);
                }
            }
            default -> {}
        }
    }

    private void nested(Element element, Element sizes, Pen pen) {
        Size around = view;
        Box place =
                new Box(
                        Attributes.number(sizes, "x", Attributes.Way.ACROSS, view),
                        Attributes.number(sizes, "y", Attributes.Way.DOWN, view),
                        Attributes.length(sizes, "width", view.width(), view.width()),
                        Attributes.length(sizes, "height", view.height(), view.height()));
        inside(element, pen.moved(fitted(element, place)));
        view = around;
    }

    private void use(Element element, Style style, Pen pen) {
        Optional<Element> target =
                element.attribute("href")
                        .or(() -> element.attribute("xlink:href"))
                        .flatMap(this::named);
        if (target.isEmpty()) {
            return;
        }
        Element shown = target.orElseThrow();
        Pen handed = new Pen(pen.matrix, handed(style, pen.styles), pen.depth);
        if (shown.tag().equals("symbol") || shown.tag().equals("svg")) {
            nested(shown, element, handed);
            return;
        }
        Matrix moved =
                Matrix.move(
                        Attributes.number(element, "x", Attributes.Way.ACROSS, view),
                        Attributes.number(element, "y", Attributes.Way.DOWN, view));
        show(shown, handed.moved(moved));
    }

    private static Function<Element, Style> handed(Style above, Function<Element, Style> styles) {
        return element -> {
            Style style = styles.apply(element);
            Map<Property, Value> changes = new EnumMap<>(Property.class);
            for (Property property : EnumSet.range(Property.FILL, Property.TEXT_ANCHOR)) {
                boolean bare = style.value(property).equals(Cascade.usual(property));
                if (property.inherited() && bare) {
                    changes.put(property, above.value(property));
                }
            }
            changes.put(Property.COLOR, above.value(Property.COLOR));
            return style.with(changes);
        };
    }

    private Optional<Element> named(String source) {
        if (!source.startsWith("#")) {
            return Optional.empty();
        }
        String name = source.substring(1);
        Element top = root.ancestors().isEmpty() ? root : root.ancestors().getLast();
        return top.descendants().stream()
                .filter(element -> element.attribute("id").filter(name::equals).isPresent())
                .findFirst();
    }

    private Optional<Mask> cut(Element element, Style style, Pen pen) {
        if (!(style.value(Property.CLIP_PATH) instanceof Picture picture)) {
            return Optional.empty();
        }
        return named(picture.source())
                .filter(found -> found.tag().equals("clippath"))
                .map(clip -> {
                    Path all = new Path();
                    Rule rule = Rule.ALL;
                    Matrix units = units(clip, element);
                    for (Element shape : clip.elements()) {
                        Style own = pen.styles.apply(shape);
                        rule = rule(own, Property.CLIP_RULE);
                        all.append(Figures.of(shape, view), units.around(own(own)));
                    }
                    return Mask.of(board.sprite(), tracks(all, pen.matrix), rule, null);
                });
    }

    private Matrix units(Element clip, Element element) {
        boolean box =
                clip.attribute("clippathunits").filter("objectBoundingBox"::equals).isPresent();
        if (!box) {
            return Matrix.NONE;
        }
        Box around = Figures.of(element, view).bounds();
        return new Matrix(around.width(), 0, 0, around.height(), around.x(), around.y());
    }

    private void shape(Path path, Style style, Matrix matrix) {
        if (path.empty()) {
            return;
        }
        Box around = path.bounds();
        shade(style, Property.FILL, around, matrix)
                .ifPresent(shade ->
                        board.fill(
                                tracks(path, matrix),
                                rule(style, Property.FILL_RULE),
                                Board.Look.plain(shade, style.amount(Property.FILL_OPACITY))));
        double width = style.length(Property.STROKE_WIDTH).within(view.width(), 0);
        if (width <= 0) {
            return;
        }
        shade(style, Property.STROKE, around, matrix)
                .ifPresent(shade -> {
                    double size = Math.sqrt(Math.abs(matrix.surface()));
                    List<Track> flat = path.tracks(CLOSE / Math.max(CLOSE, size));
                    List<Track> lines =
                            nib(style, width).drawn(flat).stream()
                                    .map(track -> bent(track, matrix))
                                    .toList();
                    board.fill(
                            lines,
                            Rule.ALL,
                            Board.Look.plain(shade, style.amount(Property.STROKE_OPACITY)));
                });
    }

    private static Track bent(Track track, Matrix matrix) {
        return new Track(track.points().stream().map(matrix::apply).toList(), track.ends());
    }

    private static List<Track> tracks(Path path, Matrix matrix) {
        return new Path().append(path, matrix).tracks(CLOSE);
    }

    private static Rule rule(Style style, Property property) {
        return style.keyword(property) == Keyword.EVENODD ? Rule.ODD : Rule.ALL;
    }

    private Nib nib(Style style, double width) {
        Nib.Dashes dashes = Nib.Dashes.NONE;
        if (style.value(Property.STROKE_DASHARRAY) instanceof Many lengths) {
            List<Double> all =
                    lengths.each().stream()
                            .map(length -> ((Length) length).within(view.width(), 0))
                            .toList();
            double start = style.length(Property.STROKE_DASHOFFSET).within(view.width(), 0);
            dashes = new Nib.Dashes(all, start);
        }
        return new Nib(
                width,
                switch (style.keyword(Property.STROKE_LINECAP)) {
                    case ROUND -> Nib.Cap.ROUND;
                    case SQUARE -> Nib.Cap.SQUARE;
                    default -> Nib.Cap.BUTT;
                },
                switch (style.keyword(Property.STROKE_LINEJOIN)) {
                    case ROUND -> Nib.Join.ROUND;
                    case BEVEL -> Nib.Join.BEVEL;
                    default -> Nib.Join.MITER;
                },
                style.amount(Property.STROKE_MITERLIMIT),
                dashes);
    }

    private Optional<Shade> shade(Style style, Property property, Box around, Matrix matrix) {
        return switch (style.value(property)) {
            case Colour colour -> Optional.of(Shade.even(colour.packed()));
            case Picture picture ->
                    new Inks(this::named, styles, view)
                            .shade(picture.source(), around)
                            .map(shade -> shade.bent(matrix));
            case Keyword word when word == Keyword.AUTO ->
                    Optional.of(Shade.even(style.colour(Property.COLOR).packed()));
            default -> Optional.empty();
        };
    }

    private void write(Element element, Pen pen) {
        Point start =
                new Point(
                        Attributes.number(element, "x", Attributes.Way.ACROSS, view),
                        Attributes.number(element, "y", Attributes.Way.DOWN, view));
        write(element, pen, start);
        if (groups == 0) {
            board = board();
            layers.add(new Layer.Pixels(board.sprite()));
        }
    }

    private Point write(Element element, Pen pen, Point from) {
        Style style = pen.styles.apply(element);
        Point at =
                new Point(
                        Attributes.length(element, "x", view.width(), from.x())
                                + Attributes.number(element, "dx", 0),
                        Attributes.length(element, "y", view.height(), from.y())
                                + Attributes.number(element, "dy", 0));
        for (Node node : element.children()) {
            if (node instanceof Element child && child.tag().equals("tspan")) {
                at = write(child, pen, at);
            } else if (node instanceof Text text && !text.words().isBlank()) {
                at = words(text.words().strip(), style, pen.matrix, at);
            }
        }
        return at;
    }

    private Point words(String words, Style style, Matrix matrix, Point at) {
        double width = widths.of(words, style.font());
        double before =
                switch (style.keyword(Property.TEXT_ANCHOR)) {
                    case MIDDLE -> width / 2;
                    case END -> width;
                    default -> 0;
                };
        Colour colour =
                switch (style.value(Property.FILL)) {
                    case Colour written -> written;
                    case Keyword word when word == Keyword.NONE -> Colour.CLEAR;
                    default -> style.colour(Property.COLOR);
                };
        double opaque = style.amount(Property.FILL_OPACITY) * strong;
        Matrix unscaled = Matrix.grow(1 / scale, 1 / scale).around(matrix);
        layers.add(
                new Layer.Words(
                        words,
                        at.shifted(-before, 0),
                        new Layer.Look(
                                style.font(),
                                colour.strength((int) Math.round(colour.alpha() * opaque)),
                                unscaled)));
        return at.shifted(width - before, 0);
    }
}
