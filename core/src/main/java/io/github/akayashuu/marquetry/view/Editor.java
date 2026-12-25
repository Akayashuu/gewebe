package io.github.akayashuu.marquetry.view;

import io.github.akayashuu.marquetry.dom.Control;
import io.github.akayashuu.marquetry.dom.Element;
import io.github.akayashuu.marquetry.dom.Role;
import io.github.akayashuu.marquetry.dom.Selection;
import io.github.akayashuu.marquetry.geometry.Box;
import io.github.akayashuu.marquetry.geometry.Point;
import io.github.akayashuu.marquetry.layout.Caret;
import java.util.Optional;

final class Editor {
    private final Scene scene;
    private final Clipboard clipboard;

    Editor(Scene scene, Clipboard clipboard) {
        this.scene = scene;
        this.clipboard = clipboard;
    }

    boolean write(Element element, String typed) {
        Control control = new Control(element);
        String value = control.value();
        Selection held = element.selection().within(value.length());
        boolean area = element.role() == Role.AREA;
        String allowed = area ? typed : typed.replace("\n", "").replace("\r", "");
        int length = value.length() - (held.last() - held.first()) + allowed.length();
        if (!control.editable() || allowed.isEmpty() || length > control.longest()) {
            return false;
        }
        replace(element, held, allowed);
        return true;
    }

    boolean press(Element element, Press press) {
        Control control = new Control(element);
        String value = control.value();
        Selection held = element.selection().within(value.length());
        if (press.holds(Modifier.CONTROL) && press.key() == Key.OTHER) {
            return shortcut(element, press, held);
        }
        return switch (press.key()) {
            case BACKSPACE -> remove(control, held, before(value, held.caret(), press));
            case DELETE -> remove(control, held, after(value, held.caret(), press));
            case LEFT ->
                    go(
                            element,
                            press,
                            collapsed(held, press)
                                    ? held.first()
                                    : before(value, held.caret(), press));
            case RIGHT ->
                    go(
                            element,
                            press,
                            collapsed(held, press)
                                    ? held.last()
                                    : after(value, held.caret(), press));
            case HOME -> go(element, press, value.lastIndexOf('\n', held.caret() - 1) + 1);
            case END -> {
                int end = value.indexOf('\n', held.caret());
                yield go(element, press, end < 0 ? value.length() : end);
            }
            case UP, DOWN -> line(element, press, held);
            case ENTER -> element.role() == Role.AREA && write(element, "\n");
            case PAGE_UP, PAGE_DOWN, TAB, ESCAPE, OTHER -> false;
        };
    }

    void point(Element element, Point at, Selection.Hold hold) {
        scene.caret(element)
                .map(caret -> caret.nearest(scene.inside(element, at)))
                .ifPresent(place -> {
                    int found = new Control(element).hinting() ? 0 : place;
                    select(element, element.selection().moved(found, hold));
                });
    }

    void select(Element element, Selection selection) {
        element.select(selection.within(new Control(element).value().length()));
        Optional<Caret> caret = scene.caret(element);
        Optional<Box> box = scene.places().fragment(element).map(one -> one.box());
        if (caret.isEmpty() || box.isEmpty()) {
            return;
        }
        Box mark = caret.orElseThrow().at(element.selection().caret());
        Point scrolled = element.scroll();
        double width = box.orElseThrow().width();
        double height = box.orElseThrow().height();
        scene.scroll(
                element,
                new Point(
                        shown(scrolled.x(), mark.x(), mark.right() + 2 - width),
                        shown(scrolled.y(), mark.y() - 2, mark.bottom() + 2 - height)));
    }

    private static double shown(double scrolled, double first, double last) {
        return Math.max(Math.min(scrolled, first), Math.max(0, last));
    }

    private boolean shortcut(Element element, Press press, Selection held) {
        String value = new Control(element).value();
        String copied = value.substring(held.first(), held.last());
        return switch (press.word()) {
            case "a" -> {
                select(element, new Selection(0, value.length()));
                yield false;
            }
            case "c", "x" -> {
                if (!copied.isEmpty() && element.role() != Role.SECRET) {
                    clipboard.write(copied);
                }
                yield press.word().equals("x") && remove(new Control(element), held, held.caret());
            }
            case "v" -> write(element, clipboard.read());
            default -> false;
        };
    }

    private static boolean collapsed(Selection held, Press press) {
        return !held.empty() && !press.holds(Modifier.SHIFT);
    }

    private static int before(String value, int from, Press press) {
        int at = Math.max(0, from - 1);
        while (press.holds(Modifier.CONTROL) && at > 0 && !starts(value, at)) {
            at--;
        }
        return at;
    }

    private static int after(String value, int from, Press press) {
        int at = Math.min(value.length(), from + 1);
        while (press.holds(Modifier.CONTROL) && at < value.length() && !starts(value, at)) {
            at++;
        }
        return at;
    }

    private static boolean starts(String value, int at) {
        return !Character.isWhitespace(value.charAt(at))
                && Character.isWhitespace(value.charAt(at - 1));
    }

    private boolean go(Element element, Press press, int place) {
        Selection.Hold hold =
                press.holds(Modifier.SHIFT) ? Selection.Hold.KEEP : Selection.Hold.DROP;
        select(element, element.selection().moved(place, hold));
        return false;
    }

    private boolean line(Element element, Press press, Selection held) {
        if (element.role() == Role.NUMBER) {
            new Control(element).step(press.key() == Key.UP ? 1 : -1);
            return true;
        }
        if (element.role() != Role.AREA) {
            return false;
        }
        scene.caret(element)
                .ifPresent(caret -> {
                    Box mark = caret.at(held.caret());
                    double height =
                            scene.places()
                                    .fragment(element)
                                    .map(one -> one.style().lineHeight())
                                    .orElse(mark.height());
                    double middle = mark.y() + mark.height() / 2;
                    double y = middle + (press.key() == Key.UP ? -height : height);
                    go(element, press, caret.nearest(new Point(mark.x(), y)));
                });
        return false;
    }

    private boolean remove(Control control, Selection held, int until) {
        Selection gone = held.empty() ? new Selection(held.caret(), until) : held;
        if (gone.empty() || !control.editable()) {
            return false;
        }
        replace(control.element(), gone, "");
        return true;
    }

    private void replace(Element element, Selection held, String written) {
        Control control = new Control(element);
        String value = control.value();
        control.write(value.substring(0, held.first()) + written + value.substring(held.last()));
        select(element, Selection.at(held.first() + written.length()));
    }
}
