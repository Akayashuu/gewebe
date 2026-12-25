package io.github.akayashuu.gewebe.layout;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.style.Keyword;
import io.github.akayashuu.gewebe.style.Property;
import io.github.akayashuu.gewebe.style.Style;
import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;

final class Line {
    record Span(Element owner, Style style, double from, double to) {}

    private final List<Placed> items = new ArrayList<>(1);
    private final List<Span> spans = new ArrayList<>(0);
    private Placed.@Nullable Words last;
    private @Nullable StringBuilder joined;

    List<Placed> items() {
        Placed.Words words = last;
        if (words != null) {
            items.add(joined == null ? words : words.saying(joined.toString()));
            last = null;
            joined = null;
        }
        return items;
    }

    void join(Placed.Words added, double gap) {
        if (last == null && !items.isEmpty() && items.getLast() instanceof Placed.Words words) {
            items.removeLast();
            last = words;
        }
        Placed.Words before = last;
        if (before == null || !before.meets(added, gap)) {
            items();
            last = added;
            return;
        }
        StringBuilder text = joined;
        if (text == null) {
            text = new StringBuilder(before.run().words());
            joined = text;
        }
        text.append(gap > 0 ? " " : "").append(added.run().words());
        last = before.until(added.x() + added.width());
    }

    boolean empty() {
        return items().isEmpty() && spans.isEmpty();
    }

    void add(Span span) {
        spans.add(span);
    }

    double right() {
        List<Placed> all = items();
        double words = all.isEmpty() ? 0 : all.getLast().x() + all.getLast().width();
        double right = words;
        for (Span span : spans) {
            right = Math.max(right, span.to);
        }
        return right;
    }

    double put(Content content, double shift, double down, double empty) {
        double ascent = 0;
        double descent = 0;
        List<Placed> all = items();
        double tall = all.isEmpty() ? empty : 0;
        for (Placed item : all) {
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
        for (Placed item : all) {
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
        double tall = letters * Lines.TALL;
        var inset = span.style.inset(0);
        double above = letters * Lines.ASCENT + (tall - letters) / 2 + inset.top();
        double top = baseline - above;
        Box box = new Box(shift + span.from, top, span.to - span.from, tall + inset.vertical());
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
