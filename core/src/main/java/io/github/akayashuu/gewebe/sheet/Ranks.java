package io.github.akayashuu.gewebe.sheet;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.source.Cursor;
import io.github.akayashuu.gewebe.source.SyntaxException;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

final class Ranks {
    private static final Among ALL = Ranks::siblings;

    private Ranks() {}

    enum End {
        FIRST,
        LAST
    }

    static List<Element> siblings(Element element) {
        return element.parent().map(Element::elements).orElse(List.of(element));
    }

    static List<Element> before(Element element) {
        List<Element> siblings = siblings(element);
        int rank = element.rank();
        return rank < 0 ? List.of() : siblings.subList(0, rank).reversed();
    }

    static List<Element> alike(Element element) {
        return siblings(element).stream().filter(one -> one.tag().equals(element.tag())).toList();
    }

    static boolean at(End end, List<Element> among, Element element) {
        return (end == End.FIRST ? among.getFirst() : among.getLast()) == element;
    }

    static Optional<Predicate<Element>> nth(String name, String written) throws SyntaxException {
        return switch (name) {
            case "nth-child" -> Optional.of(counted(written, End.FIRST, ALL));
            case "nth-last-child" -> Optional.of(counted(written, End.LAST, ALL));
            case "nth-of-type" -> Optional.of(counted(written, End.FIRST, Ranks::alike));
            case "nth-last-of-type" -> Optional.of(counted(written, End.LAST, Ranks::alike));
            default -> Optional.empty();
        };
    }

    private interface Among {
        List<Element> of(Element element);
    }

    private static Predicate<Element> counted(String written, End end, Among among)
            throws SyntaxException {
        String plain =
                switch (written) {
                    case "odd" -> "2n+1";
                    case "even" -> "2n";
                    default -> written.replace(" ", "");
                };
        int letter = plain.indexOf('n');
        int step = letter < 0 ? 0 : step(plain.substring(0, letter));
        String rest = plain.substring(letter + 1);
        int start = rest.isEmpty() ? 0 : (int) Lengths.number(Cursor.over(rest));
        return element -> {
            List<Element> all = among.of(element);
            int rank = among == ALL ? element.rank() : all.indexOf(element);
            int count = end == End.FIRST ? rank + 1 : all.size() - rank;
            int gone = count - start;
            return step == 0 ? gone == 0 : gone % step == 0 && gone / step >= 0;
        };
    }

    private static int step(String written) throws SyntaxException {
        return switch (written) {
            case "", "+" -> 1;
            case "-" -> -1;
            default -> (int) Lengths.number(Cursor.over(written));
        };
    }
}
