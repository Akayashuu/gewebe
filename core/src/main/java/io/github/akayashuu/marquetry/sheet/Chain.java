package io.github.akayashuu.marquetry.sheet;

import io.github.akayashuu.marquetry.dom.Element;
import io.github.akayashuu.marquetry.dom.Part;
import io.github.akayashuu.marquetry.source.Cursor;
import io.github.akayashuu.marquetry.source.SyntaxException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import org.jspecify.annotations.Nullable;

record Chain(List<Step> steps, int weight, Goal goal) {
    record Goal(@Nullable Part named) {
        static final Goal WHOLE = new Goal(null);

        boolean whole() {
            return named == null;
        }
    }

    enum Link {
        INSIDE,
        CHILD,
        NEXT,
        LATER
    }

    record Step(Link link, Predicate<Element> test) {}

    static Chain read(Cursor cursor) throws SyntaxException {
        List<Step> steps = new ArrayList<>();
        int weight = 0;
        Link link = Link.INSIDE;
        boolean more = true;
        while (more) {
            Weighed compound =
                    cursor.sees("::") ? new Weighed(element -> true, 0) : Compound.read(cursor);
            steps.add(new Step(link, compound.test()));
            weight += compound.weight();
            if (cursor.take("::")) {
                return new Chain(List.copyOf(steps), weight + 1, new Goal(part(cursor)));
            }
            cursor.skipBlanks();
            link = link(cursor);
            cursor.skipBlanks();
            more = link != Link.INSIDE || Compound.starts(cursor);
        }
        return new Chain(List.copyOf(steps), weight, Goal.WHOLE);
    }

    Optional<Part> part() {
        return Optional.ofNullable(goal.named);
    }

    boolean matches(Element element) {
        return matches(element, steps.size() - 1);
    }

    private static Link link(Cursor cursor) {
        if (cursor.take(">")) {
            return Link.CHILD;
        }
        if (cursor.take("+")) {
            return Link.NEXT;
        }
        return cursor.take("~") ? Link.LATER : Link.INSIDE;
    }

    private static Part part(Cursor cursor) throws SyntaxException {
        String name = cursor.name();
        Part part =
                switch (name) {
                    case "before" -> Part.BEFORE;
                    case "after" -> Part.AFTER;
                    case "picker" -> Part.PICKER;
                    default -> throw cursor.fault("unknown part \"::" + name + "\"");
                };
        if (cursor.take("(")) {
            cursor.takeUntil(")");
        }
        cursor.skipBlanks();
        return part;
    }

    private boolean matches(Element element, int index) {
        Step step = steps.get(index);
        if (!step.test.test(element)) {
            return false;
        }
        if (index == 0) {
            return true;
        }
        return candidates(element, step.link).stream().anyMatch(one -> matches(one, index - 1));
    }

    private static List<Element> candidates(Element element, Link link) {
        return switch (link) {
            case INSIDE -> element.ancestors();
            case CHILD -> element.parent().stream().toList();
            case NEXT -> Ranks.before(element).stream().limit(1).toList();
            case LATER -> Ranks.before(element);
        };
    }
}
