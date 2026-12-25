package io.github.akayashuu.gewebe.view;

import io.github.akayashuu.gewebe.sheet.Stylesheet;
import io.github.akayashuu.gewebe.source.SyntaxException;

final class Defaults {
    private static final String RULES =
            """
            html, body, div, section, header, footer, main, nav, article, aside, form, p, ul, ol,
            dl, dt, dd, h1, h2, h3, h4, h5, h6, hr, pre, blockquote, figure, figcaption, details,
            summary, fieldset, legend, option, address, menu, caption { display: block; }
            head, script, style, title, meta, link, template, base, datalist, [hidden],
            input[type=hidden], dialog:not([open]) { display: none; }
            html { overflow: auto; min-height: 100vh; }
            h1, h2, h3, h4, h5, h6, b, strong, th { font-weight: bold; }
            i, em, cite, address { font-style: italic; }
            h1 { font-size: 2em; margin: 0.4em 0; }
            h2 { font-size: 1.5em; margin: 0.4em 0; }
            h3 { font-size: 1.2em; margin: 0.4em 0; }
            p { margin: 0.5em 0; }
            small { font-size: 0.8em; }
            u, ins, a[href] { text-decoration: underline; }
            s, del { text-decoration: line-through; }
            a[href] { color: #6aa9ff; cursor: pointer; }
            mark { background: #ffe066; color: black; }
            textarea { white-space: pre-wrap; }
            pre { white-space: pre; }
            hr { height: 1px; background: gray; margin: 4px 0; }
            ul, ol, menu { padding-left: 16px; margin: 0.5em 0; }
            ol { list-style-type: decimal; }
            li { display: list-item; }
            dd, blockquote { margin-left: 16px; }
            img, svg, canvas { display: inline-block; }
            table { display: table; border-spacing: 2px; }
            thead, tbody, tfoot { display: table-row-group; }
            tr { display: table-row; }
            td, th { display: table-cell; padding: 1px 2px; vertical-align: middle; }
            caption, th { text-align: center; }
            fieldset { border: 1px solid gray; padding: 4px; }
            button, input, select, textarea, progress, meter { display: inline-block; }
            button, input, select, textarea, progress, meter, dialog, select::picker {
                box-sizing: border-box;
            }
            button, input[type=button], input[type=submit], input[type=reset] {
                width: auto; text-align: center; padding: 3px 6px; cursor: pointer;
            }
            input, select { width: 100px; padding: 3px; white-space: pre; overflow: hidden; }
            input:not([type]), input[type=text], textarea { cursor: text; }
            select { width: auto; padding-right: 14px; cursor: pointer; }
            select::picker {
                display: block; position: fixed; z-index: 1000; overflow: auto; max-height: 120px;
                background: #20222a; color: #f0f0f0; border: 1px solid #555a66;
            }
            option { padding: 2px 4px; white-space: nowrap; }
            option:hover { background: #3a4152; }
            option:checked { font-weight: bold; }
            textarea { width: 140px; height: 50px; padding: 3px; overflow: auto; }
            input[type=checkbox], input[type=radio] {
                flex-shrink: 0;
                width: 10px; height: 10px; padding: 0; border: 1px solid gray; cursor: pointer;
                vertical-align: middle;
            }
            input[type=radio] { border-radius: 50%; }
            input[type=range] {
                width: 100px; height: 8px; padding: 0; overflow: visible; cursor: pointer;
                vertical-align: middle;
            }
            progress, meter {
                width: 100px; height: 6px; background: #80808060; vertical-align: middle;
            }
            button, select, option, summary { user-select: none; }
            label, summary { cursor: pointer; }
            :disabled { cursor: not-allowed; opacity: 0.5; }
            details:not([open]) > :not(summary) { display: none; }
            summary::before { content: "+ "; }
            details[open] > summary::before { content: "- "; }
            dialog {
                display: block; position: fixed; inset: 0; margin: auto; z-index: 900;
                padding: 8px; background: #20222a; color: #f0f0f0; border: 1px solid #555a66;
                width: 200px; height: 100px;
            }
            sub, sup { font-size: 0.75em; vertical-align: middle; }
            """;

    static final Stylesheet SHEET = sheet();

    private Defaults() {}

    private static Stylesheet sheet() {
        try {
            return Stylesheet.parse(RULES);
        } catch (SyntaxException wrong) {
            throw new IllegalStateException(wrong);
        }
    }
}
