package io.github.akayashuu.gewebe.view;

import io.github.akayashuu.gewebe.dom.Control;
import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.dom.Role;
import io.github.akayashuu.gewebe.dom.Selection;
import io.github.akayashuu.gewebe.dom.State;
import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Point;
import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.layout.Fragment;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

final class Pointer {
    private static final double TWICE = 400;

    private final Scene scene;
    private final Focus focus;
    private final Actions actions;
    private final Editor editor;
    private final Grip grip;
    private List<Element> hovered = List.of();
    private List<Element> pressed = List.of();
    private Optional<Element> clicked = Optional.empty();
    private double since;

    Pointer(Scene scene, Hands hands) {
        this.scene = scene;
        this.focus = hands.focus();
        this.actions = hands.actions();
        this.editor = hands.editor();
        this.grip = hands.grip();
    }

    void wait(double milliseconds) {
        since += milliseconds;
    }

    void follow() {
        List<Element> under = chain();
        for (Element element : hovered) {
            if (!under.contains(element)) {
                element.leave(State.HOVER);
                scene.tell(Signal.LEAVE, element, Event.Tool.NONE);
            }
        }
        for (Element element : under) {
            if (!hovered.contains(element)) {
                element.enter(State.HOVER);
                scene.tell(Signal.ENTER, element, Event.Tool.NONE);
            }
        }
        hovered = under;
    }

    void move(Point at) {
        scene.point(at);
        follow();
        if (!hovered.isEmpty()) {
            scene.tell(Signal.MOVE, hovered.getFirst(), Event.Tool.NONE);
        }
        if (!pressed.isEmpty()) {
            Element held = pressed.getFirst();
            scene.tell(Signal.DRAG, held, Event.Tool.NONE);
            drag(held, Selection.Hold.KEEP);
            grip.drag();
        }
    }

    void press(Event.Tool tool) {
        follow();
        List<Element> under = hovered;
        if (under.isEmpty()) {
            return;
        }
        Element target = under.getFirst();
        close(under);
        boolean refused = scene.tell(Signal.PRESS, target, tool).refused();
        if (tool.button() == Button.SECOND) {
            scene.tell(Signal.CONTEXT, target, tool);
            return;
        }
        if (under.stream().anyMatch(one -> new Control(one).disabled())) {
            return;
        }
        pressed = under;
        pressed.forEach(element -> element.enter(State.ACTIVE));
        if (!refused) {
            Optional<Element> field =
                    under.stream().filter(one -> new Control(one).focusable()).findFirst();
            field.ifPresentOrElse(one -> focus.go(one, Focus.Way.POINTER), focus::leave);
            boolean keeps = tool.press().holds(Modifier.SHIFT);
            Selection.Hold hold = keeps ? Selection.Hold.KEEP : Selection.Hold.DROP;
            drag(target, hold);
            grip.press(target, hold);
        }
        scene.tell(Signal.DRAG, target, tool);
    }

    void release(Event.Tool tool) {
        List<Element> under = chain();
        if (!under.isEmpty()) {
            scene.tell(Signal.RELEASE, under.getFirst(), tool);
        }
        if (tool.button() == Button.SECOND) {
            return;
        }
        List<Element> held = pressed;
        pressed = List.of();
        grip.release();
        held.forEach(element -> element.leave(State.ACTIVE));
        held.stream().filter(under::contains).findFirst().ifPresent(one -> click(one, tool));
        held.stream()
                .findFirst()
                .filter(one -> one.role() == Role.RANGE)
                .ifPresent(one -> scene.tell(Signal.CHANGE, one, Event.Tool.NONE));
        follow();
    }

    boolean wheel(Event.Tool tool) {
        List<Element> under = chain();
        if (under.isEmpty() || scene.tell(Signal.WHEEL, under.getFirst(), tool).refused()) {
            return !under.isEmpty();
        }
        for (Element element : under) {
            Optional<Fragment> fragment = scene.places().fragment(element);
            Size room = fragment.map(Fragment::scrollable).orElse(new Size(0, 0));
            Point before = fragment.map(Fragment::scrolled).orElse(Point.ZERO);
            boolean sideways = room.height() <= 0;
            double turned = tool.turned().y();
            Point after =
                    new Point(
                            Math.clamp(
                                    before.x() + tool.turned().x() + (sideways ? turned : 0),
                                    0,
                                    room.width()),
                            Math.clamp(before.y() + turned, 0, room.height()));
            if (!after.equals(before) && room.width() + room.height() > 0) {
                scene.scroll(element, after);
                follow();
                return true;
            }
        }
        return false;
    }

    private void click(Element target, Event.Tool tool) {
        boolean again = clicked.filter(target::equals).isPresent() && since < TWICE;
        actions.click(target, tool);
        if (again) {
            scene.tell(Signal.DOUBLE_CLICK, target, tool);
            word(target);
        }
        clicked = again ? Optional.empty() : Optional.of(target);
        since = 0;
    }

    private void word(Element target) {
        if (target.role().typed()) {
            String value = new Control(target).value();
            int from = target.selection().within(value.length()).caret();
            int to = from;
            while (from > 0 && Character.isLetterOrDigit(value.charAt(from - 1))) {
                from--;
            }
            while (to < value.length() && Character.isLetterOrDigit(value.charAt(to))) {
                to++;
            }
            editor.select(target, new Selection(from, to));
        } else if (!target.role().interactive()) {
            grip.word();
        }
    }

    private void drag(Element held, Selection.Hold hold) {
        if (held.role().typed()) {
            editor.point(held, scene.pointer(), hold);
        }
        if (held.role() == Role.RANGE) {
            String before = new Control(held).value();
            Box box = scene.places().box(held).orElse(new Box(0, 0, 1, 1));
            double knob = box.height();
            double along = scene.pointer().x() - box.x() - knob / 2;
            new Control(held).slide(along / Math.max(1, box.width() - knob));
            if (!before.equals(new Control(held).value())) {
                scene.tell(Signal.INPUT, held, Event.Tool.NONE);
            }
        }
    }

    private void close(List<Element> kept) {
        focus.element()
                .filter(one -> one.is(State.OPEN) && !kept.contains(one))
                .ifPresent(one -> one.leave(State.OPEN));
    }

    private List<Element> chain() {
        List<Element> chain = new ArrayList<>();
        scene.under()
                .ifPresent(deepest -> {
                    chain.add(deepest);
                    chain.addAll(deepest.ancestors());
                });
        return chain;
    }
}
