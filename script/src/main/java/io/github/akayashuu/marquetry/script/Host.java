package io.github.akayashuu.marquetry.script;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;

/** What a page needs from the program that shows it. */
public interface Host {
    /** The text of a style sheet, a script or a file the page asks for by name. */
    Optional<String> read(String name);

    /** Receives what the page writes to its console and everything that goes wrong. */
    void report(Report report);

    /** What scripts can call as host.name(). */
    default Map<String, HostFunction> functions() {
        return Map.of();
    }

    /** The engine that runs scripts, only asked for when the page has some. */
    default Bun bun() throws EngineException {
        return Bun.find();
    }

    /** How long a script can keep the program waiting before it is stopped for good. */
    default Duration patience() {
        return Duration.ofSeconds(1);
    }

    /** What the page kept in its local storage last time. */
    default String kept() {
        return "";
    }

    /** Keeps what the page puts in its local storage. */
    default void keep(String text) {}
}
