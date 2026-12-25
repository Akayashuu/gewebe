package io.github.akayashuu.gewebe.sheet;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.dom.Markup;
import io.github.akayashuu.gewebe.geometry.Edges;
import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.source.SyntaxException;
import io.github.akayashuu.gewebe.style.Colour;
import io.github.akayashuu.gewebe.style.Length;
import io.github.akayashuu.gewebe.style.Property;
import io.github.akayashuu.gewebe.style.Style;
import java.util.List;
import java.util.Objects;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

final class CascadeTest {
    private static Style styleOf(String wanted, String markup, String sheet)
            throws SyntaxException {
        Element root = Markup.parse(markup);
        Element element = Selector.parse(wanted).first(root).orElseThrow();
        Cascade cascade =
                new Cascade(Stylesheet.EMPTY, List.of(Stylesheet.parse(sheet)), new Size(200, 100));
        return Objects.requireNonNull(cascade.styles(root).styles().get(element));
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
        assertThat(style.value(Property.BACKGROUND_COLOR)).isEqualTo(Colour.CLEAR);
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

        assertThat(style.margin(0)).isEqualTo(new Edges(1, 2, 3, 2));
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
                "b:sleeping { width: 1px }"
            })
    void leavesOutWhatItDoesNotKnowAndSaysWhere(String wrong) throws SyntaxException {
        Stylesheet sheet = Stylesheet.parse("\n" + wrong + "\nb { height: 1px }");

        assertThat(sheet.problems()).extracting(Problem::line).containsExactly(2);
        assertThat(styled(sheet).length(Property.HEIGHT)).isEqualTo(Length.pixels(1));
    }

    private static Style styled(Stylesheet sheet) throws SyntaxException {
        Element root = Markup.parse("<b>a</b>");
        Element element = Selector.parse("b").first(root).orElseThrow();
        Cascade cascade = new Cascade(Stylesheet.EMPTY, List.of(sheet), new Size(200, 100));
        return Objects.requireNonNull(cascade.styles(root).styles().get(element));
    }

    @Test
    void elementsAlikeShareOneStyleUntilOneChanges() throws SyntaxException {
        Element root = Markup.parse("<p><b>a</b><b>b</b></p>");
        Cascade cascade =
                new Cascade(
                        Stylesheet.EMPTY,
                        List.of(Stylesheet.parse("b { width: 1px } .k { width: 2px }")),
                        new Size(200, 100));
        List<Element> both = Selector.parse("b").all(root);

        var before = cascade.styles(root).styles();
        both.getFirst().mark("k");
        var after = cascade.styles(root).styles();

        assertThat(before.get(both.getFirst())).isSameAs(before.get(both.getLast()));
        assertThat(after.get(both.getLast())).isSameAs(before.get(both.getLast()));
        assertThat(Objects.requireNonNull(after.get(both.getFirst())).length(Property.WIDTH))
                .isEqualTo(Length.pixels(2));
    }

    @Test
    void ranksFollowWhatIsAddedAndRemoved() throws SyntaxException {
        Element root = Markup.parse("<ul><li>a</li><li>b</li><li>c</li></ul>");
        Element list = Selector.parse("ul").first(root).orElseThrow();
        Selector odd = Selector.parse("li:nth-child(odd)");
        Element second = list.elements().get(1);

        assertThat(odd.matches(second)).isFalse();
        list.elements().getFirst().detach();
        assertThat(odd.matches(second)).isTrue();
        list.insert(0, Element.of("li"));
        assertThat(odd.matches(second)).isFalse();
    }
}
