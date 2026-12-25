package io.github.akayashuu.marquetry.layout;

import io.github.akayashuu.marquetry.style.Property;
import java.util.ArrayList;
import java.util.List;

final class Shares {
    private Shares() {}

    static void spread(List<Item> items, double space) {
        List<Item> open = new ArrayList<>(items);
        double free = space - items.stream().mapToDouble(Item::outerBase).sum();
        boolean grows = free > 0;
        while (!open.isEmpty()) {
            double left = free - taken(items, open);
            double weights = open.stream().mapToDouble(item -> weight(item, grows)).sum();
            if (weights <= 0) {
                return;
            }
            double unit = left / Math.max(weights, grows ? 1 : 0);
            List<Item> stuck = new ArrayList<>();
            for (Item item : open) {
                double wanted = item.wanted(unit * weight(item, grows));
                item.settle(wanted);
                if (item.main() != wanted) {
                    stuck.add(item);
                }
            }
            if (stuck.isEmpty()) {
                return;
            }
            open.removeAll(stuck);
        }
    }

    private static double taken(List<Item> items, List<Item> open) {
        return items.stream()
                .filter(item -> !open.contains(item))
                .mapToDouble(item -> item.main() - item.base())
                .sum();
    }

    private static double weight(Item item, boolean grows) {
        return grows
                ? item.style().amount(Property.FLEX_GROW)
                : item.style().amount(Property.FLEX_SHRINK) * item.base();
    }
}
