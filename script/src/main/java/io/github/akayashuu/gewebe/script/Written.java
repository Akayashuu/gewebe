package io.github.akayashuu.gewebe.script;

import io.github.akayashuu.gewebe.style.Amount;
import io.github.akayashuu.gewebe.style.Colour;
import io.github.akayashuu.gewebe.style.Keyword;
import io.github.akayashuu.gewebe.style.Length;
import io.github.akayashuu.gewebe.style.Property;
import io.github.akayashuu.gewebe.style.Style;
import io.github.akayashuu.gewebe.style.Value;
import java.util.Map;
import java.util.Optional;

final class Written {
    private static final int OPAQUE = 255;
    private static final double PRECISION = 1000;
    private static final Map<String, String> SHORT =
            Map.of(
                    "margin", "margin-top",
                    "padding", "padding-top",
                    "border-width", "border-top-width",
                    "border-color", "border-top-color",
                    "border-radius", "border-top-left-radius",
                    "background", "background-color",
                    "gap", "row-gap",
                    "overflow", "overflow-y");

    private Written() {}

    static String property(Style style, String name) {
        Optional<Property> property = Property.named(SHORT.getOrDefault(name, name));
        return property.map(one -> value(style.value(one))).orElse("");
    }

    static String pixels(double pixels) {
        return Json.of(pixels).written() + "px";
    }

    private static String value(Value value) {
        if (value instanceof Colour colour) {
            return colour(colour);
        }
        if (value instanceof Length length) {
            return length.automatic() ? "auto" : pixels(length.within(0, 0));
        }
        if (value instanceof Amount amount) {
            return Json.of(amount.value()).written();
        }
        return value instanceof Keyword keyword ? keyword.word() : "";
    }

    private static String colour(Colour colour) {
        String channels = colour.red() + ", " + colour.green() + ", " + colour.blue();
        double strength = Math.rint(colour.alpha() * PRECISION / OPAQUE) / PRECISION;
        return colour.alpha() == OPAQUE
                ? "rgb(" + channels + ")"
                : "rgba(" + channels + ", " + Json.of(strength).written() + ")";
    }
}
