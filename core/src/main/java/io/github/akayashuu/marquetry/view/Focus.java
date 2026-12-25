package io.github.akayashuu.marquetry.view;

import io.github.akayashuu.marquetry.dom.Control;
import io.github.akayashuu.marquetry.dom.Element;
import io.github.akayashuu.marquetry.dom.Selection;
import io.github.akayashuu.marquetry.dom.State;
import io.github.akayashuu.marquetry.layout.Fragment;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

final class Focus {
    enum Way {
        POINTER,
        KEYBOARD
    }

    enum Turn {
        NEXT,
        PREVIOUS
    }

    private final Scene scene;
    private @Nullable Element focused;
    private String before = "";

    Focus(Scene scene) {
        this.scene = scene;
    }

    Optional<Element> element() {
        return Optional.ofNullable(focused);
    }

    void go(Element element, Way way) {
        if (focused == element || !new Control(element).focusable()) {
            return;
        }
        leave();
        focused = element;
        element.enter(State.FOCUS);
        if (way == Way.KEYBOARD || element.role().typed()) {
            element.enter(State.FOCUS_VISIBLE);
        }
        before = new Control(element).value();
        element.select(Selection.at(before.length()));
        scene.tell(Signal.FOCUS, element, Event.Tool.NONE);
    }

    void leave() {
        Element element = focused;
        if (element == null) {
            return;
        }
        focused = null;
        element.leave(State.FOCUS);
        element.leave(State.FOCUS_VISIBLE);
        element.leave(State.OPEN);
        confirm(element);
        scene.tell(Signal.BLUR, element, Event.Tool.NONE);
    }

    void confirm(Element element) {
        String now = new Control(element).value();
        if (element.role().typed() && !now.equals(before)) {
            before = now;
            scene.tell(Signal.CHANGE, element, Event.Tool.NONE);
        }
    }

    void turn(Turn turn) {
        List<Element> all = new ArrayList<>();
        gather(scene.current(), all);
        List<Element> ordered =
                new ArrayList<>(scene.root().descendants().stream().filter(all::contains).toList());
        if (turn == Turn.PREVIOUS) {
            Collections.reverse(ordered);
        }
        if (!ordered.isEmpty()) {
            int at = element().map(ordered::indexOf).orElse(-1);
            Element next = ordered.get((at + 1) % ordered.size());
            go(next, Way.KEYBOARD);
            scene.reveal(next);
        }
    }

    private static void gather(Fragment fragment, List<Element> all) {
        Element element = fragment.element();
        boolean reachable =
                element.attribute("tabindex").filter(rank -> rank.startsWith("-")).isEmpty();
        if (reachable && new Control(element).focusable()) {
            all.add(element);
        }
        fragment.inside().strips().stream()
                .map(strip -> strip.owner())
                .filter(one -> new Control(one).focusable())
                .forEach(all::add);
        fragment.inside().children().forEach(child -> gather(child, all));
    }
}
