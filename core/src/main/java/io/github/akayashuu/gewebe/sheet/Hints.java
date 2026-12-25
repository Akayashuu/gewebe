package io.github.akayashuu.gewebe.sheet;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.dom.Role;
import io.github.akayashuu.gewebe.style.Length;
import io.github.akayashuu.gewebe.style.Property;
import io.github.akayashuu.gewebe.style.Value;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

final class Hints {
    private static final Pattern NUMBER = Pattern.compile("\\d{1,5}(\\.\\d+)?");
    private static final Pattern SIZE = Pattern.compile("\\d{1,5}(\\.\\d+)?(px|em|rem|%)");
    private static final String PIXELS = "px";
    private static final Set<Property> DRAWN =
            EnumSet.of(
                    Property.OPACITY,
                    Property.COLOR,
                    Property.DISPLAY,
                    Property.VISIBILITY,
                    Property.FONT_SIZE,
                    Property.FONT_FAMILY,
                    Property.FONT_WEIGHT,
                    Property.FONT_STYLE);

    static {
        DRAWN.addAll(EnumSet.range(Property.FILL, Property.TEXT_ANCHOR));
    }

    private Hints() {}

    static boolean given(Element element) {
        return element.role().replaced() || element.role() == Role.SHAPE;
    }

    static List<Declaration> of(Element element, Map<Property, Value> values) {
        Role role = element.role();
        if (!given(element) || role == Role.CANVAS) {
            return List.of();
        }
        List<Declaration> hints = new ArrayList<>();
        if (role != Role.SHAPE) {
            size(element, Property.WIDTH, hints);
            size(element, Property.HEIGHT, hints);
        }
        if (role != Role.IMAGE) {
            for (Property property : DRAWN) {
                element.attribute(property.word())
                        .ifPresent(written ->
                                hints.add(
                                        new Declaration.Relative(
                                                property, unit(property, written))));
            }
        }
        if (role == Role.SHAPE) {
            values.put(Property.TRANSFORM_ORIGIN, Length.Linear.ZERO);
            values.put(Property.TRANSFORM_ORIGIN_Y, Length.Linear.ZERO);
            element.attribute("transform")
                    .ifPresent(written ->
                            values.put(Property.TRANSFORM, Transforms.attribute(written)));
        }
        return List.copyOf(hints);
    }

    private static void size(Element element, Property property, List<Declaration> hints) {
        element.attribute(property.word())
                .map(String::strip)
                .map(written -> NUMBER.matcher(written).matches() ? written + PIXELS : written)
                .filter(written -> SIZE.matcher(written).matches())
                .ifPresent(written -> hints.add(new Declaration.Relative(property, written)));
    }

    private static String unit(Property property, String written) {
        boolean bare = property == Property.FONT_SIZE && NUMBER.matcher(written.strip()).matches();
        return bare ? written.strip() + PIXELS : written;
    }
}
