package io.github.akayashuu.marquetry.sheet;

import io.github.akayashuu.marquetry.dom.Element;
import io.github.akayashuu.marquetry.dom.Part;
import io.github.akayashuu.marquetry.dom.Role;
import io.github.akayashuu.marquetry.dom.State;
import io.github.akayashuu.marquetry.geometry.Size;
import io.github.akayashuu.marquetry.source.Cursor;
import io.github.akayashuu.marquetry.style.Animations;
import io.github.akayashuu.marquetry.style.Keyword;
import io.github.akayashuu.marquetry.style.Length;
import io.github.akayashuu.marquetry.style.Property;
import io.github.akayashuu.marquetry.style.Style;
import io.github.akayashuu.marquetry.style.Value;
import io.github.akayashuu.marquetry.style.Words;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Decides the style of every element from the rules that point at it. */
public final class Cascade {
    private static final Pattern ATTRIBUTE = Pattern.compile("attr\\(([^)]*)\\)");
    private static final Pattern PIXELS = Pattern.compile("\\d{1,5}(\\.\\d+)?");

    private record Inherited(Style style, Map<String, String> variables, double rootLetters) {}

    private final List<Stylesheet.Rule> rules = new ArrayList<>();
    private final Map<Part, List<Stylesheet.Rule>> parts = new EnumMap<>(Part.class);
    private final Map<String, List<Stylesheet.Frame>> frames = new HashMap<>();
    private final Size viewport;
    private Map<Element, Style> styles = new HashMap<>();
    private Map<Element, List<Film>> films = new HashMap<>();

    /** A cascade where each sheet wins over the ones before it when both are as precise. */
    public Cascade(Stylesheet usual, List<Stylesheet> sheets, Size viewport) {
        this.viewport = viewport;
        List<Stylesheet.Rule> written = new ArrayList<>();
        for (Stylesheet sheet : sheets) {
            written.addAll(sheet.rules());
            frames.putAll(sheet.frames());
        }
        add(usual.rules());
        add(written);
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
        Map<Property, Value> values = new EnumMap<>(Property.class);
        for (Property property : Property.values()) {
            values.put(property, Values.initial(property));
        }
        spread(root, new Inherited(Style.of(values), Map.of(), Values.ROOT_LETTERS));
        return new Styled(styles, films);
    }

    private void add(List<Stylesheet.Rule> all) {
        all.stream()
                .filter(rule -> rule.media().test(viewport))
                .sorted(Comparator.comparingInt(rule -> rule.chain().weight()))
                .forEach(rule ->
                        rule.chain()
                                .part()
                                .map(part -> parts.computeIfAbsent(part, one -> new ArrayList<>()))
                                .orElse(rules)
                                .add(rule));
    }

    private void spread(Element element, Inherited above) {
        Inherited here = style(element, above, declarations(element, rules));
        styles.put(element, here.style);
        if (here.style.keyword(Property.DISPLAY) == Keyword.NONE) {
            return;
        }
        double rootLetters =
                element.parent().isEmpty() ? here.style.font().size() : above.rootLetters;
        Inherited passed = new Inherited(here.style, here.variables, rootLetters);
        generate(element, Part.BEFORE, passed);
        for (Element child : element.elements()) {
            spread(child, passed);
        }
        generate(element, Part.AFTER, passed);
        if (element.role() == Role.SELECT && element.is(State.OPEN)) {
            Element picker = element.part(Part.PICKER);
            styles.put(picker, style(picker, passed, declarations(element, Part.PICKER)).style);
        }
    }

    private void generate(Element element, Part part, Inherited above) {
        List<Declaration> declarations = declarations(element, part);
        if (declarations.isEmpty()) {
            return;
        }
        Element made = element.part(part);
        Style style = style(made, above, declarations).style;
        if (style.value(Property.CONTENT) instanceof Words words) {
            made.write(
                    ATTRIBUTE
                            .matcher(words.text())
                            .replaceAll(name ->
                                    Matcher.quoteReplacement(
                                            element.attribute(name.group(1).strip()).orElse(""))));
            styles.put(made, style);
        }
    }

    private Inherited style(Element element, Inherited above, List<Declaration> declarations) {
        Map<String, String> variables = Resolver.variables(above.variables, declarations);
        Map<Property, Value> values = new EnumMap<>(Property.class);
        for (Property property : Property.values()) {
            values.put(
                    property,
                    property.inherited() ? above.style.value(property) : Values.initial(property));
        }
        hints(element, values);
        Scale scale = new Scale(above.style.font().size(), above.rootLetters, viewport);
        new Resolver(above.style, variables, scale).decide(declarations, values);
        Style style = Style.of(values);
        film(element, style, variables, above);
        return new Inherited(style, variables, above.rootLetters);
    }

    private void film(
            Element element, Style style, Map<String, String> variables, Inherited above) {
        List<Film> all = new ArrayList<>();
        Scale scale = new Scale(style.font().size(), above.rootLetters, viewport);
        for (var animation : style.as(Animations.class, Property.ANIMATION).all()) {
            List<Film.Shot> shots = new ArrayList<>();
            for (Stylesheet.Frame frame : frames.getOrDefault(animation.name(), List.of())) {
                Map<Property, Value> values = new EnumMap<>(Property.class);
                values.put(Property.FONT_SIZE, style.value(Property.FONT_SIZE));
                new Resolver(above.style, variables, scale).decide(frame.declarations(), values);
                values.remove(Property.FONT_SIZE, style.value(Property.FONT_SIZE));
                shots.add(new Film.Shot(frame.at(), values));
            }
            if (!shots.isEmpty()) {
                all.add(new Film(animation, shots));
            }
        }
        if (!all.isEmpty()) {
            films.put(element, all);
        }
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

    private List<Declaration> declarations(Element element, Part part) {
        return declarations(element, parts.getOrDefault(part, List.of()));
    }

    private static List<Declaration> declarations(Element element, List<Stylesheet.Rule> among) {
        List<Declaration> usual = new ArrayList<>();
        List<Declaration> important = new ArrayList<>();
        for (Stylesheet.Rule rule : among) {
            if (rule.chain().matches(element)) {
                usual.addAll(rule.block().usual());
                important.addAll(rule.block().important());
            }
        }
        boolean whole = among.isEmpty() || among.getFirst().chain().goal().whole();
        element.attribute("style")
                .filter(written -> whole)
                .map(written -> new Declarations(Cursor.over(written), wrong -> {}).read())
                .ifPresent(block -> {
                    usual.addAll(block.usual());
                    important.addAll(block.important());
                });
        usual.addAll(important);
        return usual;
    }
}
