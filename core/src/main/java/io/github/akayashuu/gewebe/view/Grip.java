package io.github.akayashuu.gewebe.view;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.dom.Selection;
import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Point;
import io.github.akayashuu.gewebe.layout.Passage;
import io.github.akayashuu.gewebe.style.Keyword;
import io.github.akayashuu.gewebe.style.Property;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

final class Grip {
    private static final double STEADY = 2;

    private final Scene scene;
    private final Clipboard clipboard;
    private Selection held = Selection.START;
    private String text = "";
    private Map<Element, List<Box>> marks = Map.of();
    private long marked;
    private @Nullable Point from;

    Grip(Scene scene, Clipboard clipboard) {
        this.scene = scene;
        this.clipboard = clipboard;
    }

    void press(Element target, Selection.Hold hold) {
        boolean keeps = hold == Selection.Hold.KEEP && !held.empty();
        if (!keeps) {
            clear();
        }
        boolean selects =
                scene.style(target)
                        .filter(style -> style.keyword(Property.USER_SELECT) != Keyword.NONE)
                        .isPresent();
        from = selects ? scene.pointer() : null;
        if (keeps && selects) {
            Passage passage = passage();
            hold(passage, held.moved(passage.nearest(scene.pointer()), hold));
        }
    }

    void drag() {
        Point start = from;
        Point now = scene.pointer();
        if (start == null) {
            return;
        }
        boolean moved = Math.abs(start.x() - now.x()) + Math.abs(start.y() - now.y()) >= STEADY;
        if (moved || !held.empty()) {
            Passage passage = passage();
            int anchor = held.empty() ? passage.nearest(start) : held.anchor();
            hold(passage, new Selection(anchor, passage.nearest(now)));
        }
    }

    void release() {
        from = null;
    }

    void word() {
        Passage passage = passage();
        String words = passage.text();
        int first = passage.nearest(scene.pointer());
        int last = first;
        while (first > 0 && Character.isLetterOrDigit(words.charAt(first - 1))) {
            first--;
        }
        while (last < words.length() && Character.isLetterOrDigit(words.charAt(last))) {
            last++;
        }
        hold(passage, new Selection(first, last));
    }

    boolean shortcut(String key) {
        if (key.equals("a")) {
            Passage passage = passage();
            hold(passage, new Selection(0, passage.text().length()));
            return true;
        }
        String copied = words();
        if (!key.equals("c") || copied.isEmpty()) {
            return false;
        }
        clipboard.write(copied);
        return true;
    }

    void take(Element element) {
        Passage passage = passage();
        hold(passage, passage.inside(element));
    }

    void clear() {
        held = Selection.START;
        text = "";
        marks = Map.of();
    }

    String words() {
        marks();
        return text.substring(held.first(), held.last());
    }

    Map<Element, List<Box>> marks() {
        if (!held.empty() && marked != scene.version()) {
            Passage passage = passage();
            if (passage.text().equals(text)) {
                hold(passage, held);
            } else {
                clear();
            }
        }
        return marks;
    }

    private void hold(Passage passage, Selection wanted) {
        held = wanted;
        text = passage.text();
        marks = passage.held(wanted);
        marked = scene.version();
    }

    private Passage passage() {
        return new Passage(scene.current(), scene.measures());
    }
}
