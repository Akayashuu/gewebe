package io.github.akayashuu.gewebe.view;

import io.github.akayashuu.gewebe.dom.Control;
import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.dom.Role;
import io.github.akayashuu.gewebe.dom.State;
import io.github.akayashuu.gewebe.geometry.Point;
import java.util.List;
import java.util.Optional;

final class Keyboard {
    private final Scene scene;
    private final Focus focus;
    private final Actions actions;
    private final Editor editor;
    private final Grip grip;
    private boolean muted;

    Keyboard(Scene scene, Hands hands) {
        this.scene = scene;
        this.focus = hands.focus();
        this.actions = hands.actions();
        this.editor = hands.editor();
        this.grip = hands.grip();
    }

    boolean type(String typed) {
        if (muted) {
            muted = false;
            return true;
        }
        Optional<Element> field = focus.element().filter(one -> new Control(one).editable());
        field.filter(one -> editor.write(one, typed)).ifPresent(this::input);
        return field.isPresent();
    }

    boolean press(Press press) {
        Element target = target();
        Event.Tool tool = new Event.Tool(Button.MAIN, press, Point.ZERO);
        muted = scene.tell(Signal.KEY_DOWN, target, tool).refused();
        if (muted) {
            return true;
        }
        if (press.key() == Key.TAB) {
            focus.turn(press.holds(Modifier.SHIFT) ? Focus.Turn.PREVIOUS : Focus.Turn.NEXT);
            return true;
        }
        Optional<Element> focused = focus.element();
        boolean writes = focused.filter(one -> one.role().typed()).isPresent();
        if (!writes && press.holds(Modifier.CONTROL) && press.key() == Key.OTHER) {
            return grip.shortcut(press.word());
        }
        return focused.isPresent() && press(focused.orElseThrow(), press);
    }

    void release(Press press) {
        muted = false;
        Event.Tool tool = new Event.Tool(Button.MAIN, press, Point.ZERO);
        scene.tell(Signal.KEY_UP, target(), tool);
    }

    private Element target() {
        return focus.element()
                .orElseGet(() ->
                        scene.root().elements().stream()
                                .filter(one -> one.tag().equals("body"))
                                .findFirst()
                                .orElse(scene.root()));
    }

    private void input(Element element) {
        scene.tell(Signal.INPUT, element, Event.Tool.NONE);
    }

    private boolean press(Element element, Press press) {
        if (element.role().typed()) {
            return typed(element, press);
        }
        boolean activates = press.key() == Key.ENTER || press.word().equals(" ");
        if (element.role() == Role.SELECT) {
            return select(element, press, activates);
        }
        if (activates) {
            muted = press.key() != Key.ENTER;
            actions.click(element, Event.Tool.NONE);
            return true;
        }
        int step = step(press.key());
        if (step != 0 && element.role() == Role.RANGE) {
            new Control(element).step(upward(press.key()) ? 1 : -1);
            actions.changed(element);
            return true;
        }
        return step != 0 && element.role() == Role.RADIO && neighbour(element, step);
    }

    private boolean typed(Element element, Press press) {
        if (press.key() == Key.ESCAPE) {
            return false;
        }
        if (editor.press(element, press)) {
            input(element);
        } else if (press.key() == Key.ENTER && element.role() != Role.AREA) {
            focus.confirm(element);
            actions.submit(element);
        }
        return true;
    }

    private static boolean upward(Key key) {
        return key == Key.UP || key == Key.RIGHT;
    }

    private static int step(Key key) {
        return switch (key) {
            case DOWN, RIGHT -> 1;
            case UP, LEFT -> -1;
            case BACKSPACE, DELETE, HOME, END, PAGE_UP, PAGE_DOWN -> 0;
            case ENTER, TAB, ESCAPE, OTHER -> 0;
        };
    }

    private boolean select(Element element, Press press, boolean activates) {
        if (press.key() == Key.ESCAPE && element.is(State.OPEN)) {
            element.leave(State.OPEN);
            return true;
        }
        if (activates) {
            muted = press.key() != Key.ENTER;
            actions.click(element, Event.Tool.NONE);
            return true;
        }
        int step = step(press.key());
        if (step == 0) {
            return false;
        }
        boolean open = element.is(State.OPEN);
        Control control = new Control(element);
        List<Element> options = control.options();
        int at = control.chosen().map(options::indexOf).orElse(0) + step;
        if (at >= 0 && at < options.size()) {
            actions.choose(element, options.get(at));
        }
        if (open) {
            element.enter(State.OPEN);
        }
        return true;
    }

    private boolean neighbour(Element radio, int step) {
        List<Element> group =
                scene.root().descendants().stream()
                        .filter(one -> one.role() == Role.RADIO)
                        .filter(one -> one.attribute("name").equals(radio.attribute("name")))
                        .filter(one -> !new Control(one).disabled())
                        .toList();
        Element next = group.get(Math.floorMod(group.indexOf(radio) + step, group.size()));
        focus.go(next, Focus.Way.KEYBOARD);
        return actions.click(next, Event.Tool.NONE);
    }
}
