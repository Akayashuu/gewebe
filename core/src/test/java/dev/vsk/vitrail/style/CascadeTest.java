package dev.vsk.vitrail.style;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import dev.vsk.vitrail.dom.Element;
import dev.vsk.vitrail.dom.Markup;
import dev.vsk.vitrail.geometry.Size;
import dev.vsk.vitrail.source.SyntaxException;
import java.util.Objects;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

final class CascadeTest {
    private static Style styleOf(String wanted, String markup, String sheet)
            throws SyntaxException {
        Element root = Markup.parse(markup);
        Element element = Selector.parse(wanted).first(root).orElseThrow();
        Cascade cascade = new Cascade(Stylesheet.parse(sheet), new Size(200, 100));
        return Objects.requireNonNull(cascade.styles(root).get(element));
    }

    @Test
    void prefersThePreciseRuleThenTheLastOne() throws SyntaxException {
        Style style =
                styleOf(
                        "b",
                        "<p id='x'><b class='k'>a</b></p>",
                        "#x > .k { width: 1px } .k { width: 2px; height: 3px } b { height: 4px }"
                                + " .k { height: 5px }");

        assertThat(style.length(Property.WIDTH)).isEqualTo(Length.pixels(1));
        assertThat(style.length(Property.HEIGHT)).isEqualTo(Length.pixels(5));
    }

    @Test
    void inheritsTheColourOfTheWordsButNotTheBackground() throws SyntaxException {
        Style style = styleOf("b", "<p><b>a</b></p>", "p { color: #f00; background: #0f0 }");

        assertThat(style.colour(Property.COLOR)).isEqualTo(new Colour(255, 0, 0, 255));
        assertThat(style.value(Property.BACKGROUND)).isEqualTo(Colour.CLEAR);
    }

    @Test
    void measuresRelativeUnitsVariablesAndSums() throws SyntaxException {
        Style style =
                styleOf(
                        "b",
                        "<p><b>a</b></p>",
                        "p { --wide: calc(50% - 4px); font-size: 10px }"
                                + " b { font-size: 2em; width: var(--wide); height: 1.5em;"
                                + " min-width: 10vw }");

        assertThat(style.font().size()).isEqualTo(20);
        assertThat(style.length(Property.WIDTH).within(100)).isEqualTo(46);
        assertThat(style.length(Property.HEIGHT)).isEqualTo(Length.pixels(30));
        assertThat(style.length(Property.MIN_WIDTH)).isEqualTo(Length.pixels(20));
    }

    @Test
    void appliesMediaRulesOnlyWhenTheInterfaceIsWideEnough() throws SyntaxException {
        String sheet =
                "@media (min-width: 150px) { b { width: 1px } }"
                        + " @media (min-width: 250px) { b { height: 1px } }";

        Style style = styleOf("b", "<b>a</b>", sheet);

        assertThat(style.length(Property.WIDTH)).isEqualTo(Length.pixels(1));
        assertThat(style.length(Property.HEIGHT).automatic()).isTrue();
    }

    @Test
    void expandsShorthands() throws SyntaxException {
        Style style = styleOf("b", "<b>a</b>", "b { margin: 1px 2px 3px; border: 1px solid #fff }");

        assertThat(style.margin(0)).isEqualTo(new dev.vsk.vitrail.geometry.Edges(1, 2, 3, 2));
        assertThat(style.border().left()).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "b { colour: red }",
                "b { width: 3 parsecs }",
                "b { width: 3furlongs }",
                "b { display: bold }",
                "b { color: #12 }",
                "b:sleeping { width: 1px }",
                "b { width: 1px"
            })
    void refusesWhatItDoesNotKnow(String sheet) {
        SyntaxException wrong =
                catchThrowableOfType(SyntaxException.class, () -> Stylesheet.parse("\n" + sheet));

        assertThat(wrong).isNotNull();
        assertThat(wrong.line()).isEqualTo(2);
    }
}
