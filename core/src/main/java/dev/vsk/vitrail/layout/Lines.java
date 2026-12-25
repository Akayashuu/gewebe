package dev.vsk.vitrail.layout;

import dev.vsk.vitrail.dom.Element;
import dev.vsk.vitrail.dom.Node;
import dev.vsk.vitrail.dom.Text;
import dev.vsk.vitrail.geometry.Box;
import dev.vsk.vitrail.geometry.Edges;
import dev.vsk.vitrail.geometry.Size;
import dev.vsk.vitrail.style.Keyword;
import dev.vsk.vitrail.style.Property;
import dev.vsk.vitrail.style.Style;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

final class Lines {
    private static final Pattern BLANKS = Pattern.compile("[ \\t\\n\\r]+");
    private static final String DOTS = "\u2026";

    private final Layout layout;
    private final Style style;
    private final double width;
    private final List<List<Placed>> lines = new ArrayList<>();
    private double cursor;
    private double pending;

    private sealed interface Placed {
        double x();

        double width();

        double height();
    }

    private record Words(Element owner, Style style, String text, double x, double width)
            implements Placed {
        @Override
        public double height() {
            return style.font().size() * style.amount(Property.LINE_HEIGHT);
        }
    }

    private record Atom(Fragment fragment, Edges margin, double x) implements Placed {
        @Override
        public double width() {
            return fragment.box().width() + margin.horizontal();
        }

        @Override
        public double height() {
            return fragment.box().height() + margin.vertical();
        }
    }

    Lines(Layout layout, Style style, double width) {
        this.layout = layout;
        this.style = style;
        this.width = width;
        lines.add(new ArrayList<>());
    }

    void add(Node node, Element owner, Style own) {
        switch (node) {
            case Text text -> words(text.words(), owner, own);
            case Element child when !layout.shown(child) -> {}
            case Element child when child.tag().equals("br") -> next();
            case Element child when inline(child) -> {
                for (Node inner : child.children()) {
                    add(inner, child, layout.style(child));
                }
            }
            case Element child -> atom(child);
        }
    }

    double finish(Content content, double down) {
        double y = 0;
        for (List<Placed> line : lines) {
            double tall = line.stream().mapToDouble(Placed::height).max().orElse(emptyHeight());
            double right = line.isEmpty() ? 0 : line.getLast().x() + line.getLast().width();
            double shift = aligned(width - right);
            for (Placed placed : line) {
                put(placed, content, new Box(shift, down + y, 0, tall));
            }
            y += tall;
        }
        return y;
    }

    private double emptyHeight() {
        return lines.size() > 1 ? style.font().size() * style.amount(Property.LINE_HEIGHT) : 0;
    }

    private double aligned(double free) {
        return switch (style.keyword(Property.TEXT_ALIGN)) {
            case CENTER -> Math.max(0, free / 2);
            case RIGHT -> Math.max(0, free);
            default -> 0;
        };
    }

    private static void put(Placed placed, Content content, Box line) {
        double x = line.x() + placed.x();
        double y = line.y() + (line.height() - placed.height()) / 2;
        switch (placed) {
            case Words words -> {
                double size = words.style.font().size();
                double top = y + (words.height() - size) / 2;
                Box box = new Box(x, top, words.width, size);
                content.pieces().add(new Piece(words.owner, words.style, words.text, box));
            }
            case Atom atom -> {
                Fragment moved =
                        atom.fragment.shifted(x + atom.margin.left(), y + atom.margin.top());
                content.children().add(moved);
            }
        }
    }

    private boolean inline(Element child) {
        return layout.style(child).keyword(Property.DISPLAY) == Keyword.INLINE;
    }

    private void next() {
        lines.add(new ArrayList<>());
        cursor = 0;
        pending = 0;
    }

    private void atom(Element child) {
        Size space = new Size(width, Double.NaN);
        double fitted = layout.widths().fit(child, width);
        double wanted = layout.style(child).length(Property.WIDTH).within(width, fitted);
        Fragment laid = layout.lay(new Layout.Request(child, space, new Size(wanted, Double.NaN)));
        Atom atom = new Atom(laid, layout.style(child).margin(width), 0);
        double gap = cursor > 0 ? pending : 0;
        if (cursor > 0 && cursor + gap + atom.width() > width && Flow.breaks(style)) {
            next();
            gap = 0;
        }
        lines.getLast().add(new Atom(atom.fragment, atom.margin, cursor + gap));
        cursor += gap + atom.width();
        pending = 0;
    }

    private void words(String text, Element owner, Style own) {
        if (text.isEmpty()) {
            return;
        }
        double blank = layout.typeface().width(" ", own.font());
        if (Character.isWhitespace(text.charAt(0))) {
            pending = blank;
        }
        for (String word : BLANKS.split(text.strip(), -1)) {
            if (!word.isEmpty()) {
                word(word, owner, own);
                pending = blank;
            }
        }
        pending = Character.isWhitespace(text.charAt(text.length() - 1)) ? blank : 0;
    }

    private void word(String word, Element owner, Style own) {
        double wide = layout.typeface().width(word, own.font());
        double gap = cursor > 0 ? pending : 0;
        boolean over = cursor + gap + wide > width;
        if (over && cursor > 0 && Flow.breaks(own)) {
            next();
            gap = 0;
        }
        if (over && dotted(own)) {
            shorten(gap > 0 ? " " + word : word, owner, own);
            return;
        }
        join(new Words(owner, own, word, cursor + gap, wide), gap);
        cursor += gap + wide;
    }

    private static boolean dotted(Style own) {
        return !Flow.breaks(own) && own.keyword(Property.TEXT_OVERFLOW) == Keyword.ELLIPSIS;
    }

    private void join(Words added, double gap) {
        List<Placed> line = lines.getLast();
        if (!line.isEmpty()
                && line.getLast() instanceof Words last
                && last.owner == added.owner
                && Math.abs(last.x + last.width + gap - added.x) < 1) {
            String text = last.text + (gap > 0 ? " " : "") + added.text;
            double wide = added.x + added.width - last.x;
            line.set(line.size() - 1, new Words(last.owner, last.style, text, last.x, wide));
        } else {
            line.add(added);
        }
    }

    private void shorten(String word, Element owner, Style own) {
        List<Placed> line = lines.getLast();
        if (!line.isEmpty() && line.getLast() instanceof Words last && last.text.endsWith(DOTS)) {
            return;
        }
        String kept = word;
        double wide = layout.typeface().width(kept + DOTS, own.font());
        while (!kept.isEmpty() && cursor + wide > width) {
            kept = kept.substring(0, kept.length() - 1);
            wide = layout.typeface().width(kept + DOTS, own.font());
        }
        join(new Words(owner, own, kept + DOTS, cursor, wide), 0);
        cursor += wide;
    }
}
