package io.github.akayashuu.marquetry.dom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import io.github.akayashuu.marquetry.source.SyntaxException;
import org.junit.jupiter.api.Test;

final class MarkupTest {
    private static Element body(Element page) {
        return page.elements().getLast();
    }

    @Test
    void readsNestedTagsAttributesAndEntities() throws SyntaxException {
        Element root = Markup.parse("<p class='a b' disabled>x &lt; <b>y</b><img src=\"z\"></p>");

        Element paragraph = body(root).elements().getFirst();
        assertThat(paragraph.classes()).containsExactly("a", "b");
        assertThat(paragraph.has("disabled")).isTrue();
        assertThat(paragraph.children().getFirst().words()).isEqualTo("x < ");
        assertThat(paragraph.elements()).extracting(Element::tag).containsExactly("b", "img");
    }

    @Test
    void tellsWhereTagsAreClosedByAnother() {
        SyntaxException wrong =
                catchThrowableOfType(
                        SyntaxException.class, () -> Markup.parse("<div>\n  <b>x</div>"));

        assertThat(wrong.line()).isEqualTo(2);
        assertThat(wrong.column()).isEqualTo(7);
    }

    @Test
    void keepsWrittenWordsAsWordsEvenWhenTheyLookLikeTags() throws SyntaxException {
        Element element = body(Markup.parse("<p></p>")).elements().getFirst().write("<b>hi</b>");

        assertThat(element.elements()).isEmpty();
        assertThat(element.words()).isEqualTo("<b>hi</b>");
    }
}
