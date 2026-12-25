package io.github.akayashuu.gewebe.script;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.dom.Node;
import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Edges;
import io.github.akayashuu.gewebe.style.Style;
import io.github.akayashuu.gewebe.view.View;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.DoubleStream;

final class Watch {
    private static final List<Double> NEW = List.of();

    private final View view;
    private final Nodes nodes;
    private final Map<Element, List<Double>> known = new HashMap<>();

    Watch(View view, Nodes nodes) {
        this.view = view;
        this.nodes = nodes;
    }

    Map<String, Call> all() {
        return Map.of(
                "watch",
                given -> {
                    known.put(given.element(0), NEW);
                    return Json.Literal.NOTHING;
                },
                "unwatch",
                given -> {
                    known.remove(given.element(0));
                    return Json.Literal.NOTHING;
                });
    }

    List<Json> changes() {
        List<Json> changes = new ArrayList<>();
        known.replaceAll((element, before) -> {
            List<Double> now = sizes(element);
            if (!now.equals(before)) {
                List<Json> change = new ArrayList<>();
                change.add(nodes.pair((Node) element));
                now.forEach(number -> change.add(Json.of(number)));
                changes.add(Json.of(change));
            }
            return now;
        });
        return List.copyOf(changes);
    }

    private List<Double> sizes(Element element) {
        Box box = view.place(element).orElse(new Box(0, 0, 0, 0));
        Style style = view.style(element).orElse(null);
        if (style == null) {
            return DoubleStream.of(0, 0, 0, 0, 0, 0).boxed().toList();
        }
        Edges padding = style.padding(box.width());
        Edges border = style.border();
        double width = box.width() - border.horizontal() - padding.horizontal();
        double height = box.height() - border.vertical() - padding.vertical();
        return DoubleStream.of(
                        Math.max(0, width),
                        Math.max(0, height),
                        padding.left(),
                        padding.top(),
                        box.width(),
                        box.height())
                .boxed()
                .toList();
    }
}
