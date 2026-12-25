package io.github.akayashuu.marquetry.layout;

import io.github.akayashuu.marquetry.dom.Control;
import io.github.akayashuu.marquetry.dom.Element;
import io.github.akayashuu.marquetry.dom.Node;
import io.github.akayashuu.marquetry.dom.Part;
import io.github.akayashuu.marquetry.dom.Role;
import io.github.akayashuu.marquetry.dom.State;
import io.github.akayashuu.marquetry.dom.Text;
import io.github.akayashuu.marquetry.geometry.Box;
import io.github.akayashuu.marquetry.geometry.Edges;
import io.github.akayashuu.marquetry.geometry.Point;
import io.github.akayashuu.marquetry.geometry.Size;
import io.github.akayashuu.marquetry.sheet.Cascade;
import io.github.akayashuu.marquetry.style.Keyword;
import io.github.akayashuu.marquetry.style.Length;
import io.github.akayashuu.marquetry.style.Property;
import io.github.akayashuu.marquetry.style.Style;
import io.github.akayashuu.marquetry.style.Transform;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Places every element of a styled tree. */
public final class Layout {
    record Request(Element element, Size space, Size fixed) {}

    private final Map<Element, Style> styles;
    private final Measures measures;
    private final Widths widths = new Widths(this);
    private final Map<Request, Fragment> known = new HashMap<>();
    private final Map<Text, Element> wrapped = new HashMap<>();

    private Layout(Map<Element, Style> styles, Measures measures) {
        this.styles = new HashMap<>(styles);
        this.measures = measures;
    }

    /** The root laid over the whole interface, with everything inside it. */
    public static Fragment lay(
            Element root, Map<Element, Style> styles, Measures measures, Size viewport) {
        Layout layout = new Layout(styles, measures);
        Fragment page = layout.lay(new Request(root, viewport, viewport));
        return Overlays.over(layout, page);
    }

    Style style(Element element) {
        return styles.computeIfAbsent(
                element, one -> Cascade.anonymous(style(one.parent().orElseThrow())));
    }

    Widths widths() {
        return widths;
    }

    double wide(String words, Style style) {
        return measures.wide(words, style);
    }

    Size natural(Element image) {
        return measures.picture(image.attribute("src").orElse(""));
    }

    List<Node> nodes(Element element) {
        Role role = element.role();
        if (role.typed() || role == Role.SELECT || element.tag().equals("input")) {
            return List.of(Text.of(new Control(element).shown()));
        }
        if (element.generated().filter(Part.PICKER::equals).isPresent()) {
            return element.parent().orElseThrow().children();
        }
        List<Node> nodes = new ArrayList<>(element.children());
        element.shown(Part.BEFORE).filter(styles::containsKey).ifPresent(nodes::addFirst);
        element.shown(Part.AFTER).filter(styles::containsKey).ifPresent(nodes::addLast);
        return Collections.unmodifiableList(nodes);
    }

    List<Element> items(Element parent) {
        List<Element> items = new ArrayList<>();
        for (Node node : nodes(parent)) {
            switch (node) {
                case Text text when text.words().isBlank() -> {}
                case Text text -> items.add(wrapped.computeIfAbsent(text, parent::around));
                case Element child when style(child).leaves() || !shown(child) -> {}
                case Element child -> items.add(child);
            }
        }
        return items;
    }

    boolean shown(Element element) {
        return style(element).keyword(Property.DISPLAY) != Keyword.NONE;
    }

    boolean solid(Element element) {
        Role role = element.role();
        return role == Role.IMAGE || role.ticked() || role == Role.RANGE || role == Role.PROGRESS;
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
        double height = height(request, style, width);
        Content content =
                solid(element)
                        ? new Content()
                        : content(element, style, new Size(width, height).within(inset));
        Content whole = content.inside(inset);
        if (style.keyword(Property.DISPLAY) == Keyword.LIST_ITEM) {
            Marks.put(this, element, style, whole);
        }
        double tall = Double.isNaN(height) ? tallness(style, space, whole.height()) : height;
        Size size = new Size(width, tall);
        pin(element, style, size, whole);
        return new Fragment(element, style, new Box(0, 0, width, tall), whole.inside());
    }

    private void pin(Element element, Style style, Size size, Content content) {
        boolean holds =
                style.keyword(Property.POSITION) != Keyword.STATIC
                        || !style.value(Property.TRANSFORM).equals(Transform.NONE)
                        || element.parent().isEmpty();
        if (!holds) {
            return;
        }
        Box area = new Box(0, 0, size.width(), size.height()).within(style.border());
        Edges inset = style.inset(size.width());
        List<Element> loose = new ArrayList<>();
        Overlays.gather(this, element, Keyword.ABSOLUTE, loose);
        if (loose.isEmpty()) {
            return;
        }
        Places laid =
                new Places(new Fragment(element, style, new Box(0, 0, 0, 0), content.inside()));
        for (Element child : loose) {
            Element parent = child.parent().orElseThrow();
            Point corner =
                    laid.box(parent)
                            .filter(box -> parent != element)
                            .map(box -> new Point(box.x(), box.y()))
                            .orElse(new Point(inset.left(), inset.top()));
            content.add(Pins.pinned(this, child, area, corner));
        }
    }

    private double width(Request request, Style style) {
        double space = request.space.width();
        if (!Double.isNaN(request.fixed.width())) {
            return request.fixed.width();
        }
        double written = style.length(Property.WIDTH).within(space);
        double free = Math.max(0, space - style.margin(space).horizontal());
        boolean fits = solid(request.element) || style.keyword(Property.DISPLAY) == Keyword.TABLE;
        double automatic = fits ? widths.fit(request.element, space) : free;
        double ratio = ratio(request.element, style);
        double tall = style.length(Property.HEIGHT).within(request.space.height());
        if (ratio > 0 && !Double.isNaN(tall)) {
            automatic = tall * ratio;
        }
        return wideness(style, space, Double.isNaN(written) ? automatic : written);
    }

    private double height(Request request, Style style, double width) {
        if (!Double.isNaN(request.fixed.height())) {
            return request.fixed.height();
        }
        double wanted = style.length(Property.HEIGHT).within(request.space.height());
        double ratio = ratio(request.element, style);
        if (Double.isNaN(wanted) && ratio > 0) {
            wanted = width / ratio;
        }
        return Double.isNaN(wanted) ? wanted : tallness(style, request.space, wanted);
    }

    double ratio(Element element, Style style) {
        double written = style.amount(Property.ASPECT_RATIO);
        if (written > 0 || element.role() != Role.IMAGE) {
            return written;
        }
        Size natural = natural(element);
        return natural.width() / Math.max(1, natural.height());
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

    static boolean open(Element element) {
        return element.role() == Role.SELECT && element.is(State.OPEN);
    }

    static boolean stretches(Style style, Length size, Keyword alignment) {
        boolean stretched = alignment == Keyword.STRETCH || alignment == Keyword.NORMAL;
        return stretched && size.automatic() && style.amount(Property.ASPECT_RATIO) <= 0;
    }

    private Content content(Element element, Style style, Size inner) {
        return switch (Kind.of(style)) {
            case FLEX -> new Flex(this, style, inner).lay(element);
            case GRID -> new Grid(this, style, inner).lay(element);
            case TABLE -> new Table(this, style, inner).lay(element);
            case FLOW -> new Flow(this, style, inner).lay(element);
        };
    }

    enum Kind {
        FLOW,
        FLEX,
        GRID,
        TABLE;

        static Kind of(Style style) {
            Keyword display = style.keyword(Property.DISPLAY);
            if (display == Keyword.FLEX || display == Keyword.INLINE_FLEX) {
                return FLEX;
            }
            if (display == Keyword.GRID || display == Keyword.INLINE_GRID) {
                return GRID;
            }
            return display == Keyword.TABLE ? TABLE : FLOW;
        }
    }
}
