package io.github.akayashuu.gewebe.view;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.dom.Role;
import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.layout.Layout;
import io.github.akayashuu.gewebe.layout.Measures;
import io.github.akayashuu.gewebe.paint.Drawings;
import io.github.akayashuu.gewebe.sheet.Cascade;
import io.github.akayashuu.gewebe.style.Keyword;
import io.github.akayashuu.gewebe.style.Property;
import io.github.akayashuu.gewebe.style.Style;
import io.github.akayashuu.gewebe.style.Value;
import io.github.akayashuu.gewebe.svg.Drawing;
import io.github.akayashuu.gewebe.vector.Easel;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;

final class Gallery implements Drawings {
    static final Style HIDDEN = hidden();

    private record Asked(long revision, Size size, double density) {}

    private record Kept(Asked asked, List<Style> styles, Drawn drawn) {
        boolean serves(Asked wanted, List<Style> now) {
            if (!asked.equals(wanted) || styles.size() != now.size()) {
                return false;
            }
            for (int at = 0; at < now.size(); at++) {
                if (styles.get(at) != now.get(at)) {
                    return false;
                }
            }
            return true;
        }
    }

    private final Map<Element, Kept> kept = new WeakHashMap<>();
    private final Map<Element, Easel> easels = new WeakHashMap<>();
    private final Measures measures;
    private final Function<Element, Style> styles;

    Gallery(Measures measures, Function<Element, Style> styles) {
        this.measures = measures;
        this.styles = styles;
    }

    private static Style hidden() {
        Map<Property, Value> values = new EnumMap<>(Property.class);
        for (Property property : Property.values()) {
            values.put(property, Cascade.usual(property));
        }
        values.put(Property.DISPLAY, Keyword.NONE);
        return Style.of(values);
    }

    Easel easel(Element canvas) {
        Size size = Layout.canvas(canvas);
        Easel easel = easels.computeIfAbsent(canvas, one -> new Easel(size));
        if (!easel.size().equals(size)) {
            easel.size(size);
        }
        return easel;
    }

    @Override
    public Drawn drawn(Element element, Size size, double density) {
        if (element.role() == Role.CANVAS) {
            Easel easel = easel(element);
            return new Drawn(easel.size(), easel.layers(density));
        }
        List<Style> now = new ArrayList<>();
        for (Element inside : element.descendants()) {
            now.add(styles.apply(inside));
        }
        Asked asked = new Asked(element.revision(), size, density);
        Kept known = kept.get(element);
        if (known == null || !known.serves(asked, now)) {
            Drawing drawing =
                    new Drawing(styles, measures::width, new Drawing.Screen(size, density));
            known = new Kept(asked, now, new Drawn(size, drawing.draw(element)));
            kept.put(element, known);
        }
        return known.drawn;
    }
}
