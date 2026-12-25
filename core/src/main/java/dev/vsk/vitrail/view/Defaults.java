package dev.vsk.vitrail.view;

import dev.vsk.vitrail.source.SyntaxException;
import dev.vsk.vitrail.style.Stylesheet;

final class Defaults {
    private static final String RULES =
            """
            root, div, section, header, footer, main, nav, article, aside, form,
            p, ul, ol, li, h1, h2, h3, hr { display: block; }
            h1, h2, h3, b, strong { font-weight: bold; }
            h1 { font-size: 2em; }
            h2 { font-size: 1.5em; }
            hr { height: 1px; background: gray; margin: 4px 0; }
            img { display: inline-block; width: 16px; height: 16px; }
            button { display: inline-block; text-align: center; padding: 3px 6px; }
            input {
                display: inline-block; width: 100px; padding: 3px;
                white-space: nowrap; overflow: hidden;
            }
            input[type=checkbox] { width: 10px; height: 10px; padding: 0; }
            """;

    private Defaults() {}

    static Stylesheet sheet() {
        try {
            return Stylesheet.parse(RULES);
        } catch (SyntaxException wrong) {
            throw new IllegalStateException(wrong);
        }
    }
}
