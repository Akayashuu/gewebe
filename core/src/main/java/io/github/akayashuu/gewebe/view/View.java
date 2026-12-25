package io.github.akayashuu.gewebe.view;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Point;
import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.layout.Fragment;
import io.github.akayashuu.gewebe.layout.Measures;
import io.github.akayashuu.gewebe.paint.Canvas;
import io.github.akayashuu.gewebe.paint.Painter;
import io.github.akayashuu.gewebe.sheet.Selector;
import io.github.akayashuu.gewebe.sheet.Stylesheet;
import io.github.akayashuu.gewebe.source.SyntaxException;
import io.github.akayashuu.gewebe.style.Keyword;
import io.github.akayashuu.gewebe.style.Property;
import io.github.akayashuu.gewebe.style.Style;
import io.github.akayashuu.gewebe.vector.Easel;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

/** A tree of elements shown with style sheets, that answers the pointer and the keyboard. */
public final class View implements Stage {
    private final Scene scene;
    private final Focus focus;
    private final Actions actions;
    private final Pointer pointer;
    private final Grip grip;
    private final Keyboard keyboard;

    /** Shows the tree in an interface of this size. */
    public View(Element root, List<Stylesheet> sheets, Surroundings surroundings, Size size) {
        this.scene = new Scene(root, sheets, surroundings.measures(), size);
        this.focus = new Focus(scene);
        this.actions = new Actions(scene, focus);
        this.grip = new Grip(scene, surroundings.clipboard());
        Editor editor = new Editor(scene, surroundings.clipboard());
        Hands hands = new Hands(focus, actions, editor, grip);
        this.pointer = new Pointer(scene, hands);
        this.keyboard = new Keyboard(scene, hands);
        root.descendants().stream()
                .filter(element -> element.has("autofocus"))
                .findFirst()
                .ifPresent(element -> focus.go(element, Focus.Way.POINTER));
    }

    @Override
    public View view() {
        return this;
    }

    /** The element that holds all the others. */
    public Element root() {
        return scene.root();
    }

    /** The size of the interface. */
    public Size size() {
        return scene.size();
    }

    /** Calls the action when the signal reaches an element the selector points at. */
    public void on(Signal signal, String selector, Consumer<Event> action) throws SyntaxException {
        scene.listeners().add(signal, Selector.parse(selector), action);
    }

    /** Calls the action for everything that happens, before the ones that wait for a signal. */
    public void listen(Consumer<Event> action) {
        scene.listeners().add(action);
    }

    /** The first element the selector points at. */
    public Optional<Element> find(String selector) throws SyntaxException {
        return Selector.parse(selector).first(scene.root());
    }

    /** Where an element is shown. */
    public Optional<Box> place(Element element) {
        return scene.places().box(element);
    }

    /** The fragment an element is drawn from, unless it only flows with words. */
    public Optional<Fragment> fragment(Element element) {
        return scene.places().fragment(element);
    }

    /** The deepest element at a point. */
    public Optional<Element> at(Point point) {
        return scene.current().at(point);
    }

    /** Replaces the style sheets. */
    public void dress(List<Stylesheet> sheets) {
        scene.dress(sheets);
    }

    /** Changes the size of the interface. */
    public void resize(Size wanted) {
        if (!scene.size().equals(wanted)) {
            scene.resize(wanted);
            scene.tell(Signal.RESIZE, scene.root(), Event.Tool.NONE);
        }
    }

    @Override
    public void advance(double milliseconds) {
        pointer.wait(milliseconds);
        for (Motions.Ended ended : scene.advance(milliseconds)) {
            Press named = Press.of(ended.name());
            Event.Tool tool = new Event.Tool(Button.MAIN, named, Point.ZERO);
            scene.tell(ended.signal(), ended.element().real(), tool);
        }
    }

    /** Draws the interface. */
    public void draw(Canvas canvas) {
        Fragment page = scene.current();
        new Painter(canvas, scene.measures(), scene.gallery())
                .marking(grip.marks())
                .draw(page, Point.ZERO);
    }

    /** What scripts draw on this canvas. */
    public Easel easel(Element canvas) {
        return scene.gallery().easel(canvas);
    }

    /** What measures the words and the images of this view. */
    public Measures measures() {
        return scene.measures();
    }

    /** The words selected outside fields. */
    public String selected() {
        return grip.words();
    }

    /** Selects the words written inside an element. */
    public void select(Element element) {
        grip.take(element);
    }

    /** Selects nothing. */
    public void unselect() {
        grip.clear();
    }

    /** Moves the pointer. */
    public void move(Point at) {
        pointer.move(at);
    }

    /** Presses a button of the pointer where it is. */
    public void press(Button button, Set<Modifier> held) {
        pointer.press(tool(button, held));
    }

    /** Releases a button of the pointer where it is. */
    public void release(Button button, Set<Modifier> held) {
        pointer.release(tool(button, held));
    }

    /** Turns the wheel, right and down when positive, and tells whether something took it. */
    public boolean wheel(Point turned) {
        return pointer.wheel(new Event.Tool(Button.MAIN, Press.NONE, turned));
    }

    /** Writes characters where the keyboard goes, and tells whether something took them. */
    public boolean type(String typed) {
        return keyboard.type(typed);
    }

    /** Presses a key, and tells whether something took it. */
    public boolean press(Press press) {
        return keyboard.press(press);
    }

    /** Releases a key. */
    public void release(Press press) {
        keyboard.release(press);
    }

    /** Clicks an element without the pointer. */
    public void click(Element element) {
        actions.click(element, Event.Tool.NONE);
    }

    /** The element the keyboard writes to. */
    public Optional<Element> focused() {
        return focus.element();
    }

    /** Sends the keyboard to an element. */
    public void focus(Element element) {
        focus.go(element, Focus.Way.KEYBOARD);
    }

    /** Takes the keyboard away from the element that has it. */
    public void blur() {
        focus.leave();
    }

    /** Scrolls the content of an element. */
    public void scroll(Element element, Point distance) {
        scene.scroll(element, distance);
    }

    /** Scrolls everything around an element until it shows. */
    public void reveal(Element element) {
        scene.reveal(element);
    }

    /** The look the pointer should have where it is. */
    public Cursor cursor() {
        Optional<Style> style = scene.under().flatMap(scene::style);
        Keyword wanted = style.map(one -> one.keyword(Property.CURSOR)).orElse(Keyword.AUTO);
        return Cursor.of(wanted);
    }

    /** The style an element is drawn with now. */
    public Optional<Style> style(Element element) {
        return scene.style(element);
    }

    @Override
    public void close() {}

    private static Event.Tool tool(Button button, Set<Modifier> held) {
        return new Event.Tool(button, new Press(Key.OTHER, "", held), Point.ZERO);
    }
}
