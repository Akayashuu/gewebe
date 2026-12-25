package io.github.akayashuu.gewebe.view;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.akayashuu.gewebe.dom.Markup;
import io.github.akayashuu.gewebe.geometry.Point;
import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.sheet.Stylesheet;
import io.github.akayashuu.gewebe.source.SyntaxException;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

final class PassageTest {
    private static final String PAGE =
            """
            <p>one <b>two</b> three</p><button>no</button>
            <div class="off">off</div><p>four five six seven</p>
            """;
    private static final String SHEET =
            """
            * { margin: 0; padding: 0; border: 0; line-height: 10px; font-size: 10px; }
            p { width: 70px; } .off { user-select: none; } button { display: block; }
            """;

    private final Kept clipboard = new Kept();

    private static final class Kept implements Clipboard {
        private String words = "";

        @Override
        public String read() {
            return words;
        }

        @Override
        public void write(String copied) {
            words = copied;
        }
    }

    @Test
    void draggingSelectsTheWordsBetweenTwoPoints() throws SyntaxException {
        View view = view();

        drag(view, new Point(5, 5), new Point(20, 35));

        assertThat(view.selected()).isEqualTo("ne two three\nfour");
    }

    @Test
    void everythingButButtonsAndWhatRefusesCanBeCopied() throws SyntaxException {
        View view = view();

        view.press(new Press(Key.OTHER, "a", Set.of(Modifier.CONTROL)));
        view.press(new Press(Key.OTHER, "c", Set.of(Modifier.CONTROL)));

        assertThat(clipboard.read()).isEqualTo("one two three\nfour five six seven");
    }

    @Test
    void pressingElsewhereSelectsNothing() throws SyntaxException {
        View view = view();
        drag(view, new Point(5, 5), new Point(40, 5));

        drag(view, new Point(30, 5), new Point(30, 5));

        assertThat(view.selected()).isEmpty();
    }

    @Test
    void theSelectionIsLostWithItsWords() throws SyntaxException {
        View view = view();
        view.select(view.find("b").orElseThrow());
        assertThat(view.selected()).isEqualTo("two");

        view.find("b").orElseThrow().write("other");

        assertThat(view.selected()).isEmpty();
    }

    private static void drag(View view, Point from, Point to) {
        view.move(from);
        view.press(Button.MAIN, Set.of());
        view.move(to);
        view.release(Button.MAIN, Set.of());
    }

    private View view() throws SyntaxException {
        return new View(
                Markup.parse(PAGE),
                List.of(Stylesheet.parse(SHEET)),
                new Surroundings((words, font) -> words.length() * font.size() / 2, clipboard),
                new Size(200, 100));
    }
}
