package io.github.akayashuu.gewebe.script;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.dom.Markup;
import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.sheet.Stylesheet;
import io.github.akayashuu.gewebe.source.SyntaxException;
import io.github.akayashuu.gewebe.view.Stage;
import io.github.akayashuu.gewebe.view.Surroundings;
import io.github.akayashuu.gewebe.view.View;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/** A whole page: its markup, the style sheets it names, and its scripts at work. */
public final class Page implements Stage {
    private static final double NEVER = Double.POSITIVE_INFINITY;

    private final View view;
    private final Host host;
    private final Sources sources;
    private final Nodes nodes;
    private final DomEvents events;
    private final Watch watch;
    private final Map<String, Call> calls = new HashMap<>();
    private List<Stylesheet> sheets;
    private @Nullable Engine engine;
    private double clock;
    private double wake = NEVER;
    private long seen;

    private Page(Element root, Host host, Surroundings surroundings, Size size) {
        this.host = host;
        this.sources = new Sources(host);
        this.sheets = sources.sheets(root);
        this.view = new View(root, sheets, surroundings, size);
        this.nodes = new Nodes(root);
        this.events = new DomEvents(nodes, this::refused);
        this.seen = root.revision();
        calls.putAll(new TreeCalls(root, nodes).all());
        calls.putAll(new LookCalls(view, nodes).all());
        calls.putAll(new CanvasCalls(view, nodes).all());
        this.watch = new Watch(view, nodes);
        calls.putAll(watch.all());
        calls.putAll(own());
        view.listen(events::hear);
    }

    /** Opens a page and runs its scripts; Bun only starts when there are some. */
    public static Page open(String markup, Host host, Surroundings surroundings, Size size)
            throws SyntaxException {
        Page page = new Page(Markup.parse(markup), host, surroundings, size);
        page.begin();
        return page;
    }

    @Override
    public View view() {
        return view;
    }

    @Override
    public void advance(double milliseconds) {
        clock += milliseconds;
        view.advance(milliseconds);
        if (clock >= wake) {
            wake = NEVER;
            tell("tick", List.of());
        }
        List<Json> resized = watch.changes();
        if (!resized.isEmpty()) {
            tell("resized", resized);
        }
        redress();
    }

    /** Hands scripts something that happened, heard on window as an event of this name. */
    public void send(String name, Json detail) {
        tell("custom", List.of(Json.of(name), detail));
    }

    /** Whether scripts are running. */
    public boolean scripted() {
        return engine != null && engine.alive();
    }

    @Override
    public void close() {
        if (engine != null) {
            engine.close();
        }
        view.close();
    }

    private void begin() {
        List<Sources.Script> scripts = sources.scripts(view.root());
        if (scripts.isEmpty() && !Sources.listens(view.root())) {
            return;
        }
        try {
            engine = Engine.start(host.bun(), this::answer, host.patience());
        } catch (EngineException broken) {
            fail(broken);
            return;
        }
        for (Sources.Script script : scripts) {
            Sources.Source source = script.source();
            tell(
                    script.kind() == Sources.Kind.MODULE ? "bundle" : "run",
                    List.of(
                            Json.of(source.name()),
                            Json.of(source.line()),
                            Json.of(source.text())));
        }
        tell("ready", List.of());
    }

    private boolean refused(List<Json> message) {
        return tell("event", message);
    }

    private boolean tell(String kind, List<Json> content) {
        Engine running = engine;
        if (running == null || !running.alive()) {
            return false;
        }
        List<Json> message = new ArrayList<>(List.of(Json.of(kind), Json.of(clock)));
        message.addAll(content);
        try {
            List<Json> done = running.tell(message);
            double delay = done.get(1).number();
            wake = delay < 0 ? NEVER : clock + delay;
            redress();
            return done.getLast().yes();
        } catch (EngineException broken) {
            fail(broken);
            return false;
        }
    }

    private void fail(EngineException broken) {
        wake = NEVER;
        host.report(new Report(Report.Level.ERROR, String.valueOf(broken.getMessage())));
    }

    private void redress() {
        long now = view.root().revision();
        if (now == seen) {
            return;
        }
        seen = now;
        List<Stylesheet> wanted = sources.sheets(view.root());
        if (!wanted.equals(sheets)) {
            sheets = wanted;
            view.dress(wanted);
        }
    }

    private Json answer(List<Json> asked) throws RefusalException, SyntaxException {
        String name = asked.getFirst().text();
        Call call = calls.get(name);
        if (call == null) {
            throw new RefusalException("nothing is called \"" + name + "\"");
        }
        return call.answer(new Call.Given(asked.subList(1, asked.size()), nodes));
    }

    private Map<String, Call> own() {
        Map<String, HostFunction> functions = host.functions();
        Map<String, Call> own = new HashMap<>();
        own.put(
                "host",
                given -> {
                    HostFunction function = functions.get(given.text(0));
                    if (function == null) {
                        throw new RefusalException("host." + given.text(0) + " does not exist");
                    }
                    return function.answer(given.at(1).list());
                });
        own.put(
                "want",
                given -> {
                    events.want(given.text(0));
                    return Json.Literal.NOTHING;
                });
        own.put(
                "log",
                given -> {
                    Report.Level level = Report.Level.valueOf(given.text(0));
                    host.report(new Report(level, given.text(1)));
                    return Json.Literal.NOTHING;
                });
        own.put(
                "resource",
                given -> {
                    Optional<String> found = host.read(given.text(0));
                    return found.map(Json::of).orElse(Json.Literal.NOTHING);
                });
        own.put("kept", given -> Json.of(host.kept()));
        own.put(
                "keep",
                given -> {
                    host.keep(given.text(0));
                    return Json.Literal.NOTHING;
                });
        return own;
    }
}
