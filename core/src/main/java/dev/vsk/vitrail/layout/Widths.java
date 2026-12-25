package dev.vsk.vitrail.layout;

import dev.vsk.vitrail.dom.Element;
import dev.vsk.vitrail.dom.Node;
import dev.vsk.vitrail.dom.Text;
import dev.vsk.vitrail.style.Font;
import dev.vsk.vitrail.style.Keyword;
import dev.vsk.vitrail.style.Property;
import dev.vsk.vitrail.style.Style;
import dev.vsk.vitrail.style.Track;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class Widths {
    enum Fit {
        NARROW,
        WIDE
    }

    private record Question(Element element, Fit fit) {}

    private final Layout layout;
    private final Map<Question, Double> known = new HashMap<>();

    Widths(Layout layout) {
        this.layout = layout;
    }

    double fit(Element element, double space) {
        double free = space - layout.style(element).margin(space).horizontal();
        double wide = of(element, Fit.WIDE);
        return wide <= free ? wide : Math.max(of(element, Fit.NARROW), free);
    }

    double least(Element element) {
        if (element.tag().equals("img")) {
            return of(element, Fit.NARROW);
        }
        Style style = layout.style(element);
        return content(element, style, Fit.NARROW) + style.inset(0).horizontal();
    }

    double of(Element element, Fit fit) {
        Question question = new Question(element, fit);
        Double found = known.get(question);
        if (found == null) {
            found = measure(element, fit);
            known.put(question, found);
        }
        return found;
    }

    private double measure(Element element, Fit fit) {
        Style style = layout.style(element);
        double written = style.length(Property.WIDTH).within(Double.NaN);
        double width =
                Double.isNaN(written)
                        ? content(element, style, fit) + style.inset(0).horizontal()
                        : written;
        return Layout.wideness(style, 0, width);
    }

    private double outer(Element element, Fit fit) {
        return of(element, fit) + layout.style(element).margin(0).horizontal();
    }

    private double content(Element element, Style style, Fit fit) {
        return switch (style.keyword(Property.DISPLAY)) {
            case FLEX -> flex(element, style, fit);
            case GRID -> grid(element, style, fit);
            default -> flow(element, style, fit);
        };
    }

    private double flex(Element element, Style style, Fit fit) {
        List<Double> items =
                layout.flowing(element).stream().map(child -> outer(child, fit)).toList();
        boolean stacked =
                style.keyword(Property.FLEX_DIRECTION) == Keyword.COLUMN
                        || (fit == Fit.NARROW && style.keyword(Property.FLEX_WRAP) == Keyword.WRAP);
        return stacked ? largest(items) : spaced(items, style);
    }

    private double grid(Element element, Style style, Fit fit) {
        List<Track> tracks = style.tracks().columns();
        List<Double> items =
                layout.flowing(element).stream().map(child -> outer(child, fit)).toList();
        double widest = largest(items);
        List<Double> columns =
                tracks.stream()
                        .map(track ->
                                track instanceof Track.Sized sized
                                        ? sized.width().within(0, widest)
                                        : widest)
                        .toList();
        return spaced(columns, style);
    }

    private double flow(Element element, Style style, Fit fit) {
        double widest = 0;
        double line = 0;
        for (Node node : Flow.nodes(element)) {
            double width = width(node, style, fit);
            boolean together = fit == Fit.WIDE && (node instanceof Text || flowsWithWords(node));
            line = together ? line + width : 0;
            widest = Math.max(widest, Math.max(line, width));
        }
        return widest;
    }

    private boolean flowsWithWords(Node node) {
        return node instanceof Element child && !Flow.takesLine(layout.style(child));
    }

    private double width(Node node, Style style, Fit fit) {
        return switch (node) {
            case Text text -> words(text.words(), style, fit);
            case Element child when layout.absolute(child) || !layout.shown(child) -> 0;
            case Element child -> outer(child, fit);
        };
    }

    private double words(String words, Style style, Fit fit) {
        Font font = style.font();
        String plain = words.replaceAll("[ \\t\\n\\r]+", " ");
        if (fit == Fit.WIDE || style.keyword(Property.WHITE_SPACE) == Keyword.NOWRAP) {
            return plain.isBlank() ? 0 : layout.typeface().width(plain, font);
        }
        double widest = 0;
        for (String word : plain.split(" ", -1)) {
            widest = Math.max(widest, layout.typeface().width(word, font));
        }
        return widest;
    }

    private static double spaced(List<Double> items, Style style) {
        double gap = style.length(Property.COLUMN_GAP).within(0, 0);
        double sum = items.stream().mapToDouble(Double::doubleValue).sum();
        return sum + gap * Math.max(0, items.size() - 1);
    }

    private static double largest(List<Double> items) {
        return items.stream().mapToDouble(Double::doubleValue).max().orElse(0);
    }
}
