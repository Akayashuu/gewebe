package dev.vsk.vitrail.style;

import dev.vsk.vitrail.dom.Element;
import dev.vsk.vitrail.source.Cursor;
import dev.vsk.vitrail.source.SyntaxException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

record Chain(List<Step> steps, int weight) {
    private static final int TAG = 1;
    private static final int CLASS = 100;
    private static final int ID = 10_000;

    enum Link {
        INSIDE,
        CHILD
    }

    record Step(Link link, Predicate<Element> test) {}

    private record Weighed(Predicate<Element> test, int weight) {}

    static Chain read(Cursor cursor) throws SyntaxException {
        List<Step> steps = new ArrayList<>();
        int weight = 0;
        Link link = Link.INSIDE;
        do {
            Weighed compound = compound(cursor);
            steps.add(new Step(link, compound.test));
            weight += compound.weight;
            cursor.skipBlanks();
            link = cursor.take(">") ? Link.CHILD : Link.INSIDE;
            cursor.skipBlanks();
        } while (!cursor.done() && !cursor.sees(","));
        return new Chain(List.copyOf(steps), weight);
    }

    boolean matches(Element element) {
        return matches(element, steps.size() - 1);
    }

    private boolean matches(Element element, int index) {
        Step step = steps.get(index);
        if (!step.test.test(element)) {
            return false;
        }
        if (index == 0) {
            return true;
        }
        Optional<Element> above = element.parent();
        while (above.isPresent()) {
            if (matches(above.get(), index - 1)) {
                return true;
            }
            above = step.link == Link.CHILD ? Optional.empty() : above.get().parent();
        }
        return false;
    }

    private static Weighed compound(Cursor cursor) throws SyntaxException {
        Weighed all = new Weighed(element -> true, 0);
        boolean any = cursor.take("*");
        if (cursor.sees(Character::isLetter)) {
            String tag = cursor.name();
            all = new Weighed(element -> element.tag().equals(tag), TAG);
            any = true;
        }
        while (cursor.sees(letter -> "#.:[".indexOf(letter) >= 0)) {
            Weighed next = simple(cursor);
            all = new Weighed(all.test.and(next.test), all.weight + next.weight);
            any = true;
        }
        if (!any) {
            throw cursor.fault("expected a selector");
        }
        return all;
    }

    private static Weighed simple(Cursor cursor) throws SyntaxException {
        if (cursor.take("#")) {
            String id = cursor.name();
            return new Weighed(element -> carries(element, "id", id), ID);
        }
        if (cursor.take(".")) {
            String name = cursor.name();
            return new Weighed(element -> element.classes().contains(name), CLASS);
        }
        return new Weighed(cursor.take("[") ? attribute(cursor) : pseudo(cursor), CLASS);
    }

    private static Predicate<Element> attribute(Cursor cursor) throws SyntaxException {
        String name = cursor.name();
        if (cursor.take("]")) {
            return element -> element.has(name);
        }
        cursor.expect("=");
        String value = cursor.takeUntil("]").replace("\"", "").replace("'", "");
        return element -> carries(element, name, value);
    }

    private static Predicate<Element> pseudo(Cursor cursor) throws SyntaxException {
        cursor.expect(":");
        String name = cursor.name();
        String full = cursor.take("(") ? name + "(" + cursor.takeUntil(")").strip() + ")" : name;
        Predicate<Element> test = Pseudo.named(full);
        if (test == null) {
            throw cursor.fault("unknown pseudo-class " + full);
        }
        return test;
    }

    private static boolean carries(Element element, String name, String value) {
        return element.attribute(name).filter(value::equals).isPresent();
    }
}
