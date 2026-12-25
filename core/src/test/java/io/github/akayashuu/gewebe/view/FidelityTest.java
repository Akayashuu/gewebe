package io.github.akayashuu.gewebe.view;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.dom.Markup;
import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.sheet.Stylesheet;
import io.github.akayashuu.gewebe.source.SyntaxException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

final class FidelityTest {
    private static final double CLOSE = 1;
    private static final Size SCREEN = new Size(400, 800);

    @ParameterizedTest
    @ValueSource(
            strings = {"sizes", "margins", "words", "flex", "grid", "tables", "places", "page"})
    void putsEveryBoxWhereChromeDoes(String page) throws IOException, SyntaxException {
        String markup = read(page + ".html");
        List<String> expected = read(page + ".txt").lines().toList();
        View view = view(markup);
        List<Element> all = new ArrayList<>();
        inside(view.find("body").orElseThrow(), all);
        List<String> wrong = new ArrayList<>();
        for (int at = 0; at < expected.size(); at++) {
            Element element = all.get(at);
            String found = view.place(element).map(box -> written(element, box)).orElse("");
            if (!found.isEmpty() && !close(expected.get(at), found)) {
                wrong.add("line " + (at + 1) + ": " + expected.get(at) + " but was " + found);
            }
        }

        assertThat(all).hasSameSizeAs(expected);
        assertThat(wrong).isEmpty();
    }

    private static View view(String markup) throws SyntaxException {
        String sheet = markup.substring(markup.indexOf("<style>"), markup.indexOf("</style>"));
        return new View(
                Markup.parse(markup.substring(markup.indexOf("<html>"))),
                List.of(Stylesheet.parse(sheet.substring("<style>".length()))),
                Surroundings.alone((words, font) -> words.length() * font.size() / 2),
                SCREEN);
    }

    private static void inside(Element parent, List<Element> found) {
        for (Element child : parent.elements()) {
            found.add(child);
            inside(child, found);
        }
    }

    private static String written(Element element, Box box) {
        return String.format(
                Locale.ROOT,
                "%s %.2f %.2f %.2f %.2f",
                element.tag(),
                box.x(),
                box.y(),
                box.width(),
                box.height());
    }

    private static boolean close(String expected, String found) {
        String[] wanted = expected.split(" ", -1);
        String[] given = found.split(" ", -1);
        boolean close = wanted[0].equals(given[0]);
        for (int side = 1; side < wanted.length; side++) {
            double away = Double.parseDouble(wanted[side]) - Double.parseDouble(given[side]);
            close &= Math.abs(away) <= CLOSE;
        }
        return close;
    }

    private static String read(String name) throws IOException {
        try (InputStream file = FidelityTest.class.getResourceAsStream("/fidelity/" + name)) {
            return new String(Objects.requireNonNull(file).readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
