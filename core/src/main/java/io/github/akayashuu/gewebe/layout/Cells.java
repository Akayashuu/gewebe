package io.github.akayashuu.gewebe.layout;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.style.Keyword;
import io.github.akayashuu.gewebe.style.Track;
import java.util.Collections;
import java.util.List;
import java.util.function.ToDoubleFunction;

final class Cells {
    record Span(int start, int count) {
        int end() {
            return start + count;
        }
    }

    record Cell(Element element, Span across, Span down) {
        Span along(Axis axis) {
            return axis == Axis.ACROSS ? across : down;
        }
    }

    record Needs(ToDoubleFunction<Cell> least, ToDoubleFunction<Cell> natural) {
        static Needs same(ToDoubleFunction<Cell> both) {
            return new Needs(both, both);
        }
    }

    enum Rest {
        STRETCH,
        LEAVE;

        static Rest of(Keyword wanted) {
            return wanted == Keyword.NORMAL ? STRETCH : LEAVE;
        }
    }

    static final class Sizes {
        private final double[] each;
        private final double[] starts;
        private final double gap;

        private Sizes(double[] each, double gap) {
            this.each = each;
            this.gap = gap;
            this.starts = new double[each.length + 1];
            for (int at = 0; at < each.length; at++) {
                starts[at + 1] = starts[at] + each[at] + gap;
            }
        }

        int count() {
            return each.length;
        }

        double of(Span span) {
            return covered(each, span, gap);
        }

        double before(int track) {
            return starts[track];
        }

        Sizes shared(double space, boolean[] firm) {
            double left = space - total();
            if (Double.isNaN(space) || left <= 0 || each.length == 0) {
                return this;
            }
            int loose = 0;
            double sum = 0;
            for (int at = 0; at < each.length; at++) {
                loose += firm[at] ? 0 : 1;
                sum += firm[at] ? 0 : each[at];
            }
            if (loose == 0) {
                return shared(space, new boolean[each.length]);
            }
            return grown(left, firm, new Share(loose, sum));
        }

        private record Share(int loose, double sum) {}

        private Sizes grown(double left, boolean[] firm, Share share) {
            int loose = share.loose;
            double sum = share.sum;
            double[] shared = each.clone();
            for (int at = 0; at < each.length; at++) {
                double part = sum <= 0 ? 1.0 / loose : each[at] / sum;
                shared[at] += firm[at] ? 0 : left * part;
            }
            return new Sizes(shared, gap);
        }

        double total() {
            return of(new Span(0, each.length));
        }
    }

    private final List<Track> tracks;
    private final List<Cell> cells;
    private final Axis axis;
    private final double gap;

    Cells(List<Track> tracks, List<Cell> cells, Axis axis, double gap) {
        this.tracks = tracks;
        this.cells = cells;
        this.axis = axis;
        this.gap = gap;
    }

    static List<Track> automatic(int count) {
        return Collections.nCopies(count, Track.Sized.AUTO);
    }

    static int reach(List<Cell> cells, Axis axis) {
        int reach = 0;
        for (Cell cell : cells) {
            reach = Math.max(reach, cell.along(axis).end());
        }
        return reach;
    }

    Sizes sizes(double space, Needs needs, Rest rest) {
        double[] natural = filled(space, needs.natural);
        double left = space - gap * Math.max(0, tracks.size() - 1);
        if (Double.isNaN(space)) {
            return new Sizes(natural, gap);
        }
        double[] sizes = natural.clone();
        double weights = 0;
        for (int at = 0; at < sizes.length; at++) {
            weights += weight(at);
            sizes[at] = weight(at) > 0 ? 0 : sizes[at];
            left -= sizes[at];
        }
        if (weights > 0) {
            share(sizes, least(space, needs, natural), left);
        } else if (left < 0) {
            shrink(sizes, least(space, needs, natural), -left);
        } else if (rest == Rest.STRETCH) {
            stretch(sizes, left);
        }
        return new Sizes(sizes, gap);
    }

    private double[] least(double space, Needs needs, double[] natural) {
        return needs.least.equals(needs.natural) ? natural : filled(space, needs.least);
    }

    private double[] filled(double space, ToDoubleFunction<Cell> need) {
        double[] sizes = new double[tracks.size()];
        for (int at = 0; at < sizes.length; at++) {
            sizes[at] = tracks.get(at).known(space);
        }
        for (Cell cell : cells) {
            Span span = cell.along(axis);
            if (span.count == 1 && open(span.start)) {
                sizes[span.start] = Math.max(sizes[span.start], need.applyAsDouble(cell));
            }
        }
        for (Cell cell : cells) {
            Span span = cell.along(axis);
            if (span.count > 1) {
                widen(sizes, span, need.applyAsDouble(cell) - covered(sizes, span, gap));
            }
        }
        return sizes;
    }

    private static double covered(double[] sizes, Span span, double gap) {
        double sum = gap * Math.max(0, span.count - 1);
        for (int at = span.start; at < span.end(); at++) {
            sum += sizes[at];
        }
        return sum;
    }

    private void widen(double[] sizes, Span span, double missing) {
        long open = countOpen(span);
        for (int at = span.start; at < span.end() && missing > 0; at++) {
            sizes[at] += open(at) ? missing / open : 0;
        }
    }

    private long countOpen(Span span) {
        long open = 0;
        for (int at = span.start; at < span.end(); at++) {
            open += open(at) ? 1 : 0;
        }
        return open;
    }

    private boolean open(int track) {
        return tracks.get(track).open();
    }

    private double weight(int track) {
        return tracks.get(track).weight();
    }

    private void share(double[] sizes, double[] least, double left) {
        boolean[] settled = new boolean[sizes.length];
        double room = left;
        int tight = 0;
        while (tight >= 0) {
            divide(sizes, settled, room);
            tight = tight(sizes, settled, least);
            if (tight >= 0) {
                sizes[tight] = least[tight];
                settled[tight] = true;
                room -= least[tight];
            }
        }
    }

    private void divide(double[] sizes, boolean[] settled, double room) {
        double weights = 0;
        for (int at = 0; at < sizes.length; at++) {
            weights += settled[at] ? 0 : weight(at);
        }
        double unit = Math.max(0, room) / Math.max(1, weights);
        for (int at = 0; at < sizes.length; at++) {
            if (weight(at) > 0 && !settled[at]) {
                sizes[at] = unit * weight(at);
            }
        }
    }

    private int tight(double[] sizes, boolean[] settled, double[] least) {
        for (int at = 0; at < sizes.length; at++) {
            if (weight(at) > 0 && !settled[at] && sizes[at] < least[at]) {
                return at;
            }
        }
        return -1;
    }

    private void shrink(double[] sizes, double[] least, double missing) {
        double give = 0;
        for (int at = 0; at < sizes.length; at++) {
            give += open(at) ? Math.max(0, sizes[at] - least[at]) : 0;
        }
        double share = give <= 0 ? 0 : Math.min(1, missing / give);
        for (int at = 0; at < sizes.length; at++) {
            sizes[at] -= open(at) ? Math.max(0, sizes[at] - least[at]) * share : 0;
        }
    }

    private void stretch(double[] sizes, double left) {
        long open = countOpen(new Span(0, sizes.length));
        for (int at = 0; at < sizes.length; at++) {
            sizes[at] += open(at) ? left / open : 0;
        }
    }
}
