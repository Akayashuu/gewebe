package dev.vsk.vitrail.style;

import dev.vsk.vitrail.dom.Element;
import dev.vsk.vitrail.geometry.Size;
import dev.vsk.vitrail.source.Cursor;
import dev.vsk.vitrail.source.SyntaxException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Decides the style of every element from the rules that point at it. */
public final class Cascade {
    private static final int DEEPEST = 8;
    private static final String VARIABLE = "var(";

    private record Inherited(Style style, Map<String, String> variables) {}

    private final List<Stylesheet.Rule> rules;
    private final Size viewport;

    /** A cascade of these rules for an interface of this size. */
    public Cascade(Stylesheet sheet, Size viewport) {
        this.viewport = viewport;
        this.rules =
                sheet.rules().stream()
                        .filter(rule -> rule.media().fits(viewport))
                        .sorted(Comparator.comparingInt(rule -> rule.chain().weight()))
                        .toList();
    }

    /** The style of the root and of everything inside it. */
    public Map<Element, Style> styles(Element root) {
        Map<Element, Style> styles = new HashMap<>();
        spread(root, new Inherited(Style.initial(), Map.of()), styles);
        return styles;
    }

    private void spread(Element element, Inherited above, Map<Element, Style> styles) {
        Inherited here = style(element, above);
        styles.put(element, here.style);
        for (Element child : element.elements()) {
            spread(child, here, styles);
        }
    }

    private Inherited style(Element element, Inherited above) {
        List<Declaration> declarations = declarations(element);
        Map<String, String> variables = new HashMap<>(above.variables);
        Map<Property, Value> values = inherited(above.style);
        for (Declaration declaration : declarations) {
            if (declaration instanceof Declaration.Variable variable) {
                variables.put(variable.name(), variable.written());
            }
        }
        List<Declaration.Decision> decisions = decisions(declarations);
        Scale parent = new Scale(above.style.font().size(), viewport);
        decisions.stream()
                .filter(one -> one.property() == Property.FONT_SIZE)
                .forEach(one -> decide(one, variables, parent, values));
        Scale own = new Scale(Style.of(values).font().size(), viewport);
        decisions.stream()
                .filter(one -> one.property() != Property.FONT_SIZE)
                .forEach(one -> decide(one, variables, own, values));
        return new Inherited(Style.of(values), variables);
    }

    private static Map<Property, Value> inherited(Style above) {
        Map<Property, Value> values = new EnumMap<>(Property.class);
        for (Property property : Property.values()) {
            if (property.inherited()) {
                values.put(property, above.value(property));
            }
        }
        return values;
    }

    private static List<Declaration.Decision> decisions(List<Declaration> declarations) {
        List<Declaration.Decision> decisions = new ArrayList<>();
        for (Declaration declaration : declarations) {
            if (declaration instanceof Declaration.Decision decision) {
                decisions.add(decision);
            }
        }
        return decisions;
    }

    private List<Declaration> declarations(Element element) {
        List<Declaration> declarations = new ArrayList<>();
        for (Stylesheet.Rule rule : rules) {
            if (rule.chain().matches(element)) {
                declarations.addAll(rule.declarations());
            }
        }
        element.attribute("style").ifPresent(written -> declarations.addAll(inline(written)));
        return declarations;
    }

    private static List<Declaration> inline(String written) {
        try {
            return Stylesheet.declarations(Cursor.over(written));
        } catch (SyntaxException wrong) {
            throw new IllegalArgumentException("style attribute: " + wrong.getMessage(), wrong);
        }
    }

    private static void decide(
            Declaration.Decision decision,
            Map<String, String> variables,
            Scale scale,
            Map<Property, Value> values) {
        Value value =
                switch (decision) {
                    case Declaration.Known known -> known.value();
                    case Declaration.Relative relative -> read(relative, variables, scale);
                };
        values.put(decision.property(), value);
    }

    private static Value read(
            Declaration.Relative relative, Map<String, String> variables, Scale scale) {
        String written = relative.written();
        for (int depth = 0; depth < DEEPEST && written.contains(VARIABLE); depth++) {
            written = replaced(written, variables);
        }
        try {
            return Stylesheet.value(relative.property(), written, scale);
        } catch (SyntaxException wrong) {
            throw new IllegalArgumentException(
                    relative.property() + ": " + wrong.getMessage(), wrong);
        }
    }

    private static String replaced(String written, Map<String, String> variables) {
        int start = written.indexOf(VARIABLE);
        int end = written.indexOf(')', start);
        String name = written.substring(start + VARIABLE.length(), Math.max(start, end)).strip();
        return written.substring(0, start)
                + variables.getOrDefault(name, "undefined")
                + written.substring(end + 1);
    }
}
