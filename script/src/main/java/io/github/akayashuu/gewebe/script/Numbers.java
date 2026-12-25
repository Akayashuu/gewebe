package io.github.akayashuu.gewebe.script;

import io.github.akayashuu.gewebe.geometry.Point;
import java.util.List;
import java.util.Locale;

final class Numbers {
    private final List<Json> all;
    private int at;

    Numbers(List<Json> all) {
        this.all = all;
    }

    boolean more() {
        return at < all.size();
    }

    double next() {
        return json().number();
    }

    String word() {
        return json().text().toUpperCase(Locale.ROOT);
    }

    List<Double> all() {
        return json().list().stream().map(Json::number).toList();
    }

    Point point() {
        double x = next();
        return new Point(x, next());
    }

    private Json json() {
        if (!more()) {
            return Json.Literal.NOTHING;
        }
        at++;
        return all.get(at - 1);
    }
}
