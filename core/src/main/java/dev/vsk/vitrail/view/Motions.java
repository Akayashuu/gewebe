package dev.vsk.vitrail.view;

import dev.vsk.vitrail.dom.Element;
import dev.vsk.vitrail.style.Property;
import dev.vsk.vitrail.style.Style;
import java.util.HashMap;
import java.util.Map;

final class Motions {
    private record Motion(Style from, Style to, double elapsed) {
        double duration() {
            return to.amount(Property.TRANSITION);
        }

        boolean over() {
            return elapsed >= duration();
        }

        Style now() {
            double left = 1 - elapsed / duration();
            return over() ? to : from.toward(to, 1 - left * left * left);
        }
    }

    private final Map<Element, Motion> running = new HashMap<>();
    private Map<Element, Style> shown = Map.of();

    Map<Element, Style> shown() {
        return shown;
    }

    void aim(Map<Element, Style> goals) {
        Map<Element, Style> next = new HashMap<>(goals);
        running.keySet().retainAll(goals.keySet());
        for (Map.Entry<Element, Style> goal : goals.entrySet()) {
            Element element = goal.getKey();
            Style before = shown.get(element);
            if (before != null && goal.getValue().amount(Property.TRANSITION) > 0) {
                next.put(element, start(element, before, goal.getValue()));
            } else {
                running.remove(element);
            }
        }
        shown = next;
    }

    boolean advance(double milliseconds) {
        if (running.isEmpty()) {
            return false;
        }
        Map<Element, Style> next = new HashMap<>(shown);
        running.replaceAll((element, motion) ->
                new Motion(motion.from, motion.to, motion.elapsed + milliseconds));
        running.forEach((element, motion) -> next.put(element, motion.now()));
        running.values().removeIf(Motion::over);
        shown = next;
        return true;
    }

    private Style start(Element element, Style before, Style goal) {
        Motion current = running.get(element);
        if (current != null && current.to.same(goal)) {
            return before;
        }
        if (before.same(goal)) {
            running.remove(element);
            return goal;
        }
        running.put(element, new Motion(before, goal, 0));
        return before;
    }
}
