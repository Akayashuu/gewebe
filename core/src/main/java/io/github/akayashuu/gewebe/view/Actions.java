package io.github.akayashuu.gewebe.view;

import io.github.akayashuu.gewebe.dom.Control;
import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.dom.Role;
import io.github.akayashuu.gewebe.dom.State;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

final class Actions {
    private static final String OPEN = "open";

    private final Scene scene;
    private final Focus focus;

    Actions(Scene scene, Focus focus) {
        this.scene = scene;
        this.focus = focus;
    }

    boolean click(Element target, Event.Tool tool) {
        List<Element> chain = new ArrayList<>(List.of(target));
        chain.addAll(target.ancestors());
        Optional<Element> actor = chain.stream().filter(Actions::acts).findFirst();
        if (actor.filter(one -> new Control(one).disabled()).isPresent()) {
            return false;
        }
        boolean ticks = actor.filter(one -> one.role().ticked()).isPresent();
        boolean before = ticks && new Control(actor.orElseThrow()).checked();
        if (ticks) {
            tick(actor.orElseThrow(), before);
        }
        Event event = scene.tell(Signal.CLICK, target, tool);
        if (event.refused()) {
            actor.filter(one -> ticks)
                    .ifPresent(one ->
                            new Control(one).check(before ? Control.Tick.ON : Control.Tick.OFF));
            return false;
        }
        actor.ifPresent(one -> follow(one, before));
        return true;
    }

    void choose(Element select, Element option) {
        select.leave(State.OPEN);
        Control control = new Control(select);
        if (control.chosen().filter(option::equals).isEmpty()) {
            control.choose(option);
            changed(select);
        }
    }

    void changed(Element element) {
        scene.tell(Signal.INPUT, element, Event.Tool.NONE);
        scene.tell(Signal.CHANGE, element, Event.Tool.NONE);
    }

    void submit(Element inside) {
        inside.ancestors().stream()
                .filter(one -> one.role() == Role.FORM)
                .findFirst()
                .ifPresent(form -> scene.tell(Signal.SUBMIT, form, Event.Tool.NONE));
    }

    private static boolean acts(Element element) {
        return switch (element.role()) {
            case CHECK, RADIO, BUTTON, SELECT, OPTION, LABEL, LINK, SUMMARY -> true;
            case ENTRY, SECRET, NUMBER, AREA, RANGE -> true;
            case PLAIN, IMAGE, DRAWING, SHAPE, CANVAS, BREAK, HIDDEN, FORM, DETAILS, PROGRESS ->
                    false;
        };
    }

    private static void tick(Element element, boolean before) {
        boolean on = element.role() == Role.RADIO || !before;
        new Control(element).check(on ? Control.Tick.ON : Control.Tick.OFF);
    }

    private void follow(Element actor, boolean before) {
        switch (actor.role()) {
            case CHECK, RADIO -> {
                if (new Control(actor).checked() != before) {
                    changed(actor);
                }
            }
            case BUTTON -> {
                String usual = actor.tag().equals("button") ? "submit" : "button";
                if (actor.attribute("type").orElse(usual).equals("submit")) {
                    submit(actor);
                }
            }
            case SELECT -> open(actor);
            case OPTION -> select(actor).ifPresent(select -> choose(select, actor));
            case LABEL -> labelled(actor).ifPresent(this::name);
            case LINK -> lead(actor);
            case SUMMARY -> unfold(actor);
            case ENTRY, SECRET, NUMBER, AREA, RANGE -> {}
            case PLAIN, IMAGE, BREAK, DRAWING, SHAPE, CANVAS, HIDDEN, FORM, DETAILS, PROGRESS -> {}
        }
    }

    private static Optional<Element> select(Element option) {
        return option.ancestors().stream().filter(one -> one.role() == Role.SELECT).findFirst();
    }

    private static void open(Element select) {
        if (select.is(State.OPEN)) {
            select.leave(State.OPEN);
        } else {
            select.enter(State.OPEN);
        }
    }

    private Optional<Element> labelled(Element label) {
        List<Element> among = label.has("for") ? scene.root().descendants() : label.descendants();
        Optional<String> wanted = label.attribute("for");
        return among.stream()
                .filter(one -> wanted.isEmpty() || one.attribute("id").equals(wanted))
                .filter(one -> one.role().interactive())
                .findFirst();
    }

    private void name(Element field) {
        focus.go(field, Focus.Way.POINTER);
        if (field.role().ticked() || field.role() == Role.BUTTON) {
            click(field, Event.Tool.NONE);
        }
    }

    private void lead(Element link) {
        link.attribute("href")
                .filter(place -> place.startsWith("#") && place.length() > 1)
                .map(place -> place.substring(1))
                .flatMap(id ->
                        scene.root().descendants().stream()
                                .filter(one -> one.attribute("id").filter(id::equals).isPresent())
                                .findFirst())
                .ifPresent(scene::reveal);
    }

    private void unfold(Element summary) {
        summary.parent()
                .filter(one -> one.role() == Role.DETAILS)
                .ifPresent(details -> {
                    if (details.has(OPEN)) {
                        details.unset(OPEN);
                    } else {
                        details.set(OPEN, "");
                    }
                    scene.tell(Signal.TOGGLE, details, Event.Tool.NONE);
                });
    }
}
