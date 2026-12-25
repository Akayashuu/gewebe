package io.github.akayashuu.marquetry.layout;

import io.github.akayashuu.marquetry.dom.Element;
import io.github.akayashuu.marquetry.geometry.Edges;
import io.github.akayashuu.marquetry.style.Keyword;
import io.github.akayashuu.marquetry.style.Property;
import io.github.akayashuu.marquetry.style.Style;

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
