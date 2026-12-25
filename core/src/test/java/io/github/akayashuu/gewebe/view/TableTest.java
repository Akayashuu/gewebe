package io.github.akayashuu.gewebe.view;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.akayashuu.gewebe.dom.Markup;
import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Edges;
import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.layout.Fragment;
import io.github.akayashuu.gewebe.sheet.Stylesheet;
import io.github.akayashuu.gewebe.source.SyntaxException;
import io.github.akayashuu.gewebe.style.Colour;
import io.github.akayashuu.gewebe.style.Property;
import io.github.akayashuu.gewebe.style.Style;
import java.util.List;
import org.junit.jupiter.api.Test;

final class TableTest {
    private static final String FOUR =
            "<table><tr><td id='a'>aa</td><td id='b'>bb</td></tr>"
                    + "<tr><td id='c'>cc</td><td id='d'>dd</td></tr></table>";

    private static View view(String markup, String sheet) throws SyntaxException {
        return new View(
                Markup.parse(markup),
                List.of(Stylesheet.parse("table { font-size: 10px } td { padding: 0 }" + sheet)),
                Surroundings.alone((words, font) -> words.length() * font.size() / 2),
                new Size(200, 100));
    }

    private static Box box(View view, String selector) throws SyntaxException {
        return view.place(view.find(selector).orElseThrow()).orElseThrow();
    }

    private static Style drawn(View view, String selector) throws SyntaxException {
        Fragment fragment = view.fragment(view.find(selector).orElseThrow()).orElseThrow();
        return fragment.style();
    }

    @Test
    void leavesSpaceBetweenCellsThatKeepTheirBorders() throws SyntaxException {
        View view = view(FOUR, "td { border: 1px solid red } table { border-spacing: 4px }");

        assertThat(box(view, "#a").x()).isEqualTo(4);
        assertThat(box(view, "#a").width()).isEqualTo(12);
        assertThat(box(view, "#b").x()).isEqualTo(20);
    }

    @Test
    void sharesOneBorderBetweenNeighbours() throws SyntaxException {
        View view = view(FOUR, "table { border-collapse: collapse } td { border: 1px solid red }");

        assertThat(box(view, "#b").x()).isEqualTo(box(view, "#a").right());
        assertThat(box(view, "table").width()).isEqualTo(23);
        assertThat(drawn(view, "#a").border()).isEqualTo(new Edges(1, 0, 0, 1));
        assertThat(drawn(view, "#d").border()).isEqualTo(Edges.all(1));
    }

    @Test
    void theWidestOfTheBordersThatMeetWins() throws SyntaxException {
        View view =
                view(
                        FOUR,
                        "table { border-collapse: collapse; border: 3px solid blue } td { border:"
                                + " 1px solid red } #a { border-right: 5px solid lime } tr {"
                                + " border-bottom: 2px solid white }");

        assertThat(drawn(view, "table").border()).isEqualTo(Edges.all(0));
        assertThat(drawn(view, "#a").border()).isEqualTo(new Edges(3, 0, 0, 3));
        assertThat(drawn(view, "#b").border()).isEqualTo(new Edges(3, 3, 0, 5));
        assertThat(drawn(view, "#b").colour(Property.BORDER_LEFT_COLOR))
                .isEqualTo(new Colour(0, 255, 0, 255));
        assertThat(drawn(view, "#d").border()).isEqualTo(new Edges(2, 3, 3, 1));
    }

    @Test
    void sharedBordersSurviveNewColours() throws SyntaxException {
        View view =
                view(
                        FOUR,
                        "table { border-collapse: collapse } td { border: 1px solid red;"
                                + " transition: background-color 1s } .on { background: blue }");
        view.find("#a").orElseThrow().mark("on");

        view.advance(100);

        assertThat(drawn(view, "#a").border()).isEqualTo(new Edges(1, 0, 0, 1));
    }

    @Test
    void isNeverNarrowerThanItsLongestWords() throws SyntaxException {
        View view =
                view(
                        "<div><table><tr><td>aaaa</td><td id='z'>bbbb</td></tr></table></div>",
                        "div { width: 20px } table { width: 100%; border-spacing: 0 }");

        assertThat(box(view, "table").width()).isEqualTo(40);
        assertThat(box(view, "#z")).isEqualTo(new Box(20, 0, 20, box(view, "#z").height()));
    }

    @Test
    void aCellOverSeveralRowsPushesTheOthersAside() throws SyntaxException {
        View view =
                view(
                        "<table><tr><td rowspan=2>aa</td><td>bb</td></tr>"
                                + "<tr><td id='z'>cc</td></tr></table>",
                        "table { border-spacing: 0 }");

        assertThat(box(view, "#z").x()).isEqualTo(10);
    }
}
