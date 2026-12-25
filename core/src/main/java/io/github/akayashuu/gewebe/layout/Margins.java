package io.github.akayashuu.gewebe.layout;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.dom.Node;
import io.github.akayashuu.gewebe.dom.Text;
import io.github.akayashuu.gewebe.style.Keyword;
import io.github.akayashuu.gewebe.style.Property;
import io.github.akayashuu.gewebe.style.Style;
import java.util.List;

final class Margins {
    record Merged(double most, double least) {
        static final Merged NONE = new Merged(0, 0);

        static Merged of(double margin) {
            return new Merged(Math.max(0, margin), Math.min(0, margin));
        }

        Merged with(Merged other) {
            return new Merged(Math.max(most, other.most), Math.min(least, other.least));
        }

        double size() {
            return most + least;
        }
    }

    private final Layout layout;
    private final double space;

    Margins(Layout layout, double space) {
        this.layout = layout;
        this.space = space;
    }

    Merged above(Element block) {
        Merged own = Merged.of(layout.style(block).margin(space).top());
        return opensAbove(block) ? own.with(edge(layout.nodes(block), Axis.DOWN)) : own;
    }

    Merged below(Element block) {
        Merged own = Merged.of(layout.style(block).margin(space).bottom());
        return opensBelow(block)
                ? own.with(edge(layout.nodes(block).reversed(), Axis.ACROSS))
                : own;
    }

    boolean opensAbove(Element block) {
        Style style = layout.style(block);
        return flows(block, style) && style.inset(space).top() <= 0;
    }

    boolean opensBelow(Element block) {
        Style style = layout.style(block);
        return flows(block, style)
                && style.inset(space).bottom() <= 0
                && style.length(Property.HEIGHT).automatic()
                && style.amount(Property.ASPECT_RATIO) <= 0
                && style.length(Property.MIN_HEIGHT).within(0, 0) <= 0;
    }

    boolean empty(Element block) {
        if (!opensAbove(block) || !opensBelow(block)) {
            return false;
        }
        for (Node node : layout.nodes(block)) {
            if (!skipped(node)
                    && !(node instanceof Element child && stacks(child) && empty(child))) {
                return false;
            }
        }
        return true;
    }

    private Merged edge(List<Node> nodes, Axis way) {
        Merged edge = Merged.NONE;
        for (Node node : nodes) {
            if (skipped(node)) {
                continue;
            }
            if (!(node instanceof Element child) || !stacks(child)) {
                return edge;
            }
            edge = edge.with(way == Axis.DOWN ? above(child) : below(child));
            if (!empty(child)) {
                return edge;
            }
            edge = edge.with(way == Axis.DOWN ? below(child) : above(child));
        }
        return edge;
    }

    private boolean stacks(Element child) {
        return Flow.takesLine(layout.style(child));
    }

    private boolean skipped(Node node) {
        return switch (node) {
            case Text text -> text.words().isBlank();
            case Element child -> !layout.shown(child) || layout.style(child).leaves();
        };
    }

    private boolean flows(Element block, Style style) {
        Element parent = block.parent().orElse(null);
        Keyword display = style.keyword(Property.DISPLAY);
        return parent != null
                && !layout.solid(block)
                && !block.role().valued()
                && (display == Keyword.BLOCK || display == Keyword.LIST_ITEM)
                && !style.cuts()
                && !style.leaves()
                && Layout.Kind.of(layout.style(parent)) == Layout.Kind.FLOW;
    }
}
