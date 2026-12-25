package io.github.akayashuu.gewebe.sheet;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.dom.Part;
import io.github.akayashuu.gewebe.source.Cursor;
import io.github.akayashuu.gewebe.source.SyntaxException;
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

    record Step(Link link, Weighed compound) {}

    static Chain read(Cursor cursor) throws SyntaxException {
        List<Step> steps = new ArrayList<>();
        int weight = 0;
        Link link = Link.INSIDE;
        boolean more = true;
        while (more) {
            Weighed compound =
                    cursor.sees("::") ? new Weighed(element -> true, 0) : Compound.read(cursor);
            steps.add(new Step(link, compound));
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

    boolean fits(Sign sign) {
        return steps.getLast().compound.sieve().test(sign);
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
        if (!step.compound.test().test(element)) {
            return false;
        }
        if (index == 0) {
            return true;
        }
        return switch (step.link) {
            case INSIDE -> above(element, index - 1);
            case CHILD -> element.parent().filter(one -> matches(one, index - 1)).isPresent();
            case NEXT -> Ranks.before(element).stream().limit(1).anyMatch(next(index));
            case LATER -> Ranks.before(element).stream().anyMatch(next(index));
        };
    }

    private Predicate<Element> next(int index) {
        return element -> matches(element, index - 1);
    }

    private boolean above(Element element, int index) {
        Element around = element.parent().orElse(null);
        while (around != null && !matches(around, index)) {
            around = around.parent().orElse(null);
        }
        return around != null;
    }
}
