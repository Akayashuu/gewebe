package io.github.akayashuu.marquetry.script;

import io.github.akayashuu.marquetry.dom.Element;
import io.github.akayashuu.marquetry.dom.Node;
import io.github.akayashuu.marquetry.geometry.Point;
import io.github.akayashuu.marquetry.view.Button;
import io.github.akayashuu.marquetry.view.Event;
import io.github.akayashuu.marquetry.view.Modifier;
import io.github.akayashuu.marquetry.view.Press;
import io.github.akayashuu.marquetry.view.Signal;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.Nullable;

final class DomEvents {
    private static final String MOUSE = "mouse";
    private static final String POINTER = "pointer";
    private static final String FOCUS = "focus";
    private static final int RIGHT = 2;

    private record Name(String word, String shape, Reach reach) {}

    private enum Reach {
        CLIMBS,
        STAYS
    }

    @FunctionalInterface
    interface Teller {
        boolean refused(List<Json> message);
    }

    private final Nodes nodes;
    private final Teller teller;
    private final Set<String> wanted = new HashSet<>();
    private @Nullable Element over;

    DomEvents(Nodes nodes, Teller teller) {
        this.nodes = nodes;
        this.teller = teller;
    }

    void want(String type) {
        wanted.add(type);
    }

    void hear(Event event) {
        if (event.signal() == Signal.MOVE) {
            follow(event);
        }
        for (Name name : names(event.signal())) {
            if (tell(event.element(), name, event) && event.signal() != Signal.MOVE) {
                event.refuse();
            }
        }
    }

    private void follow(Event event) {
        Element before = over;
        Element now = event.element();
        if (before == now) {
            return;
        }
        over = now;
        if (before != null) {
            tell(before, new Name("mouseout", MOUSE, Reach.CLIMBS), event);
            tell(before, new Name("pointerout", POINTER, Reach.CLIMBS), event);
        }
        tell(now, new Name("mouseover", MOUSE, Reach.CLIMBS), event);
        tell(now, new Name("pointerover", POINTER, Reach.CLIMBS), event);
    }

    private boolean tell(Element target, Name name, Event event) {
        boolean global = event.signal() == Signal.RESIZE;
        List<Node> path = global ? List.of() : Nodes.path(target);
        if (!global && !wanted.contains(name.word) && !inline(path, "on" + name.word)) {
            return false;
        }
        return teller.refused(
                List.of(
                        Json.of(name.word),
                        Json.of(name.shape),
                        nodes.pairs(path),
                        Json.of(detail(name, event))));
    }

    private static boolean inline(List<Node> path, String attribute) {
        return path.stream()
                .anyMatch(node -> node instanceof Element element && element.has(attribute));
    }

    private static Map<String, Json> detail(Name name, Event event) {
        Event.Cause cause = event.cause();
        Press press = cause.tool().press();
        Point turned = cause.tool().turned();
        Map<String, Json> detail = new HashMap<>();
        detail.put("climbs", Json.of(name.reach == Reach.CLIMBS));
        detail.put("clientX", Json.of(cause.at().x()));
        detail.put("clientY", Json.of(cause.at().y()));
        detail.put("button", Json.of(cause.tool().button() == Button.SECOND ? RIGHT : 0));
        detail.put("ctrlKey", Json.of(press.holds(Modifier.CONTROL)));
        detail.put("shiftKey", Json.of(press.holds(Modifier.SHIFT)));
        detail.put("altKey", Json.of(press.holds(Modifier.ALT)));
        detail.put("key", Json.of(press.word()));
        detail.put("propertyName", Json.of(press.word()));
        detail.put("animationName", Json.of(press.word()));
        detail.put("deltaX", Json.of(turned.x()));
        detail.put("deltaY", Json.of(turned.y()));
        return detail;
    }

    private static List<Name> names(Signal signal) {
        return switch (signal) {
            case CLICK -> List.of(climbing("click", MOUSE));
            case DOUBLE_CLICK -> List.of(climbing("dblclick", MOUSE));
            case CONTEXT -> List.of(climbing("contextmenu", MOUSE));
            case PRESS -> List.of(climbing("pointerdown", POINTER), climbing("mousedown", MOUSE));
            case RELEASE -> List.of(climbing("pointerup", POINTER), climbing("mouseup", MOUSE));
            case MOVE -> List.of(climbing("pointermove", POINTER), climbing("mousemove", MOUSE));
            case DRAG -> List.of();
            case ENTER -> List.of(staying("pointerenter", POINTER), staying("mouseenter", MOUSE));
            case LEAVE -> List.of(staying("pointerleave", POINTER), staying("mouseleave", MOUSE));
            case WHEEL -> List.of(climbing("wheel", "wheel"));
            case SCROLL -> List.of(staying("scroll", "plain"));
            case KEY_DOWN -> List.of(climbing("keydown", "key"));
            case KEY_UP -> List.of(climbing("keyup", "key"));
            case FOCUS -> List.of(staying("focus", FOCUS), climbing("focusin", FOCUS));
            case BLUR -> List.of(staying("blur", FOCUS), climbing("focusout", FOCUS));
            case INPUT -> List.of(climbing("input", "input"));
            case CHANGE -> List.of(climbing("change", "plain"));
            case SUBMIT -> List.of(climbing("submit", "submit"));
            case TOGGLE -> List.of(staying("toggle", "plain"));
            case TRANSITION_END -> List.of(climbing("transitionend", "transition"));
            case ANIMATION_END -> List.of(climbing("animationend", "animation"));
            case RESIZE -> List.of(staying("resize", "plain"));
        };
    }

    private static Name climbing(String word, String shape) {
        return new Name(word, shape, Reach.CLIMBS);
    }

    private static Name staying(String word, String shape) {
        return new Name(word, shape, Reach.STAYS);
    }
}
