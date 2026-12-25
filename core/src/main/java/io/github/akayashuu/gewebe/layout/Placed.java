package io.github.akayashuu.gewebe.layout;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.geometry.Edges;
import io.github.akayashuu.gewebe.style.Keyword;
import io.github.akayashuu.gewebe.style.Property;
import io.github.akayashuu.gewebe.style.Style;

sealed interface Placed {
    double x();

    double width();

    double height();

    double ascent();

    Keyword alignment();

    record Words(Element owner, Style style, Piece.Run run, double x, double width)
            implements Placed {
        @Override
        public double height() {
            return style.lineHeight();
        }

        @Override
        public double ascent() {
            double letters = letters();
            return (height() - letters) / 2 + letters * Lines.ASCENT;
        }

        @Override
        public Keyword alignment() {
            return Keyword.BASELINE;
        }

        boolean meets(Words next, double gap) {
            return owner == next.owner && Math.abs(x + width + gap - next.x) < 1;
        }

        Words until(double end) {
            return new Words(owner, style, run, x, end - x);
        }

        Words saying(String words) {
            return new Words(owner, style, new Piece.Run(words, run.start()), x, width);
        }

        double letters() {
            return style.length(Property.FONT_SIZE).within(0);
        }
    }

    record Atom(Fragment fragment, Edges margin, double x) implements Placed {
        private static final double MIDDLE = 0.3;

        @Override
        public double width() {
            return fragment.box().width() + margin.horizontal();
        }

        @Override
        public double height() {
            return fragment.box().height() + margin.vertical();
        }

        @Override
        public double ascent() {
            double letters = fragment.style().length(Property.FONT_SIZE).within(0);
            return alignment() == Keyword.MIDDLE
                    ? height() / 2 + letters * MIDDLE
                    : fragment.baseline() + margin.top();
        }

        @Override
        public Keyword alignment() {
            return fragment.style().keyword(Property.VERTICAL_ALIGN);
        }
    }
}
