package io.github.akayashuu.gewebe.script;

import io.github.akayashuu.gewebe.dom.Control;
import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.dom.Selection;
import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Edges;
import io.github.akayashuu.gewebe.geometry.Point;
import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.layout.Fragment;
import io.github.akayashuu.gewebe.sheet.Media;
import io.github.akayashuu.gewebe.style.Style;
import io.github.akayashuu.gewebe.view.View;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.DoubleStream;

final class LookCalls {
    private static final Json DONE = Json.Literal.NOTHING;

    private final View view;
    private final Nodes nodes;

    LookCalls(View view, Nodes nodes) {
        this.view = view;
        this.nodes = nodes;
    }

    Map<String, Call> all() {
        Map<String, Call> all = new HashMap<>();
        places(all);
        focus(all);
        controls(all);
        selections(all);
        return all;
    }

    private void places(Map<String, Call> all) {
        all.put("size", given -> numbers(view.size().width(), view.size().height()));
        all.put("box", given -> box(given.element(0)));
        all.put("measure", given -> measure(given.element(0)));
        all.put("style", given -> Json.of(style(given.element(0), given.text(1))));
        all.put("media", given -> Json.of(Media.parse(given.text(0)).test(view.size())));
        all.put(
                "at",
                given ->
                        nodes.first(view.at(new Point(given.number(0), given.number(1))).stream()));
        all.put(
                "scroll",
                given -> {
                    Point wanted = new Point(given.number(1), given.number(2));
                    view.scroll(given.element(0), wanted);
                    return DONE;
                });
        all.put(
                "reveal",
                given -> {
                    view.reveal(given.element(0));
                    return DONE;
                });
    }

    private void focus(Map<String, Call> all) {
        all.put("focused", given -> nodes.first(view.focused().stream()));
        all.put(
                "focus",
                given -> {
                    view.focus(given.element(0));
                    return DONE;
                });
        all.put(
                "blur",
                given -> {
                    view.blur();
                    return DONE;
                });
        all.put(
                "click",
                given -> {
                    view.click(given.element(0));
                    return DONE;
                });
    }

    private void controls(Map<String, Call> all) {
        all.put("value", given -> Json.of(given.control().value()));
        all.put("checked", given -> Json.of(given.control().checked()));
        all.put("chosen", given -> nodes.first(given.control().chosen().stream()));
        all.put(
                "setValue",
                given -> {
                    given.control().write(given.text(1));
                    return DONE;
                });
        all.put(
                "check",
                given -> {
                    given.control().check(given.at(1).yes() ? Control.Tick.ON : Control.Tick.OFF);
                    return DONE;
                });
        all.put(
                "choose",
                given -> {
                    given.control().choose(given.element(1));
                    return DONE;
                });
        all.put(
                "step",
                given -> {
                    given.control().step((int) given.number(1));
                    return DONE;
                });
    }

    private void selections(Map<String, Call> all) {
        all.put("held", given -> Json.of(view.selected()));
        all.put(
                "hold",
                given -> {
                    view.select(given.element(0));
                    return DONE;
                });
        all.put(
                "drop",
                given -> {
                    view.unselect();
                    return DONE;
                });
        all.put(
                "selected",
                given -> {
                    Selection held = given.element(0).selection();
                    return numbers(held.first(), held.last());
                });
        all.put(
                "select",
                given -> {
                    Selection wanted = new Selection((int) given.number(1), (int) given.number(2));
                    given.element(0).select(wanted.within(given.control().value().length()));
                    return DONE;
                });
    }

    private Json box(Element element) {
        Box box = view.place(element).orElse(new Box(0, 0, 0, 0));
        return numbers(box.x(), box.y(), box.width(), box.height());
    }

    private Json measure(Element element) {
        Optional<Fragment> found = view.fragment(element);
        if (found.isEmpty()) {
            return Json.of(Map.of());
        }
        Fragment fragment = found.orElseThrow();
        Edges border = fragment.style().border();
        double width = fragment.box().width() - border.horizontal();
        double height = fragment.box().height() - border.vertical();
        Size hidden = fragment.scrollable();
        Point scrolled = fragment.scrolled();
        return Json.of(
                Map.of(
                        "width", Json.of(Math.rint(width)),
                        "height", Json.of(Math.rint(height)),
                        "wide", Json.of(Math.rint(width + hidden.width())),
                        "tall", Json.of(Math.rint(height + hidden.height())),
                        "left", Json.of(scrolled.x()),
                        "top", Json.of(scrolled.y())));
    }

    private String style(Element element, String name) {
        Optional<Box> box = view.place(element);
        Optional<Style> style = view.style(element);
        return switch (name) {
            case "width" -> box.map(one -> Written.pixels(one.width())).orElse("auto");
            case "height" -> box.map(one -> Written.pixels(one.height())).orElse("auto");
            default -> style.map(one -> Written.property(one, name)).orElse("");
        };
    }

    private static Json numbers(double... numbers) {
        return Json.of(DoubleStream.of(numbers).mapToObj(Json::of).toList());
    }
}
