package io.github.akayashuu.marquetry.view;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.akayashuu.marquetry.dom.Control;
import io.github.akayashuu.marquetry.dom.Element;
import io.github.akayashuu.marquetry.dom.Markup;
import io.github.akayashuu.marquetry.dom.State;
import io.github.akayashuu.marquetry.geometry.Box;
import io.github.akayashuu.marquetry.geometry.Point;
import io.github.akayashuu.marquetry.geometry.Size;
import io.github.akayashuu.marquetry.sheet.Stylesheet;
import io.github.akayashuu.marquetry.source.SyntaxException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

final class ControlTest {
    private static View view(String markup, String sheet) throws SyntaxException {
        return new View(
                Markup.parse(markup),
                List.of(Stylesheet.parse(sheet)),
                Surroundings.alone((words, font) -> words.length() * font.size() / 2),
                new Size(200, 100));
    }

    private static Element find(View view, String selector) throws SyntaxException {
        return view.find(selector).orElseThrow();
    }

    private static void click(View view, Element element) {
        Box box = view.place(element).orElseThrow();
        view.move(new Point(box.x() + box.width() / 2, box.y() + box.height() / 2));
        view.press(Button.MAIN, Set.of());
        view.release(Button.MAIN, Set.of());
    }

    @Test
    void aSelectOpensAndTakesTheOptionClicked() throws SyntaxException {
        View view = view("<select><option>a<option value='x'>b<option>c</select>", "");
        Element select = find(view, "select");
        List<Event> changes = new ArrayList<>();
        view.on(Signal.CHANGE, "select", changes::add);

        click(view, select);
        assertThat(select.is(State.OPEN)).isTrue();
        click(view, find(view, "option[value=x]"));

        assertThat(select.is(State.OPEN)).isFalse();
        assertThat(new Control(select).value()).isEqualTo("x");
        assertThat(changes).hasSize(1);
    }

    @Test
    void aRangeFollowsThePointerAndTheArrows() throws SyntaxException {
        View view = view("<input type='range' min='0' max='10' value='0'>", "");
        Element range = find(view, "input");

        click(view, range);
        assertThat(new Control(range).value()).isEqualTo("5");
        view.press(Press.of(Key.RIGHT));

        assertThat(new Control(range).value()).isEqualTo("6");
    }

    @Test
    void checkingOneRadioUnchecksItsGroup() throws SyntaxException {
        View view =
                view(
                        "<input id='a' type='radio' name='n' checked>"
                                + "<label for='b'>second</label>"
                                + "<input id='b' type='radio' name='n'>",
                        "");

        click(view, find(view, "label"));

        assertThat(new Control(find(view, "#b")).checked()).isTrue();
        assertThat(new Control(find(view, "#a")).checked()).isFalse();
    }

    @Test
    void aFormIsSentByItsButtonAndByEnter() throws SyntaxException {
        View view = view("<form><input value='a'><button>ok</button></form>", "");
        List<Event> sent = new ArrayList<>();
        view.on(Signal.SUBMIT, "form", sent::add);

        click(view, find(view, "button"));
        view.focus(find(view, "input"));
        view.press(Press.of(Key.ENTER));

        assertThat(sent).hasSize(2);
    }

    @Test
    void detailsUnfoldWhenTheirSummaryIsClicked() throws SyntaxException {
        View view = view("<details><summary>more</summary><p>inside</p></details>", "");

        assertThat(view.place(find(view, "p"))).isEmpty();
        click(view, find(view, "summary"));

        assertThat(view.place(find(view, "p"))).isPresent();
    }

    @Test
    void heldCharactersAreCopiedReplacedAndPasted() throws SyntaxException {
        View view = view("<input value='abc'>", "");
        Element field = find(view, "input");
        view.focus(field);

        view.press(Press.of("a").with(Modifier.CONTROL));
        view.press(Press.of("x").with(Modifier.CONTROL));
        view.type("-");
        view.press(Press.of("v").with(Modifier.CONTROL));

        assertThat(new Control(field).value()).isEqualTo("-abc");
    }

    @Test
    void aRefusedKeyWritesNothing() throws SyntaxException {
        View view = view("<input>", "");
        Element field = find(view, "input");
        view.focus(field);
        view.on(Signal.KEY_DOWN, "input", Event::refuse);

        view.press(Press.of("a"));
        view.type("a");

        assertThat(new Control(field).value()).isEmpty();
    }

    @Test
    void anAnimationLoopsBetweenItsFrames() throws SyntaxException {
        View view =
                view(
                        "<div></div>",
                        "div { height: 10px; animation: grow 100ms linear infinite alternate }"
                                + " @keyframes grow { from { width: 0px } to { width: 100px } }");
        Element box = find(view, "div");

        view.advance(25);
        double early = view.place(box).orElseThrow().width();
        view.advance(125);
        double later = view.place(box).orElseThrow().width();

        assertThat(early).isEqualTo(25);
        assertThat(later).isEqualTo(50);
    }

    @Test
    void aTurnedElementIsClickedWhereItShows() throws SyntaxException {
        View view =
                view(
                        "<div id='a'></div>",
                        "#a { position: absolute; left: 50px; top: 40px; width: 40px;"
                                + " height: 4px; transform: rotate(90deg) }");

        Element box = find(view, "#a");

        assertThat(view.at(new Point(70, 30))).contains(box);
        assertThat(view.at(new Point(55, 42))).isNotEqualTo(Optional.of(box));
    }

    @Test
    void aTableAlignsItsColumns() throws SyntaxException {
        View view = view("<table><tr><td>a<td id='x'>b<tr><td>aaaaaaaa<td id='y'>b</table>", "");

        double first = view.place(find(view, "#x")).orElseThrow().x();
        double second = view.place(find(view, "#y")).orElseThrow().x();

        assertThat(first).isEqualTo(second).isGreaterThan(20);
    }
}
