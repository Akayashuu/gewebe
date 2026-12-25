package dev.vsk.vitrail.view;

import dev.vsk.vitrail.dom.Element;
import dev.vsk.vitrail.dom.State;
import dev.vsk.vitrail.geometry.Box;
import dev.vsk.vitrail.geometry.Size;
import dev.vsk.vitrail.layout.Fragment;
import dev.vsk.vitrail.layout.Layout;
import dev.vsk.vitrail.layout.Typeface;
import dev.vsk.vitrail.paint.Canvas;
import dev.vsk.vitrail.paint.Painter;
import dev.vsk.vitrail.source.SyntaxException;
import dev.vsk.vitrail.style.Cascade;
import dev.vsk.vitrail.style.Selector;
import dev.vsk.vitrail.style.Stylesheet;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import org.jspecify.annotations.Nullable;

/** A tree of elements shown with a style sheet, that answers the pointer and the keyboard. */
public final class View {
    private final Element root;
    private final Stylesheet sheet;
    private final Typeface typeface;
    private final Motions motions = new Motions();
    private final Listeners listeners = new Listeners();
    private Size size;
    private Fragment laid;
    private long seen;
    private double pointerX = -1;
    private double pointerY = -1;
    private List<Element> hovered = List.of();
    private List<Element> pressed = List.of();
    private @Nullable Element focused;

    /** Shows the tree in an interface of this size. */
    public View(Element root, Stylesheet sheet, Typeface typeface, Size size) {
        this.root = root;
        this.sheet = Defaults.sheet().then(sheet);
        this.typeface = typeface;
        this.size = size;
        this.laid = restyle();
    }

    /** Calls the action when the signal reaches an element the selector points at. */
    public void on(Signal signal, String selector, Consumer<Event> action) throws SyntaxException {
        listeners.add(signal, Selector.parse(selector), action);
    }

    /** The first element the selector points at. */
    public Optional<Element> find(String selector) throws SyntaxException {
        return Selector.parse(selector).first(root);
    }

    /** Where an element is shown. */
    public Optional<Box> place(Element element) {
        return current().of(element).map(Fragment::box);
    }

    /** The element the keyboard writes to. */
    public Optional<Element> focused() {
        return Optional.ofNullable(focused);
    }

    /** Changes the size of the interface. */
    public void resize(Size wanted) {
        if (!size.equals(wanted)) {
            size = wanted;
            laid = restyle();
        }
    }

    /** Lets time pass for the transitions. */
    public void advance(double milliseconds) {
        current();
        if (motions.advance(milliseconds)) {
            laid = lay();
        }
    }

    /** Draws the interface. */
    public void draw(Canvas canvas) {
        new Painter(canvas, typeface).draw(current(), 0, 0);
    }

    /** Moves the pointer. */
    public void move(double x, double y) {
        pointerX = x;
        pointerY = y;
        List<Element> under = under();
        for (Element element : hovered) {
            if (!under.contains(element)) {
                element.leave(State.HOVER);
                tell(Signal.LEAVE, element);
            }
        }
        for (Element element : under) {
            if (!hovered.contains(element)) {
                element.enter(State.HOVER);
                tell(Signal.ENTER, element);
            }
        }
        hovered = under;
        if (!pressed.isEmpty()) {
            tell(Signal.DRAG, pressed.getFirst());
        }
    }

    /** Presses a button of the pointer where it is. */
    public void press(Button button) {
        List<Element> under = under();
        if (under.isEmpty() || under.stream().anyMatch(element -> element.has("disabled"))) {
            return;
        }
        if (button == Button.SECOND) {
            tell(Signal.CONTEXT, under.getFirst());
            return;
        }
        pressed = under;
        pressed.forEach(element -> element.enter(State.ACTIVE));
        focus(under.stream().filter(View::focusable).findFirst().orElse(null));
        tell(Signal.DRAG, pressed.getFirst());
    }

    /** Releases the main button of the pointer where it is. */
    public void release() {
        List<Element> held = pressed;
        pressed = List.of();
        held.forEach(element -> element.leave(State.ACTIVE));
        List<Element> under = under();
        held.stream().filter(under::contains).findFirst().ifPresent(this::activate);
    }

    /** Turns the wheel, down when positive, and tells whether something scrolled. */
    public boolean wheel(double distance) {
        for (Element element : under()) {
            Fragment fragment = current().of(element).orElse(laid);
            double before = fragment.scrolled();
            double after = Math.clamp(before + distance, 0, fragment.hidden());
            if (after != before) {
                element.scrollTo(after);
                move(pointerX, pointerY);
                return true;
            }
        }
        return false;
    }

    /** Writes characters where the keyboard goes, and tells whether something took them. */
    public boolean type(String typed) {
        Element element = focused;
        if (element == null || !Field.editable(element)) {
            return false;
        }
        if (new Field(element).write(typed)) {
            tell(Signal.INPUT, element);
        }
        return true;
    }

    /** Presses a key, and tells whether something took it. */
    public boolean press(Key key) {
        if (key == Key.TAB) {
            focusNext();
            return true;
        }
        Element element = focused;
        if (element == null) {
            return false;
        }
        if (!Field.editable(element)) {
            if (key == Key.ENTER) {
                activate(element);
            }
            return key == Key.ENTER;
        }
        if (new Field(element).press(key)) {
            tell(Signal.INPUT, element);
        }
        if (key == Key.ENTER) {
            tell(Signal.CHANGE, element);
        }
        return true;
    }

    /** Sends the keyboard to an element, or nowhere. */
    public void focus(@Nullable Element element) {
        Element before = focused;
        if (before == element) {
            return;
        }
        focused = element;
        if (before != null) {
            before.leave(State.FOCUS);
            tell(Signal.BLUR, before);
        }
        if (element != null) {
            element.enter(State.FOCUS);
            element.placeCaret(element.attribute("value").orElse("").length());
            tell(Signal.FOCUS, element);
        }
    }

    private void activate(Element element) {
        if (element.attribute("type").filter("checkbox"::equals).isPresent()) {
            if (element.has("checked")) {
                element.unset("checked");
            } else {
                element.set("checked", "");
            }
            tell(Signal.CHANGE, element);
        }
        tell(Signal.CLICK, element);
    }

    private void focusNext() {
        List<Element> all = new ArrayList<>();
        gather(current(), all);
        if (!all.isEmpty()) {
            Element element = focused;
            int at = element == null ? -1 : all.indexOf(element);
            focus(all.get((at + 1) % all.size()));
        }
    }

    private static void gather(Fragment fragment, List<Element> all) {
        if (focusable(fragment.element())) {
            all.add(fragment.element());
        }
        fragment.inside().children().forEach(child -> gather(child, all));
    }

    private static boolean focusable(Element element) {
        boolean interactive =
                element.tag().equals("input")
                        || element.tag().equals("button")
                        || element.has("tabindex");
        return interactive && !element.has("disabled");
    }

    private List<Element> under() {
        List<Element> chain = new ArrayList<>();
        Optional<Element> next = current().at(pointerX, pointerY);
        while (next.isPresent()) {
            chain.add(next.get());
            next = next.get().parent();
        }
        return chain;
    }

    private void tell(Signal signal, Element element) {
        Box box = place(element).orElse(new Box(0, 0, 1, 1));
        double across = Math.clamp((pointerX - box.x()) / Math.max(1, box.width()), 0, 1);
        double down = Math.clamp((pointerY - box.y()) / Math.max(1, box.height()), 0, 1);
        listeners.tell(new Event(signal, element, across, down));
    }

    private Fragment current() {
        if (root.revision() != seen) {
            laid = restyle();
        }
        return laid;
    }

    private Fragment restyle() {
        seen = root.revision();
        motions.aim(new Cascade(sheet, size).styles(root));
        return lay();
    }

    private Fragment lay() {
        return Layout.lay(root, motions.shown(), typeface, size);
    }
}
