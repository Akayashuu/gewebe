package io.github.akayashuu.gewebe.layout;

import io.github.akayashuu.gewebe.geometry.Edges;
import io.github.akayashuu.gewebe.geometry.Size;
import java.util.ArrayList;
import java.util.List;

final class Content {
    private final List<Fragment> children;
    private final List<Strip> strips;
    private final List<Piece> pieces;
    private double width;
    private double height;

    Content() {
        this.children = new ArrayList<>(0);
        this.strips = new ArrayList<>(0);
        this.pieces = new ArrayList<>(1);
    }

    private Content(Content like) {
        this.children = new ArrayList<>(like.children.size());
        this.strips = new ArrayList<>(like.strips.size());
        this.pieces = new ArrayList<>(like.pieces.size());
    }

    void add(Fragment child) {
        children.add(child);
        width = Math.max(width, child.box().right());
    }

    void add(Strip strip) {
        strips.add(strip);
    }

    void add(Piece piece) {
        pieces.add(piece);
        width = Math.max(width, piece.box().right());
    }

    void grow(double down) {
        height = Math.max(height, down);
    }

    double height() {
        return height;
    }

    Content inside(Edges inset) {
        Content moved = new Content(this);
        children.forEach(child -> moved.add(child.shifted(inset.left(), inset.top())));
        strips.forEach(strip -> moved.add(strip.shifted(inset.left(), inset.top())));
        pieces.forEach(piece -> moved.add(piece.shifted(inset.left(), inset.top())));
        moved.width = width + inset.horizontal();
        moved.height = height + inset.vertical();
        return moved;
    }

    Fragment.Inside inside() {
        return new Fragment.Inside(children, strips, pieces, new Size(width, height));
    }
}
