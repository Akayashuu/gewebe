package io.github.akayashuu.marquetry.script;

import io.github.akayashuu.marquetry.dom.Element;
import io.github.akayashuu.marquetry.sheet.Problem;
import io.github.akayashuu.marquetry.sheet.Stylesheet;
import io.github.akayashuu.marquetry.source.SyntaxException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

final class Sources {
    private static final String PAGE = "page.html";
    private static final String TYPE = "type";
    private static final Set<String> CLASSIC =
            Set.of("", "text/javascript", "application/javascript");
    private static final Set<String> TYPED = Set.of("ts", "tsx", "jsx");

    record Source(String name, int line, String text) {}

    record Script(Source source, Kind kind) {}

    enum Kind {
        CLASSIC,
        MODULE
    }

    private final Host host;
    private final Map<Source, Stylesheet> known = new HashMap<>();
    private final Map<String, Optional<Source>> files = new HashMap<>();

    Sources(Host host) {
        this.host = host;
    }

    List<Stylesheet> sheets(Element root) {
        List<Stylesheet> sheets = new ArrayList<>();
        for (Element element : root.descendants()) {
            if (element.tag().equals("style")) {
                sheets.add(sheet(written(element)));
            } else if (element.tag().equals("link") && is(element, "rel", "stylesheet")) {
                file(element, "href").map(this::sheet).ifPresent(sheets::add);
            }
        }
        return sheets;
    }

    List<Script> scripts(Element root) {
        List<Script> classic = new ArrayList<>();
        List<Script> modules = new ArrayList<>();
        for (Element element : root.descendants()) {
            if (element.tag().equals("script")) {
                kind(element)
                        .flatMap(kind -> source(element).map(source -> new Script(source, kind)))
                        .ifPresent(script ->
                                (script.kind == Kind.CLASSIC ? classic : modules).add(script));
            }
        }
        classic.addAll(modules);
        return classic;
    }

    static boolean listens(Element root) {
        return root.descendants().stream()
                .flatMap(element -> element.attributes().keySet().stream())
                .anyMatch(name -> name.startsWith("on"));
    }

    private static Optional<Kind> kind(Element script) {
        String type = script.attribute(TYPE).orElse("");
        String name = script.attribute("src").orElse("");
        boolean typed =
                TYPED.contains(name.substring(name.lastIndexOf('.') + 1)) || script.has("lang");
        if (type.equals("module") || (typed && CLASSIC.contains(type))) {
            return Optional.of(Kind.MODULE);
        }
        return CLASSIC.contains(type) ? Optional.of(Kind.CLASSIC) : Optional.empty();
    }

    private Optional<Source> source(Element script) {
        if (script.has("src")) {
            return file(script, "src");
        }
        Source written = written(script);
        String lang = script.attribute("lang").orElse("");
        return Optional.of(
                lang.isEmpty() ? written : new Source("page." + lang, written.line, written.text));
    }

    private static Source written(Element element) {
        int line = element.attribute("data-line").map(Integer::parseInt).orElse(1);
        return new Source(PAGE, line, element.words());
    }

    private static boolean is(Element element, String attribute, String wanted) {
        return element.attribute(attribute).filter(wanted::equalsIgnoreCase).isPresent();
    }

    private Optional<Source> file(Element element, String attribute) {
        String name = element.attribute(attribute).orElse("");
        return files.computeIfAbsent(
                name,
                wanted -> {
                    Optional<String> text = host.read(wanted);
                    if (text.isEmpty()) {
                        complain("\"" + wanted + "\" was not found");
                    }
                    return text.map(found -> new Source(wanted, 1, found));
                });
    }

    private Stylesheet sheet(Source source) {
        return known.computeIfAbsent(source, this::read);
    }

    private Stylesheet read(Source source) {
        try {
            Stylesheet sheet = Stylesheet.parse(source.text);
            for (Problem problem : sheet.problems()) {
                int line = source.line + problem.line() - 1;
                complain(problem.text() + " (" + source.name + ":" + line + ")");
            }
            return sheet;
        } catch (SyntaxException wrong) {
            int line = source.line + wrong.line() - 1;
            complain(wrong.problem() + " (" + source.name + ":" + line + ")");
            return Stylesheet.EMPTY;
        }
    }

    private void complain(String problem) {
        host.report(new Report(Report.Level.WARNING, problem));
    }
}
