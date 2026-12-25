package io.github.akayashuu.marquetry.script;

import io.github.akayashuu.marquetry.dom.Element;
import io.github.akayashuu.marquetry.dom.Markup;
import io.github.akayashuu.marquetry.dom.Node;
import io.github.akayashuu.marquetry.dom.Text;
import io.github.akayashuu.marquetry.sheet.Selector;
import io.github.akayashuu.marquetry.source.SyntaxException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

final class TreeCalls {
    private static final Json DONE = Json.Literal.NOTHING;

    private final Element root;
    private final Nodes nodes;
    private final Map<String, Selector> selectors = new HashMap<>();

    TreeCalls(Element root, Nodes nodes) {
        this.root = root;
        this.nodes = nodes;
    }

    Map<String, Call> all() {
        Map<String, Call> all = new HashMap<>();
        reading(all);
        writing(all);
        searching(all);
        return all;
    }

    private void reading(Map<String, Call> all) {
        all.put("root", given -> nodes.pair(root));
        all.put("parent", given -> nodes.first(given.node(0).parent().stream()));
        all.put("children", given -> nodes.pairs(children(given.node(0))));
        all.put("child", given -> nodes.first(child(given.node(0), (int) given.number(1))));
        all.put("sibling", given -> nodes.first(sibling(given.node(0), (int) given.number(1))));
        all.put("path", given -> nodes.pairs(Nodes.path(given.node(0))));
        all.put("connected", given -> Json.of(Nodes.top(given.node(0)) == root));
        all.put("contains", given -> Json.of(Nodes.path(given.node(1)).contains(given.node(0))));
        all.put("read", given -> Json.of(given.node(0).words()));
        all.put("inside", given -> Json.of(Markup.inside(given.element(0))));
        all.put("outside", given -> Json.of(Markup.write(given.node(0))));
        all.put(
                "names",
                given ->
                        Json.of(
                                given.element(0).attributes().keySet().stream()
                                        .map(Json::of)
                                        .toList()));
        all.put(
                "attribute",
                given -> given.element(0).attribute(given.text(1)).map(Json::of).orElse(DONE));
    }

    private void writing(Map<String, Call> all) {
        all.put("make", given -> nodes.pair(Element.of(given.text(0))));
        all.put("words", given -> nodes.pair(Text.of(given.text(0))));
        all.put("fragment", given -> nodes.pairs(Markup.fragment(given.text(0))));
        all.put(
                "copy",
                given -> {
                    Node copy = given.node(0).copy();
                    if (copy instanceof Element element && !given.at(1).yes()) {
                        element.clear();
                    }
                    return nodes.pair(copy);
                });
        all.put("set", given -> nodes.pair(given.element(0).set(given.text(1), given.text(2))));
        all.put("unset", given -> nodes.pair(given.element(0).unset(given.text(1))));
        all.put(
                "write",
                given -> {
                    switch (given.node(0)) {
                        case Element element -> element.write(given.text(1));
                        case Text text -> text.write(given.text(1));
                    }
                    return DONE;
                });
        all.put(
                "detach",
                given -> {
                    given.node(0).detach();
                    return DONE;
                });
        all.put("insert", this::insert);
        all.put(
                "free",
                given -> {
                    nodes.free(given.at(0).list());
                    return DONE;
                });
        all.put("loose", given -> nodes.loose(given.at(0).list()));
    }

    private void searching(Map<String, Call> all) {
        all.put("find", given -> nodes.first(selector(given).first(given.element(0)).stream()));
        all.put("all", given -> nodes.pairs(selector(given).all(given.element(0))));
        all.put("matches", given -> Json.of(selector(given).matches(given.element(0))));
        all.put(
                "closest",
                given -> {
                    Selector selector = selector(given);
                    return nodes.first(
                            Nodes.path(given.element(0)).stream()
                                    .map(Element.class::cast)
                                    .filter(selector::matches));
                });
        all.put(
                "named",
                given -> {
                    Optional<String> wanted = Optional.of(given.text(0));
                    return nodes.first(
                            root.descendants().stream()
                                    .filter(one -> one.attribute("id").equals(wanted)));
                });
    }

    private Selector selector(Call.Given given) throws SyntaxException {
        String written = given.text(1);
        Selector known = selectors.get(written);
        if (known == null) {
            known = Selector.parse(written);
            selectors.put(written, known);
        }
        return known;
    }

    private Json insert(Call.Given given) throws RefusalException {
        Element parent = given.element(0);
        Node node = given.node(1);
        if (Nodes.path(parent).contains(node)) {
            throw new RefusalException("a node cannot go inside itself");
        }
        double before = given.number(2);
        if (before < 0) {
            parent.append(node);
            return DONE;
        }
        Node next = nodes.node(before);
        if (next != node) {
            node.detach();
            int rank = parent.children().indexOf(next);
            if (rank < 0) {
                throw new RefusalException("the node to insert before is not a child of this one");
            }
            parent.insert(rank, node);
        }
        return DONE;
    }

    private static List<Node> children(Node node) {
        return node instanceof Element element ? element.children() : List.of();
    }

    private static Stream<Node> child(Node node, int rank) {
        List<Node> children = children(node);
        int wanted = rank < 0 ? children.size() + rank : rank;
        return Stream.of(wanted)
                .filter(one -> one >= 0 && one < children.size())
                .map(children::get);
    }

    private static Stream<Node> sibling(Node node, int distance) {
        List<Node> siblings = node.parent().map(Element::children).orElse(List.of());
        int wanted = siblings.indexOf(node) + distance;
        return Stream.of(wanted)
                .filter(one -> one >= 0 && one < siblings.size())
                .map(siblings::get);
    }
}
