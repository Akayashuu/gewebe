package io.github.akayashuu.marquetry.script;

import io.github.akayashuu.marquetry.dom.Control;
import io.github.akayashuu.marquetry.dom.Element;
import io.github.akayashuu.marquetry.geometry.Box;
import io.github.akayashuu.marquetry.geometry.Point;
import io.github.akayashuu.marquetry.geometry.Size;
import io.github.akayashuu.marquetry.source.SyntaxException;
import io.github.akayashuu.marquetry.view.Button;
import io.github.akayashuu.marquetry.view.Surroundings;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

final class Desk implements Host {
    private final Map<String, String> files = new HashMap<>();
    private final Map<String, HostFunction> functions = new HashMap<>();
    private final List<String> said = new ArrayList<>();
    private final List<String> wrong = new ArrayList<>();
    private String kept = "";

    @Override
    public Optional<String> read(String name) {
        return Optional.ofNullable(files.get(name));
    }

    @Override
    public void report(Report report) {
        (report.level() == Report.Level.LOG ? said : wrong).add(report.text());
    }

    @Override
    public Map<String, HostFunction> functions() {
        return functions;
    }

    @Override
    public String kept() {
        return kept;
    }

    @Override
    public void keep(String text) {
        kept = text;
    }

    Desk with(String name, String text) {
        files.put(name, text);
        return this;
    }

    Desk with(String name, HostFunction function) {
        functions.put(name, function);
        return this;
    }

    List<String> said() {
        return said;
    }

    List<String> wrong() {
        return wrong;
    }

    Page open(String markup) throws SyntaxException {
        return Page.open(
                markup,
                this,
                Surroundings.alone((words, font) -> words.length() * font.size() / 2),
                new Size(200, 100));
    }

    static Element find(Page page, String selector) throws SyntaxException {
        return page.view().find(selector).orElseThrow();
    }

    static String words(Page page, String selector) throws SyntaxException {
        return find(page, selector).words();
    }

    static String value(Page page, String selector) throws SyntaxException {
        return new Control(find(page, selector)).value();
    }

    static void click(Page page, String selector) throws SyntaxException {
        Box box = page.view().place(find(page, selector)).orElseThrow();
        page.view().move(new Point(box.x() + box.width() / 2, box.y() + box.height() / 2));
        page.view().press(Button.MAIN, Set.of());
        page.view().release(Button.MAIN, Set.of());
    }
}
