package io.github.akayashuu.gewebe.layout;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.dom.Node;
import io.github.akayashuu.gewebe.dom.Role;
import io.github.akayashuu.gewebe.dom.Text;
import io.github.akayashuu.gewebe.geometry.Edges;
import io.github.akayashuu.gewebe.geometry.Point;
import io.github.akayashuu.gewebe.style.Keyword;
import io.github.akayashuu.gewebe.style.Property;
import io.github.akayashuu.gewebe.style.Style;
import java.util.ArrayList;
import java.util.List;

final class Lines {
    static final double ASCENT = 0.8;
    static final double TALL = 1.25;

    private static final double SLACK = 0.001;
    private static final String DOTS = "\u2026";

    private static final class Open {
        private final Element element;
        private final Style style;
        private double from;

        Open(Element element, Style style, double from) {
            this.element = element;
            this.style = style;
            this.from = from;
        }
    }

    interface Atoms {
        Fragment lay(Element element, double width);
    }

    private final Layout layout;
    private final Style style;
    private final double width;
    private final Atoms atoms;
    private final List<Line> lines = new ArrayList<>();
    private final List<Open> open = new ArrayList<>(0);
    private double cursor;
    private double pending;
    private boolean portable = true;

    Lines(Layout layout, Style style, double width, Atoms atoms) {
        this.layout = layout;
        this.style = style;
        this.width = width;
        this.atoms = atoms;
        lines.add(new Line());
    }

    void add(Node node, Element owner, Style own) {
        switch (node) {
            case Text text -> words(text.words(), owner, own);
            case Element child when !layout.shown(child) || layout.style(child).leaves() -> {}
            case Element child when child.role() == Role.BREAK -> next();
            case Element child when inline(child) -> enclose(child);
            case Element child -> atom(child);
        }
    }

    enum Turn {
        SAME,
        NEXT
    }

    Point end(Turn turn) {
        double tall = style.lineHeight();
        int before = lines.size() - 1;
        boolean next = turn == Turn.NEXT && !lines.getLast().empty();
        return new Point(turn == Turn.NEXT ? 0 : cursor, tall * (next ? before + 1 : before));
    }

    boolean empty() {
        return lines.size() == 1 && lines.getFirst().empty();
    }

    boolean fits(double space) {
        return portable && longest() <= space + SLACK;
    }

    double finish(Content content, double space, double down) {
        double y = 0;
        double empty = lines.size() > 1 ? style.lineHeight() : 0;
        for (Line line : lines) {
            y += line.put(content, aligned(space - line.right()), down + y, empty);
        }
        return y;
    }

    double longest() {
        double longest = 0;
        for (Line line : lines) {
            longest = Math.max(longest, line.right());
        }
        return longest;
    }

    private double aligned(double free) {
        Keyword wanted = style.keyword(Property.TEXT_ALIGN);
        return Math.max(0, Spread.shift(wanted, free));
    }

    private boolean inline(Element child) {
        return layout.style(child).keyword(Property.DISPLAY) == Keyword.INLINE
                && !child.role().valued()
                && !child.role().replaced();
    }

    private void enclose(Element child) {
        Style own = layout.style(child);
        Edges margin = own.margin(width);
        Edges inset = own.inset(width);
        portable &= !own.stretchy();
        settle();
        cursor += margin.left();
        open.add(new Open(child, own, cursor));
        cursor += inset.left();
        for (Node inner : layout.nodes(child)) {
            add(inner, child, own);
        }
        if (inset.right() > 0) {
            settle();
        }
        cursor += inset.right();
        Open closed = open.removeLast();
        lines.getLast().add(new Line.Span(child, own, closed.from, cursor));
        cursor += margin.right();
    }

    private void settle() {
        if (cursor > 0) {
            cursor += pending;
            pending = 0;
        }
    }

    private void next() {
        for (Open one : open) {
            lines.getLast().add(new Line.Span(one.element, one.style, one.from, cursor));
            one.from = 0;
        }
        lines.add(new Line());
        cursor = 0;
        pending = 0;
    }

    private void atom(Element child) {
        portable = false;
        Fragment laid = atoms.lay(child, width);
        Edges margin = layout.style(child).margin(width);
        double wide = laid.box().width() + margin.horizontal();
        double gap = cursor > 0 ? pending : 0;
        if (cursor > 0 && cursor + gap + wide > width + SLACK && Runs.wraps(style)) {
            next();
            gap = 0;
        }
        lines.getLast().items().add(new Placed.Atom(laid, margin, cursor + gap));
        cursor += gap + wide;
        pending = 0;
    }

    private void words(String text, Element owner, Style own) {
        boolean kept = Runs.keepsBlanks(own);
        List<Runs.Run> runs = Runs.split(text, own);
        for (Runs.Run run : runs) {
            switch (run.kind()) {
                case END -> end(run.start(), owner, own);
                case BLANK -> {
                    if (kept) {
                        place(
                                new Piece.Run(run.text().replace('\t', ' '), run.start()),
                                owner,
                                own);
                    } else {
                        pending = layout.wide(" ", own);
                    }
                }
                case WORD -> word(new Piece.Run(run.text(), run.start()), owner, own);
            }
        }
        if (!runs.isEmpty() && runs.getLast().kind() == Runs.Kind.END) {
            place(new Piece.Run("", text.length()), owner, own);
        }
    }

    private void end(int start, Element owner, Style own) {
        if (lines.getLast().items().isEmpty()) {
            place(new Piece.Run("", start), owner, own);
        }
        next();
    }

    private void word(Piece.Run run, Element owner, Style own) {
        double wide = layout.wide(run.words(), own);
        double gap = cursor > 0 ? pending : 0;
        if (cursor + gap + wide <= width + SLACK) {
            place(new Placed.Words(owner, own, run, cursor + gap, wide), gap);
        } else {
            squeeze(run, owner, own);
        }
    }

    private void squeeze(Piece.Run run, Element owner, Style own) {
        double wide = layout.wide(run.words(), own);
        Keyword cutting = own.keyword(Property.OVERFLOW_WRAP);
        boolean everywhere = cutting == Keyword.BREAK_ALL;
        if (!everywhere && cursor > 0 && Runs.wraps(own)) {
            next();
        }
        boolean endless = cutting == Keyword.BREAK_WORD && wide > width && width > 0;
        if (everywhere || endless) {
            cut(run, owner, own);
        } else if (dotted(own)) {
            shorten(run, owner, own);
        } else {
            place(run, owner, own);
        }
    }

    private void place(Piece.Run run, Element owner, Style own) {
        double gap = cursor > 0 ? pending : 0;
        double wide = layout.wide(run.words(), own);
        place(new Placed.Words(owner, own, run, cursor + gap, wide), gap);
    }

    private void place(Placed.Words words, double gap) {
        lines.getLast().join(words, gap);
        cursor += gap + words.width();
        pending = 0;
    }

    private void cut(Piece.Run run, Element owner, Style own) {
        int from = 0;
        while (from < run.words().length()) {
            int to = from + 1;
            double gap = cursor > 0 ? pending : 0;
            while (to < run.words().length()
                    && cursor + gap + layout.wide(run.words().substring(from, to + 1), own)
                            <= width) {
                to++;
            }
            boolean fits =
                    cursor + gap + layout.wide(run.words().substring(from, to), own) <= width;
            if (cursor > 0 && !fits) {
                next();
            } else {
                String part = run.words().substring(from, to);
                place(new Piece.Run(part, run.start() + from), owner, own);
                from = to;
            }
        }
    }

    private static boolean dotted(Style own) {
        return !Runs.wraps(own) && own.keyword(Property.TEXT_OVERFLOW) == Keyword.ELLIPSIS;
    }

    private void shorten(Piece.Run run, Element owner, Style own) {
        List<Placed> line = lines.getLast().items();
        if (!line.isEmpty()
                && line.getLast() instanceof Placed.Words last
                && last.run().words().endsWith(DOTS)) {
            return;
        }
        String kept = run.words();
        double gap = cursor > 0 ? pending : 0;
        while (!kept.isEmpty() && cursor + gap + layout.wide(kept + DOTS, own) > width) {
            kept = kept.substring(0, kept.length() - 1);
        }
        place(new Piece.Run(kept + DOTS, run.start()), owner, own);
    }
}
