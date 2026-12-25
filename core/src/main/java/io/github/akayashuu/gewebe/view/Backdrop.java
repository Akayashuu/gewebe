package io.github.akayashuu.gewebe.view;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.style.Colour;
import io.github.akayashuu.gewebe.style.Keyword;
import io.github.akayashuu.gewebe.style.Many;
import io.github.akayashuu.gewebe.style.Property;
import io.github.akayashuu.gewebe.style.Style;
import io.github.akayashuu.gewebe.style.Value;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class Backdrop {
    private static final List<Property> PARTS =
            List.of(
                    Property.BACKGROUND_COLOR,
                    Property.BACKGROUND_IMAGE,
                    Property.BACKGROUND_SIZE,
                    Property.BACKGROUND_POSITION,
                    Property.BACKGROUND_REPEAT);

    private static final Many NOTHING = new Many(List.of(Keyword.NONE));

    private Backdrop() {}

    static Map<Element, Style> spread(Element root, Map<Element, Style> styles) {
        Style whole = styles.get(root);
        for (Element body : root.elements()) {
            Style style = styles.get(body);
            if (body.tag().equals("body")
                    && whole != null
                    && style != null
                    && bare(whole)
                    && !bare(style)) {
                return moved(root, body, styles);
            }
        }
        return styles;
    }

    private static boolean bare(Style style) {
        return style.colour(Property.BACKGROUND_COLOR).invisible()
                && style.value(Property.BACKGROUND_IMAGE).equals(NOTHING);
    }

    private static Map<Element, Style> moved(
            Element root, Element body, Map<Element, Style> styles) {
        Map<Property, Value> kept = new EnumMap<>(Property.class);
        Map<Element, Style> spread = new HashMap<>(styles);
        spread.computeIfPresent(
                body,
                (one, style) -> {
                    PARTS.forEach(part -> kept.put(part, style.value(part)));
                    return style.with(
                            Map.of(
                                    Property.BACKGROUND_COLOR,
                                    Colour.CLEAR,
                                    Property.BACKGROUND_IMAGE,
                                    NOTHING));
                });
        spread.computeIfPresent(root, (one, style) -> style.with(kept));
        return spread;
    }
}
