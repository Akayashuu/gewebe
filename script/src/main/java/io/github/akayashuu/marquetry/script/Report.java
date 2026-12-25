package io.github.akayashuu.marquetry.script;

/** Something a page has to say to whoever wrote it. */
public record Report(Level level, String text) {
    /** How much it matters. */
    public enum Level {
        /** Written by the page on purpose. */
        LOG,
        /** Something was left out. */
        WARNING,
        /** Something failed. */
        ERROR
    }
}
