package io.github.akayashuu.gewebe.sheet;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.source.Cursor;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

final class Matches {
    static final class Match {
        private final List<Declaration> declarations;
        private final IdentityHashMap<Inherited, Inherited> styled = new IdentityHashMap<>();

        private Match(List<Declaration> declarations) {
            this.declarations = List.copyOf(declarations);
        }

        List<Declaration> declarations() {
            return declarations;
        }

        IdentityHashMap<Inherited, Inherited> styled() {
            return styled;
        }
    }

    enum Inline {
        READ,
        LEFT
    }

    private record Found(BitSet ranks, String inline) {}

    private record Group(List<Stylesheet.Rule> rules, Map<Found, Match> known) {}

    private final List<Stylesheet.Rule> rules;
    private final Inline inline;
    private final Map<Sign, Group> groups = new HashMap<>();

    Matches(List<Stylesheet.Rule> rules, Inline inline) {
        this.rules = List.copyOf(rules);
        this.inline = inline;
    }

    void forget() {
        groups.clear();
    }

    Match of(Element element) {
        Group group = groups.computeIfAbsent(Sign.of(element), this::group);
        BitSet ranks = new BitSet(group.rules.size());
        for (int rank = 0; rank < group.rules.size(); rank++) {
            ranks.set(rank, group.rules.get(rank).chain().matches(element));
        }
        String written = inline == Inline.READ ? element.attribute("style").orElse("") : "";
        Found found = new Found(ranks, written);
        return group.known.computeIfAbsent(found, one -> match(group, one));
    }

    private Group group(Sign sign) {
        List<Stylesheet.Rule> near =
                rules.stream().filter(rule -> rule.chain().fits(sign)).toList();
        return new Group(near, new HashMap<>());
    }

    private static Match match(Group group, Found found) {
        List<Declaration> all = new ArrayList<>();
        List<Declaration> important = new ArrayList<>();
        found.ranks.stream()
                .mapToObj(rank -> group.rules.get(rank).block())
                .forEach(block -> add(block, all, important));
        if (!found.inline.isEmpty()) {
            Cursor cursor = Cursor.over(found.inline);
            add(new Declarations(cursor, wrong -> {}).read(), all, important);
        }
        all.addAll(important);
        return new Match(all);
    }

    private static void add(
            Declaration.Block block, List<Declaration> usual, List<Declaration> important) {
        usual.addAll(block.usual());
        important.addAll(block.important());
    }
}
