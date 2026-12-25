package io.github.akayashuu.gewebe.view;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.sheet.Film;
import io.github.akayashuu.gewebe.sheet.Styled;
import io.github.akayashuu.gewebe.style.Property;
import io.github.akayashuu.gewebe.style.Style;
import io.github.akayashuu.gewebe.style.Transitions;
import io.github.akayashuu.gewebe.style.Value;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class Motions {
    private static final Set<Property> STILL =
            EnumSet.of(
                    Property.OPACITY,
                    Property.TRANSFORM,
                    Property.TRANSFORM_ORIGIN,
                    Property.TRANSFORM_ORIGIN_Y,
                    Property.COLOR,
                    Property.BACKGROUND_COLOR,
                    Property.BACKGROUND_IMAGE,
                    Property.BACKGROUND_SIZE,
                    Property.BACKGROUND_POSITION,
                    Property.BORDER_TOP_COLOR,
                    Property.BORDER_RIGHT_COLOR,
                    Property.BORDER_BOTTOM_COLOR,
                    Property.BORDER_LEFT_COLOR,
                    Property.OUTLINE_COLOR,
                    Property.BOX_SHADOW,
                    Property.TEXT_SHADOW);

    static {
        STILL.addAll(EnumSet.range(Property.FILL, Property.CLIP_PATH));
    }

    enum Change {
        NOTHING,
        LOOKS,
        PLACES
    }

    record Ended(Element element, Signal signal, String name) {}

    private record Move(Value from, Value to, Transitions.Pace pace, double elapsed) {
        Value now() {
            return pace.over(elapsed) ? to : from.toward(to, pace.progress(elapsed));
        }

        Move later(double milliseconds) {
            return new Move(from, to, pace, elapsed + milliseconds);
        }
    }

    private final Map<Element, Map<Property, Move>> moves = new HashMap<>();
    private final Map<Element, List<Play>> plays = new HashMap<>();
    private final List<Ended> ended = new ArrayList<>();
    private Map<Element, Style> goals = Map.of();
    private Map<Element, Style> shown = Map.of();

    Map<Element, Style> shown() {
        return shown;
    }

    List<Ended> ended() {
        List<Ended> all = List.copyOf(ended);
        ended.clear();
        return all;
    }

    void aim(Styled styled) {
        moves.keySet().retainAll(styled.styles().keySet());
        plays.keySet().retainAll(styled.films().keySet());
        styled.styles().forEach(this::aim);
        styled.films().forEach(this::play);
        goals = styled.styles();
        refresh();
    }

    Change advance(double milliseconds) {
        Change change = Change.NOTHING;
        for (Map.Entry<Element, Map<Property, Move>> one : moves.entrySet()) {
            for (Property property : one.getValue().keySet()) {
                change = larger(change, change(property));
            }
            one.getValue().replaceAll((property, move) -> move.later(milliseconds));
        }
        for (List<Play> playing : plays.values()) {
            for (Play play : playing) {
                if (play.runs()) {
                    for (Property property : play.properties()) {
                        change = larger(change, change(property));
                    }
                }
            }
        }
        plays.forEach(
                (element, playing) -> playing.forEach(play -> later(element, play, milliseconds)));
        if (change != Change.NOTHING) {
            refresh();
        }
        moves.forEach(this::finish);
        moves.values().removeIf(Map::isEmpty);
        return change;
    }

    private void later(Element element, Play play, double milliseconds) {
        if (play.later(milliseconds)) {
            ended.add(new Ended(element, Signal.ANIMATION_END, play.name()));
        }
    }

    private void finish(Element element, Map<Property, Move> running) {
        for (Map.Entry<Property, Move> one : Map.copyOf(running).entrySet()) {
            if (one.getValue().pace.over(one.getValue().elapsed)) {
                running.remove(one.getKey());
                ended.add(new Ended(element, Signal.TRANSITION_END, one.getKey().word()));
            }
        }
    }

    private static Change larger(Change one, Change two) {
        return one.compareTo(two) >= 0 ? one : two;
    }

    private static Change change(Property property) {
        return STILL.contains(property) ? Change.LOOKS : Change.PLACES;
    }

    private void aim(Element element, Style goal) {
        Style before = goals.get(element);
        Transitions transitions = goal.as(Transitions.class, Property.TRANSITION);
        if (before == null
                || before == goal
                || (transitions.all().isEmpty() && !moves.containsKey(element))) {
            return;
        }
        Style visible = shown.getOrDefault(element, before);
        Map<Property, Move> running =
                moves.computeIfAbsent(element, one -> new EnumMap<>(Property.class));
        for (Property property : Property.values()) {
            Value wanted = goal.value(property);
            if (!wanted.equals(before.value(property))) {
                Transitions.Pace pace = transitions.of(property);
                running.remove(property);
                if (pace.duration() + pace.delay() > 0) {
                    running.put(property, new Move(visible.value(property), wanted, pace, 0));
                }
            }
        }
        if (running.isEmpty()) {
            moves.remove(element);
        }
    }

    private void play(Element element, List<Film> films) {
        List<Play> before = plays.getOrDefault(element, List.of());
        List<Play> now = new ArrayList<>();
        for (Film film : films) {
            Play known =
                    before.stream()
                            .filter(play -> play.name().equals(film.animation().name()))
                            .findFirst()
                            .orElseGet(Play::new);
            known.show(film);
            now.add(known);
        }
        plays.put(element, now);
    }

    private void refresh() {
        if (moves.isEmpty() && plays.isEmpty()) {
            shown = goals;
            return;
        }
        Map<Element, Style> next = new HashMap<>(goals);
        moves.forEach((element, running) -> {
            Map<Property, Value> values = new EnumMap<>(Property.class);
            running.forEach((property, move) -> values.put(property, move.now()));
            next.computeIfPresent(element, (one, style) -> style.with(values));
        });
        plays.forEach((element, playing) -> {
            for (Play play : playing) {
                next.computeIfPresent(element, (one, style) -> style.with(play.values(style)));
            }
        });
        shown = next;
    }
}
