package dev.vsk.vitrail.dom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import dev.vsk.vitrail.source.SyntaxException;
import org.junit.jupiter.api.Test;

final class MarkupTest {
    @Test
    void readsNestedTagsAttributesAndEntities() throws SyntaxException {
        Element root = Markup.parse("<p class='a b' disabled>x &lt; <b>y</b><img src=\"z\"></p>");

        Element paragraph = root.elements().getFirst();
        assertThat(paragraph.classes()).containsExactly("a", "b");
        assertThat(paragraph.has("disabled")).isTrue();
        assertThat(paragraph.children().getFirst()).isEqualTo(new Text("x < "));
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
        Element element = Markup.parse("<p></p>").elements().getFirst().write("<b>hi</b>");

        assertThat(element.elements()).isEmpty();
        assertThat(element.children()).containsExactly(new Text("<b>hi</b>"));
    }
}
