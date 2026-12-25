package io.github.akayashuu.gewebe.vector;

import io.github.akayashuu.gewebe.geometry.Point;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

final class Scan {
    private static final int THIN = 8;

    interface Row {
        void read(int y, float[] cover, int from, int to);
    }

    private record Edge(double top, double bottom, double x, double lean, int way) {}

    private final int width;
    private final int height;
    private final Rule rule;
    private final List<Edge> edges = new ArrayList<>();
    private final float[] cover;
    private final float[] change;
    private double[] places = new double[THIN];
    private int[] ways = new int[THIN];
    private int least;
    private int most;

    Scan(int width, int height, Rule rule) {
        this.width = width;
        this.height = height;
        this.rule = rule;
        this.cover = new float[width + 1];
        this.change = new float[width + 2];
    }

    void read(List<Track> tracks, Row row) {
        for (Track track : tracks) {
            List<Point> points = track.points();
            for (int at = 0; at < points.size(); at++) {
                edge(points.get(at), points.get((at + 1) % points.size()));
            }
        }
        edges.sort(Comparator.comparingDouble(Edge::top));
        if (edges.isEmpty()) {
            return;
        }
        double deepest = edges.stream().mapToDouble(Edge::bottom).max().orElse(0);
        int first = Math.max(0, (int) Math.floor(edges.getFirst().top));
        int last = Math.min(height, (int) Math.ceil(deepest));
        List<Edge> active = new ArrayList<>();
        int next = 0;
        for (int y = first; y < last; y++) {
            while (next < edges.size() && edges.get(next).top < y + 1) {
                active.add(edges.get(next));
                next++;
            }
            int now = y;
            active.removeIf(edge -> edge.bottom <= now);
            least = width;
            most = 0;
            for (int part = 0; part < THIN; part++) {
                slice(active, y + (part + 1.0 / 2) / THIN);
            }
            finish(y, row);
        }
    }

    private void edge(Point from, Point to) {
        if (from.y() == to.y() || !Double.isFinite(from.x() + from.y() + to.x() + to.y())) {
            return;
        }
        boolean down = from.y() < to.y();
        Point top = down ? from : to;
        Point bottom = down ? to : from;
        if (bottom.y() <= 0 || top.y() >= height) {
            return;
        }
        double lean = (bottom.x() - top.x()) / (bottom.y() - top.y());
        edges.add(new Edge(top.y(), bottom.y(), top.x(), lean, down ? 1 : -1));
    }

    private void slice(List<Edge> active, double y) {
        int count = 0;
        if (places.length < active.size()) {
            places = new double[active.size() * 2];
            ways = new int[active.size() * 2];
        }
        for (Edge edge : active) {
            if (edge.top <= y && edge.bottom > y) {
                double x = edge.x + (y - edge.top) * edge.lean;
                int at = count++;
                while (at > 0 && places[at - 1] > x) {
                    places[at] = places[at - 1];
                    ways[at] = ways[at - 1];
                    at--;
                }
                places[at] = x;
                ways[at] = edge.way;
            }
        }
        int around = 0;
        for (int at = 0; at + 1 < count; at++) {
            around += ways[at];
            boolean filled = rule == Rule.ALL ? around != 0 : around % 2 != 0;
            if (filled) {
                span(places[at], places[at + 1]);
            }
        }
    }

    private void span(double from, double to) {
        double left = Math.clamp(from, 0, width);
        double right = Math.clamp(to, 0, width);
        if (right <= left) {
            return;
        }
        int first = (int) left;
        int last = (int) right;
        float part = 1f / THIN;
        least = Math.min(least, first);
        most = Math.max(most, Math.min(width, last + 1));
        if (first == last) {
            cover[first] += (float) (right - left) * part;
            return;
        }
        cover[first] += (float) (first + 1 - left) * part;
        cover[last] += (float) (right - last) * part;
        change[first + 1] += part;
        change[last] -= part;
    }

    private void finish(int y, Row row) {
        if (most <= least) {
            return;
        }
        float whole = 0;
        for (int x = least; x < most; x++) {
            whole += change[x];
            cover[x] = Math.min(1, cover[x] + whole);
        }
        row.read(y, cover, least, most);
        Arrays.fill(cover, least, Math.min(cover.length, most + 1), 0);
        Arrays.fill(change, least, Math.min(change.length, most + 2), 0);
    }
}
