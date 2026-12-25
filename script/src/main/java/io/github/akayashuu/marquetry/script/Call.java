package io.github.akayashuu.marquetry.script;

import io.github.akayashuu.marquetry.dom.Control;
import io.github.akayashuu.marquetry.dom.Element;
import io.github.akayashuu.marquetry.dom.Node;
import io.github.akayashuu.marquetry.source.SyntaxException;
import java.util.List;

@FunctionalInterface
interface Call {
    Json answer(Given given) throws RefusalException, SyntaxException;

    record Given(List<Json> all, Nodes nodes) {
        Json at(int rank) {
            return rank < all.size() ? all.get(rank) : Json.Literal.NOTHING;
        }

        String text(int rank) {
            return at(rank).text();
        }

        double number(int rank) {
            return at(rank).number();
        }

        Node node(int rank) throws RefusalException {
            return nodes.node(number(rank));
        }

        Element element(int rank) throws RefusalException {
            if (node(rank) instanceof Element element) {
                return element;
            }
            throw new RefusalException("expected an element");
        }

        Control control() throws RefusalException {
            return new Control(element(0));
        }
    }
}
