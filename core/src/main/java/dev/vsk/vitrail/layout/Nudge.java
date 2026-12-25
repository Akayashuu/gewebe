package dev.vsk.vitrail.layout;

import dev.vsk.vitrail.geometry.Size;
import dev.vsk.vitrail.style.Keyword;
import dev.vsk.vitrail.style.Property;
import dev.vsk.vitrail.style.Style;

final class Nudge {
    private Nudge() {}

    static Fragment applied(Fragment fragment, Size space) {
        Style style = fragment.style();
        if (style.keyword(Property.POSITION) != Keyword.RELATIVE) {
            return fragment;
        }
        double left = style.length(Property.LEFT).within(space.width(), 0);
        double right = style.length(Property.RIGHT).within(space.width(), 0);
        double top = style.length(Property.TOP).within(space.height(), 0);
        double bottom = style.length(Property.BOTTOM).within(space.height(), 0);
        return fragment.shifted(left == 0 ? -right : left, top == 0 ? -bottom : top);
    }
}
