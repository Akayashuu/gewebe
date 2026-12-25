package io.github.akayashuu.marquetry.layout;

import io.github.akayashuu.marquetry.dom.Element;
import io.github.akayashuu.marquetry.geometry.Box;
import io.github.akayashuu.marquetry.geometry.Edges;
import io.github.akayashuu.marquetry.style.Keyword;
import io.github.akayashuu.marquetry.style.Property;
import io.github.akayashuu.marquetry.style.Style;
import java.util.List;

final class Marks {
    private static final String DOT = "\u2022";

    private Marks() {}

    static void put(Layout layout, Element element, Style style, Content content) {
        Keyword type = style.keyword(Property.LIST_STYLE_TYPE);
        if (type == Keyword.NONE) {
            return;
        }
        String mark = type == Keyword.DECIMAL ? rank(element) + "." : DOT;
        double letters = style.length(Property.FONT_SIZE).within(0);
        double wide = layout.wide(mark, style);
        Edges inset = style.inset(0);
        double top = inset.top() + (style.lineHeight() - letters) / 2;
        Box box = new Box(-wide - letters / 2, top, wide, letters);
        content.add(new Piece(element, style, new Piece.Run(mark, 0), box));
        content.grow(inset.vertical() + style.lineHeight());
    }

    private static int rank(Element element) {
        List<Element> items =
                element.parent().map(Element::elements).orElse(List.of(element)).stream()
                        .filter(one -> one.tag().equals(element.tag()))
                        .toList();
        return items.indexOf(element) + 1;
    }
}
