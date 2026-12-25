package io.github.akayashuu.marquetry.layout;

import io.github.akayashuu.marquetry.dom.Element;
import io.github.akayashuu.marquetry.geometry.Box;
import io.github.akayashuu.marquetry.style.Keyword;
import io.github.akayashuu.marquetry.style.Property;
import io.github.akayashuu.marquetry.style.Style;
import java.util.ArrayList;
import java.util.List;

final class Line {
    record Span(Element owner, Style style, double from, double to) {}

    private final List<Placed> items = new ArrayList<>();
    private final List<Span> spans = new ArrayList<>();

    List<Placed> items() {
        return items;
    }

    void add(Span span) {
        spans.add(span);
    }

    double right() {
        double words = items.isEmpty() ? 0 : items.getLast().x() + items.getLast().width();
        return Math.max(words, spans.stream().mapToDouble(Span::to).max().orElse(0));
    }

    double put(Content content, double shift, double down, double empty) {
        double ascent = 0;
        double descent = 0;
        double tall = items.isEmpty() ? empty : 0;
        for (Placed item : items) {
            tall = Math.max(tall, item.height());
            if (!pinned(item)) {
                ascent = Math.max(ascent, item.ascent());
                descent = Math.max(descent, item.height() - item.ascent());
            }
        }
        double height = Math.max(tall, ascent + descent);
        for (Span span : spans) {
            content.add(strip(span, shift, down + ascent));
        }
        for (Placed item : items) {
            double top = top(item, height, ascent);
            put(content, item, shift, down + top);
        }
        return height;
    }

    private static double top(Placed item, double height, double ascent) {
        if (item.alignment() == Keyword.TOP) {
            return 0;
        }
        return item.alignment() == Keyword.BOTTOM ? height - item.height() : ascent - item.ascent();
    }

    private static boolean pinned(Placed item) {
        return item.alignment() == Keyword.TOP || item.alignment() == Keyword.BOTTOM;
    }

    private static Strip strip(Span span, double shift, double baseline) {
        double letters = span.style.length(Property.FONT_SIZE).within(0);
        var inset = span.style.inset(0);
        double top = baseline - letters * Lines.ASCENT - inset.top();
        Box box = new Box(shift + span.from, top, span.to - span.from, letters + inset.vertical());
        return new Strip(span.owner, span.style, box);
    }

    private static void put(Content content, Placed placed, double shift, double top) {
        double x = shift + placed.x();
        switch (placed) {
            case Placed.Words words -> {
                double letters = words.letters();
                double y = top + (words.height() - letters) / 2;
                Box box = new Box(x, y, words.width(), letters);
                content.add(new Piece(words.owner(), words.style(), words.run(), box));
            }
            case Placed.Atom atom ->
                    content.add(
                            atom.fragment()
                                    .shifted(x + atom.margin().left(), top + atom.margin().top()));
        }
    }
}
