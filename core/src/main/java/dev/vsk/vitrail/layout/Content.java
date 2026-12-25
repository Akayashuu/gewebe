package dev.vsk.vitrail.layout;

import dev.vsk.vitrail.geometry.Edges;
import java.util.ArrayList;
import java.util.List;

record Content(List<Fragment> children, List<Piece> pieces, double height) {
    static Content empty() {
        return new Content(new ArrayList<>(), new ArrayList<>(), 0);
    }

    Content inside(Edges inset) {
        return new Content(
                new ArrayList<>(
                        children.stream()
                                .map(child -> child.shifted(inset.left(), inset.top()))
                                .toList()),
                pieces.stream().map(piece -> piece.shifted(inset.left(), inset.top())).toList(),
                height + inset.vertical());
    }
}
