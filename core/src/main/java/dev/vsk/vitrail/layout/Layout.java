package dev.vsk.vitrail.layout;

import dev.vsk.vitrail.dom.Element;
import dev.vsk.vitrail.geometry.Box;
import dev.vsk.vitrail.geometry.Edges;
import dev.vsk.vitrail.geometry.Size;
import dev.vsk.vitrail.style.Keyword;
import dev.vsk.vitrail.style.Property;
import dev.vsk.vitrail.style.Style;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Places every element of a styled tree. */
public final class Layout {
    record Request(Element element, Size space, Size fixed) {}

    private final Map<Element, Style> styles;
    private final Typeface typeface;
    private final Widths widths;
    private final Map<Request, Fragment> known = new HashMap<>();

    private Layout(Map<Element, Style> styles, Typeface typeface) {
        this.styles = styles;
        this.typeface = typeface;
        this.widths = new Widths(this);
    }

    /** The root laid over the whole interface, with everything inside it. */
    public static Fragment lay(
            Element root, Map<Element, Style> styles, Typeface typeface, Size viewport) {
        return new Layout(styles, typeface).lay(new Request(root, viewport, viewport));
    }

    Style style(Element element) {
        return styles.getOrDefault(element, Style.initial());
    }

    Typeface typeface() {
        return typeface;
    }

    Widths widths() {
        return widths;
    }

    List<Element> flowing(Element parent) {
        return parent.elements().stream()
                .filter(child -> !absolute(child) && shown(child))
                .toList();
    }

    boolean absolute(Element element) {
        return style(element).keyword(Property.POSITION) == Keyword.ABSOLUTE;
    }

    boolean shown(Element element) {
        return style(element).keyword(Property.DISPLAY) != Keyword.NONE;
    }

    Fragment lay(Request request) {
        Fragment found = known.get(request);
        if (found == null) {
            found = place(request);
            known.put(request, found);
        }
        return found;
    }

    private Fragment place(Request request) {
        Element element = request.element;
        Style style = style(element);
        Size space = request.space;
        Edges inset = style.inset(space.width());
        double width = width(request, style);
        double height = height(request, style);
        Size inner = new Size(width, height).within(inset);
        Content content = content(element, style, inner).inside(inset);
        double tall = Double.isNaN(height) ? tallness(style, space, content.height()) : height;
        Size size = new Size(width, tall);
        for (Element child : element.elements()) {
            if (absolute(child) && shown(child)) {
                content.children().add(Pinned.place(this, child, size));
            }
        }
        double depth = Math.max(content.height(), 0);
        return new Fragment(
                element,
                style,
                new Box(0, 0, size.width(), size.height()),
                new Fragment.Inside(content.children(), content.pieces(), depth));
    }

    private static double width(Request request, Style style) {
        double space = request.space.width();
        double free = Math.max(0, space - style.margin(space).horizontal());
        double wanted = style.length(Property.WIDTH).within(space, free);
        return Double.isNaN(request.fixed.width())
                ? wideness(style, space, wanted)
                : request.fixed.width();
    }

    private static double height(Request request, Style style) {
        double space = request.space.height();
        double wanted = style.length(Property.HEIGHT).within(space);
        if (!Double.isNaN(request.fixed.height())) {
            return request.fixed.height();
        }
        return Double.isNaN(wanted) ? wanted : tallness(style, request.space, wanted);
    }

    static double wideness(Style style, double space, double width) {
        double most = style.length(Property.MAX_WIDTH).within(space, Double.MAX_VALUE);
        double least = style.length(Property.MIN_WIDTH).within(space, 0);
        return Math.max(least, Math.min(most, width));
    }

    static double tallness(Style style, Size space, double height) {
        double most = style.length(Property.MAX_HEIGHT).within(space.height(), Double.MAX_VALUE);
        double least = style.length(Property.MIN_HEIGHT).within(space.height(), 0);
        return Math.max(least, Math.min(most, height));
    }

    private Content content(Element element, Style style, Size inner) {
        return switch (style.keyword(Property.DISPLAY)) {
            case FLEX -> new Flex(this, style, inner).lay(element);
            case GRID -> new Grid(this, style, inner).lay(element);
            default -> new Flow(this, style, inner).lay(element);
        };
    }
}
