package io.github.akayashuu.gewebe.svg;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.dom.Markup;
import io.github.akayashuu.gewebe.dom.Node;
import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.sheet.Cascade;
import io.github.akayashuu.gewebe.sheet.Stylesheet;
import io.github.akayashuu.gewebe.source.Cursor;
import io.github.akayashuu.gewebe.source.SyntaxException;
import io.github.akayashuu.gewebe.style.Style;
import io.github.akayashuu.gewebe.vector.Layer;
import io.github.akayashuu.gewebe.vector.Written;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** A drawing read from a file. */
public final class Svg {
    private static final Size USUAL = new Size(300, 150);
    private static final int MOST_KEPT = 4;
    private static final int CORNERS = 4;

    private record Asked(Size size, double density) {}

    private final Element root;
    private final Map<Element, Style> styles;
    private final Map<Asked, List<Layer>> kept = new LinkedHashMap<>();

    private Svg(Element root, Map<Element, Style> styles) {
        this.root = root;
        this.styles = styles;
    }

    /** Reads a drawing. */
    public static Svg parse(String text) throws SyntaxException {
        Element root = null;
        for (Node node : Markup.fragment(text)) {
            if (node instanceof Element element && element.tag().equals("svg")) {
                root = element;
            }
        }
        if (root == null) {
            throw Cursor.over(text).fault("expected \"<svg>\"");
        }
        if (view(root).isEmpty() && sized(root)) {
            Size size = natural(root);
            root.set("viewbox", "0 0 " + size.width() + " " + size.height());
        }
        List<Stylesheet> sheets = new ArrayList<>();
        for (Element inside : root.descendants()) {
            if (inside.tag().equals("style")) {
                sheets.add(Stylesheet.parse(inside.words()));
            }
        }
        Cascade cascade = new Cascade(Stylesheet.parse(""), sheets, USUAL);
        return new Svg(root, cascade.styles(root).styles());
    }

    /** The size the drawing asks for. */
    public Size size() {
        return natural(root);
    }

    /** What the drawing is made of, for a box of this size on a screen this dense. */
    public synchronized List<Layer> layers(Size size, double density, Drawing.Widths widths) {
        Asked asked = new Asked(size, density);
        if (kept.size() > MOST_KEPT) {
            kept.clear();
        }
        return kept.computeIfAbsent(
                asked,
                one ->
                        new Drawing(
                                        element -> Objects.requireNonNull(styles.get(element)),
                                        widths,
                                        new Drawing.Screen(size, density))
                                .draw(root));
    }

    /** The size a drawing asks for, from its attributes or from what it shows. */
    public static Size natural(Element root) {
        double ratio = view(root).map(box -> box.width() / box.height()).orElse(0.0);
        double width = fixed(root, "width");
        double height = fixed(root, "height");
        if (Double.isNaN(width) && Double.isNaN(height)) {
            return ratio > 0 ? new Size(USUAL.width(), USUAL.width() / ratio) : USUAL;
        }
        if (Double.isNaN(width)) {
            return new Size(ratio > 0 ? height * ratio : USUAL.width(), height);
        }
        if (Double.isNaN(height)) {
            return new Size(width, ratio > 0 ? width / ratio : USUAL.height());
        }
        return new Size(width, height);
    }

    /** Whether a drawing says how wide it is. */
    public static boolean sized(Element root) {
        return !Double.isNaN(fixed(root, "width"))
                || !Double.isNaN(fixed(root, "height"))
                || view(root).isEmpty();
    }

    static Optional<Box> view(Element root) {
        List<Double> numbers = Written.numbers(root.attribute("viewbox").orElse(""));
        if (numbers.size() < CORNERS || numbers.get(2) <= 0 || numbers.getLast() <= 0) {
            return Optional.empty();
        }
        return Optional.of(
                new Box(numbers.getFirst(), numbers.get(1), numbers.get(2), numbers.getLast()));
    }

    private static double fixed(Element root, String name) {
        String written = root.attribute(name).orElse("%");
        return written.contains("%") ? Double.NaN : Attributes.number(root, name, Double.NaN);
    }
}
