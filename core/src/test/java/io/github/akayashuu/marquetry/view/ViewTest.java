package io.github.akayashuu.marquetry.view;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import io.github.akayashuu.marquetry.dom.Element;
import io.github.akayashuu.marquetry.dom.Markup;
import io.github.akayashuu.marquetry.geometry.Box;
import io.github.akayashuu.marquetry.geometry.Point;
import io.github.akayashuu.marquetry.geometry.Size;
import io.github.akayashuu.marquetry.sheet.Stylesheet;
import io.github.akayashuu.marquetry.source.SyntaxException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

final class ViewTest {
    private static View view(String markup, String sheet) throws SyntaxException {
        return new View(
                Markup.parse(markup),
                List.of(Stylesheet.parse("p { margin: 0 }" + sheet)),
                Surroundings.alone((words, font) -> words.length() * font.size() / 2),
                new Size(200, 100));
    }

    private static Box box(View view, String selector) throws SyntaxException {
        return view.place(view.find(selector).orElseThrow()).orElseThrow();
    }

    @Test
    void sharesTheFreeSpaceBetweenGrowingItems() throws SyntaxException {
        View view =
                view(
                        "<div id='r'><i id='a'></i><i id='b'></i><i id='c'></i></div>",
                        "#r { display: flex; gap: 10px } #a { width: 30px }"
                                + " #b { flex: 1 } #c { flex: 3; max-width: 60px }");

        assertThat(box(view, "#b")).isEqualTo(new Box(40, 0, 90, 0));
        assertThat(box(view, "#c")).isEqualTo(new Box(140, 0, 60, 0));
    }

    @Test
    void shrinksItemsOnlyDownToTheirLongestWord() throws SyntaxException {
        View view =
                view(
                        "<div id='r'><p id='a'>aaaa bbbb</p><p id='b'></p></div>",
                        "#r { display: flex; width: 50px; font-size: 10px } #b { width: 100px }");

        assertThat(box(view, "#a").width()).isGreaterThanOrEqualTo(20);
        assertThat(box(view, "#a").width() + box(view, "#b").width()).isCloseTo(50, within(0.01));
    }

    @Test
    void centersAndStretchesAcrossTheAxis() throws SyntaxException {
        View view =
                view(
                        "<div id='r'><i id='a'></i><i id='b'></i></div>",
                        "#r { display: flex; height: 40px; justify-content: center;"
                                + " align-items: center }"
                                + " #a { width: 20px; height: 10px }"
                                + " #b { width: 20px; align-self: stretch }");

        assertThat(box(view, "#a")).isEqualTo(new Box(80, 15, 20, 10));
        assertThat(box(view, "#b")).isEqualTo(new Box(100, 0, 20, 40));
    }

    @Test
    void laysGridsWithFixedSharedAndSpanningColumns() throws SyntaxException {
        View view =
                view(
                        "<div id='r'><p id='a'></p><p id='b'></p><p id='c'></p><p"
                                + " id='d'></p></div>",
                        "#r { display: grid; grid-template-columns: 40px repeat(2, 1fr); gap: 10px"
                                + " } p { height: 10px } #c { grid-column: span 2 }");

        assertThat(box(view, "#b")).isEqualTo(new Box(50, 0, 70, 10));
        assertThat(box(view, "#c")).isEqualTo(new Box(0, 20, 120, 10));
        assertThat(box(view, "#d")).isEqualTo(new Box(130, 20, 70, 10));
    }

    @Test
    void repeatsGridColumnsAsOftenAsTheyFit() throws SyntaxException {
        View view =
                view(
                        "<div id='r'><p></p><p></p><p></p><p></p><p id='e'></p></div>",
                        "#r { display: grid; grid-template-columns: repeat(auto-fill, 45px);"
                                + " gap: 5px } p { height: 10px }");

        assertThat(box(view, "#e")).isEqualTo(new Box(0, 15, 45, 10));
    }

    @Test
    void wrapsWordsAndGrowsTheParagraph() throws SyntaxException {
        View view =
                view("<p>aaaa bbbb cccc</p>", "p { width: 50px; font-size: 10px; line-height: 1 }");

        assertThat(box(view, "p").height()).isEqualTo(20);
    }

    @Test
    void pinsAnAbsoluteElementToTheFarCorner() throws SyntaxException {
        View view =
                view(
                        "<div id='r'><i id='a'></i></div>",
                        "#r { width: 100px; height: 50px; position: relative }"
                                + " #a { position: absolute; right: 5px; bottom: 5px;"
                                + " width: 10px; height: 10px }");

        assertThat(box(view, "#a")).isEqualTo(new Box(85, 35, 10, 10));
    }

    @Test
    void clicksReachTheButtonThroughWhatItContains() throws SyntaxException {
        View view = view("<button id='a'><b>ok</b></button><button disabled>no</button>", "");
        List<String> heard = new ArrayList<>();
        view.on(Signal.CLICK, "button", event -> heard.add(event.element().tag()));

        view.move(new Point(10, 8));
        view.press(Button.MAIN, Set.of());
        view.release(Button.MAIN, Set.of());
        Box refused = box(view, "[disabled]");
        view.move(new Point(refused.x() + 3, refused.y() + 3));
        view.press(Button.MAIN, Set.of());
        view.release(Button.MAIN, Set.of());

        assertThat(heard).containsExactly("b");
    }

    @Test
    void releasingElsewhereIsNoClick() throws SyntaxException {
        View view = view("<button>ok</button>", "");
        List<Event> heard = new ArrayList<>();
        view.on(Signal.CLICK, "button", heard::add);

        view.move(new Point(5, 5));
        view.press(Button.MAIN, Set.of());
        view.move(new Point(190, 90));
        view.release(Button.MAIN, Set.of());

        assertThat(heard).isEmpty();
    }

    @Test
    void hoverChangesTheStyleLittleByLittle() throws SyntaxException {
        View view =
                view(
                        "<p></p>",
                        "p { width: 50px; height: 10px; transition: all 100ms }"
                                + " p:hover { width: 100px }");

        view.move(new Point(5, 5));
        assertThat(box(view, "p").width()).isEqualTo(50);
        view.advance(50);
        assertThat(box(view, "p").width()).isStrictlyBetween(51.0, 99.0);
        view.advance(60);
        assertThat(box(view, "p").width()).isEqualTo(100);
    }

    @Test
    void theWheelScrollsNoFurtherThanTheContent() throws SyntaxException {
        View view =
                view(
                        "<div><p id='a'></p><p id='b'></p></div>",
                        "div { height: 50px; overflow: scroll } p { height: 40px }");
        view.move(new Point(5, 5));

        assertThat(view.wheel(new Point(0, 1000))).isTrue();
        assertThat(box(view, "#b").y()).isEqualTo(10);
        assertThat(view.wheel(new Point(0, 10))).isFalse();
    }

    @Test
    void contentThatShrinksForgetsHowFarItWasScrolled() throws SyntaxException {
        View view =
                view(
                        "<div><p id='a'></p></div>",
                        "div { height: 50px; overflow: scroll } p { height: 90px }");
        Element inside = view.find("#a").orElseThrow();
        view.move(new Point(5, 5));
        view.wheel(new Point(0, 30));

        inside.set("style", "height: 10px");
        view.advance(1);
        inside.set("style", "height: 90px");
        view.advance(1);

        assertThat(box(view, "#a").y()).isZero();
    }

    @Test
    void typingGoesWhereTheCaretIs() throws SyntaxException {
        View view = view("<input maxlength='4' value='ac'>", "");
        List<Event> heard = new ArrayList<>();
        view.on(Signal.INPUT, "input", heard::add);
        Element field = view.find("input").orElseThrow();

        view.press(Press.of(Key.TAB));
        view.press(Press.of(Key.LEFT));
        view.type("b");
        view.type("de");
        view.press(Press.of(Key.END));
        view.press(Press.of(Key.BACKSPACE));

        assertThat(field.attribute("value")).contains("ab");
        assertThat(heard).hasSize(2);
    }

    @Test
    void aCheckboxTogglesWhenClicked() throws SyntaxException {
        View view = view("<input type='checkbox'>", "");
        Element box = view.find("input").orElseThrow();
        view.move(new Point(2, 2));

        view.press(Button.MAIN, Set.of());
        view.release(Button.MAIN, Set.of());
        assertThat(box.has("checked")).isTrue();
        view.press(Button.MAIN, Set.of());
        view.release(Button.MAIN, Set.of());
        assertThat(box.has("checked")).isFalse();
    }

    @Test
    void whatIsAddedLaterIsStyledAndPlaced() throws SyntaxException {
        View view = view("<div></div>", ".new { height: 12px }");

        view.find("div").orElseThrow().append(Element.of("p").mark("new"));

        assertThat(box(view, ".new")).isEqualTo(new Box(0, 0, 200, 12));
    }
}
