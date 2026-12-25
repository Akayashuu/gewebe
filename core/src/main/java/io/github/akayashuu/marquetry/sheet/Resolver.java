package io.github.akayashuu.marquetry.sheet;

import io.github.akayashuu.marquetry.source.Cursor;
import io.github.akayashuu.marquetry.source.SyntaxException;
import io.github.akayashuu.marquetry.style.Length;
import io.github.akayashuu.marquetry.style.Property;
import io.github.akayashuu.marquetry.style.Style;
import io.github.akayashuu.marquetry.style.Value;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

final class Resolver {
    private static final int DEEPEST = 16;
    private static final String VARIABLE = "var(";

    private final Style above;
    private final Map<String, String> variables;
    private Scale scale;

    Resolver(Style above, Map<String, String> variables, Scale scale) {
        this.above = above;
        this.variables = variables;
        this.scale = scale;
    }

    static Map<String, String> variables(
            Map<String, String> above, List<Declaration> declarations) {
        Map<String, String> variables = new HashMap<>(above);
        for (Declaration declaration : declarations) {
            if (declaration instanceof Declaration.Variable variable) {
                variables.put(variable.name(), variable.written());
            }
        }
        return variables;
    }

    void decide(List<Declaration> declarations, Map<Property, Value> values) {
        for (Declaration declaration : declarations) {
            if (declaration instanceof Declaration.Setting setting && letters(setting)) {
                put(setting, values);
            }
        }
        double letters =
                ((Length) values.getOrDefault(Property.FONT_SIZE, Length.Linear.ZERO)).within(0);
        scale = new Scale(letters, scale.rootLetters(), scale.viewport());
        for (Declaration declaration : declarations) {
            if (declaration instanceof Declaration.Setting setting && !letters(setting)) {
                put(setting, values);
            }
        }
    }

    private static boolean letters(Declaration.Setting setting) {
        return setting.property() == Property.FONT_SIZE;
    }

    private void put(Declaration.Setting declaration, Map<Property, Value> values) {
        switch (declaration) {
            case Declaration.Known known -> values.put(known.property(), known.value());
            case Declaration.Relative relative ->
                    read(relative).ifPresent(value -> values.put(relative.property(), value));
            case Declaration.Adjustment adjustment -> adjust(adjustment, values);
        }
    }

    private void adjust(Declaration.Adjustment adjustment, Map<Property, Value> values) {
        Property property = adjustment.longhand().property();
        Value current = values.getOrDefault(property, Values.initial(property));
        try {
            String written = replaced(adjustment.written());
            values.put(property, adjustment.longhand().applied(current, written));
        } catch (SyntaxException wrong) {
            values.put(property, current);
        }
    }

    private Optional<Value> read(Declaration.Relative relative) {
        Property property = relative.property();
        try {
            String written = replaced(relative.written()).strip();
            Value value =
                    switch (written) {
                        case "inherit" -> above.value(property);
                        case "initial", "revert" -> Values.initial(property);
                        case "unset" ->
                                property.inherited()
                                        ? above.value(property)
                                        : Values.initial(property);
                        default -> Values.read(property, written, scale);
                    };
            boolean letters = property == Property.FONT_SIZE;
            return Optional.of(
                    letters && value instanceof Length length
                            ? Length.pixels(length.within(scale.letters(), scale.letters()))
                            : value);
        } catch (SyntaxException wrong) {
            return Optional.empty();
        }
    }

    private String replaced(String written) throws SyntaxException {
        String text = written;
        for (int depth = 0; depth < DEEPEST && text.contains(VARIABLE); depth++) {
            Cursor cursor = Cursor.over(text);
            String before = cursor.takeUntil(VARIABLE);
            String name = cursor.takeOutside(",)").strip();
            String otherwise = cursor.take(",") ? cursor.takeOutside(")") : "";
            cursor.expect(")");
            text = before + variables.getOrDefault(name, otherwise) + cursor.takeOutside("");
        }
        return text;
    }
}
