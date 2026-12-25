package io.github.akayashuu.gewebe.sheet;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.dom.Part;
import io.github.akayashuu.gewebe.dom.Role;
import io.github.akayashuu.gewebe.dom.State;
import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.style.Animations;
import io.github.akayashuu.gewebe.style.Keyword;
import io.github.akayashuu.gewebe.style.Length;
import io.github.akayashuu.gewebe.style.Property;
import io.github.akayashuu.gewebe.style.Style;
import io.github.akayashuu.gewebe.style.Value;
import io.github.akayashuu.gewebe.style.Words;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

/** Decides the style of every element from the rules that point at it. */
public final class Cascade {
    private static final Pattern ATTRIBUTE = Pattern.compile("attr\\(([^)]*)\\)");
    private static final Pattern PIXELS = Pattern.compile("\\d{1,5}(\\.\\d+)?");

    private static final int MOST_KEPT = 4096;

    private final Matches whole;
    private final Map<Part, Matches> parts = new EnumMap<>(Part.class);
    private final Inherited start;
    private final Map<String, List<Stylesheet.Frame>> frames = new HashMap<>();
    private final Size viewport;
    private Map<Element, Style> styles = new HashMap<>();
    private Map<Element, List<Film>> films = new HashMap<>();
    private int kept;

    /** A cascade where each sheet wins over the ones before it when both are as precise. */
    public Cascade(Stylesheet usual, List<Stylesheet> sheets, Size viewport) {
        this.viewport = viewport;
        List<Stylesheet.Rule> written = new ArrayList<>();
        for (Stylesheet sheet : sheets) {
            written.addAll(sheet.rules());
            frames.putAll(sheet.frames());
        }
        List<Stylesheet.Rule> all = new ArrayList<>(ordered(usual.rules()));
        all.addAll(ordered(written));
        this.whole = new Matches(about(all, null), Matches.Inline.READ);
        for (Part part : Part.values()) {
            List<Stylesheet.Rule> about = about(all, part);
            if (!about.isEmpty()) {
                parts.put(part, new Matches(about, Matches.Inline.LEFT));
            }
        }
        this.start = new Inherited(initial(), Map.of(), Values.ROOT_LETTERS, List.of());
    }

    /** The style of words placed alone among boxes: what their parent hands down. */
    public static Style anonymous(Style parent) {
        Map<Property, Value> values = new EnumMap<>(Property.class);
        for (Property property : Property.values()) {
            values.put(
                    property,
                    property.inherited() ? parent.value(property) : Values.initial(property));
        }
        return Style.of(values);
    }

    /** The style of the root and of everything shown inside it. */
    public Styled styles(Element root) {
        styles = new HashMap<>();
        films = new HashMap<>();
        if (kept > MOST_KEPT) {
            whole.forget();
            parts.values().forEach(Matches::forget);
            kept = 0;
        }
        spread(root, start);
        return new Styled(styles, films);
    }

    private static Style initial() {
        Map<Property, Value> values = new EnumMap<>(Property.class);
        for (Property property : Property.values()) {
            values.put(property, Values.initial(property));
        }
        return Style.of(values);
    }

    private List<Stylesheet.Rule> ordered(List<Stylesheet.Rule> all) {
        return all.stream()
                .filter(rule -> rule.media().test(viewport))
                .sorted(Comparator.comparingInt(rule -> rule.chain().weight()))
                .toList();
    }

    private static List<Stylesheet.Rule> about(List<Stylesheet.Rule> all, @Nullable Part part) {
        return all.stream().filter(rule -> rule.chain().part().orElse(null) == part).toList();
    }

    private void spread(Element element, Inherited above) {
        Inherited here = style(element, above, whole.of(element));
        show(element, here);
        if (here.style().keyword(Property.DISPLAY) == Keyword.NONE) {
            return;
        }
        generate(element, Part.BEFORE, here);
        for (Element child : element.elements()) {
            spread(child, here);
        }
        generate(element, Part.AFTER, here);
        Matches picker = parts.get(Part.PICKER);
        if (picker != null && element.role() == Role.SELECT && element.is(State.OPEN)) {
            Element made = element.part(Part.PICKER);
            show(made, style(made, here, picker.of(element)));
        }
    }

    private void show(Element element, Inherited here) {
        styles.put(element, here.style());
        if (!here.films().isEmpty()) {
            films.put(element, here.films());
        }
    }

    private void generate(Element element, Part part, Inherited above) {
        Matches matches = parts.get(part);
        if (matches == null) {
            return;
        }
        Matches.Match match = matches.of(element);
        if (match.declarations().isEmpty()) {
            return;
        }
        Element made = element.part(part);
        Inherited here = style(made, above, match);
        if (here.style().value(Property.CONTENT) instanceof Words words) {
            made.write(
                    ATTRIBUTE
                            .matcher(words.text())
                            .replaceAll(name ->
                                    Matcher.quoteReplacement(
                                            element.attribute(name.group(1).strip()).orElse(""))));
            show(made, here);
        }
    }

    private Inherited style(Element element, Inherited above, Matches.Match match) {
        if (element.role() == Role.IMAGE) {
            return decided(element, above, match.declarations());
        }
        Inherited known = match.styled().get(above);
        if (known == null) {
            known = decided(element, above, match.declarations());
            match.styled().put(above, known);
            kept++;
        }
        return known;
    }

    private Inherited decided(Element element, Inherited above, List<Declaration> declarations) {
        Map<String, String> variables = Resolver.variables(above.variables(), declarations);
        Map<Property, Value> values = new EnumMap<>(Property.class);
        for (Property property : Property.values()) {
            values.put(
                    property,
                    property.inherited()
                            ? above.style().value(property)
                            : Values.initial(property));
        }
        hints(element, values);
        Scale scale = new Scale(above.style().font().size(), above.rootLetters(), viewport);
        new Resolver(above.style(), variables, scale).decide(declarations, values);
        Style style = Style.of(values);
        double rootLetters = element.parent().isEmpty() ? style.font().size() : above.rootLetters();
        return new Inherited(style, variables, rootLetters, films(style, variables, above));
    }

    private List<Film> films(Style style, Map<String, String> variables, Inherited above) {
        List<Film> all = new ArrayList<>();
        Scale scale = new Scale(style.font().size(), above.rootLetters(), viewport);
        for (var animation : style.as(Animations.class, Property.ANIMATION).all()) {
            List<Film.Shot> shots = new ArrayList<>();
            for (Stylesheet.Frame frame : frames.getOrDefault(animation.name(), List.of())) {
                Map<Property, Value> values = new EnumMap<>(Property.class);
                values.put(Property.FONT_SIZE, style.value(Property.FONT_SIZE));
                new Resolver(above.style(), variables, scale).decide(frame.declarations(), values);
                values.remove(Property.FONT_SIZE, style.value(Property.FONT_SIZE));
                shots.add(new Film.Shot(frame.at(), values));
            }
            if (!shots.isEmpty()) {
                all.add(new Film(animation, shots));
            }
        }
        return List.copyOf(all);
    }

    private static void hints(Element element, Map<Property, Value> values) {
        if (element.role() == Role.IMAGE) {
            pixels(element, "width").ifPresent(width -> values.put(Property.WIDTH, width));
            pixels(element, "height").ifPresent(height -> values.put(Property.HEIGHT, height));
        }
    }

    private static Optional<Length> pixels(Element element, String name) {
        return element.attribute(name)
                .filter(written -> PIXELS.matcher(written).matches())
                .map(written -> Length.pixels(Double.parseDouble(written)));
    }
}
