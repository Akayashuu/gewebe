package io.github.akayashuu.marquetry.script;

import io.github.akayashuu.marquetry.dom.Element;
import io.github.akayashuu.marquetry.dom.Node;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

final class Nodes {
    private final Map<Integer, Node> nodes = new HashMap<>();
    private final Map<Node, Integer> ids = new HashMap<>();
    private final Element root;
    private int last;

    Nodes(Element root) {
        this.root = root;
    }

    Json pair(Node node) {
        int id = ids.computeIfAbsent(node, one -> ++last);
        nodes.put(id, node);
        Json tag = node instanceof Element element ? Json.of(element.tag()) : Json.Literal.NOTHING;
        return Json.of(List.of(Json.of(id), tag));
    }

    Json first(Stream<? extends Node> found) {
        return found.findFirst().map(this::pair).orElse(Json.Literal.NOTHING);
    }

    Json pairs(List<? extends Node> all) {
        return Json.of(all.stream().map(this::pair).toList());
    }

    Node node(double id) throws RefusalException {
        Node node = nodes.get((int) id);
        if (node == null) {
            throw new RefusalException("this node is gone");
        }
        return node;
    }

    void free(List<Json> gone) {
        for (Json id : gone) {
            Node node = nodes.remove((int) id.number());
            ids.remove(node);
        }
    }

    Json loose(List<Json> held) {
        Map<Node, List<Json>> groups = new LinkedHashMap<>();
        for (Json id : held) {
            Node node = nodes.get((int) id.number());
            if (node != null && top(node) != root) {
                groups.computeIfAbsent(top(node), one -> new ArrayList<>()).add(id);
            }
        }
        return Json.of(groups.values().stream().map(Json::of).toList());
    }

    static List<Node> path(Node node) {
        List<Node> path = new ArrayList<>(List.of(node));
        node.parent()
                .ifPresent(parent -> {
                    path.add(parent);
                    path.addAll(parent.ancestors());
                });
        return path;
    }

    static Node top(Node node) {
        return path(node).getLast();
    }
}
